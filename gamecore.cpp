#include "gamecore.h"

// Проверяет три клетки: если они одинаковые и не пустые — это победа.
static int checkTriple(const char *c, int a, int b, int d)
{
    if (c[a] == '.' || c[a] != c[b] || c[a] != c[d])
        return 0;
    return c[a] == 'X' ? 1 : 2;
}

extern "C" TC_API int tc_check_win(const char *cells)
{
    // победа — 3 одинаковых подряд: по горизонтали, вертикали или диагонали
    for (int row = 0; row < 4; ++row) {
        for (int col = 0; col < 4; ++col) {
            const int i = row * 4 + col;

            if (col <= 1) {                 // — горизонталь
                const int w = checkTriple(cells, i, i + 1, i + 2);
                if (w)
                    return w;
            }
            if (row <= 1) {                 // | вертикаль
                const int w = checkTriple(cells, i, i + 4, i + 8);
                if (w)
                    return w;
            }
            if (row <= 1 && col <= 1) {     // \ диагональ
                const int w = checkTriple(cells, i, i + 5, i + 10);
                if (w)
                    return w;
            }
            if (row <= 1 && col >= 2) {     // / диагональ
                const int w = checkTriple(cells, i, i + 3, i + 6);
                if (w)
                    return w;
            }
        }
    }
    return 0;
}

extern "C" TC_API int tc_board_full(const char *cells)
{
    for (int i = 0; i < 16; ++i)
        if (cells[i] == '.')
            return 0;
    return 1;
}
