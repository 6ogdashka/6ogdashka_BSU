#include <fstream>
#include <vector>

int main() {
    std::ofstream out("output.txt");
    std::ifstream in("input.txt");

    int n,m;
    in >> n >> m;
    std::vector<std::vector<int>> matrix(n,std::vector<int> (n));

    for ( int i{}; i < m; i++) {
        int a,b;
        in >> a >> b;
        matrix[a-1][b-1] = 1;
        matrix[b-1][a-1] = 1;
    }

    for ( std::vector<int> i : matrix) {
        for ( int j : i) {
            out << j << " ";
        }
        out << "\n";
    }
}