#include <fstream>
#include <vector>

void add_to_hashmap(std::vector<int>& hash_map, int x, int m, int c) {
    int i = 0;
    while (true) {
        int pos = ((x % m) + c * i) % m; 
        
        if (hash_map[pos] == x) {
            break; 
        }
        if (hash_map[pos] == -1) {
            hash_map[pos] = x;
            break;
        }
        i++;
    }
}

int main() {
    std::ifstream in("input.txt");
    std::ofstream out("output.txt");


    int m,c,n;
    in >> m >> c >> n;

    std::vector<int> hash_map(m,-1);
    for ( int i{}; i < n; i++) {
        int x{};
        in >> x;
        add_to_hashmap(hash_map,x, m, c);
    }

    for ( int i : hash_map) {
        out << i << " ";
    }
}