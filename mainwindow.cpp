#include "mainwindow.h"
#include "ui_mainwindow.h"

#include <QCheckBox>
#include <QCoreApplication>
#include <QLibrary>
#include <QLineEdit>
#include <QNetworkInterface>
#include <QPushButton>
#include <QTcpServer>
#include <QTcpSocket>

// Имя переменной среды с адресом сервера (доп. задание ЛР4).
// Значение в формате IP:PORT, например 192.168.1.50:5555
static const char *kEnvName = "KOSTYA";

// Путь к динамической библиотеке рядом с исполняемым файлом (доп. задание ЛР2)
static QString libPath()
{
#if defined(Q_OS_WIN)
    return QCoreApplication::applicationDirPath() + "/game_core.dll";
#elif defined(Q_OS_MACOS)
    return QCoreApplication::applicationDirPath() + "/libgame_core.dylib";
#else
    return QCoreApplication::applicationDirPath() + "/libgame_core.so";
#endif
}

MainWindow::MainWindow(QWidget *parent)
    : QWidget(parent)
    , ui(new Ui::MainWindow)
    , m_server(new QTcpServer(this))
    , m_board(16, '.')
{
    ui->setupUi(this);

    // имя переменной среды берём только из kEnvName (единственный источник)
    ui->envCheck->setText(QString("Брать адрес из переменной среды %1").arg(kEnvName));

    // клетки поля лежат в mainwindow.ui, здесь только подключаем их к слоту
    for (int i = 0; i < 16; ++i) {
        m_cells[i] = findChild<QPushButton *>(QString("cell%1").arg(i));
        connect(m_cells[i], &QPushButton::clicked, this, &MainWindow::onCellClicked);
    }

    connect(ui->hostButton, &QPushButton::clicked, this, &MainWindow::onHostClicked);
    connect(ui->joinButton, &QPushButton::clicked, this, &MainWindow::onJoinClicked);
    connect(ui->restartButton, &QPushButton::clicked, this, &MainWindow::onRestartClicked);
    connect(ui->envCheck, &QCheckBox::toggled, this, &MainWindow::onEnvToggled);
    connect(m_server, &QTcpServer::newConnection, this, &MainWindow::onNewConnection);

    resetBoard();
    applyEnvAddress();
    setStatus("Создайте игру или подключитесь к сопернику");
    updateButtons();
}

// При закрытии окна сокеты удаляются как дочерние объекты и могут
// испустить сигналы, поэтому заранее отключаем все слоты этого окна.
MainWindow::~MainWindow()
{
    if (m_socket)
        m_socket->disconnect(this);
    m_server->disconnect(this);
    delete ui;
}

// ---- Переменная среды (доп. задание ЛР4) ----

void MainWindow::applyEnvAddress()
{
    const QString value = qEnvironmentVariable(kEnvName).trimmed();
    if (value.isEmpty()) {
        ui->envCheck->setChecked(false);
        ui->envInfo->setText(QString("Переменная среды %1 не задана — введите адрес вручную")
                                 .arg(kEnvName));
        return;
    }
    // включение галочки вызовет onEnvToggled(true) и заполнит поля
    ui->envCheck->setChecked(true);
}

void MainWindow::onEnvToggled(bool checked)
{
    if (!checked) {
        ui->addrEdit->setEnabled(true);
        ui->portEdit->setEnabled(true);
        ui->envInfo->setText("Адрес вводится вручную");
        return;
    }

    const QString value = qEnvironmentVariable(kEnvName).trimmed();
    if (value.isEmpty()) {
        ui->envCheck->blockSignals(true);
        ui->envCheck->setChecked(false);
        ui->envCheck->blockSignals(false);
        ui->addrEdit->setEnabled(true);
        ui->portEdit->setEnabled(true);
        ui->envInfo->setText(QString("Переменная среды %1 не задана!").arg(kEnvName));
        return;
    }

    const QStringList parts = value.split(':');
    ui->addrEdit->setText(parts.value(0));
    if (parts.size() > 1 && !parts.value(1).isEmpty())
        ui->portEdit->setText(parts.value(1));
    ui->addrEdit->setEnabled(false);
    ui->portEdit->setEnabled(false);
    ui->envInfo->setText(QString("Адрес взят из переменной %1: %2").arg(kEnvName, value));
}

