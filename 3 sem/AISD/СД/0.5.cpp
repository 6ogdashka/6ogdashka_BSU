#include <fstream>
#include <vector>

struct DSU {

    std::vector<int> p{};
    std::vector<int> s{};
    int count_component{};

    DSU(int n) {
        p.resize(n+1);
        s.resize(n+1);
        count_component = n;
        init(n);
    }

    int main_elm(int v) {
        if (p[v] == v) {
            return v;
        } else{
            return p[v] = main_elm(p[v]);
        }
    }

    void unite(int a, int b) {
        a = main_elm(a);
        b = main_elm(b);
        if ( a == b ) return;
        if (s[a] > s[b])
            std::swap(a, b);
        s[b] += s[a];
        p[a] = b;
        count_component--;
    }

    void init(int n) {
        for (int i = 1; i <= n; i++)
            p[i] = i, s[i] = 1;
    }

    int get_compomemt_count() {
        return count_component;
    }

};

int main() {
    std::ifstream in("input.txt");
    std::ofstream out("output.txt");

    int n{};
    in >> n;
    DSU dsu(n);

    int q;
    in >> q;

    for ( int i{}; i < q; i++) {
        int a, b;
        in >> a >> b;
        dsu.unite(a, b);
        out << dsu.get_compomemt_count() << "\n";
    } 

    return 0;
}