#include "gamecore.h"

// Проверяет 4 клетки: если они одинаковые и не пустые — это победа.
static int checkLine(const char *c, int a, int b, int d, int e)
{
    if (c[a] == '.' || c[a] != c[b] || c[a] != c[d] || c[a] != c[e])
        return 0;
    return c[a] == 'X' ? 1 : 2;
}

extern "C" TC_API int tc_check_win(const char *cells)
{
    // строки и столбцы
    for (int i = 0; i < 4; ++i) {
        int row = checkLine(cells, i * 4, i * 4 + 1, i * 4 + 2, i * 4 + 3);
        if (row)
            return row;
        int col = checkLine(cells, i, 4 + i, 8 + i, 12 + i);
        if (col)
            return col;
    }
    // главная диагональ
    int d1 = checkLine(cells, 0, 5, 10, 15);
    if (d1)
        return d1;
    // побочная диагональ
    int d2 = checkLine(cells, 3, 6, 9, 12);
    if (d2)
        return d2;
    return 0;
}

extern "C" TC_API int tc_board_full(const char *cells)
{
    for (int i = 0; i < 16; ++i)
        if (cells[i] == '.')
            return 0;
    return 1;
}
