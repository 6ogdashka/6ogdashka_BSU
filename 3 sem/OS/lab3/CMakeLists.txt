cmake_minimum_required(VERSION 3.14)
project(lab3_tests)

set(CMAKE_CXX_STANDARD 20)

find_package(GTest REQUIRED)

add_executable(lab3_tests test.cpp)
target_link_libraries(lab3_tests GTest::gtest_main pthread)