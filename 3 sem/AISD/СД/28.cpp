#include <fstream>
#include <vector>
#include <queue>
#include <utility>

using ll = long long;

int main() {
    std::ifstream in("input.txt");
    std::ofstream out("output.txt");

    ll n{};
    in >> n;

    std::vector<ll> p(n+1, 0);
    std::vector<ll> d(n+1, 0);
    for ( int i{1}; i <= n; i++) {
        in >> p[i] >> d[i];
    }

    ll m{};
    in >> m;

    std::vector<std::vector<ll>> parents(n+1);
    std::vector<ll> count_of_outgoing_roads(n+1, 0);

    for ( int i{}; i < m; i++) {
        ll u{}, v{};
        in >> u >> v;
        parents[v].push_back(u);
        count_of_outgoing_roads[u]++;
    }

    std::priority_queue<std::pair<ll, ll>> candidates{};
    for ( int i{1}; i <= n; i++) {
        if (count_of_outgoing_roads[i] == 0) {
            candidates.push(std::make_pair(d[i], i));
        }
    }

    std::vector<ll> reverse_order(n, 0);
    int i = n - 1;

    while (!candidates.empty()) {
        ll v = candidates.top().second;
        candidates.pop();
        reverse_order[i] = v;
        i--;
        for (int j = 0; j < parents[v].size(); j++) {
            int u = parents[v][j];
            count_of_outgoing_roads[u]--;
            if (count_of_outgoing_roads[u] == 0) {
                candidates.push(std::make_pair(d[u], u));
            }
        }
    }

    ll current_time = 0;
    ll max_penalty = 0;
    ll max_penalty_job = reverse_order[n-1];

    for ( int i{}; i < n; i++) {
        ll v = reverse_order[i];
        current_time += p[v];
        ll penalty = current_time - d[v];
        if (penalty > max_penalty) {
            max_penalty = penalty;
            max_penalty_job = v;
        }
    }

    out << max_penalty_job << " " << max_penalty << "\n";
    for ( int i{}; i < n; i++) {
        out << reverse_order[i] << "\n";
    }

    return 0;
}
