"""
Gaussian elimination (Gauss-Jordan) for solving a system of linear equations A x = b.

Solves n equations in m unknowns, where A is an n x m matrix. The augmented matrix [A | b]
is brought to reduced row echelon form one column at a time:
* Find a pivot row for the column; if there is none, the column's variable is free
* Swap the pivot row into place and scale it so the pivot becomes 1
* Eliminate the column from every other row

Each function returns (rank, x): x is None if the system is inconsistent (no solution),
otherwise x is a solution with every free variable set to 0. The solution is unique iff
rank == m.
* solve_linear(a, b): real numbers. Partial pivoting (largest absolute value) for numerical
  stability; values with absolute value <= eps are treated as zero.
* solve_linear_mod(a, b, p): exact arithmetic modulo a prime p (p = 2 solves XOR systems).

Example: one row of a per equation, one column per unknown (0 for a missing unknown).
     x +  y +  z =  6
          2y + 5z = -4
    2x + 5y -  z = 27
    rank, x = solve_linear([[1, 1, 1], [0, 2, 5], [2, 5, -1]], [6, -4, 27])
    # rank == 3, so the solution is unique: x == [5.0, 3.0, -2.0], i.e. x=5, y=3, z=-2

Time complexity: O(n * m * min(n, m)).
Space complexity: O(n * m) for the copy of the augmented matrix (a and b are not modified).
"""

from __future__ import annotations

# Don't use annotations during contest
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from collections.abc import Sequence


def solve_linear(
    a: Sequence[Sequence[float]], b: Sequence[float], eps: float = 1e-9
) -> tuple[int, list[float] | None]:
    """Solve a x = b. Returns (rank, x) where x is None if there is no solution."""
    n = len(a)
    m = len(a[0]) if a else 0
    mat = [[*row, bi] for row, bi in zip(a, b)]
    where = [-1] * m  # where[col] = row holding the pivot of column col, -1 if free
    rank = 0
    for col in range(m):
        if rank == n:
            break
        piv = rank
        for i in range(rank + 1, n):
            if abs(mat[i][col]) > abs(mat[piv][col]):
                piv = i
        if abs(mat[piv][col]) <= eps:
            continue
        mat[rank], mat[piv] = mat[piv], mat[rank]
        pivot = mat[rank][col]
        mat[rank] = [v / pivot for v in mat[rank]]
        for i in range(n):
            if i != rank and mat[i][col] != 0:
                f = mat[i][col]
                mat[i] = [v - f * w for v, w in zip(mat[i], mat[rank])]
        where[col] = rank
        rank += 1
    # Rows below rank have all-zero coefficients, so they need a zero right-hand side
    if any(abs(mat[i][m]) > eps for i in range(rank, n)):
        return rank, None
    return rank, [mat[where[c]][m] if where[c] >= 0 else 0.0 for c in range(m)]


# Optional functionality (not always needed during competition)


def solve_linear_mod(
    a: Sequence[Sequence[int]], b: Sequence[int], p: int
) -> tuple[int, list[int] | None]:
    """Solve a x = b modulo prime p. Returns (rank, x) where x is None if there is no solution."""
    n = len(a)
    m = len(a[0]) if a else 0
    mat = [[v % p for v in row] + [bi % p] for row, bi in zip(a, b)]
    where = [-1] * m
    rank = 0
    for col in range(m):
        if rank == n:
            break
        piv = rank
        while piv < n and mat[piv][col] == 0:
            piv += 1
        if piv == n:
            continue
        mat[rank], mat[piv] = mat[piv], mat[rank]
        inv = pow(mat[rank][col], p - 2, p)  # Fermat's little theorem (p prime)
        mat[rank] = [v * inv % p for v in mat[rank]]
        for i in range(n):
            if i != rank and mat[i][col] != 0:
                f = mat[i][col]
                mat[i] = [(v - f * w) % p for v, w in zip(mat[i], mat[rank])]
        where[col] = rank
        rank += 1
    if any(mat[i][m] != 0 for i in range(rank, n)):
        return rank, None
    return rank, [mat[where[c]][m] if where[c] >= 0 else 0 for c in range(m)]


