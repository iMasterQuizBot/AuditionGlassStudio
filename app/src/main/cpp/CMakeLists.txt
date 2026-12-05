cmake_minimum_required(VERSION 3.22.1)
project("studio_dsp_engine")

find_package(oboe REQUIRED CONFIG)

add_library(studio_dsp_engine SHARED
        StudioDspEngine.cpp)

target_link_libraries(studio_dsp_engine
        log
        android
        oboe::oboe)
