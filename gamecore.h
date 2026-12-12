#ifndef GAMECORE_H
#define GAMECORE_H

// Макрос экспорта нужен только при сборке динамической библиотеки
// (в CMake для цели game_core задаётся TC_BUILD_DLL).
#if defined(TC_BUILD_DLL)
#  if defined(_WIN32)
#    define TC_API __declspec(dllexport)
#  else
#    define TC_API __attribute__((visibility("default")))
#  endif
#else
#  define TC_API
#endif

// Поле 4x4: 16 символов '.' (пусто), 'X', 'O' — по строкам.
// Победа — 3 одинаковых символа подряд (строка, столбец или диагональ).
// Возвращает 0 — никто не выиграл, 1 — выиграли X, 2 — выиграли O.
extern "C" TC_API int tc_check_win(const char *cells);

// Возвращает 1, если все 16 клеток заняты, иначе 0.
extern "C" TC_API int tc_board_full(const char *cells);

#endif // GAMECORE_H