def test_main() -> None:
    # 2x + y - z = -8, x + 3y + 2z = 41, -x + y + 4z = 81  =>  (x, y, z) = (12, -7, 25)
    rank, x = solve_linear([[2, 1, -1], [1, 3, 2], [-1, 1, 4]], [-8, 41, 81])
    assert rank == 3
    assert x is not None
    assert [round(v, 6) for v in x] == [12, -7, 25]
    # x + 2y = 10, 2x + 4y = 21 has no solution; with 20 instead of 21 y is free (set to 0)
    assert solve_linear([[1, 2], [2, 4]], [10, 21]) == (1, None)
    assert solve_linear([[1, 2], [2, 4]], [10, 20]) == (1, [10, 0])

    # Optional functionality (not always needed during competition)

    assert solve_linear_mod([[3, 5], [2, 9]], [2649, 4350], 10**9 + 7) == (2, [123, 456])
    # XOR: x0 ^ x1 = 1, x1 ^ x2 = 1, x0 ^ x2 = 1 has no solution
    assert solve_linear_mod([[1, 1, 0], [0, 1, 1], [1, 0, 1]], [1, 1, 1], 2) == (2, None)


# Don't write tests below during competition.

MOD = 10**9 + 7


def assert_solves(
    a: Sequence[Sequence[float]], b: Sequence[float], x: Sequence[float], tol: float = 1e-6
) -> None:
    for row, bi in zip(a, b):
        assert abs(sum(v * xi for v, xi in zip(row, x)) - bi) < tol


def assert_solves_mod(
    a: Sequence[Sequence[int]], b: Sequence[int], x: Sequence[int], p: int
) -> None:
    assert all(0 <= xi < p for xi in x)
    for row, bi in zip(a, b):
        assert (sum(v * xi for v, xi in zip(row, x)) - bi) % p == 0


def test_header_example() -> None:
    assert solve_linear([[1, 1, 1], [0, 2, 5], [2, 5, -1]], [6, -4, 27]) == (3, [5.0, 3.0, -2.0])


def test_unique_solution() -> None:
    a = [[4.0, -2.0, 1.0, 3.0], [3.0, 6.0, -4.0, 2.0], [2.0, 1.0, 8.0, -5.0], [1.0, 1.0, 1.0, 1.0]]
    expected = [3.0, -1.0, 2.0, 5.0]
    b = [sum(v * e for v, e in zip(row, expected)) for row in a]
    rank, x = solve_linear(a, b)
    assert rank == 4
    assert x is not None
    assert all(abs(xi - e) < 1e-9 for xi, e in zip(x, expected))


def test_single_variable() -> None:
    assert solve_linear([[4.0]], [10.0]) == (1, [2.5])
    assert solve_linear([[0.0]], [0.0]) == (0, [0.0])
    assert solve_linear([[0.0]], [3.0]) == (0, None)


def test_pivot_needs_row_swap() -> None:
    # a[0][0] == 0, so the first row cannot be used as pivot for column 0
    assert solve_linear([[0.0, 1.0], [1.0, 0.0]], [17.0, 42.0]) == (2, [42.0, 17.0])
    assert solve_linear_mod([[0, 1], [1, 0]], [17, 42], MOD) == (2, [42, 17])


def test_partial_pivoting_stability() -> None:
    # Without partial pivoting the tiny pivot 1e-20 destroys the answer (x0 would become 0)
    rank, x = solve_linear([[1e-20, 1.0], [1.0, 1.0]], [1.0, 2.0])
    assert rank == 2
    assert x is not None
    assert abs(x[0] - 1.0) < 1e-9
    assert abs(x[1] - 1.0) < 1e-9


def test_free_variable_in_middle() -> None:
    # x0 + x1 + x2 = 6, x2 = 3: x1 is free
    assert solve_linear([[1.0, 1.0, 1.0], [0.0, 0.0, 1.0]], [6.0, 3.0]) == (2, [3.0, 0.0, 3.0])
    assert solve_linear_mod([[1, 1, 1], [0, 0, 1]], [6, 3], MOD) == (2, [3, 0, 3])


