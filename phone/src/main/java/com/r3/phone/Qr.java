package com.r3.phone;

import java.nio.charset.StandardCharsets;

/**
 * A small QR encoder: byte mode, error correction M, versions 1 to 10, mask chosen by
 * the standard penalty rules. Written here rather than pulled in as a library so the
 * release build stays one small file with no extra dependency.
 */
final class Qr {

    private Qr() {}

    /** Alignment pattern centres per version (1 to 10); empty for version 1. */
    private static final int[][] ALIGN = {
            {},
            {6, 18},
            {6, 22},
            {6, 26},
            {6, 30},
            {6, 34},
            {6, 22, 38},
            {6, 24, 42},
            {6, 26, 46},
            {6, 28, 50},
    };

    /** Per version (1 to 10), ECC M: blocks and their data codewords. */
    private static final int[][] BLOCKS = {
            {1, 16, 0, 0},
            {1, 28, 0, 0},
            {1, 44, 0, 0},
            {2, 32, 0, 0},
            {2, 43, 0, 0},
            {4, 27, 0, 0},
            {4, 31, 0, 0},
            {2, 38, 2, 39},
            {3, 36, 2, 37},
            {4, 43, 1, 44},
    };

    /** ECC codewords per block, ECC M, versions 1 to 10. */
    private static final int[] ECC_LEN = {10, 16, 26, 18, 24, 16, 18, 22, 22, 26};

    static int dataCodewords(int version) {
        int[] b = BLOCKS[version - 1];
        return b[0] * b[1] + b[2] * b[3];
    }

    static int size(int version) {
        return version * 4 + 17;
    }

