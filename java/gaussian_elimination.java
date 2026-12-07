/*
Gaussian elimination (Gauss-Jordan) for solving a system of linear equations A x = b.

Solves n equations in m unknowns, where A is an n x m matrix. The augmented matrix [A | b]
is brought to reduced row echelon form one column at a time:
* Find a pivot row for the column; if there is none, the column's variable is free
* Swap the pivot row into place and scale it so the pivot becomes 1
* Eliminate the column from every other row

Each function returns Result(rank, x): x is null if the system is inconsistent (no solution),
otherwise x is a solution with every free variable set to 0. The solution is unique iff
rank == m.
* solveLinear(a, b): real numbers. Partial pivoting (largest absolute value) for numerical
  stability; values with absolute value <= eps are treated as zero.
* solveLinearMod(a, b, p): exact arithmetic modulo a prime p (p = 2 solves XOR systems).
  Requires p < 2^31 so that products fit in long.

Example: one row of a per equation, one column per unknown (0 for a missing unknown).
     x +  y +  z =  6
          2y + 5z = -4
    2x + 5y -  z = 27
    Result<double[]> r = solveLinear(
            new double[][] {{1, 1, 1}, {0, 2, 5}, {2, 5, -1}}, new double[] {6, -4, 27});
    // r.rank() == 3, so the solution is unique: r.x() == {5.0, 3.0, -2.0}, i.e. x=5, y=3, z=-2

Time complexity: O(n * m * min(n, m)).
Space complexity: O(n * m) for the copy of the augmented matrix (a and b are not modified).
*/

import java.util.Arrays;

class gaussian_elimination {
    record Result<T>(int rank, T x) {
        // x is null if the system has no solution
    }

    static Result<double[]> solveLinear(double[][] a, double[] b) {
        return solveLinear(a, b, 1e-9);
    }

    static Result<double[]> solveLinear(double[][] a, double[] b, double eps) {
        int n = a.length;
        int m = n > 0 ? a[0].length : 0;
        double[][] mat = new double[n][];
        for (int i = 0; i < n; i++) {
            mat[i] = Arrays.copyOf(a[i], m + 1);
            mat[i][m] = b[i];
        }
        int[] where = new int[m]; // where[col] = row holding the pivot of column col, -1 if free
        Arrays.fill(where, -1);
        int rank = 0;
        for (int col = 0; col < m && rank < n; col++) {
            int piv = rank;
            for (int i = rank + 1; i < n; i++) {
                if (Math.abs(mat[i][col]) > Math.abs(mat[piv][col])) {
                    piv = i;
                }
            }
            if (Math.abs(mat[piv][col]) <= eps) {
                continue;
            }
            double[] tmp = mat[rank];
            mat[rank] = mat[piv];
            mat[piv] = tmp;
            double pivot = mat[rank][col];
            for (int j = 0; j <= m; j++) {
                mat[rank][j] /= pivot;
            }
            for (int i = 0; i < n; i++) {
                if (i != rank && mat[i][col] != 0) {
                    double f = mat[i][col];
                    for (int j = 0; j <= m; j++) {
                        mat[i][j] -= f * mat[rank][j];
                    }
                }
            }
            where[col] = rank++;
        }
        // Rows below rank have all-zero coefficients, so they need a zero right-hand side
        for (int i = rank; i < n; i++) {
            if (Math.abs(mat[i][m]) > eps) {
                return new Result<>(rank, null);
            }
        }
        double[] x = new double[m];
        for (int c = 0; c < m; c++) {
            if (where[c] >= 0) {
                x[c] = mat[where[c]][m];
            }
        }
        return new Result<>(rank, x);
    }

    // Optional functionality (not always needed during competition)

    static long modPow(long base, long exp, long p) {
        long result = 1;
        base %= p;
        while (exp > 0) {
            if ((exp & 1) == 1) {
                result = result * base % p;
            }
            base = base * base % p;
            exp >>= 1;
        }
        return result;
    }