def test_underdetermined() -> None:
    # 2 equations, 4 unknowns
    a = [[1.0, 2.0, 3.0, 4.0], [2.0, 3.0, 4.0, 5.0]]
    b = [30.0, 40.0]
    rank, x = solve_linear(a, b)
    assert rank == 2
    assert x is not None
    assert_solves(a, b, x)
    assert x[2] == 0.0
    assert x[3] == 0.0


def test_overdetermined() -> None:
    # 4 equations, 2 unknowns, consistent: x = 7, y = -3
    a = [[1.0, 1.0], [1.0, -1.0], [2.0, 1.0], [3.0, 5.0]]
    rank, x = solve_linear(a, [4.0, 10.0, 11.0, 6.0])
    assert rank == 2
    assert x is not None
    assert abs(x[0] - 7.0) < 1e-9
    assert abs(x[1] + 3.0) < 1e-9
    # Last equation contradicts the others
    assert solve_linear(a, [4.0, 10.0, 11.0, 7.0]) == (2, None)


def test_zero_matrix() -> None:
    assert solve_linear([[0.0, 0.0], [0.0, 0.0]], [0.0, 0.0]) == (0, [0.0, 0.0])
    assert solve_linear([[0.0, 0.0], [0.0, 0.0]], [0.0, 5.0]) == (0, None)
    assert solve_linear_mod([[0, 0], [0, 0]], [0, 0], MOD) == (0, [0, 0])
    assert solve_linear_mod([[0, 0], [0, 0]], [0, 5], MOD) == (0, None)


def test_empty_system() -> None:
    assert solve_linear([], []) == (0, [])
    assert solve_linear_mod([], [], MOD) == (0, [])


def test_eps() -> None:
    # Coefficient 1e-12 is treated as zero with the default eps, but not with eps = 0
    assert solve_linear([[1e-12]], [1e-12]) == (0, [0.0])
    assert solve_linear([[1e-12]], [1e-12], eps=0.0) == (1, [1.0])


def test_input_not_modified() -> None:
    a = [[0.0, 2.0], [3.0, 1.0]]
    b = [4.0, 5.0]
    solve_linear(a, b)
    assert a == [[0.0, 2.0], [3.0, 1.0]]
    assert b == [4.0, 5.0]
    am = [[0, 2], [3, 1]]
    bm = [4, 5]
    solve_linear_mod(am, bm, 7)
    assert am == [[0, 2], [3, 1]]
    assert bm == [4, 5]


def test_mod_reduces_inputs() -> None:
    # Negative and >= p coefficients are reduced modulo p
    a = [[-2, 15], [4, -8]]  # [[5, 1], [4, 6]] mod 7, determinant 26 = 5 mod 7
    b = [-3, 20]
    rank, x = solve_linear_mod(a, b, 7)
    assert rank == 2
    assert x is not None
    assert_solves_mod(a, b, x, 7)
    assert solve_linear_mod([[5, 3], [12, 10]], [1, 8], 7) == solve_linear_mod(
        [[5, 3], [5, 3]], [1, 1], 7
    )


def test_mod_lights_out() -> None:
    # 3x3 Lights Out: pressing a cell toggles it and its orthogonal neighbours.
    # Find presses that turn all 9 lights from on to off (system over GF(2)).
    size = 3
    cells = size * size
    a = [[0] * cells for _ in range(cells)]
    for r in range(size):
        for c in range(size):
            for dr, dc in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
                nr, nc = r + dr, c + dc
                if 0 <= nr < size and 0 <= nc < size:
                    a[nr * size + nc][r * size + c] = 1
    b = [1] * cells
    rank, x = solve_linear_mod(a, b, 2)
    assert rank == 9  # 3x3 Lights Out matrix is invertible over GF(2)
    assert x == [1, 0, 1, 0, 1, 0, 1, 0, 1]
    assert_solves_mod(a, b, x, 2)


