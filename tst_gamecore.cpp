#include <QtTest>

#include "gamecore.h"

// Собирает поле 4x4 из четырёх строк по 4 символа.
static QByteArray makeBoard(const char *r0, const char *r1, const char *r2, const char *r3)
{
    return QByteArray(r0) + r1 + r2 + r3;
}

class TestGameCore : public QObject
{
    Q_OBJECT
private slots:
    void noWinner();
    void threeInARowIsNotWin();
    void rowWin();
    void columnWin();
    void mainDiagonalWin();
    void antiDiagonalWin();
    void fullBoardIsDraw();
};

void TestGameCore::noWinner()
{
    const QByteArray board = makeBoard("X...",
                                       "....",
                                       "....",
                                       "...O");
    QCOMPARE(tc_check_win(board.constData()), 0);
    QCOMPARE(tc_board_full(board.constData()), 0);
}

void TestGameCore::threeInARowIsNotWin()
{
    // Три в ряд на поле 4x4 победой не считается.
    const QByteArray board = makeBoard("XXX.",
                                       "O.O.",
                                       "O...",
                                       "...O");
    QCOMPARE(tc_check_win(board.constData()), 0);
}

void TestGameCore::rowWin()
{
    const QByteArray xBoard = makeBoard("....",
                                        "XXXX",
                                        "OO..",
                                        "O...");
    QCOMPARE(tc_check_win(xBoard.constData()), 1);

    const QByteArray oBoard = makeBoard("X...",
                                        "....",
                                        "OOOO",
                                        "...X");
    QCOMPARE(tc_check_win(oBoard.constData()), 2);
}

void TestGameCore::columnWin()
{
    const QByteArray board = makeBoard("..O.",
                                       "..O.",
                                       ".XO.",
                                       ".XO.");
    QCOMPARE(tc_check_win(board.constData()), 2);
}

void TestGameCore::mainDiagonalWin()
{
    const QByteArray board = makeBoard("X...",
                                       ".X..",
                                       "..X.",
                                       "...X");
    QCOMPARE(tc_check_win(board.constData()), 1);
}

void TestGameCore::antiDiagonalWin()
{
    const QByteArray board = makeBoard("...O",
                                       "..O.",
                                       ".O..",
                                       "O...");
    QCOMPARE(tc_check_win(board.constData()), 2);
}

void TestGameCore::fullBoardIsDraw()
{
    const QByteArray board = makeBoard("XXOO",
                                       "OOXX",
                                       "XXOO",
                                       "OOXX");
    QCOMPARE(tc_check_win(board.constData()), 0);
    QCOMPARE(tc_board_full(board.constData()), 1);
}

QTEST_APPLESS_MAIN(TestGameCore)

#include "tst_gamecore.moc"
