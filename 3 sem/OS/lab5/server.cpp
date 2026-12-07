// server.cpp -- процесс-сервер: управляет доступом клиентов к общему бинарному файлу.
//
// Схема обмена по именованным каналам:
//   клиенты --> fifo_request (общий) --> сервер     запросы
//   сервер --> fifo_response_<id> (личный) --> клиент   ответы
//
// Блокировка ведётся отдельно для каждой записи файла:
//   FREE  - запись свободна;
//   READ  - запись читают несколько клиентов одновременно;
//   WRITE - запись изменяет ровно один клиент (другим чтение/запись запрещены).
// Если запрошенный доступ несовместим с текущей блокировкой, запрос кладётся
// в очередь этой записи, а клиент "зависает" на чтении ответа из своего канала,
// пока сервер не выдаст ему доступ.
#include <deque>
#include <fcntl.h>
#include <fstream>
#include <iomanip>
#include <iostream>
#include <signal.h>
#include <string>
#include <sys/stat.h>
#include <unistd.h>
#include <vector>

// Запись файла (структура из задания).
struct employee {
    int num;       // идентификационный номер сотрудника (ключ доступа к записи)
    char name[10]; // имя сотрудника
    double hours;  // количество отработанных часов
};

// Тип запроса клиента.
enum class RequestType {
    MODIFY,       // заблокировать запись на изменение (эксклюзивно)
    READ,         // заблокировать запись на чтение (совместно с другими читателями)
    SEND_RECORD,  // прислать изменённую запись (разрешено только владельцу WRITE)
    CLOSE_ACCESS, // завершить доступ к записи (снять блокировку)
    EXIT          // клиент завершает работу
};

// Запрос: клиент -> сервер (пишется в общий канал запросов).
struct Request {
    RequestType type; // что просит клиент
    int clientId;     // номер клиента (1..N)
    int key;          // ключ записи - ID (num) сотрудника
    employee record;  // новое значение записи (используется только в SEND_RECORD)
};

// Ответ: сервер -> клиент (пишется в личный канал клиента).
struct Response {
    bool success;    // false: запись не найдена или нет прав на запись
    employee record; // содержимое записи (для MODIFY/READ)
};

// Блокировка одной записи файла + очередь клиентов, ждущих эту запись.
struct RecordLock {
    enum class State { FREE, READ, WRITE } state = State::FREE;
    int readers = 0;           // сколько клиентов читают запись прямо сейчас
    int writer = -1;           // id клиента, который запись изменяет (-1 = никто)
    std::deque<Request> queue; // ожидающие доступа клиенты (в порядке прихода)
};

// Глобальное состояние сервера.
std::fstream g_file;             // бинарный файл с записями
int g_recordCount = 0;           // количество записей в файле
std::vector<RecordLock> g_locks; // блокировки по индексу записи
std::vector<int> g_responseFds;  // дескрипторы личных каналов ответов

// ---------- сигнатуры ----------
void CreateFifo(const std::string& name);                         // создать именованный канал
employee ReadRecord(int index);                                   // прочитать запись по индексу
void WriteRecord(int index, const employee& record);              // записать запись по индексу
int FindRecord(int key);                                          // индекс записи по ключу (-1 = нет)
void PrintFile();                                                 // напечатать весь файл
void Send(int clientId, bool success, const employee& record = {}); // отправить ответ клиенту
void ServeQueue(int index);                                       // раздать блокировки из очереди
void ReleaseLock(int clientId, int key);                          // снять блокировку клиента
void HandleRequest(const Request& request, int& activeClients);   // обработать один запрос
void RunProcessAsync(const std::vector<std::string>& args);       // fork+exec нового процесса

