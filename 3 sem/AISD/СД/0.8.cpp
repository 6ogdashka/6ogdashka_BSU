#include <iostream>
#include <string>
#include <vector>

struct Fenwick {
    std::vector<long long> bit{};
    int size{};

    Fenwick(int n) {
        size = n;
        bit.resize(n, 0);
    }

    void add(int i, long long x) {
        for (; i < size; i = i | (i + 1))
            bit[i] += x;
    }

    long long sum(int i) {
        long long res = 0;
        for (; i >= 0; i = (i & (i + 1)) - 1)
            res += bit[i];
        return res;
    }

    long long sum(int l, int r) {
        return sum(r) - sum(l - 1);
    }
};

int main() {
    std::ios::sync_with_stdio(false);
    std::cin.tie(nullptr);

    int n;
    std::cin >> n;

    Fenwick fenwick(n);
    std::vector<long long> A(n);

    for (int i = 0; i < n; ++i) {
        std::cin >> A[i];
        fenwick.add(i, A[i]);
    }

    int q;
    std::cin >> q;

    for (int i = 0; i < q; ++i) {
        std::string s;
        std::cin >> s;
        int a,b;
        std::cin >> a >> b;

        if (s == "FindSum") {
            std::cout << fenwick.sum(a, b - 1) << "\n";
        } else {
            fenwick.add(a, b);
        }
    }

    return 0;
}