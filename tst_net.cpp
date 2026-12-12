#include <QtTest>
#include <QCheckBox>
#include <QLineEdit>
#include <QPushButton>
#include <QTcpSocket>

#include "mainwindow.h"

static void pressCell(MainWindow &window, int index)
{
    QPushButton *button = window.findChild<QPushButton *>(QString("cell%1").arg(index));
    QVERIFY(button);
    button->click();
}

class TestNet : public QObject
{
    Q_OBJECT
private slots:
    void envAddress();
    void connectAndStart();
    void fragmentedMessage();
    void localMoveIsSentAndWinIsDetected();
};

// Переменная среды KOSTYA (доп. задание ЛР4): адрес берётся из неё,
// а если переменной нет — поля остаются для ручного ввода.
void TestNet::envAddress()
{
    qunsetenv("KOSTYA");
    {
        MainWindow window;
        auto *addr = window.findChild<QLineEdit *>("addrEdit");
        auto *check = window.findChild<QCheckBox *>("envCheck");
        QVERIFY(addr);
        QVERIFY(check);
        QCOMPARE(addr->text(), QString("127.0.0.1"));
        QVERIFY(addr->isEnabled());
        QVERIFY(!check->isChecked());
    }

    qputenv("KOSTYA", "192.168.1.50:6001");
    {
        MainWindow window;
        auto *addr = window.findChild<QLineEdit *>("addrEdit");
        auto *port = window.findChild<QLineEdit *>("portEdit");
        QVERIFY(addr);
        QVERIFY(port);
        QCOMPARE(addr->text(), QString("192.168.1.50"));
        QCOMPARE(port->text(), QString("6001"));
        QVERIFY(!addr->isEnabled());
    }
    qunsetenv("KOSTYA");
}

// Сервер и клиент соединяются, символы и очерёдность хода правильные.
void TestNet::connectAndStart()
{
    MainWindow host;
    MainWindow client;

    QVERIFY(host.hostGame(0)); // 0 — любой свободный порт
    QVERIFY(host.localPort() != 0);

    client.joinGame("127.0.0.1", host.localPort());

    QTRY_VERIFY(host.isConnected());
    QTRY_VERIFY(client.isConnected());

    QCOMPARE(host.mySymbol(), QChar('X'));
    QCOMPARE(client.mySymbol(), QChar('O'));
    QVERIFY(host.isMyTurn());
    QVERIFY(!client.isMyTurn());
}

// Сообщение, пришедшее двумя кусками, должно склеиться в буфере.
void TestNet::fragmentedMessage()
{
    MainWindow host;
    QVERIFY(host.hostGame(0));

    QTcpSocket peer;
    peer.connectToHost("127.0.0.1", host.localPort());
    QVERIFY(peer.waitForConnected(3000));
    QTRY_VERIFY(host.isConnected());

    peer.write("MOV");
    peer.flush();
    QTest::qWait(50);
    QCOMPARE(host.cell(5), QString(".")); // половина сообщения ничего не делает

    peer.write("E 5\n");
    peer.flush();
    QTRY_COMPARE(host.cell(5), QString("O"));
}

// Клик по клетке уходит в сеть, а победа определяется функцией из DLL.
void TestNet::localMoveIsSentAndWinIsDetected()
{
    MainWindow host;
    QVERIFY(host.hostGame(0));

    QTcpSocket peer;
    peer.connectToHost("127.0.0.1", host.localPort());
    QVERIFY(peer.waitForConnected(3000));
    QTRY_VERIFY(host.isConnected());

    // X: 0, 1, 2, 3   O: 4, 5, 6
    pressCell(host, 0);
    QTRY_VERIFY(peer.canReadLine());
    QCOMPARE(QString::fromUtf8(peer.readLine()).trimmed(), QString("MOVE 0"));

    peer.write("MOVE 4\n");
    QTRY_COMPARE(host.cell(4), QString("O"));
    QVERIFY(host.isMyTurn());

    pressCell(host, 1);
    QTRY_VERIFY(peer.canReadLine());
    QCOMPARE(QString::fromUtf8(peer.readLine()).trimmed(), QString("MOVE 1"));

    peer.write("MOVE 5\n");
    QTRY_COMPARE(host.cell(5), QString("O"));

    pressCell(host, 2);
    QTRY_VERIFY(peer.canReadLine());
    QCOMPARE(QString::fromUtf8(peer.readLine()).trimmed(), QString("MOVE 2"));

    peer.write("MOVE 6\n");
    QTRY_COMPARE(host.cell(6), QString("O"));

    pressCell(host, 3);
    QTRY_VERIFY(host.isGameOver());
    QVERIFY(host.statusText().contains("Победили X"));
}

QTEST_MAIN(TestNet)

#include "tst_net.moc"
