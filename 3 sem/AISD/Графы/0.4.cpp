#include <fstream>
#include <vector>

int main() {
    std::ofstream out("output.txt");
    std::ifstream in("input.txt");

    int n;
    in >> n;
    std::vector<std::vector<int>> matrix(n,std::vector<int> (n));

    for ( int i{}; i < n; i++) {
        for ( int j{}; j < n; j++) {
            in >> matrix[i][j];
        }
    }

    std::vector<int> p(n, 0);

    for ( int i{}; i < n; i++) {
        for ( int j{}; j < n; j++) {
            if (matrix[i][j] == 1) {
                p[j] = i + 1;
            }
        }
    }

    for ( int i : p) {
        out << i << " ";
    }
}