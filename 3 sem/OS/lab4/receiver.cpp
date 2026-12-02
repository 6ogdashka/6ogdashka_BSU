// receiver_2.cpp
#include "common.h"
#include <fcntl.h>
#include <semaphore.h>
#include <signal.h>
#include <string>
#include <sys/wait.h>
#include <fstream>
#include <iostream>
#include <vector>
#include <cstdlib>

void WaitForAllSendersReady(sem_t* semReady, int senderCount) {
    for (int i = 0; i < senderCount; ++i) {
        sem_wait(semReady);
    }
}

void RunReceiver(std::fstream& file, sem_t* semMutex, sem_t* semEmpty, sem_t* semFull) {
    int command;
    while (true) {
        std::cout << "[1] принять, [0] выход: ";
        std::cout.flush();
        if (!(std::cin >> command) || command != 1) {
            break;
        }

        sem_wait(semFull);
        sem_wait(semMutex);

        FileHeader header{};
        file.seekg(0);
        file.read(reinterpret_cast<char*>(&header), sizeof(FileHeader));

        Message message = ReadMessageFromFile(file, header.readIdx);
        header.readIdx = (header.readIdx + 1) % header.capacity;

        file.seekp(0);
        file.write(reinterpret_cast<const char*>(&header), sizeof(FileHeader));
        file.flush();  
        sem_post(semMutex);
        sem_post(semEmpty);
        std::cout << "Принято: " << message << std::endl;
    }
}

std::string GetFileName() {
    char choice;
    std::cout << "Выберите способ задания имени файла:\n";
    std::cout << "a) Ввод названия файла с консоли\n";
    std::cout << "b) Получение названия файла из переменной среды (KRASNENKO)\n";
    std::cout << "Ваш выбор (a/b): ";
    std::cin >> choice;

    if (choice == 'a') {
        std::string fileName;
        std::cout << "Имя файла: ";
        std::cin >> fileName;
        return fileName;
    } else if (choice == 'b') {
        const char* envValue = std::getenv("KRASNENKO");
        if (envValue != nullptr) {
            std::string fileName(envValue);
            std::cout << "Имя файла получено из переменной среды KRASNENKO: " << fileName << std::endl;
            return fileName;
        } else {
            std::cerr << "Ошибка: переменная среды KRASNENKO не существует.\n";
            std::string fileName;
            std::cout << "Введите название файла с консоли: ";
            std::cin >> fileName;
            return fileName;
        }
    } else {
        std::string fileName;
        std::cout << "Неверный выбор. Введите имя файла с консоли: ";
        std::cin >> fileName;
        return fileName;
    }
}

int main() {
    std::string fileName = GetFileName();
    int recordCount;

    std::cout << "Количество записей: ";
    std::cin >> recordCount;

    InitBinaryFile(fileName, recordCount);

    int senderCount;
    std::cout << "Количество отправителей: ";
    std::cin >> senderCount;

    sem_t* semReady = CreateSemaphore("/sem_ready", 0);
    sem_t* semMutex = CreateSemaphore("/sem_mutex", 1);
    sem_t* semEmpty = CreateSemaphore("/sem_empty", recordCount);
    sem_t* semFull = CreateSemaphore("/sem_full", 0);

    std::vector<pid_t> pids;
    for (int i = 0; i < senderCount; ++i) {
        std::string title = "Sender#" + std::to_string(i + 1);   
        std::vector<std::string> args{"kitty", "--title", title, "-e", "./Sender.out", fileName};
        pids.push_back(RunProcessAsync(args));
    }

    WaitForAllSendersReady(semReady, senderCount);

    std::cout << "===== Получатель =====" << std::endl;

    std::fstream file(fileName, std::ios::binary | std::ios::in | std::ios::out);
    RunReceiver(file, semMutex, semEmpty, semFull);
    file.close();

    for (pid_t pid : pids) {
        kill(pid, SIGTERM);
    }
    for (pid_t pid : pids) {
        waitpid(pid, nullptr, 0);
    }

    sem_close(semReady);
    sem_close(semMutex);
    sem_close(semEmpty);
    sem_close(semFull);
    sem_unlink("/sem_ready");
    sem_unlink("/sem_mutex");
    sem_unlink("/sem_empty");
    sem_unlink("/sem_full");
    return 0;
}