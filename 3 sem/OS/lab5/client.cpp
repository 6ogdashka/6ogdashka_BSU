// client.cpp -- процесс-клиент: читает и изменяет записи файла через сервер.
//
// Схема обмена по именованным каналам:
//   клиент --> fifo_request (общий канал запросов, пишут все клиенты);
//   сервер --> fifo_response_<id> (личный канал, читает только этот клиент).
// Клиент отправляет запрос и читает ответ. Если запись занята несовместимой
// блокировкой, сервер ответит не сразу - клиент всё это время висит на read(),
// что и обеспечивает требуемую блокировку доступа.
#include <csignal>
#include <cstdlib>
#include <fcntl.h>
#include <iomanip>
#include <iostream>
#include <unistd.h>

// Запись файла (структура из задания).
struct employee {
    int num;       // идентификационный номер сотрудника (ключ доступа к записи)
    char name[10]; // имя сотрудника
    double hours;  // количество отработанных часов
};

// Тип запроса клиента (должен совпадать с сервером).
enum class RequestType {
    MODIFY,       // запросить запись на изменение
    READ,         // запросить запись на чтение
    SEND_RECORD,  // отправить изменённую запись
    CLOSE_ACCESS, // завершить доступ к записи
    EXIT          // завершить работу
};

// Запрос: клиент -> сервер.
struct Request {
    RequestType type; // что просит клиент
    int clientId;     // номер клиента
    int key;          // ключ записи - ID (num) сотрудника
    employee record;  // новое значение записи (только для SEND_RECORD)
};

// Ответ: сервер -> клиент.
struct Response {
    bool success;    // false: запись не найдена или нет прав
    employee record; // содержимое записи
};

// Дескрипторы каналов (глобальные, чтобы обработчик SIGTERM мог их закрыть).
int g_requestFd = -1;
int g_responseFd = -1;

// ---------- сигнатуры ----------
void HandleSigterm(int sig);              // закрыть каналы при завершении процесса
void SendRequest(const Request& request); // отправить запрос серверу
Response ReadResponse();                  // дождаться ответа от сервера
int ReadInt(const char* prompt);          // ввод целого числа с подсказкой

// ---------- main ----------
int main(int argc, char* argv[]) {
    if (argc < 4) return 1; // ожидаются аргументы: fifo_request fifo_response_<id> clientId
    signal(SIGTERM, HandleSigterm);

    int clientId = std::atoi(argv[3]);

    // Ответный канал открываем первым (рандеву с сервером), затем запросный:
    // такой порядок исключает взаимоблокировку на open().
    g_responseFd = open(argv[2], O_RDONLY);
    g_requestFd = open(argv[1], O_WRONLY);

    std::cout << "===== Клиент #" << clientId << " =====" << std::endl;

    int lockedKey = -1; // ключ записи, к которой клиент имеет доступ (для EXIT)
    while (true) {
        int command = ReadInt("[1] модифицировать, [2] прочитать, [0] выход: ");
        if (command == 0) break;
        if (command != 1 && command != 2) continue;

        // п.2.3.1/2.4.1: ключ записи, п.2.3.2/2.4.2: запрос на сервер
        int key = ReadInt("Ключ записи (ID сотрудника): ");
        SendRequest({command == 1 ? RequestType::MODIFY : RequestType::READ, clientId, key, {}});

        // Здесь клиент может простоять: сервер ответит только когда даст доступ.
        Response response = ReadResponse();
        if (!response.success) {
            std::cout << "Запись не найдена" << std::endl;
            continue;
        }
        lockedKey = key;
        employee record = response.record;
        std::cout << "Получена запись: ID=" << record.num << " имя=" << record.name
                  << " часы=" << record.hours << std::endl;

        if (command == 1) {
            // п.2.3.4-2.3.5: новые значения полей и по команде отправка на сервер
            std::cout << "Новые значения (num name hours): ";
            std::cin >> record.num >> std::setw(sizeof(record.name)) >> record.name >> record.hours;
            if (ReadInt("[1] отправить изменённую запись: ") == 1) {
                SendRequest({RequestType::SEND_RECORD, clientId, key, record});
                std::cout << (ReadResponse().success ? "Запись обновлена" : "Ошибка записи") << std::endl;
            }
        }

        // п.2.3.6/2.4.4: по команде завершаем доступ к записи
        ReadInt("[1] завершить доступ к записи: ");
        SendRequest({RequestType::CLOSE_ACCESS, clientId, key, {}});
        lockedKey = -1;
    }

    // Выход: если остались с блокировкой - сервер снимет её по ключу из EXIT.
    SendRequest({RequestType::EXIT, clientId, lockedKey, {}});
    close(g_requestFd);
    close(g_responseFd);
    return 0;
}

// ---------- реализации ----------
// Обработчик SIGTERM (окно клиента закрыли): закрыть каналы и выйти.
void HandleSigterm(int) {
    if (g_requestFd >= 0) close(g_requestFd);
    if (g_responseFd >= 0) close(g_responseFd);
    _exit(0);
}

// Запись в общий канал атомарна (размер запроса меньше PIPE_BUF), поэтому
// запросы разных клиентов не перемешиваются.
void SendRequest(const Request& request) {
    write(g_requestFd, &request, sizeof(request));
}

// Блокирующее чтение ответа из личного канала клиента.
Response ReadResponse() {
    Response response{};
    read(g_responseFd, &response, sizeof(response));
    return response;
}

// Печатает подсказку и читает целое число; неверный ввод трактуем как 0 (выход).
int ReadInt(const char* prompt) {
    int value;
    std::cout << prompt;
    if (!(std::cin >> value)) return 0;
    return value;
}
