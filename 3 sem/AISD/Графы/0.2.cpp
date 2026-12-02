#include <fstream>
#include <vector>

int main() {
    std::ofstream out("output.txt");
    std::ifstream in("input.txt");

    int n;
    in >> n;
    std::vector<int> vec(n,0);

    for ( int i{}; i < n - 1; i++) {
        int a,b;
        in >> a >> b;
        vec[b-1] = a; 
    }

    for ( int i : vec) {
        out << i << " ";
    }
}