class Lcg:
    """Deterministic pseudo-random numbers (64-bit LCG) for reproducible tests."""

    def __init__(self, seed: int) -> None:
        self.state = seed

    def next(self, bound: int) -> int:
        """Return a pseudo-random integer in [0, bound)."""
        self.state = (self.state * 6364136223846793005 + 1442695040888963407) % 2**64
        return (self.state >> 33) % bound

    def uniform(self, lo: float, hi: float) -> float:
        """Return a pseudo-random float in [lo, hi)."""
        return lo + (hi - lo) * self.next(2**31) / 2**31


def test_mod_brute_force() -> None:
    import itertools

    # Every system up to 3x3 over GF(2) and up to 2x2 over GF(3): the number of solutions
    # must be p^(m - rank) when consistent, 0 otherwise
    for p, max_size in ((2, 3), (3, 2)):
        for n in range(1, max_size + 1):
            for m in range(1, max_size + 1):
                candidates = list(itertools.product(range(p), repeat=m))
                for flat in itertools.product(range(p), repeat=n * m + n):
                    a = [list(flat[i * m:(i + 1) * m]) for i in range(n)]
                    b = list(flat[n * m:])
                    count = sum(
                        all((sum(v * c for v, c in zip(row, cand)) - bi) % p == 0
                            for row, bi in zip(a, b))
                        for cand in candidates
                    )
                    rank, x = solve_linear_mod(a, b, p)
                    if x is None:
                        assert count == 0
                    else:
                        assert count == p ** (m - rank)
                        assert_solves_mod(a, b, x, p)


def test_float_matches_mod() -> None:
    # Small integer systems: float rank and solvability must match the exact (mod prime) result
    rng = Lcg(39)
    for _ in range(500):
        n = rng.next(5) + 1
        m = rng.next(5) + 1
        a = [[rng.next(7) - 3 for _ in range(m)] for _ in range(n)]
        # Make some rows linear combinations of earlier rows to get rank deficiency
        for i in range(1, n):
            if rng.next(3) == 0:
                j = rng.next(i)
                k = rng.next(5) - 2
                a[i] = [v + k * w for v, w in zip(a[i], a[j])]
        if rng.next(2) == 0:
            # Consistent right-hand side
            sol = [rng.next(11) - 5 for _ in range(m)]
            b = [sum(v * s for v, s in zip(row, sol)) for row in a]
        else:
            b = [rng.next(21) - 10 for _ in range(n)]
        fa = [[float(v) for v in row] for row in a]
        fb = [float(v) for v in b]
        rank, x = solve_linear(fa, fb)
        rank_mod, x_mod = solve_linear_mod(a, b, MOD)
        assert rank == rank_mod
        assert (x is None) == (x_mod is None)
        if x is not None:
            assert_solves(fa, fb, x)
        if x_mod is not None:
            assert_solves_mod(a, b, x_mod, MOD)


def test_large_system() -> None:
    rng = Lcg(25)
    n = 80
    a = [[rng.uniform(-1.0, 1.0) for _ in range(n)] for _ in range(n)]
    expected = [rng.uniform(-100.0, 100.0) for _ in range(n)]
    b = [sum(v * e for v, e in zip(row, expected)) for row in a]
    rank, x = solve_linear(a, b)
    assert rank == n
    assert x is not None
    assert all(abs(xi - e) < 1e-6 for xi, e in zip(x, expected))

    am = [[rng.next(MOD) for _ in range(n)] for _ in range(n)]
    expected_mod = [rng.next(MOD) for _ in range(n)]
    bm = [sum(v * e for v, e in zip(row, expected_mod)) % MOD for row in am]
    assert solve_linear_mod(am, bm, MOD) == (n, expected_mod)


def main() -> None:
    test_header_example()
    test_unique_solution()
    test_single_variable()
    test_pivot_needs_row_swap()
    test_partial_pivoting_stability()
    test_free_variable_in_middle()
    test_underdetermined()
    test_overdetermined()
    test_zero_matrix()
    test_empty_system()
    test_eps()
    test_input_not_modified()
    test_mod_reduces_inputs()
    test_mod_lights_out()
    test_mod_brute_force()
    test_float_matches_mod()
    test_large_system()
    test_main()
    print("All Gaussian elimination tests passed!")


if __name__ == "__main__":
    main()
