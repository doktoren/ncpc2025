/*
Gaussian elimination (Gauss-Jordan) for solving a system of linear equations A x = b.

Solves n equations in m unknowns, where A is an n x m matrix. The augmented matrix [A | b]
is brought to reduced row echelon form one column at a time:
* Find a pivot row for the column; if there is none, the column's variable is free
* Swap the pivot row into place and scale it so the pivot becomes 1
* Eliminate the column from every other row

Each function returns (rank, x): x is empty (std::nullopt) if the system is inconsistent (no
solution), otherwise x is a solution with every free variable set to 0. The solution is unique
iff rank == m.
* solve_linear(a, b): real numbers. Partial pivoting (largest absolute value) for numerical
  stability; values with absolute value <= eps are treated as zero.
* solve_linear_mod(a, b, p): exact arithmetic modulo a prime p (p = 2 solves XOR systems).
  Requires p < 2^31 so that products fit in long long.

Example: one row of a per equation, one column per unknown (0 for a missing unknown).
     x +  y +  z =  6
          2y + 5z = -4
    2x + 5y -  z = 27
    auto [rank, x] = solve_linear({{1, 1, 1}, {0, 2, 5}, {2, 5, -1}}, {6, -4, 27});
    // rank == 3, so the solution is unique: *x == {5.0, 3.0, -2.0}, i.e. x=5, y=3, z=-2

Time complexity: O(n * m * min(n, m)).
Space complexity: O(n * m) for the copy of the augmented matrix (a and b are not modified).
*/

#include <cassert>
#include <cmath>
#include <cstdint>
#include <iostream>
#include <optional>
#include <utility>
#include <vector>

std::pair<int, std::optional<std::vector<double>>> solve_linear(
    const std::vector<std::vector<double>>& a, const std::vector<double>& b, double eps = 1e-9) {
    int n = a.size();
    int m = n > 0 ? a[0].size() : 0;
    std::vector<std::vector<double>> mat(n);
    for (int i = 0; i < n; i++) {
        mat[i] = a[i];
        mat[i].push_back(b[i]);
    }
    std::vector<int> where(m, -1);  // where[col] = row holding the pivot of column col, -1 if free
    int rank = 0;
    for (int col = 0; col < m && rank < n; col++) {
        int piv = rank;
        for (int i = rank + 1; i < n; i++) {
            if (std::abs(mat[i][col]) > std::abs(mat[piv][col])) { piv = i; }
        }
        if (std::abs(mat[piv][col]) <= eps) { continue; }
        std::swap(mat[rank], mat[piv]);
        double pivot = mat[rank][col];
        for (double& v : mat[rank]) { v /= pivot; }
        for (int i = 0; i < n; i++) {
            if (i != rank && mat[i][col] != 0) {
                double f = mat[i][col];
                for (int j = 0; j <= m; j++) { mat[i][j] -= f * mat[rank][j]; }
            }
        }
        where[col] = rank++;
    }
    // Rows below rank have all-zero coefficients, so they need a zero right-hand side
    for (int i = rank; i < n; i++) {
        if (std::abs(mat[i][m]) > eps) { return {rank, std::nullopt}; }
    }
    std::vector<double> x(m, 0.0);
    for (int c = 0; c < m; c++) {
        if (where[c] >= 0) { x[c] = mat[where[c]][m]; }
    }
    return {rank, x};
}

// Optional functionality (not always needed during competition)

long long mod_pow(long long base, long long exp, long long p) {
    long long result = 1;
    base %= p;
    while (exp > 0) {
        if (exp & 1) { result = result * base % p; }
        base = base * base % p;
        exp >>= 1;
    }
    return result;
}