// ---------- main ----------
int main() {
    // Клиент мог умереть раньше нас: write в его канал не должен убивать сервер.
    signal(SIGPIPE, SIG_IGN);

    // --- 1. Создание бинарного файла: имя, количество и данные записей с консоли ---
    std::string fileName;
    int clientCount;
    std::cout << "Имя файла: ";
    std::cin >> fileName;
    std::cout << "Количество записей: ";
    std::cin >> g_recordCount;

    g_file.open(fileName, std::ios::binary | std::ios::in | std::ios::out | std::ios::trunc);
    for (int i = 0; i < g_recordCount; ++i) {
        employee record{};
        std::cout << "Запись #" << i + 1 << " (num name hours): ";
        // setw не даёт вводу переполнить name[10]
        std::cin >> record.num >> std::setw(sizeof(record.name)) >> record.name >> record.hours;
        WriteRecord(i, record);
    }

    std::cout << "===== Созданный файл =====" << std::endl;
    PrintFile(); // п.1.2: вывести созданный файл на консоль

    // --- 2. Создание каналов и запуск клиентов (каждый в своём окне kitty) ---
    std::cout << "Количество клиентов: ";
    std::cin >> clientCount;

    std::string requestFifo = "fifo_request";
    CreateFifo(requestFifo);
    for (int i = 1; i <= clientCount; ++i) {
        std::string responseFifo = "fifo_response_" + std::to_string(i);
        CreateFifo(responseFifo);
        RunProcessAsync({"kitty", "--title", "Client#" + std::to_string(i), "-e",
                         "./Client.out", requestFifo, responseFifo, std::to_string(i)});
    }

    // --- 3. Подключение к каналам ---
    // Ответные каналы открываем первыми (клиенты ждут их на open(O_RDONLY)),
    // общий канал запросов - последним. Такой порядок исключает взаимоблокировку.
    g_responseFds.assign(clientCount + 1, -1);
    for (int i = 1; i <= clientCount; ++i) {
        g_responseFds[i] = open(("fifo_response_" + std::to_string(i)).c_str(), O_WRONLY);
    }
    int requestFd = open(requestFifo.c_str(), O_RDONLY);

    // --- 4. Обслуживание запросов, пока не выйдут все клиенты ---
    g_locks.resize(g_recordCount);
    int activeClients = clientCount;
    while (activeClients > 0) {
        Request request;
        if (read(requestFd, &request, sizeof(request)) != sizeof(request)) break; // EOF
        HandleRequest(request, activeClients);
    }

    // --- 5. П.1.5-1.6: напечатать модифицированный файл и выйти по команде с консоли ---
    std::cout << "===== Модифицированный файл =====" << std::endl;
    PrintFile();
    std::string command;
    std::cout << "[0] завершить работу сервера: ";
    std::cin >> command;

    // --- 6. Уборка: закрыть и удалить каналы ---
    close(requestFd);
    for (int i = 1; i <= clientCount; ++i) {
        close(g_responseFds[i]);
        unlink(("fifo_response_" + std::to_string(i)).c_str());
    }
    unlink(requestFifo.c_str());
    return 0;
}


// ---------- реализации ----------
// Создаёт канал заново: старый одноимённый удаляем, иначе mkfifo завершится ошибкой.
void CreateFifo(const std::string& name) {
    unlink(name.c_str());
    mkfifo(name.c_str(), 0666);
}

// Файл - массив записей фиксированного размера, поэтому доступ по индексу.
employee ReadRecord(int index) {
    employee record{};
    g_file.seekg(index * sizeof(employee));
    g_file.read(reinterpret_cast<char*>(&record), sizeof(record));
    return record;
}

void WriteRecord(int index, const employee& record) {
    g_file.seekp(index * sizeof(employee));
    g_file.write(reinterpret_cast<const char*>(&record), sizeof(record));
    g_file.flush();
}

// Линейный поиск индекса записи по ключу (num).
int FindRecord(int key) {
    for (int i = 0; i < g_recordCount; ++i) {
        if (ReadRecord(i).num == key) return i;
    }
    return -1;
}

void PrintFile() {
    for (int i = 0; i < g_recordCount; ++i) {
        employee record = ReadRecord(i);
        std::cout << "ID=" << record.num << " имя=" << record.name << " часы=" << record.hours << '\n';
    }
}

