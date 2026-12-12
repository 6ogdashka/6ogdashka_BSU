QT += core gui network

greaterThan(QT_MAJOR_VERSION, 4): QT += widgets

CONFIG += c++17

TARGET = KostyaQT
TEMPLATE = app

# exe и библиотека всегда в одном каталоге (в т.ч. на Windows, где MSVC
# иначе раскладывает по debug/ и release/) — приложение ищет DLL рядом с собой
DESTDIR = $$PWD/bin

SOURCES += \
    gamecore.cpp \
    main.cpp \
    mainwindow.cpp

HEADERS += \
    gamecore.h \
    mainwindow.h

FORMS += \
    mainwindow.ui

# ---- Динамическая библиотека (доп. задание ЛР2) ----
# при сборке приложения автоматически собирается game_core в ту же папку,
# что и exe (приложение вызывает её функции через QLibrary: load -> вызов -> unload)
gamecore.target = gamecore
gamecore.commands = $(QMAKE) $$shell_quote($$PWD/gamecore.pro) -o Makefile.gamecore && $(MAKE) -f Makefile.gamecore
QMAKE_EXTRA_TARGETS += gamecore
PRE_TARGETDEPS += gamecore