    static Result<long[]> solveLinearMod(long[][] a, long[] b, long p) {
        int n = a.length;
        int m = n > 0 ? a[0].length : 0;
        long[][] mat = new long[n][m + 1];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < m; j++) {
                mat[i][j] = Math.floorMod(a[i][j], p);
            }
            mat[i][m] = Math.floorMod(b[i], p);
        }
        int[] where = new int[m];
        Arrays.fill(where, -1);
        int rank = 0;
        for (int col = 0; col < m && rank < n; col++) {
            int piv = rank;
            while (piv < n && mat[piv][col] == 0) {
                piv++;
            }
            if (piv == n) {
                continue;
            }
            long[] tmp = mat[rank];
            mat[rank] = mat[piv];
            mat[piv] = tmp;
            long inv = modPow(mat[rank][col], p - 2, p); // Fermat's little theorem (p prime)
            for (int j = 0; j <= m; j++) {
                mat[rank][j] = mat[rank][j] * inv % p;
            }
            for (int i = 0; i < n; i++) {
                if (i != rank && mat[i][col] != 0) {
                    long f = mat[i][col];
                    for (int j = 0; j <= m; j++) {
                        mat[i][j] = Math.floorMod(mat[i][j] - f * mat[rank][j] % p, p);
                    }
                }
            }
            where[col] = rank++;
        }
        for (int i = rank; i < n; i++) {
            if (mat[i][m] != 0) {
                return new Result<>(rank, null);
            }
        }
        long[] x = new long[m];
        for (int c = 0; c < m; c++) {
            if (where[c] >= 0) {
                x[c] = mat[where[c]][m];
            }
        }
        return new Result<>(rank, x);
    }

    static void testMain() {
        // 2x + y - z = -8, x + 3y + 2z = 41, -x + y + 4z = 81  =>  (x, y, z) = (12, -7, 25)
        Result<double[]> r =
                solveLinear(
                        new double[][] {{2, 1, -1}, {1, 3, 2}, {-1, 1, 4}},
                        new double[] {-8, 41, 81});
        assert r.rank() == 3 && r.x() != null;
        double[] expected = {12, -7, 25};
        for (int i = 0; i < 3; i++) {
            assert Math.abs(r.x()[i] - expected[i]) < 1e-6;
        }
        // x + 2y = 10, 2x + 4y = 21 has no solution; with 20 instead of 21 y is free (set to 0)
        r = solveLinear(new double[][] {{1, 2}, {2, 4}}, new double[] {10, 21});
        assert r.rank() == 1 && r.x() == null;
        r = solveLinear(new double[][] {{1, 2}, {2, 4}}, new double[] {10, 20});
        assert r.rank() == 1 && Arrays.equals(r.x(), new double[] {10, 0});

        // Optional functionality (not always needed during competition)

        Result<long[]> rm =
                solveLinearMod(
                        new long[][] {{3, 5}, {2, 9}}, new long[] {2649, 4350}, 1_000_000_007);
        assert rm.rank() == 2 && Arrays.equals(rm.x(), new long[] {123, 456});
        // XOR: x0 ^ x1 = 1, x1 ^ x2 = 1, x0 ^ x2 = 1 has no solution
        rm =
                solveLinearMod(
                        new long[][] {{1, 1, 0}, {0, 1, 1}, {1, 0, 1}}, new long[] {1, 1, 1}, 2);
        assert rm.rank() == 2 && rm.x() == null;
    }

    // Don't write tests below during competition.

    static final long MOD = 1_000_000_007;

    // Deterministic pseudo-random numbers (64-bit LCG) for reproducible tests.
    // Produces the same sequence as the Python and C++ versions.
    static class Lcg {
        private long state;

        Lcg(long seed) {
            state = seed;
        }

        // Pseudo-random integer in [0, bound)
        long next(long bound) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            return (state >>> 33) % bound;
        }

        // Pseudo-random double in [lo, hi)
        double uniform(double lo, double hi) {
            return lo + (hi - lo) * next(1L << 31) / (double) (1L << 31);
        }
    }

    static long ipow(long base, int exp) {
        long result = 1;
        for (int i = 0; i < exp; i++) {
            result *= base;
        }
        return result;
    }

    static void assertSolves(double[][] a, double[] b, double[] x) {
        for (int i = 0; i < a.length; i++) {
            double s = 0;
            for (int j = 0; j < x.length; j++) {
                s += a[i][j] * x[j];
            }
            assert Math.abs(s - b[i]) < 1e-6;
        }
    }

    static boolean satisfiesMod(long[][] a, long[] b, long[] x, long p) {
        for (int i = 0; i < a.length; i++) {
            long s = 0;
            for (int j = 0; j < x.length; j++) {
                s = (s + a[i][j] % p * x[j]) % p;
            }
            if ((s - b[i]) % p != 0) {
                return false;
            }
        }
        return true;
    }

    static void assertSolvesMod(long[][] a, long[] b, long[] x, long p) {
        for (long xi : x) {
            assert 0 <= xi && xi < p;
        }
        assert satisfiesMod(a, b, x, p);
    }

    static void testHeaderExample() {
        Result<double[]> r =
                solveLinear(
                        new double[][] {{1, 1, 1}, {0, 2, 5}, {2, 5, -1}},
                        new double[] {6, -4, 27});
        assert r.rank() == 3 && Arrays.equals(r.x(), new double[] {5.0, 3.0, -2.0});
    }

    static void testUniqueSolution() {
        double[][] a = {{4, -2, 1, 3}, {3, 6, -4, 2}, {2, 1, 8, -5}, {1, 1, 1, 1}};
        double[] expected = {3, -1, 2, 5};
        double[] b = new double[4];
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                b[i] += a[i][j] * expected[j];
            }
        }
        Result<double[]> r = solveLinear(a, b);
        assert r.rank() == 4 && r.x() != null;
        for (int i = 0; i < 4; i++) {
            assert Math.abs(r.x()[i] - expected[i]) < 1e-9;
        }
    }

    static void testSingleVariable() {
        Result<double[]> r = solveLinear(new double[][] {{4}}, new double[] {10});
        assert r.rank() == 1 && Arrays.equals(r.x(), new double[] {2.5});
        r = solveLinear(new double[][] {{0}}, new double[] {0});
        assert r.rank() == 0 && Arrays.equals(r.x(), new double[] {0.0});
        r = solveLinear(new double[][] {{0}}, new double[] {3});
        assert r.rank() == 0 && r.x() == null;
    }

    static void testPivotNeedsRowSwap() {
        // a[0][0] == 0, so the first row cannot be used as pivot for column 0
        Result<double[]> r = solveLinear(new double[][] {{0, 1}, {1, 0}}, new double[] {17, 42});
        assert r.rank() == 2 && Arrays.equals(r.x(), new double[] {42, 17});
        Result<long[]> rm = solveLinearMod(new long[][] {{0, 1}, {1, 0}}, new long[] {17, 42}, MOD);
        assert rm.rank() == 2 && Arrays.equals(rm.x(), new long[] {42, 17});
    }

    static void testPartialPivotingStability() {
        // Without partial pivoting the tiny pivot 1e-20 destroys the answer (x0 would become 0)
        Result<double[]> r = solveLinear(new double[][] {{1e-20, 1}, {1, 1}}, new double[] {1, 2});
        assert r.rank() == 2 && r.x() != null;
        assert Math.abs(r.x()[0] - 1.0) < 1e-9;
        assert Math.abs(r.x()[1] - 1.0) < 1e-9;
    }

    static void testFreeVariableInMiddle() {
        // x0 + x1 + x2 = 6, x2 = 3: x1 is free
        Result<double[]> r =
                solveLinear(new double[][] {{1, 1, 1}, {0, 0, 1}}, new double[] {6, 3});
        assert r.rank() == 2 && Arrays.equals(r.x(), new double[] {3, 0, 3});
        Result<long[]> rm =
                solveLinearMod(new long[][] {{1, 1, 1}, {0, 0, 1}}, new long[] {6, 3}, MOD);
        assert rm.rank() == 2 && Arrays.equals(rm.x(), new long[] {3, 0, 3});
    }

    static void testUnderdetermined() {
        // 2 equations, 4 unknowns
        double[][] a = {{1, 2, 3, 4}, {2, 3, 4, 5}};
        double[] b = {30, 40};
        Result<double[]> r = solveLinear(a, b);
        assert r.rank() == 2 && r.x() != null;
        assertSolves(a, b, r.x());
        assert r.x()[2] == 0.0;
        assert r.x()[3] == 0.0;
    }

    static void testOverdetermined() {
        // 4 equations, 2 unknowns, consistent: x = 7, y = -3
        double[][] a = {{1, 1}, {1, -1}, {2, 1}, {3, 5}};
        Result<double[]> r = solveLinear(a, new double[] {4, 10, 11, 6});
        assert r.rank() == 2 && r.x() != null;
        assert Math.abs(r.x()[0] - 7.0) < 1e-9;
        assert Math.abs(r.x()[1] + 3.0) < 1e-9;
        // Last equation contradicts the others
        r = solveLinear(a, new double[] {4, 10, 11, 7});
        assert r.rank() == 2 && r.x() == null;
    }

    static void testZeroMatrix() {
        Result<double[]> r = solveLinear(new double[][] {{0, 0}, {0, 0}}, new double[] {0, 0});
        assert r.rank() == 0 && Arrays.equals(r.x(), new double[] {0, 0});
        r = solveLinear(new double[][] {{0, 0}, {0, 0}}, new double[] {0, 5});
        assert r.rank() == 0 && r.x() == null;
        Result<long[]> rm = solveLinearMod(new long[][] {{0, 0}, {0, 0}}, new long[] {0, 0}, MOD);
        assert rm.rank() == 0 && Arrays.equals(rm.x(), new long[] {0, 0});
        rm = solveLinearMod(new long[][] {{0, 0}, {0, 0}}, new long[] {0, 5}, MOD);
        assert rm.rank() == 0 && rm.x() == null;
    }

    static void testEmptySystem() {
        Result<double[]> r = solveLinear(new double[0][], new double[0]);
        assert r.rank() == 0 && r.x() != null && r.x().length == 0;
        Result<long[]> rm = solveLinearMod(new long[0][], new long[0], MOD);
        assert rm.rank() == 0 && rm.x() != null && rm.x().length == 0;
    }

    static void testEps() {
        // Coefficient 1e-12 is treated as zero with the default eps, but not with eps = 0
        Result<double[]> r = solveLinear(new double[][] {{1e-12}}, new double[] {1e-12});
        assert r.rank() == 0 && Arrays.equals(r.x(), new double[] {0.0});
        r = solveLinear(new double[][] {{1e-12}}, new double[] {1e-12}, 0.0);
        assert r.rank() == 1 && Arrays.equals(r.x(), new double[] {1.0});
    }

    static void testInputNotModified() {
        double[][] a = {{0, 2}, {3, 1}};
        double[] b = {4, 5};
        solveLinear(a, b);
        assert Arrays.deepEquals(a, new double[][] {{0, 2}, {3, 1}});
        assert Arrays.equals(b, new double[] {4, 5});
        long[][] am = {{0, 2}, {3, 1}};
        long[] bm = {4, 5};
        solveLinearMod(am, bm, 7);
        assert Arrays.deepEquals(am, new long[][] {{0, 2}, {3, 1}});
        assert Arrays.equals(bm, new long[] {4, 5});
    }

    static void testModReducesInputs() {
        // Negative and >= p coefficients are reduced modulo p
        long[][] a = {{-2, 15}, {4, -8}}; // {{5, 1}, {4, 6}} mod 7, determinant 26 = 5 mod 7
        long[] b = {-3, 20};
        Result<long[]> r = solveLinearMod(a, b, 7);
        assert r.rank() == 2 && r.x() != null;
        assertSolvesMod(a, b, r.x(), 7);
        Result<long[]> r1 = solveLinearMod(new long[][] {{5, 3}, {12, 10}}, new long[] {1, 8}, 7);
        Result<long[]> r2 = solveLinearMod(new long[][] {{5, 3}, {5, 3}}, new long[] {1, 1}, 7);
        assert r1.rank() == r2.rank() && Arrays.equals(r1.x(), r2.x());
    }

    static void testModLightsOut() {
        // 3x3 Lights Out: pressing a cell toggles it and its orthogonal neighbours.
        // Find presses that turn all 9 lights from on to off (system over GF(2)).
        int size = 3;
        int cells = size * size;
        long[][] a = new long[cells][cells];
        int[][] deltas = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                for (int[] d : deltas) {
                    int nr = r + d[0];
                    int nc = c + d[1];
                    if (0 <= nr && nr < size && 0 <= nc && nc < size) {
                        a[nr * size + nc][r * size + c] = 1;
                    }
                }
            }
        }
        long[] b = new long[cells];
        Arrays.fill(b, 1);
        Result<long[]> res = solveLinearMod(a, b, 2);
        assert res.rank() == 9; // 3x3 Lights Out matrix is invertible over GF(2)
        assert Arrays.equals(res.x(), new long[] {1, 0, 1, 0, 1, 0, 1, 0, 1});
        assertSolvesMod(a, b, res.x(), 2);
    }

    static void testModBruteForce() {
        // Every system up to 3x3 over GF(2) and up to 2x2 over GF(3): the number of solutions
        // must be p^(m - rank) when consistent, 0 otherwise
        long[][] configs = {{2, 3}, {3, 2}};
        for (long[] config : configs) {
            long p = config[0];
            int maxSize = (int) config[1];
            for (int n = 1; n <= maxSize; n++) {
                for (int m = 1; m <= maxSize; m++) {
                    long systems = ipow(p, n * m + n);
                    long candidates = ipow(p, m);
                    for (long code = 0; code < systems; code++) {
                        // Decode code as base-p digits: first the n x m coefficients, then b
                        long rest = code;
                        long[][] a = new long[n][m];
                        long[] b = new long[n];
                        for (long[] row : a) {
                            for (int j = 0; j < m; j++) {
                                row[j] = rest % p;
                                rest /= p;
                            }
                        }
                        for (int i = 0; i < n; i++) {
                            b[i] = rest % p;
                            rest /= p;
                        }
                        long count = 0;
                        for (long candCode = 0; candCode < candidates; candCode++) {
                            long[] cand = new long[m];
                            long candRest = candCode;
                            for (int j = 0; j < m; j++) {
                                cand[j] = candRest % p;
                                candRest /= p;
                            }
                            if (satisfiesMod(a, b, cand, p)) {
                                count++;
                            }
                        }
                        Result<long[]> r = solveLinearMod(a, b, p);
                        if (r.x() == null) {
                            assert count == 0;
                        } else {
                            assert count == ipow(p, m - r.rank());
                            assertSolvesMod(a, b, r.x(), p);
                        }
                    }
                }
            }
        }
    }

    static void testFloatMatchesMod() {
        // Small integer systems: float rank and solvability must match the exact (mod prime)
        // result
        Lcg rng = new Lcg(39);
        for (int iter = 0; iter < 500; iter++) {
            int n = (int) rng.next(5) + 1;
            int m = (int) rng.next(5) + 1;
            long[][] a = new long[n][m];
            for (long[] row : a) {
                for (int c = 0; c < m; c++) {
                    row[c] = rng.next(7) - 3;
                }
            }
            // Make some rows linear combinations of earlier rows to get rank deficiency
            for (int i = 1; i < n; i++) {
                if (rng.next(3) == 0) {
                    int j = (int) rng.next(i);
                    long k = rng.next(5) - 2;
                    for (int c = 0; c < m; c++) {
                        a[i][c] += k * a[j][c];
                    }
                }
            }
            long[] b = new long[n];
            if (rng.next(2) == 0) {
                // Consistent right-hand side
                long[] sol = new long[m];
                for (int c = 0; c < m; c++) {
                    sol[c] = rng.next(11) - 5;
                }
                for (int i = 0; i < n; i++) {
                    for (int c = 0; c < m; c++) {
                        b[i] += a[i][c] * sol[c];
                    }
                }
            } else {
                for (int i = 0; i < n; i++) {
                    b[i] = rng.next(21) - 10;
                }
            }
            double[][] fa = new double[n][m];
            double[] fb = new double[n];
            for (int i = 0; i < n; i++) {
                for (int c = 0; c < m; c++) {
                    fa[i][c] = a[i][c];
                }
                fb[i] = b[i];
            }
            Result<double[]> r = solveLinear(fa, fb);
            Result<long[]> rm = solveLinearMod(a, b, MOD);
            assert r.rank() == rm.rank();
            assert (r.x() == null) == (rm.x() == null);
            if (r.x() != null) {
                assertSolves(fa, fb, r.x());
            }
            if (rm.x() != null) {
                assertSolvesMod(a, b, rm.x(), MOD);
            }
        }
    }

    static void testLargeSystem() {
        Lcg rng = new Lcg(25);
        int n = 80;
        double[][] a = new double[n][n];
        for (double[] row : a) {
            for (int j = 0; j < n; j++) {
                row[j] = rng.uniform(-1.0, 1.0);
            }
        }
        double[] expected = new double[n];
        for (int i = 0; i < n; i++) {
            expected[i] = rng.uniform(-100.0, 100.0);
        }
        double[] b = new double[n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                b[i] += a[i][j] * expected[j];
            }
        }
        Result<double[]> r = solveLinear(a, b);
        assert r.rank() == n && r.x() != null;
        for (int i = 0; i < n; i++) {
            assert Math.abs(r.x()[i] - expected[i]) < 1e-6;
        }

        long[][] am = new long[n][n];
        for (long[] row : am) {
            for (int j = 0; j < n; j++) {
                row[j] = rng.next(MOD);
            }
        }
        long[] expectedMod = new long[n];
        for (int i = 0; i < n; i++) {
            expectedMod[i] = rng.next(MOD);
        }
        long[] bm = new long[n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                bm[i] = (bm[i] + am[i][j] * expectedMod[j]) % MOD;
            }
        }
        Result<long[]> rm = solveLinearMod(am, bm, MOD);
        assert rm.rank() == n && Arrays.equals(rm.x(), expectedMod);
    }

    public static void main(String[] args) {
        testHeaderExample();
        testUniqueSolution();
        testSingleVariable();
        testPivotNeedsRowSwap();
        testPartialPivotingStability();
        testFreeVariableInMiddle();
        testUnderdetermined();
        testOverdetermined();
        testZeroMatrix();
        testEmptySystem();
        testEps();
        testInputNotModified();
        testModReducesInputs();
        testModLightsOut();
        testModBruteForce();
        testFloatMatchesMod();
        testLargeSystem();
        testMain();
        System.out.println("All Gaussian elimination tests passed!");
    }
}
