package com.studio.auditionglass

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class StudioIoManager(private val context: Context) {

    private var audioRecord: AudioRecord? = null
    @Volatile
    private var isRecording = false
    private val recordedSamples = ArrayList<Float>(48000 * 10)

    companion object {
        const val STUDIO_SAMPLE_RATE = 48000
    }

    // High-Precision Linear Resampler (Converts ANY 44.1k/22k/96k audio to exact 48kHz)
    fun resampleTo48k(input: FloatArray, srcRate: Int): FloatArray {
        if (input.isEmpty() || srcRate == STUDIO_SAMPLE_RATE || srcRate <= 0) return input
        val ratio = srcRate.toDouble() / STUDIO_SAMPLE_RATE.toDouble()
        val outLength = (input.size / ratio).toInt().coerceAtLeast(1)
        val output = FloatArray(outLength)
        for (i in 0 until outLength) {
            val srcPos = i * ratio
            val idx = srcPos.toInt()
            val frac = (srcPos - idx).toFloat()
            val s0 = input[idx.coerceIn(0, input.lastIndex)]
            val s1 = input[(idx + 1).coerceIn(0, input.lastIndex)]
            output[i] = s0 + (s1 - s0) * frac
        }
        return output
    }

    @SuppressLint("MissingPermission")
    fun startRecording(onLevelUpdate: (Float) -> Unit) {
        if (isRecording) return
        val minBuf = AudioRecord.getMinBufferSize(
            STUDIO_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufferSize = max(minBuf * 2, 4096)

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.UNPROCESSED,
            STUDIO_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        ).let {
            if (it.state != AudioRecord.STATE_INITIALIZED) {
                it.release()
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    STUDIO_SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize
                )
            } else it
        }

        recordedSamples.clear()
        isRecording = true
        audioRecord?.startRecording()

        Thread {
            val shortBuf = ShortArray(2048)
            while (isRecording) {
                val read = audioRecord?.read(shortBuf, 0, shortBuf.size) ?: 0
                if (read > 0) {
                    var peak = 0f
                    synchronized(recordedSamples) {
                        for (i in 0 until read) {
                            val f = shortBuf[i] / 32768f
                            recordedSamples.add(f)
                            val a = abs(f)
                            if (a > peak) peak = a
                        }
                    }
                    onLevelUpdate(peak)
                }
            }
        }.start()
    }

    fun stopRecording(): FloatArray {
        isRecording = false
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (_: Exception) {}
        audioRecord = null
        return synchronized(recordedSamples) { recordedSamples.toFloatArray() }
    }

    // Universal Importer with Automatic 48kHz Resampling
    suspend fun importAudioUri(uri: Uri): Pair<FloatArray, Int> = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        extractor.setDataSource(context, uri, null)

        var trackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val f = extractor.getTrackFormat(i)
            val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.startsWith("audio/")) {
                trackIndex = i
                format = f
                break
            }
        }
        if (trackIndex < 0 || format == null) {
            extractor.release()
            return@withContext Pair(FloatArray(0), STUDIO_SAMPLE_RATE)
        }

        extractor.selectTrack(trackIndex)
        val mime = format.getString(MediaFormat.KEY_MIME)!!
        val srcSampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val pcmOut = ByteArrayOutputStream()
        val bufferInfo = MediaCodec.BufferInfo()
        var inputDone = false
        var outputDone = false

        while (!outputDone) {
            if (!inputDone) {
                val inIdx = codec.dequeueInputBuffer(10000)
                if (inIdx >= 0) {
                    val inBuf = codec.getInputBuffer(inIdx)!!
                    val sampleSize = extractor.readSampleData(inBuf, 0)
                    if (sampleSize < 0) {
                        codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }
            val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10000)
            if (outIdx >= 0) {
                val outBuf = codec.getOutputBuffer(outIdx)!!
                if (bufferInfo.size > 0) {
                    val chunk = ByteArray(bufferInfo.size)
                    outBuf.position(bufferInfo.offset)
                    outBuf.get(chunk)
                    pcmOut.write(chunk)
                }
                codec.releaseOutputBuffer(outIdx, false)
                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
            }
        }

        codec.stop()
        codec.release()
        extractor.release()

        val rawBytes = pcmOut.toByteArray()
        val shortCount = rawBytes.size / 2
        val shorts = ShortArray(shortCount)
        ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)

        val frameCount = shortCount / max(1, channels)
        val mono = FloatArray(frameCount)
        for (i in 0 until frameCount) {
            var sum = 0f
            for (c in 0 until channels) sum += shorts[i * channels + c] / 32768f
            mono[i] = sum / channels
        }
        val resampled = resampleTo48k(mono, srcSampleRate)
        Pair(resampled, STUDIO_SAMPLE_RATE)
    }

    suspend fun exportToWav(samples: FloatArray, sampleRate: Int, fileName: String): String =
        withContext(Dispatchers.IO) {
            val safeName = if (fileName.endsWith(".wav", true)) fileName else "$fileName.wav"
            val pcmBytes = ByteArray(samples.size * 2)
            val bb = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
            for (s in samples) {
                bb.putShort((s.coerceIn(-1f, 1f) * 32767f).toInt().toShort())
            }
            val header = buildWavHeader(pcmBytes.size, sampleRate, 1, 16)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, safeName)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
                    put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/AuditionGlassStudio")
                }
                val uri = context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Export failed")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(header)
                    out.write(pcmBytes)
                }
                "Music/AuditionGlassStudio/$safeName"
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "AuditionGlassStudio")
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, safeName)
                FileOutputStream(file).use { out ->
                    out.write(header)
                    out.write(pcmBytes)
                }
                file.absolutePath
            }
        }

    private fun buildWavHeader(dataSize: Int, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray())
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16)
        header.putShort(1)
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort(blockAlign.toShort())
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray())
        header.putInt(dataSize)
        return header.array()
    }

    // Pro Waveform Editing Operations
    fun trimSelection(pcm: FloatArray, startRatio: Float, endRatio: Float): FloatArray {
        if (pcm.isEmpty()) return pcm
        val s = (startRatio.coerceIn(0f, 1f) * pcm.size).toInt()
        val e = (endRatio.coerceIn(0f, 1f) * pcm.size).toInt()
        if (e <= s + 200) return pcm
        return pcm.copyOfRange(s, e)
    }

    fun cutSelection(pcm: FloatArray, startRatio: Float, endRatio: Float): FloatArray {
        if (pcm.isEmpty()) return pcm
        val s = (startRatio.coerceIn(0f, 1f) * pcm.size).toInt()
        val e = (endRatio.coerceIn(0f, 1f) * pcm.size).toInt()
        if (e <= s + 200 || (s == 0 && e >= pcm.size)) return pcm
        val newSize = pcm.size - (e - s)
        val out = FloatArray(newSize)
        System.arraycopy(pcm, 0, out, 0, s)
        System.arraycopy(pcm, e, out, s, pcm.size - e)
        return out
    }

    fun silenceSelection(pcm: FloatArray, startRatio: Float, endRatio: Float): FloatArray {
        if (pcm.isEmpty()) return pcm
        val out = pcm.copyOf()
        val s = (startRatio.coerceIn(0f, 1f) * pcm.size).toInt()
        val e = (endRatio.coerceIn(0f, 1f) * pcm.size).toInt()
        for (i in s until e.coerceAtMost(out.size)) out[i] = 0f
        return out
    }

    fun applyFadeInOut(pcm: FloatArray, fadeSamples: Int): FloatArray {
        if (pcm.isEmpty()) return pcm
        val out = pcm.copyOf()
        val len = min(fadeSamples, out.size / 3)
        for (i in 0 until len) {
            val g = i.toFloat() / len
            out[i] *= g
            out[out.size - 1 - i] *= g
        }
        return out
    }

    fun normalizeAudio(pcm: FloatArray, targetPeak: Float = 0.92f): FloatArray {
        if (pcm.isEmpty()) return pcm
        var maxPeak = 0.0001f
        for (s in pcm) {
            val a = abs(s)
            if (a > maxPeak) maxPeak = a
        }
        val gain = targetPeak / maxPeak
        return FloatArray(pcm.size) { i -> (pcm[i] * gain).coerceIn(-0.99f, 0.99f) }
    }
}
