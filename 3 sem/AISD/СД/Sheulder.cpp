#include <fstream>
#include <vector>
#include <algorithm>

using ll = long long;

struct Schedule {

    int n{};
    std::vector<ll> time{};
    std::vector<ll> deadline{};
    std::vector<std::vector<int>> depends{};
    std::vector<bool> visited{};
    std::vector<int> order{};

    ll current_time{};
    ll max_penalty{};
    int max_penalty_job{};

    Schedule(int size) : n(size) {
        time.resize(n + 1);
        deadline.resize(n + 1);
        depends.resize(n + 1);
        visited.assign(n + 1, false);
        current_time = 0;
        max_penalty = 0;
        max_penalty_job = 0;
    }

    void process(int v) {
        if (visited[v]) return;

        for (int u : depends[v]) {
            process(u);
        }

        visited[v] = true;
        current_time += time[v];

        ll penalty = current_time - deadline[v];
        if (penalty < 0) penalty = 0;

        order.push_back(v);

        if (penalty > max_penalty) {
            max_penalty = penalty;
            max_penalty_job = v;
        }
    }

    void solve() {
        std::vector<int> vertices(n);
        for (int i{}; i < n; i++) {
            vertices[i] = i + 1;
        }

        std::stable_sort(vertices.begin(), vertices.end(), [this](int a, int b) {
            return deadline[a] < deadline[b];
        });

        for (int v : vertices) {
            process(v);
        }

        if (max_penalty_job == 0) {
            max_penalty_job = order.front();
        }
    }
};

int main() {
    std::ifstream in("input.txt");
    std::ofstream out("output.txt");

    int n{};
    in >> n;

    Schedule schedule(n);

    for (int i{1}; i <= n; i++) {
        in >> schedule.time[i] >> schedule.deadline[i];
    }

    int m{};
    in >> m;

    for (int i{}; i < m; i++) {
        int u{}, v{};
        in >> u >> v;
        schedule.depends[v].push_back(u);
    }

    schedule.solve();

    out << schedule.max_penalty_job << " " << schedule.max_penalty << "\n";

    for (int i{}; i < (int)schedule.order.size(); i++) {
        out << schedule.order[i] << "\n";
    }

    return 0;
}
