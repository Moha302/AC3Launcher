cmake_minimum_required(VERSION 3.22.1)
project("ac3_vulkan_probe")

add_library(ac3_vulkan_probe SHARED
    vulkan_probe.cpp
)

find_library(log-lib log)

target_link_libraries(ac3_vulkan_probe
    ${log-lib}
    dl
)