// Пишет готовый Response в личный канал клиента clientId.
void Send(int clientId, bool success, const employee& record) {
    Response response{success, record};
    write(g_responseFds[clientId], &response, sizeof(response));
}

// Раздаёт ожидающим доступ по их очереди:
//  - если первым стоит чтение - выдаём сразу всем подряд идущим читателям;
//  - если модификация - выдаём ровно одному, остальные ждут его CLOSE_ACCESS.
void ServeQueue(int index) {
    RecordLock& lock = g_locks[index];
    if (lock.queue.empty()) return;
    bool grantReads = lock.queue.front().type == RequestType::READ;
    do {
        int clientId = lock.queue.front().clientId;
        lock.queue.pop_front();
        lock.state = grantReads ? RecordLock::State::READ : RecordLock::State::WRITE;
        if (grantReads) ++lock.readers;
        else lock.writer = clientId;
        Send(clientId, true, ReadRecord(index)); // после ответа клиент выйдет из ожидания
    } while (grantReads && !lock.queue.empty() && lock.queue.front().type == RequestType::READ);
}

// Снимает блокировку, которую держал клиент, и сразу обслуживает очередь записи.
void ReleaseLock(int clientId, int key) {
    int index = FindRecord(key);
    if (index < 0) {
        // Клиент мог изменить num записи - тогда ищем блокировку по её владельцу.
        for (int i = 0; i < g_recordCount; ++i) {
            if (g_locks[i].state == RecordLock::State::WRITE && g_locks[i].writer == clientId) index = i;
        }
    }
    if (index < 0) return;

    RecordLock& lock = g_locks[index];
    if (lock.state == RecordLock::State::READ && --lock.readers <= 0) {
        lock.state = RecordLock::State::FREE; // прочитали все - запись свободна
        lock.readers = 0;
        ServeQueue(index);
    } else if (lock.state == RecordLock::State::WRITE && lock.writer == clientId) {
        lock.state = RecordLock::State::FREE; // модификация завершена
        lock.writer = -1;
        ServeQueue(index);
    }
}

// Центральная логика: решает, можно ли выдать клиенту доступ к записи.
void HandleRequest(const Request& request, int& activeClients) {
    // Завершение доступа или уход клиента - просто снимаем его блокировку.
    if (request.type == RequestType::CLOSE_ACCESS || request.type == RequestType::EXIT) {
        ReleaseLock(request.clientId, request.key);
        activeClients -= request.type == RequestType::EXIT;
        return;
    }

    int index = FindRecord(request.key);
    if (index < 0) { // ключ не найден - сразу отказ
        Send(request.clientId, false);
        return;
    }
    RecordLock& lock = g_locks[index];

    // Изменённую запись принимаем только от того, кто её заблокировал на запись.
    if (request.type == RequestType::SEND_RECORD) {
        bool owner = lock.state == RecordLock::State::WRITE && lock.writer == request.clientId;
        if (owner) WriteRecord(index, request.record);
        Send(request.clientId, owner);
        return;
    }

    // Чтение совместимо с другими чтениями, модификация - только на свободную запись.
    bool isRead = request.type == RequestType::READ;
    bool canGrant = lock.state == RecordLock::State::FREE ||
                    (lock.state == RecordLock::State::READ && isRead);
    if (!canGrant) {
        lock.queue.push_back(request); // клиент будет ждать ответа => ждать доступа
        return;
    }
    lock.state = isRead ? RecordLock::State::READ : RecordLock::State::WRITE; // выдаём блокировку
    if (isRead) ++lock.readers;
    else lock.writer = request.clientId;
    Send(request.clientId, true, ReadRecord(index)); // отдаём клиенту саму запись
}

// Запускает клиента: в потомке exec'ом подменяем себя на kitty с Client.out.
void RunProcessAsync(const std::vector<std::string>& args) {
    if (fork() == 0) {
        std::vector<char*> argv;
        for (const std::string& arg : args) argv.push_back(const_cast<char*>(arg.c_str()));
        argv.push_back(nullptr);
        execvp(argv[0], argv.data());
        _exit(1); // сюда попадаем, только если exec не удался
    }
}

