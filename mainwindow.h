#ifndef MAINWINDOW_H
#define MAINWINDOW_H

#include <QByteArray>
#include <QString>
#include <QWidget>

QT_BEGIN_NAMESPACE
namespace Ui {
class MainWindow;
}
class QPushButton;
class QTcpServer;
class QTcpSocket;
QT_END_NAMESPACE

class MainWindow : public QWidget
{
    Q_OBJECT

public:
    explicit MainWindow(QWidget *parent = nullptr);
    ~MainWindow() override;

    // сеть
    bool hostGame(quint16 port);
    void joinGame(const QString &ip, quint16 port);
    quint16 localPort() const;

    // состояние (нужно тестам)
    bool isConnected() const;
    bool isMyTurn() const;
    bool isGameOver() const;
    QChar mySymbol() const;
    QString cell(int index) const;
    QString statusText() const;

private slots:
    void onNewConnection();
    void onReadyRead();
    void onDisconnected();
    void onCellClicked();
    void onHostClicked();
    void onJoinClicked();
    void onRestartClicked();
    void onEnvToggled(bool checked);

private:
    void applyEnvAddress();
    void resetBoard();
    void applyMove(int index, QChar symbol);
    void finishTurn();
    void handleLine(const QString &line);
    QString checkEnd();
    QChar opponentSymbol() const;
    void updateButtons();
    void setStatus(const QString &text);
    void showTurnStatus();

    Ui::MainWindow *ui;
    QPushButton *m_cells[16] = {};

    QTcpServer *m_server = nullptr;
    QTcpSocket *m_socket = nullptr;
    QByteArray m_buffer;
    QString m_board;
    QChar m_mySymbol = 'X';
    bool m_myTurn = false;
    bool m_gameOver = true;
};

#endif // MAINWINDOW_H
