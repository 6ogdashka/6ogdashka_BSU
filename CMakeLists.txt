cmake_minimum_required(VERSION 3.16)

project(TicTacToe VERSION 1.0 LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

find_package(Qt6 REQUIRED COMPONENTS Widgets Network Test)

# MSVC: исходники в UTF-8 (в них русские строки) — иначе в интерфейсе будут кракозябры
if(MSVC)
    add_compile_options(/utf-8)
endif()

# Стандартная настройка Qt: включает AUTOMOC и AUTOUIC (форма mainwindow.ui)
qt_standard_project_setup()

set(BIN ${CMAKE_BINARY_DIR}/bin)

# ---------- Динамическая библиотека (доп. задание ЛР2) ----------
add_library(game_core SHARED gamecore.cpp gamecore.h)
target_compile_definitions(game_core PRIVATE TC_BUILD_DLL)
set_target_properties(game_core PROPERTIES
    LIBRARY_OUTPUT_DIRECTORY ${BIN}
    RUNTIME_OUTPUT_DIRECTORY ${BIN}
    ARCHIVE_OUTPUT_DIRECTORY ${BIN})

# ---------- Приложение ----------
qt_add_executable(TicTacToe
    main.cpp
    mainwindow.cpp
    mainwindow.h
    mainwindow.ui
)
target_include_directories(TicTacToe PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})
target_link_libraries(TicTacToe PRIVATE Qt6::Widgets Qt6::Network)
set_target_properties(TicTacToe PROPERTIES RUNTIME_OUTPUT_DIRECTORY ${BIN})
if(WIN32)
    set_target_properties(TicTacToe PROPERTIES WIN32_EXECUTABLE TRUE)
endif()

# ---------- Тесты (доп. задание ЛР3) ----------
# Тесты можно отключить при конфигурации: cmake -B build -DBUILD_TESTS=OFF
option(BUILD_TESTS "Собирать тесты (QtTest)" ON)

if(BUILD_TESTS)
    enable_testing()

    add_executable(tst_gamecore tst_gamecore.cpp)
    target_include_directories(tst_gamecore PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})
    target_link_libraries(tst_gamecore PRIVATE Qt6::Test game_core)
    # тест лежит рядом с libgame_core.so / game_core.dll
    set_target_properties(tst_gamecore PROPERTIES RUNTIME_OUTPUT_DIRECTORY ${BIN})
    add_test(NAME tst_gamecore COMMAND tst_gamecore)

    add_executable(tst_net
        tst_net.cpp
        mainwindow.cpp
        mainwindow.h
        mainwindow.ui
    )
    target_include_directories(tst_net PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})
    target_link_libraries(tst_net PRIVATE Qt6::Test Qt6::Widgets Qt6::Network)
    set_target_properties(tst_net PROPERTIES RUNTIME_OUTPUT_DIRECTORY ${BIN})
    add_test(NAME tst_net COMMAND tst_net)
    set_tests_properties(tst_net PROPERTIES ENVIRONMENT "QT_QPA_PLATFORM=offscreen")
endif()
