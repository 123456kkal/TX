cmake_minimum_required(VERSION 3.22.1)
project(nativecraft_gles C)
add_library(gl_gles SHARED
    ../../../../native/src/core.c
    ../../../../native/src/custom.c
    ../../../../native/src/enum.c
    ../../../../native/src/generated_forwarders.c
    ../../../../native/src/probe.c
    ../../../../native/src/shader.c
)
target_include_directories(gl_gles PRIVATE
    ../../../../native/include
    ../../../../native/src
)
target_compile_features(gl_gles PRIVATE c_std_11)
target_compile_definitions(gl_gles PRIVATE _GNU_SOURCE)
target_compile_options(gl_gles PRIVATE -O2 -fno-strict-aliasing -fPIC -Wall -Wextra -Wno-unused-parameter)
target_link_libraries(gl_gles PRIVATE dl log m)
set_target_properties(gl_gles PROPERTIES OUTPUT_NAME "gl_gles" C_VISIBILITY_PRESET default)
