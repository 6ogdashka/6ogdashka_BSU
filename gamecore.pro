# Проект динамической библиотеки (доп. задание ЛР2).
# Собирается автоматически из KostyaQT.pro и кладёт библиотеку рядом с exe.

TEMPLATE = lib
# plugin => обычный shared-объект без версии в имени (libgame_core.so / game_core.dll)
CONFIG += plugin c++17
CONFIG -= app_bundle

TARGET = game_core

# тот же каталог, что и у приложения — библиотека лежит рядом с exe
DESTDIR = $$PWD/bin

DEFINES += TC_BUILD_DLL

SOURCES += gamecore.cpp
HEADERS += gamecore.h

QT -= core gui

OBJECTS_DIR = $$OUT_PWD/.gamecore
MOC_DIR = $$OUT_PWD/.gamecore
RCC_DIR = $$OUT_PWD/.gamecore
UI_DIR = $$OUT_PWD/.gamecore
