#include "common.h"
#include <fcntl.h>
#include <semaphore.h>
#include <signal.h>
#include <unistd.h>
#include <fstream>
#include <iostream>
#include <string>

sem_t* g_semReady = nullptr;
sem_t* g_semMutex = nullptr;
sem_t* g_semEmpty = nullptr;
sem_t* g_semFull = nullptr;
std::fstream g_file;

void HandleSigterm(int) {
    if (g_semReady) sem_close(g_semReady);
    if (g_semMutex) sem_close(g_semMutex);
    if (g_semEmpty) sem_close(g_semEmpty);
    if (g_semFull) sem_close(g_semFull);
    if (g_file.is_open()) g_file.close();
    _exit(0);
}

void RunSender(std::fstream& file, sem_t* semMutex, sem_t* semEmpty, sem_t* semFull) {
    int command;
    while (true) {
        std::cout << "[1] отправить сообщение, [0] выход: ";
        std::cout.flush();
        if (!(std::cin >> command) || command == 0) {
            break;
        }
        
        if (command != 1) {
            std::cout << "Неверная команда. Повторите ввод.\n";
            std::cin.clear();
            std::cin.ignore(32767, '\n');
            continue;
        }

        std::string text;
        std::cout << "Введите текст (менее 20 символов): ";
        std::cin >> std::ws;
        std::getline(std::cin, text);

        if (text.length() >= 20) {
            std::cout << "Ошибка: длина сообщения должна быть меньше 20 символов!\n";
            continue;
        }

        Message message{};
        text.copy(message.text, sizeof(message.text) - 1);

        sem_wait(semEmpty);
        sem_wait(semMutex);

        FileHeader header{};
        file.seekg(0);
        file.read(reinterpret_cast<char*>(&header), sizeof(FileHeader));

        WriteMessageToFile(file, header.writeIdx, message);
        header.writeIdx = (header.writeIdx + 1) % header.capacity;

        file.seekp(0);
        file.write(reinterpret_cast<const char*>(&header), sizeof(FileHeader));
        file.flush();

        sem_post(semMutex);
        sem_post(semFull);
        std::cout << "Отправлено: " << text << std::endl;
    }
}

int main(int argc, char* argv[]) {
    if (argc < 2) {
        return 1;
    }

    signal(SIGTERM, HandleSigterm);

    g_file.open(argv[1], std::ios::binary | std::ios::in | std::ios::out);
    g_semReady = sem_open("/sem_ready", 0);
    g_semMutex = sem_open("/sem_mutex", 0);
    g_semEmpty = sem_open("/sem_empty", 0);
    g_semFull = sem_open("/sem_full", 0);

    std::cout << "===== Отправитель =====" << std::endl;
    sem_post(g_semReady);
    RunSender(g_file, g_semMutex, g_semEmpty, g_semFull);

    sem_close(g_semReady);
    sem_close(g_semMutex);
    sem_close(g_semEmpty);
    sem_close(g_semFull);
    g_file.close();
    return 0;
}