std::pair<int, std::optional<std::vector<long long>>> solve_linear_mod(
    const std::vector<std::vector<long long>>& a, const std::vector<long long>& b, long long p) {
    int n = a.size();
    int m = n > 0 ? a[0].size() : 0;
    std::vector<std::vector<long long>> mat(n, std::vector<long long>(m + 1));
    for (int i = 0; i < n; i++) {
        for (int j = 0; j < m; j++) { mat[i][j] = (a[i][j] % p + p) % p; }
        mat[i][m] = (b[i] % p + p) % p;
    }
    std::vector<int> where(m, -1);
    int rank = 0;
    for (int col = 0; col < m && rank < n; col++) {
        int piv = rank;
        while (piv < n && mat[piv][col] == 0) { piv++; }
        if (piv == n) { continue; }
        std::swap(mat[rank], mat[piv]);
        long long inv = mod_pow(mat[rank][col], p - 2, p);  // Fermat's little theorem (p prime)
        for (long long& v : mat[rank]) { v = v * inv % p; }
        for (int i = 0; i < n; i++) {
            if (i != rank && mat[i][col] != 0) {
                long long f = mat[i][col];
                for (int j = 0; j <= m; j++) {
                    mat[i][j] = (mat[i][j] - f * mat[rank][j] % p + p) % p;
                }
            }
        }
        where[col] = rank++;
    }
    for (int i = rank; i < n; i++) {
        if (mat[i][m] != 0) { return {rank, std::nullopt}; }
    }
    std::vector<long long> x(m, 0);
    for (int c = 0; c < m; c++) {
        if (where[c] >= 0) { x[c] = mat[where[c]][m]; }
    }
    return {rank, x};
}

void test_main() {
    // 2x + y - z = -8, x + 3y + 2z = 41, -x + y + 4z = 81  =>  (x, y, z) = (12, -7, 25)
    auto [rank, x] = solve_linear({{2, 1, -1}, {1, 3, 2}, {-1, 1, 4}}, {-8, 41, 81});
    assert(rank == 3 && x);
    std::vector<double> expected = {12, -7, 25};
    for (int i = 0; i < 3; i++) { assert(std::abs((*x)[i] - expected[i]) < 1e-6); }
    // x + 2y = 10, 2x + 4y = 21 has no solution; with 20 instead of 21 y is free (set to 0)
    auto [rank2, x2] = solve_linear({{1, 2}, {2, 4}}, {10, 21});
    assert(rank2 == 1 && !x2);
    auto [rank3, x3] = solve_linear({{1, 2}, {2, 4}}, {10, 20});
    assert(rank3 == 1 && x3 == std::vector<double>({10, 0}));

    // Optional functionality (not always needed during competition)

    auto [rank4, x4] = solve_linear_mod({{3, 5}, {2, 9}}, {2649, 4350}, 1000000007);
    assert(rank4 == 2 && x4 == std::vector<long long>({123, 456}));
    // XOR: x0 ^ x1 = 1, x1 ^ x2 = 1, x0 ^ x2 = 1 has no solution
    auto [rank5, x5] = solve_linear_mod({{1, 1, 0}, {0, 1, 1}, {1, 0, 1}}, {1, 1, 1}, 2);
    assert(rank5 == 2 && !x5);
}

// Don't write tests below during competition.

using Matrix = std::vector<std::vector<double>>;
using MatrixMod = std::vector<std::vector<long long>>;
using Vec = std::vector<double>;
using VecMod = std::vector<long long>;

const long long MOD = 1000000007;

// Deterministic pseudo-random numbers (64-bit LCG) for reproducible tests.
// Produces the same sequence as the Python and Java versions.
class Lcg {
  private:
    uint64_t state;

  public:
    explicit Lcg(uint64_t seed) : state(seed) {}

    // Pseudo-random integer in [0, bound)
    long long next(long long bound) {
        state = state * 6364136223846793005ULL + 1442695040888963407ULL;
        return static_cast<long long>((state >> 33) % static_cast<uint64_t>(bound));
    }

    // Pseudo-random double in [lo, hi)
    double uniform(double lo, double hi) {
        return lo + (hi - lo) * next(1LL << 31) / static_cast<double>(1LL << 31);
    }
};

long long ipow(long long base, int exp) {
    long long result = 1;
    for (int i = 0; i < exp; i++) { result *= base; }
    return result;
}

void assert_solves(const Matrix& a, const Vec& b, const Vec& x, double tol = 1e-6) {
    for (size_t i = 0; i < a.size(); i++) {
        double s = 0;
        for (size_t j = 0; j < x.size(); j++) { s += a[i][j] * x[j]; }
        assert(std::abs(s - b[i]) < tol);
    }
}

bool satisfies_mod(const MatrixMod& a, const VecMod& b, const VecMod& x, long long p) {
    for (size_t i = 0; i < a.size(); i++) {
        long long s = 0;
        for (size_t j = 0; j < x.size(); j++) { s = (s + a[i][j] % p * x[j]) % p; }
        if ((s - b[i]) % p != 0) { return false; }
    }
    return true;
}