// ---- Игровое поле ----

void MainWindow::resetBoard()
{
    m_board = QString(16, '.');
    for (int i = 0; i < 16; ++i)
        m_cells[i]->setText(QString());
    m_myTurn = (m_mySymbol == 'X');
    m_gameOver = false;
    if (isConnected())
        showTurnStatus();
    updateButtons();
}

void MainWindow::applyMove(int index, QChar symbol)
{
    if (index < 0 || index > 15 || m_board[index] != '.')
        return;
    m_board[index] = symbol;
    m_cells[index]->setText(QString(symbol));
}

void MainWindow::onCellClicked()
{
    if (!isConnected() || m_gameOver || !m_myTurn)
        return;

    auto *button = qobject_cast<QPushButton *>(sender());
    int index = -1;
    for (int i = 0; i < 16; ++i)
        if (m_cells[i] == button)
            index = i;
    if (index < 0 || m_board[index] != '.')
        return;

    applyMove(index, m_mySymbol);
    m_socket->write(QString("MOVE %1\n").arg(index).toUtf8());
    finishTurn();
}

// После любого хода: проверка конца игры (через DLL) или передача хода.
void MainWindow::finishTurn()
{
    const QString result = checkEnd();
    if (!result.isEmpty()) {
        m_gameOver = true;
        setStatus(result);
        updateButtons();
        return;
    }
    m_myTurn = !m_myTurn;
    showTurnStatus();
    updateButtons();
}

// ---- Сеть (доп. задания ЛР4 и ЛР5) ----

bool MainWindow::hostGame(quint16 port)
{
    if (!m_server->listen(QHostAddress::Any, port)) {
        setStatus("Не удалось открыть порт: " + m_server->errorString());
        return false;
    }
    m_mySymbol = 'X';

    QStringList ips;
    for (const QHostAddress &address : QNetworkInterface::allAddresses())
        if (address.protocol() == QAbstractSocket::IPv4Protocol && !address.isLoopback())
            ips << address.toString();

    resetBoard();
    QString text = QString("Ожидание соперника. Порт: %1").arg(m_server->serverPort());
    if (!ips.isEmpty())
        text += "   Ваш IP: " + ips.join(", ");
    setStatus(text);
    updateButtons();
    return true;
}

void MainWindow::joinGame(const QString &ip, quint16 port)
{
    m_mySymbol = 'O';

    if (!m_socket) {
        m_socket = new QTcpSocket(this);
        connect(m_socket, &QTcpSocket::readyRead, this, &MainWindow::onReadyRead);
        connect(m_socket, &QTcpSocket::disconnected, this, &MainWindow::onDisconnected);
        connect(m_socket, &QTcpSocket::connected, this, [this] {
            m_buffer.clear();
            resetBoard();
            updateButtons();
        });
        connect(m_socket, &QTcpSocket::errorOccurred, this, [this](QAbstractSocket::SocketError) {
            if (m_socket)
                setStatus("Ошибка соединения: " + m_socket->errorString());
        });
    }

    setStatus(QString("Подключение к %1:%2 ...").arg(ip).arg(port));
    m_socket->connectToHost(ip, port);
}

void MainWindow::onHostClicked()
{
    bool ok = false;
    const quint16 port = ui->portEdit->text().toUShort(&ok);
    if (!ok || port == 0) {
        setStatus("Неверный порт");
        return;
    }
    hostGame(port);
}

void MainWindow::onJoinClicked()
{
    bool ok = false;
    const quint16 port = ui->portEdit->text().toUShort(&ok);
    if (!ok || port == 0) {
        setStatus("Неверный порт");
        return;
    }
    joinGame(ui->addrEdit->text().trimmed(), port);
}

