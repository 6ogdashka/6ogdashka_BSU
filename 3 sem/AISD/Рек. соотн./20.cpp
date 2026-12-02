#include <iostream>
#include <vector>
#include <string>
#include <algorithm>
#include <cstdint>

std::vector<size_t> make_base(size_t n) {
    std::vector<size_t> base(n);
    size_t offset = 0;
    for (size_t i{}; i < n; i++) {
        base[i] = offset;
        offset += (n - i);
    }
    return base;
}

void build_dp(const std::string& s, std::vector<std::uint16_t>& dp, const std::vector<size_t>& base) {
    size_t n = s.size();

    for (size_t i = n; i-- > 0; ) {
        std::uint16_t* current_row = dp.data() + base[i];
        current_row[0] = 1;

        if (i + 1 == n) {
            continue;
        }

        const std::uint16_t* next_row = dp.data() + base[i + 1];

        for (size_t j{i + 1}; j < n; j++) {
            size_t k = j - i;

            if (s[i] == s[j]) {
                current_row[k] = (k == 1) ? 2 : static_cast<std::uint16_t>(next_row[k - 2] + 2);
            } else {
                std::uint16_t skip_first = next_row[k - 1];
                std::uint16_t skip_last = current_row[k - 1];
                current_row[k] = (skip_first >= skip_last) ? skip_first : skip_last;
            }
        }
    }
}

std::string build_(const std::string& s,
                   const std::vector<std::uint16_t>& dp,
                   const std::vector<size_t>& base,
                   const std::vector<std::vector<int>>& next_pos,
                   const std::vector<std::vector<int>>& prev_pos,
                   bool minimal) {
    int n = static_cast<int>(s.size());
    int i = 0;
    int j = n - 1;
    int length = dp[base[0] + (n - 1)];

    std::string half{};
    half.reserve(length / 2);

    while (length >= 2) {
        bool taken = false;

        for (int t{}; t < 26; t++) {
            int c = minimal ? t : 25 - t;

            int p = next_pos[i][c];
            if (p > j) {
                continue;
            }

            int q = prev_pos[j][c];
            if (q <= p) {
                continue;
            }

            int inner = (p + 1 <= q - 1)
                      ? dp[base[p + 1] + (q - 1 - (p + 1))]
                      : 0;

            if (inner == length - 2) {
                half.push_back(static_cast<char>('a' + c));
                i = p + 1;
                j = q - 1;
                length -= 2;
                taken = true;
                break;
            }
        }

        if (!taken) {
            break;
        }
    }

    std::string middle{};
    if (length == 1) {
        for (int t{}; t < 26; t++) {
            int c = minimal ? t : 25 - t;
            if (next_pos[i][c] <= j) {
                middle.push_back(static_cast<char>('a' + c));
                break;
            }
        }
    }

    std::string palindrome{half};
    palindrome += middle;
    palindrome.append(half.rbegin(), half.rend());
    return palindrome;
}

int main() {
    std::ios_base::sync_with_stdio(false),std::cin.tie(nullptr);

    std::string s{};
    std::cin >> s;

    size_t n = s.size();

    std::vector<size_t> base = make_base(n);
    std::vector<std::uint16_t> dp(n * (n + 1) / 2, 0);
    build_dp(s, dp, base);

    std::vector<std::vector<int>> next_pos(n + 1, std::vector<int>(26, static_cast<int>(n)));
    std::vector<std::vector<int>> prev_pos(n + 1, std::vector<int>(26, -1));

    for (size_t i = n; i-- > 0; ) {
        next_pos[i] = next_pos[i + 1];
        next_pos[i][s[i] - 'a'] = static_cast<int>(i);
    }

    for (size_t j{}; j < n; j++) {
        if (j > 0) {
            prev_pos[j] = prev_pos[j - 1];
        }
        prev_pos[j][s[j] - 'a'] = static_cast<int>(j);
    }

    std::string minimal_palindrome = build_(s, dp, base, next_pos, prev_pos, true);
    std::string maximal_palindrome = build_(s, dp, base, next_pos, prev_pos, false);

    std::cout << minimal_palindrome << "\n";
    std::cout << maximal_palindrome << "\n";
}