void assert_solves_mod(const MatrixMod& a, const VecMod& b, const VecMod& x, long long p) {
    for (long long xi : x) { assert(0 <= xi && xi < p); }
    assert(satisfies_mod(a, b, x, p));
}

void test_header_example() {
    auto [rank, x] = solve_linear({{1, 1, 1}, {0, 2, 5}, {2, 5, -1}}, {6, -4, 27});
    assert(rank == 3 && x == Vec({5.0, 3.0, -2.0}));
}

void test_unique_solution() {
    Matrix a = {{4, -2, 1, 3}, {3, 6, -4, 2}, {2, 1, 8, -5}, {1, 1, 1, 1}};
    Vec expected = {3, -1, 2, 5};
    Vec b(4, 0.0);
    for (int i = 0; i < 4; i++) {
        for (int j = 0; j < 4; j++) { b[i] += a[i][j] * expected[j]; }
    }
    auto [rank, x] = solve_linear(a, b);
    assert(rank == 4 && x);
    for (int i = 0; i < 4; i++) { assert(std::abs((*x)[i] - expected[i]) < 1e-9); }
}

void test_single_variable() {
    auto [rank1, x1] = solve_linear({{4}}, {10});
    assert(rank1 == 1 && x1 == Vec({2.5}));
    auto [rank2, x2] = solve_linear({{0}}, {0});
    assert(rank2 == 0 && x2 == Vec({0.0}));
    auto [rank3, x3] = solve_linear({{0}}, {3});
    assert(rank3 == 0 && !x3);
}

void test_pivot_needs_row_swap() {
    // a[0][0] == 0, so the first row cannot be used as pivot for column 0
    auto [rank, x] = solve_linear({{0, 1}, {1, 0}}, {17, 42});
    assert(rank == 2 && x == Vec({42, 17}));
    auto [rank_mod, x_mod] = solve_linear_mod({{0, 1}, {1, 0}}, {17, 42}, MOD);
    assert(rank_mod == 2 && x_mod == VecMod({42, 17}));
}

void test_partial_pivoting_stability() {
    // Without partial pivoting the tiny pivot 1e-20 destroys the answer (x0 would become 0)
    auto [rank, x] = solve_linear({{1e-20, 1}, {1, 1}}, {1, 2});
    assert(rank == 2 && x);
    assert(std::abs((*x)[0] - 1.0) < 1e-9);
    assert(std::abs((*x)[1] - 1.0) < 1e-9);
}

void test_free_variable_in_middle() {
    // x0 + x1 + x2 = 6, x2 = 3: x1 is free
    auto [rank, x] = solve_linear({{1, 1, 1}, {0, 0, 1}}, {6, 3});
    assert(rank == 2 && x == Vec({3, 0, 3}));
    auto [rank_mod, x_mod] = solve_linear_mod({{1, 1, 1}, {0, 0, 1}}, {6, 3}, MOD);
    assert(rank_mod == 2 && x_mod == VecMod({3, 0, 3}));
}

void test_underdetermined() {
    // 2 equations, 4 unknowns
    Matrix a = {{1, 2, 3, 4}, {2, 3, 4, 5}};
    Vec b = {30, 40};
    auto [rank, x] = solve_linear(a, b);
    assert(rank == 2 && x);
    assert_solves(a, b, *x);
    assert((*x)[2] == 0.0);
    assert((*x)[3] == 0.0);
}

void test_overdetermined() {
    // 4 equations, 2 unknowns, consistent: x = 7, y = -3
    Matrix a = {{1, 1}, {1, -1}, {2, 1}, {3, 5}};
    auto [rank, x] = solve_linear(a, {4, 10, 11, 6});
    assert(rank == 2 && x);
    assert(std::abs((*x)[0] - 7.0) < 1e-9);
    assert(std::abs((*x)[1] + 3.0) < 1e-9);
    // Last equation contradicts the others
    auto [rank2, x2] = solve_linear(a, {4, 10, 11, 7});
    assert(rank2 == 2 && !x2);
}

void test_zero_matrix() {
    auto [rank1, x1] = solve_linear({{0, 0}, {0, 0}}, {0, 0});
    assert(rank1 == 0 && x1 == Vec({0, 0}));
    auto [rank2, x2] = solve_linear({{0, 0}, {0, 0}}, {0, 5});
    assert(rank2 == 0 && !x2);
    auto [rank3, x3] = solve_linear_mod({{0, 0}, {0, 0}}, {0, 0}, MOD);
    assert(rank3 == 0 && x3 == VecMod({0, 0}));
    auto [rank4, x4] = solve_linear_mod({{0, 0}, {0, 0}}, {0, 5}, MOD);
    assert(rank4 == 0 && !x4);
}