void MainWindow::onNewConnection()
{
    QTcpSocket *socket = m_server->nextPendingConnection();
    if (!socket)
        return;
    if (m_socket) {
        socket->abort();
        socket->deleteLater();
        return;
    }

    m_socket = socket;
    connect(m_socket, &QTcpSocket::readyRead, this, &MainWindow::onReadyRead);
    connect(m_socket, &QTcpSocket::disconnected, this, &MainWindow::onDisconnected);
    m_server->close();
    m_buffer.clear();
    resetBoard();
    updateButtons();
}

void MainWindow::onDisconnected()
{
    if (m_socket) {
        // сокет удалится вместе с родителем, здесь только отключаем сигналы
        m_socket->disconnect(this);
        m_socket = nullptr;
    }
    m_buffer.clear();
    m_gameOver = true;
    setStatus("Соперник отключился");
    updateButtons();
}

// TCP — это поток байт: сообщение может прийти частями или склеенным,
// поэтому копим данные в буфере и разбираем законченные строки.
void MainWindow::onReadyRead()
{
    m_buffer += m_socket->readAll();
    while (m_buffer.contains('\n')) {
        const int pos = m_buffer.indexOf('\n');
        const QByteArray line = m_buffer.left(pos);
        m_buffer.remove(0, pos + 1);
        handleLine(QString::fromUtf8(line).trimmed());
    }
}

void MainWindow::handleLine(const QString &line)
{
    if (line.startsWith("MOVE ")) {
        const int index = line.mid(5).toInt();
        applyMove(index, opponentSymbol());
        finishTurn();
    } else if (line == "RESTART") {
        resetBoard();
    }
}

void MainWindow::onRestartClicked()
{
    resetBoard();
    if (isConnected())
        m_socket->write("RESTART\n");
}

// ---- Проверка конца игры через динамическую библиотеку (доп. задание ЛР2) ----

QString MainWindow::checkEnd()
{
    QLibrary lib(libPath());
    if (!lib.load())
        return "Ошибка загрузки библиотеки: " + lib.errorString();

    typedef int (*CheckFn)(const char *);
    CheckFn checkWin = (CheckFn)lib.resolve("tc_check_win");
    CheckFn boardFull = (CheckFn)lib.resolve("tc_board_full");

    const QByteArray data = m_board.toUtf8();
    const int winner = checkWin ? checkWin(data.constData()) : 0;
    const int full = boardFull ? boardFull(data.constData()) : 0;

    lib.unload(); // библиотека больше не нужна

    if (winner == 1)
        return "Победили X!";
    if (winner == 2)
        return "Победили O!";
    if (full)
        return "Ничья";
    return QString();
}

// ---- Вспомогательное ----

void MainWindow::updateButtons()
{
    const bool connected = isConnected();
    ui->hostButton->setEnabled(!connected && !m_server->isListening());
    ui->joinButton->setEnabled(!connected && !m_server->isListening());
    for (int i = 0; i < 16; ++i)
        m_cells[i]->setEnabled(connected && !m_gameOver && m_myTurn && m_board[i] == '.');
}

void MainWindow::setStatus(const QString &text)
{
    ui->statusLabel->setText(text);
}

void MainWindow::showTurnStatus()
{
    if (m_myTurn)
        setStatus(QString("Ваш ход (%1)").arg(m_mySymbol));
    else
        setStatus(QString("Ход соперника (%1)").arg(opponentSymbol()));
}

QChar MainWindow::opponentSymbol() const
{
    return m_mySymbol == 'X' ? QChar('O') : QChar('X');
}

// ---- Доступ к состоянию (используется в тестах) ----

quint16 MainWindow::localPort() const
{
    return m_server->serverPort();
}

bool MainWindow::isConnected() const
{
    return m_socket && m_socket->state() == QAbstractSocket::ConnectedState;
}

bool MainWindow::isMyTurn() const
{
    return m_myTurn;
}

bool MainWindow::isGameOver() const
{
    return m_gameOver;
}

QChar MainWindow::mySymbol() const
{
    return m_mySymbol;
}

QString MainWindow::cell(int index) const
{
    if (index < 0 || index > 15)
        return QString();
    return QString(m_board[index]);
}

QString MainWindow::statusText() const
{
    return ui->statusLabel->text();
}