    /** Picks the smallest version that holds the text, then builds the module grid. */
    static boolean[][] encode(String text) {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        int version = 0;
        for (int v = 1; v <= 10; v++) {
            int cc = v < 10 ? 8 : 16;
            if (4 + cc + data.length * 8 <= dataCodewords(v) * 8) { version = v; break; }
        }
        if (version == 0) return null;

        byte[] all = interleave(data, version);
        int n = size(version);
        boolean[][] base = new boolean[n][n];
        boolean[][] fn = new boolean[n][n];
        drawFunction(base, fn, version);
        placeData(base, fn, version, all);

        boolean[][] best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int mask = 0; mask < 8; mask++) {
            boolean[][] cand = new boolean[n][n];
            for (int y = 0; y < n; y++) System.arraycopy(base[y], 0, cand[y], 0, n);
            applyMask(cand, fn, version, mask);
            drawFormat(cand, version, mask);
            int score = penalty(cand);
            if (score < bestScore) { bestScore = score; best = cand; }
        }
        return best;
    }

    // ---------- codewords ----------

    private static final class Bits {
        byte[] buf = new byte[64];
        int len;
        void put(int value, int bits) {
            for (int i = bits - 1; i >= 0; i--) {
                if ((len >> 3) >= buf.length) {
                    byte[] bigger = new byte[buf.length * 2];
                    System.arraycopy(buf, 0, bigger, 0, buf.length);
                    buf = bigger;
                }
                if (((value >>> i) & 1) != 0) buf[len >> 3] |= (byte) (1 << (7 - (len & 7)));
                len++;
            }
        }
    }

    private static byte[] interleave(byte[] data, int version) {
        int cc = version < 10 ? 8 : 16;
        int cap = dataCodewords(version);
        Bits bb = new Bits();
        bb.put(0x4, 4);
        bb.put(data.length, cc);
        for (byte b : data) bb.put(b & 0xFF, 8);
        int term = Math.min(4, cap * 8 - bb.len);
        bb.put(0, term);
        while (bb.len % 8 != 0) bb.put(0, 1);

        byte[] dc = new byte[cap];
        System.arraycopy(bb.buf, 0, dc, 0, bb.len / 8);
        int pad = 0xEC;
        for (int i = bb.len / 8; i < cap; i++) {
            dc[i] = (byte) pad;
            pad = pad == 0xEC ? 0x11 : 0xEC;
        }

        int[] b = BLOCKS[version - 1];
        int n1 = b[0], d1 = b[1], n2 = b[2], d2 = b[3];
        int blocks = n1 + n2;
        byte[][] dat = new byte[blocks][];
        byte[][] ecc = new byte[blocks][];
        int pos = 0;
        for (int i = 0; i < blocks; i++) {
            int len = i < n1 ? d1 : d2;
            dat[i] = new byte[len];
            System.arraycopy(dc, pos, dat[i], 0, len);
            pos += len;
            ecc[i] = rs(dat[i], ECC_LEN[version - 1]);
        }

        byte[] out = new byte[cap + blocks * ECC_LEN[version - 1]];
        int k = 0;
        int maxData = Math.max(d1, d2);
        for (int i = 0; i < maxData; i++) {
            for (int j = 0; j < blocks; j++) {
                if (i < dat[j].length) out[k++] = dat[j][i];
            }
        }
        for (int i = 0; i < ECC_LEN[version - 1]; i++) {
            for (int j = 0; j < blocks; j++) out[k++] = ecc[j][i];
        }
        return out;
    }

    private static byte[] rs(byte[] data, int degree) {
        byte[] divisor = new byte[degree];
        divisor[degree - 1] = 1;
        int root = 1;
        for (int i = 0; i < degree; i++) {
            for (int j = 0; j < divisor.length; j++) {
                divisor[j] = (byte) mul(divisor[j] & 0xFF, root);
                if (j + 1 < divisor.length) divisor[j] ^= divisor[j + 1];
            }
            root = mul(root, 0x02);
        }
        byte[] res = new byte[degree];
        for (byte b : data) {
            int factor = (b & 0xFF) ^ res[0];
            System.arraycopy(res, 1, res, 0, degree - 1);
            res[degree - 1] = 0;
            for (int i = 0; i < degree; i++) res[i] ^= (byte) mul(divisor[i] & 0xFF, factor);
        }
        return res;
    }

    private static int mul(int x, int y) {
        int z = 0;
        for (int i = 7; i >= 0; i--) {
            z = (z << 1) ^ ((z >>> 7) * 0x11D);
            z ^= ((y >>> i) & 1) * x;
        }
        return z & 0xFF;
    }

    // ---------- function patterns ----------

    private static void set(boolean[][] m, boolean[][] fn, int x, int y, boolean dark) {
        m[y][x] = dark;
        fn[y][x] = true;
    }

    private static void drawFunction(boolean[][] m, boolean[][] fn, int version) {
        int n = size(version);
        for (int i = 0; i < n; i++) {
            set(m, fn, 6, i, i % 2 == 0);
            set(m, fn, i, 6, i % 2 == 0);
        }
        finder(m, fn, n, 3, 3);
        finder(m, fn, n, n - 4, 3);
        finder(m, fn, n, 3, n - 4);

        int[] al = ALIGN[version - 1];
        for (int i = 0; i < al.length; i++) {
            for (int j = 0; j < al.length; j++) {
                boolean skip = (i == 0 && j == 0)
                        || (i == 0 && j == al.length - 1)
                        || (i == al.length - 1 && j == 0);
                if (skip) continue;
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        int d = Math.max(Math.abs(dx), Math.abs(dy));
                        set(m, fn, al[i] + dx, al[j] + dy, d != 1);
                    }
                }
            }
        }

        // Reserve the format areas (they are filled per mask later).
        for (int i = 0; i <= 8; i++) {
            if (!fn[8][i]) set(m, fn, i, 8, false);
            if (!fn[i][8]) set(m, fn, 8, i, false);
        }
        for (int i = 0; i < 8; i++) {
            set(m, fn, n - 1 - i, 8, false);
            set(m, fn, 8, n - 1 - i, false);
        }
        set(m, fn, 8, n - 8, true);

        if (version >= 7) {
            int rem = version;
            for (int i = 0; i < 12; i++) rem = (rem << 1) ^ ((rem >>> 11) * 0x1F25);
            int bits = (version << 12) | rem;
            for (int i = 0; i < 18; i++) {
                boolean bit = ((bits >>> i) & 1) != 0;
                int a = n - 11 + i % 3;
                int b = i / 3;
                set(m, fn, a, b, bit);
                set(m, fn, b, a, bit);
            }
        }
    }

    private static void finder(boolean[][] m, boolean[][] fn, int n, int cx, int cy) {
        for (int dy = -4; dy <= 4; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                int x = cx + dx, y = cy + dy;
                if (x < 0 || y < 0 || x >= n || y >= n) continue;
                int d = Math.max(Math.abs(dx), Math.abs(dy));
                set(m, fn, x, y, d != 2 && d != 4);
            }
        }
    }

    private static void drawFormat(boolean[][] m, int version, int mask) {
        int n = size(version);
        int data = (0b00 << 3) | mask;   // 00 = error correction M
        int rem = data;
        for (int i = 0; i < 10; i++) rem = (rem << 1) ^ ((rem >>> 9) * 0x537);
        int bits = ((data << 10) | rem) ^ 0x5412;

        for (int i = 0; i <= 5; i++) m[i][8] = bit(bits, i);
        m[7][8] = bit(bits, 6);
        m[8][8] = bit(bits, 7);
        m[8][7] = bit(bits, 8);
        for (int i = 9; i < 15; i++) m[8][14 - i] = bit(bits, i);

        for (int i = 0; i < 8; i++) m[8][n - 1 - i] = bit(bits, i);
        for (int i = 8; i < 15; i++) m[n - 15 + i][8] = bit(bits, i);
        m[n - 8][8] = true;
    }

    private static boolean bit(int v, int i) {
        return ((v >>> i) & 1) != 0;
    }

    // ---------- data ----------

    private static void placeData(boolean[][] m, boolean[][] fn, int version, byte[] data) {
        int n = size(version);
        int i = 0;
        for (int right = n - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int vert = 0; vert < n; vert++) {
                for (int j = 0; j < 2; j++) {
                    int x = right - j;
                    boolean upward = ((right + 1) & 2) == 0;
                    int y = upward ? n - 1 - vert : vert;
                    if (fn[y][x] || i >= data.length * 8) continue;
                    m[y][x] = ((data[i >>> 3] >>> (7 - (i & 7))) & 1) != 0;
                    i++;
                }
            }
        }
    }

    private static void applyMask(boolean[][] m, boolean[][] fn, int version, int mask) {
        int n = size(version);
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                if (fn[y][x]) continue;
                boolean invert;
                switch (mask) {
                    case 0: invert = (x + y) % 2 == 0; break;
                    case 1: invert = y % 2 == 0; break;
                    case 2: invert = x % 3 == 0; break;
                    case 3: invert = (x + y) % 3 == 0; break;
                    case 4: invert = (x / 3 + y / 2) % 2 == 0; break;
                    case 5: invert = (x * y) % 2 + (x * y) % 3 == 0; break;
                    case 6: invert = ((x * y) % 2 + (x * y) % 3) % 2 == 0; break;
                    default: invert = ((x + y) % 2 + (x * y) % 3) % 2 == 0; break;
                }
                if (invert) m[y][x] = !m[y][x];
            }
        }
    }

    private static int penalty(boolean[][] m) {
        int n = m.length, score = 0;
        for (int pass = 0; pass < 2; pass++) {
            for (int a = 0; a < n; a++) {
                int run = 1;
                for (int b = 1; b < n; b++) {
                    boolean cur = pass == 0 ? m[a][b] : m[b][a];
                    boolean prev = pass == 0 ? m[a][b - 1] : m[b - 1][a];
                    if (cur == prev) {
                        run++;
                        if (run == 5) score += 3;
                        else if (run > 5) score += 1;
                    } else run = 1;
                }
            }
        }
        for (int y = 0; y < n - 1; y++) {
            for (int x = 0; x < n - 1; x++) {
                boolean c = m[y][x];
                if (c == m[y][x + 1] && c == m[y + 1][x] && c == m[y + 1][x + 1]) score += 3;
            }
        }
        boolean[] pat = {true, false, true, true, true, false, true};
        for (int pass = 0; pass < 2; pass++) {
            for (int a = 0; a < n; a++) {
                for (int b = 0; b <= n - 7; b++) {
                    boolean hit = true;
                    for (int k = 0; k < 7; k++) {
                        boolean v = pass == 0 ? m[a][b + k] : m[b + k][a];
                        if (v != pat[k]) { hit = false; break; }
                    }
                    if (!hit) continue;
                    boolean light4 = true, light4b = true;
                    for (int k = 1; k <= 4; k++) {
                        int before = b - k, after = b + 6 + k;
                        if (before >= 0) {
                            boolean v = pass == 0 ? m[a][before] : m[before][a];
                            if (v) light4 = false;
                        }
                        if (after < n) {
                            boolean v = pass == 0 ? m[a][after] : m[after][a];
                            if (v) light4b = false;
                        }
                    }
                    if (light4 || light4b) score += 40;
                }
            }
        }
        int dark = 0;
        for (boolean[] row : m) for (boolean v : row) if (v) dark++;
        int total = n * n;
        int k = (Math.abs(dark * 20 - total * 10) + total - 1) / total - 1;
        score += Math.max(0, k) * 10;
        return score;
    }
}