void test_empty_system() {
    auto [rank, x] = solve_linear({}, {});
    assert(rank == 0 && x == Vec());
    auto [rank_mod, x_mod] = solve_linear_mod({}, {}, MOD);
    assert(rank_mod == 0 && x_mod == VecMod());
}

void test_eps() {
    // Coefficient 1e-12 is treated as zero with the default eps, but not with eps = 0
    auto [rank1, x1] = solve_linear({{1e-12}}, {1e-12});
    assert(rank1 == 0 && x1 == Vec({0.0}));
    auto [rank2, x2] = solve_linear({{1e-12}}, {1e-12}, 0.0);
    assert(rank2 == 1 && x2 == Vec({1.0}));
}

void test_input_not_modified() {
    Matrix a = {{0, 2}, {3, 1}};
    Vec b = {4, 5};
    solve_linear(a, b);
    assert(a == Matrix({{0, 2}, {3, 1}}));
    assert(b == Vec({4, 5}));
    MatrixMod am = {{0, 2}, {3, 1}};
    VecMod bm = {4, 5};
    solve_linear_mod(am, bm, 7);
    assert(am == MatrixMod({{0, 2}, {3, 1}}));
    assert(bm == VecMod({4, 5}));
}

void test_mod_reduces_inputs() {
    // Negative and >= p coefficients are reduced modulo p
    MatrixMod a = {{-2, 15}, {4, -8}};  // {{5, 1}, {4, 6}} mod 7, determinant 26 = 5 mod 7
    VecMod b = {-3, 20};
    auto [rank, x] = solve_linear_mod(a, b, 7);
    assert(rank == 2 && x);
    assert_solves_mod(a, b, *x, 7);
    assert(solve_linear_mod({{5, 3}, {12, 10}}, {1, 8}, 7) ==
           solve_linear_mod({{5, 3}, {5, 3}}, {1, 1}, 7));
}

void test_mod_lights_out() {
    // 3x3 Lights Out: pressing a cell toggles it and its orthogonal neighbours.
    // Find presses that turn all 9 lights from on to off (system over GF(2)).
    const int size = 3;
    const int cells = size * size;
    MatrixMod a(cells, VecMod(cells, 0));
    const int dr[] = {0, 1, -1, 0, 0};
    const int dc[] = {0, 0, 0, 1, -1};
    for (int r = 0; r < size; r++) {
        for (int c = 0; c < size; c++) {
            for (int d = 0; d < 5; d++) {
                int nr = r + dr[d];
                int nc = c + dc[d];
                if (0 <= nr && nr < size && 0 <= nc && nc < size) {
                    a[nr * size + nc][r * size + c] = 1;
                }
            }
        }
    }
    VecMod b(cells, 1);
    auto [rank, x] = solve_linear_mod(a, b, 2);
    assert(rank == 9);  // 3x3 Lights Out matrix is invertible over GF(2)
    assert(x == VecMod({1, 0, 1, 0, 1, 0, 1, 0, 1}));
    assert_solves_mod(a, b, *x, 2);
}

void test_mod_brute_force() {
    // Every system up to 3x3 over GF(2) and up to 2x2 over GF(3): the number of solutions
    // must be p^(m - rank) when consistent, 0 otherwise
    const std::vector<std::pair<long long, int>> configs = {{2, 3}, {3, 2}};
    for (const auto& [p, max_size] : configs) {
        for (int n = 1; n <= max_size; n++) {
            for (int m = 1; m <= max_size; m++) {
                long long systems = ipow(p, n * m + n);
                long long candidates = ipow(p, m);
                for (long long code = 0; code < systems; code++) {
                    // Decode code as base-p digits: first the n x m coefficients, then b
                    long long rest = code;
                    MatrixMod a(n, VecMod(m));
                    VecMod b(n);
                    for (auto& row : a) {
                        for (auto& v : row) {
                            v = rest % p;
                            rest /= p;
                        }
                    }
                    for (auto& v : b) {
                        v = rest % p;
                        rest /= p;
                    }
                    long long count = 0;
                    for (long long cand_code = 0; cand_code < candidates; cand_code++) {
                        VecMod cand(m);
                        long long cand_rest = cand_code;
                        for (auto& v : cand) {
                            v = cand_rest % p;
                            cand_rest /= p;
                        }
                        if (satisfies_mod(a, b, cand, p)) { count++; }
                    }
                    auto [rank, x] = solve_linear_mod(a, b, p);
                    if (!x) {
                        assert(count == 0);
                    } else {
                        assert(count == ipow(p, m - rank));
                        assert_solves_mod(a, b, *x, p);
                    }
                }
            }
        }
    }
}

