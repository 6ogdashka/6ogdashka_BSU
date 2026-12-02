#include <fstream>
#include <vector>

int main() {
    std::ofstream out("output.txt");
    std::ifstream in("input.txt");

    int n,m;
    in >> n >> m;
    std::vector<std::vector<int>> matrix(n,std::vector<int>{});

    for ( int i{}; i < m; i++) {
        int a,b;
        in >> a >> b;
        matrix[a-1].push_back(b);
        matrix[b-1].push_back(a);
    }

    for ( std::vector<int> i : matrix) {
        out << i.size();
        for ( int j : i) {
            out << " " << j;
        }
        out << "\n";
    }
}