#pragma once

#include <cstddef>
#include <fcntl.h>
#include <fstream>
#include <iostream>
#include <ostream>
#include <string>
#include <vector>
#include <unistd.h>
#include <sys/types.h>
#include <semaphore.h>


struct FileHeader {
    int capacity;
    int writeIdx;
    int readIdx;
};

struct Message {
    char text[20];
};

inline std::ostream& operator<<(std::ostream& os, const Message& message) {
    std::size_t length = 0;
    while (length < 20 && message.text[length] != '\0') {
        ++length;
    }
    os.write(message.text, static_cast<std::streamsize>(length));
    return os;
}

inline sem_t* CreateSemaphore(const char* name, unsigned value) {
    sem_unlink(name);
    return sem_open(name, O_CREAT | O_EXCL, 0666, value);
}

inline void WriteMessageToFile(std::fstream& file, int index, const Message& message) {
    file.seekp(sizeof(FileHeader) + index * sizeof(Message));
    file.write(reinterpret_cast<const char*>(&message), sizeof(Message));
    file.flush();
}

inline Message ReadMessageFromFile(std::fstream& file, int index) {
    Message message{};
    file.seekg(sizeof(FileHeader) + index * sizeof(Message));
    file.read(reinterpret_cast<char*>(&message), sizeof(Message));
    return message;
}

inline void InitBinaryFile(const std::string& fileName, int recordCount) {
    std::fstream file(fileName, std::ios::binary | std::ios::out | std::ios::trunc);
    FileHeader header{recordCount, 0, 0};
    file.write(reinterpret_cast<const char*>(&header), sizeof(FileHeader));
    Message empty{};
    for (int i = 0; i < recordCount; ++i) {
        WriteMessageToFile(file, i, empty);
    }
}

inline pid_t RunProcessAsync(const std::vector<std::string>& args) {
    pid_t pid = fork();
    if (pid == 0) {
        std::vector<char*> argv;
        for (const std::string& arg : args) {
            argv.push_back(const_cast<char*>(arg.c_str()));
        }
        argv.push_back(nullptr);
        execvp(argv[0], argv.data());
        _exit(1);
    }
    return pid;
}