void test_float_matches_mod() {
    // Small integer systems: float rank and solvability must match the exact (mod prime) result
    Lcg rng(39);
    for (int iter = 0; iter < 500; iter++) {
        int n = rng.next(5) + 1;
        int m = rng.next(5) + 1;
        MatrixMod a(n, VecMod(m));
        for (auto& row : a) {
            for (auto& v : row) { v = rng.next(7) - 3; }
        }
        // Make some rows linear combinations of earlier rows to get rank deficiency
        for (int i = 1; i < n; i++) {
            if (rng.next(3) == 0) {
                int j = rng.next(i);
                long long k = rng.next(5) - 2;
                for (int c = 0; c < m; c++) { a[i][c] += k * a[j][c]; }
            }
        }
        VecMod b(n, 0);
        if (rng.next(2) == 0) {
            // Consistent right-hand side
            VecMod sol(m);
            for (auto& s : sol) { s = rng.next(11) - 5; }
            for (int i = 0; i < n; i++) {
                for (int c = 0; c < m; c++) { b[i] += a[i][c] * sol[c]; }
            }
        } else {
            for (auto& v : b) { v = rng.next(21) - 10; }
        }
        Matrix fa(n, Vec(m));
        Vec fb(n);
        for (int i = 0; i < n; i++) {
            for (int c = 0; c < m; c++) { fa[i][c] = static_cast<double>(a[i][c]); }
            fb[i] = static_cast<double>(b[i]);
        }
        auto [rank, x] = solve_linear(fa, fb);
        auto [rank_mod, x_mod] = solve_linear_mod(a, b, MOD);
        assert(rank == rank_mod);
        assert(x.has_value() == x_mod.has_value());
        if (x) { assert_solves(fa, fb, *x); }
        if (x_mod) { assert_solves_mod(a, b, *x_mod, MOD); }
    }
}

void test_large_system() {
    Lcg rng(25);
    const int n = 80;
    Matrix a(n, Vec(n));
    for (auto& row : a) {
        for (auto& v : row) { v = rng.uniform(-1.0, 1.0); }
    }
    Vec expected(n);
    for (auto& e : expected) { e = rng.uniform(-100.0, 100.0); }
    Vec b(n, 0.0);
    for (int i = 0; i < n; i++) {
        for (int j = 0; j < n; j++) { b[i] += a[i][j] * expected[j]; }
    }
    auto [rank, x] = solve_linear(a, b);
    assert(rank == n && x);
    for (int i = 0; i < n; i++) { assert(std::abs((*x)[i] - expected[i]) < 1e-6); }

    MatrixMod am(n, VecMod(n));
    for (auto& row : am) {
        for (auto& v : row) { v = rng.next(MOD); }
    }
    VecMod expected_mod(n);
    for (auto& e : expected_mod) { e = rng.next(MOD); }
    VecMod bm(n, 0);
    for (int i = 0; i < n; i++) {
        for (int j = 0; j < n; j++) { bm[i] = (bm[i] + am[i][j] * expected_mod[j]) % MOD; }
    }
    auto [rank_mod, x_mod] = solve_linear_mod(am, bm, MOD);
    assert(rank_mod == n && x_mod == expected_mod);
}

int main() {
    test_header_example();
    test_unique_solution();
    test_single_variable();
    test_pivot_needs_row_swap();
    test_partial_pivoting_stability();
    test_free_variable_in_middle();
    test_underdetermined();
    test_overdetermined();
    test_zero_matrix();
    test_empty_system();
    test_eps();
    test_input_not_modified();
    test_mod_reduces_inputs();
    test_mod_lights_out();
    test_mod_brute_force();
    test_float_matches_mod();
    test_large_system();
    test_main();
    std::cout << "All Gaussian elimination tests passed!" << std::endl;
    return 0;
}
