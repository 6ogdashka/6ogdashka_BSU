#include <fstream>
#include <utility>
#include <vector>
#include <algorithm>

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

    int n,m,q;
    in >> n >> m >> q;
    DSU dsu(n);

    std::vector<std::pair<int,int>> roads{};
    roads.push_back(std::make_pair(0, 0));

    std::vector<int> broken_roads{};
    std::vector<int> is_broken(m + 1, 0);

    for ( int i{}; i < m; i++) {
        int a,b;
        in >> a >> b;
        roads.push_back(std::make_pair(a,b));
    }

    for ( int i{}; i < q; i++) {
        int a;
        in >> a;
        broken_roads.push_back(a);
        is_broken[a] = 1;
    }

    for (int i = 1; i < (int)roads.size(); i++) {
        if (!is_broken[i]) {
            dsu.unite(roads[i].first, roads[i].second);
        }
    }

    std::vector<int> result(q, 1);
    for (int i = q - 1; i >= 0; --i) {
        if (dsu.count_component == 1) {
            break;
        }
        result[i] = 0;
        dsu.unite(roads[broken_roads[i]].first, roads[broken_roads[i]].second);
    }

    for ( int i : result) {
        out << i;
    }

    return 0;
}