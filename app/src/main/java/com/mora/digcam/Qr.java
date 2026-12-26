package com.mora.digcam;

/** Pembuat QR: mode alfanumerik, koreksi level L, versi 1..20. */
final class Qr {
    private static final String SET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ $%*+-./:";
    private static final int[] ECC = {7, 10, 15, 20, 26, 18, 20, 24, 30, 18, 20, 24, 26, 30, 22, 24, 28, 30, 28, 28};
    private static final int[] BLOCKS = {1, 1, 1, 1, 1, 2, 2, 2, 2, 4, 4, 4, 4, 4, 6, 6, 6, 6, 7, 8};

    private final int n;
    private final boolean[][] dark, fixed;

    private Qr(int version) {
        n = version * 4 + 17;
        dark = new boolean[n][n];
        fixed = new boolean[n][n];
    }

    private static int raw(int v) {
        int r = (16 * v + 128) * v + 64;
        if (v >= 2) {
            int a = v / 7 + 2;
            r -= (25 * a - 10) * a - 55;
            if (v >= 7) r -= 36;
        }
        return r / 8;
    }

    /** Modul gelap [baris][kolom]; null kalau teks terlalu panjang atau berisi huruf di luar set. */
    static boolean[][] make(String text) {
        for (int v = 1; v <= 20; v++) {
            int data = raw(v) - ECC[v - 1] * BLOCKS[v - 1];
            int countBits = v < 10 ? 9 : 11;
            int need = 4 + countBits + text.length() / 2 * 11 + text.length() % 2 * 6;
            if (need > data * 8) continue;
            byte[] bytes = new byte[data];
            int[] at = {0};
            put(bytes, at, 2, 4);
            put(bytes, at, text.length(), countBits);
            for (int i = 0; i < text.length(); i += 2) {
                int a = SET.indexOf(text.charAt(i));
                if (a < 0) return null;
                if (i + 1 < text.length()) {
                    int b = SET.indexOf(text.charAt(i + 1));
                    if (b < 0) return null;
                    put(bytes, at, a * 45 + b, 11);
                } else put(bytes, at, a, 6);
            }
            at[0] += Math.min(4, data * 8 - at[0]);
            at[0] = (at[0] + 7) / 8 * 8;
            for (int pad = 0xEC; at[0] < data * 8; pad ^= 0xEC ^ 0x11) put(bytes, at, pad, 8);
            Qr q = new Qr(v);
            q.patterns(v);
            q.fill(q.interleave(bytes, v));
            return q.dark;
        }
        return null;
    }

    private static void put(byte[] d, int[] at, int value, int bits) {
        for (int i = bits - 1; i >= 0; i--, at[0]++)
            if ((value >> i & 1) != 0) d[at[0] >> 3] |= 128 >> (at[0] & 7);
    }

    private static int mul(int x, int y) {
        int z = 0;
        for (int i = 7; i >= 0; i--) {
            z = z << 1 ^ (z >>> 7) * 0x11D;
            z ^= (y >>> i & 1) * x;
        }
        return z & 255;
    }

    private byte[] interleave(byte[] data, int v) {
        int blocks = BLOCKS[v - 1], ecc = ECC[v - 1], total = raw(v);
        int shortCount = blocks - total % blocks, shortData = total / blocks - ecc;
        int[] gen = new int[ecc];
        gen[ecc - 1] = 1;
        int root = 1;
        for (int i = 0; i < ecc; i++) {
            for (int j = 0; j < ecc; j++) {
                gen[j] = mul(gen[j], root);
                if (j + 1 < ecc) gen[j] ^= gen[j + 1];
            }
            root = mul(root, 2);
        }
        byte[][] d = new byte[blocks][], e = new byte[blocks][];
        for (int b = 0, from = 0; b < blocks; b++) {
            int len = shortData + (b < shortCount ? 0 : 1);
            d[b] = java.util.Arrays.copyOfRange(data, from, from + len);
            from += len;
            int[] rem = new int[ecc];
            for (byte x : d[b]) {
                int f = (x & 255) ^ rem[0];
                System.arraycopy(rem, 1, rem, 0, ecc - 1);
                rem[ecc - 1] = 0;
                for (int i = 0; i < ecc; i++) rem[i] ^= mul(gen[i], f);
            }
            e[b] = new byte[ecc];
            for (int i = 0; i < ecc; i++) e[b][i] = (byte) rem[i];
        }
        byte[] out = new byte[total];
        int k = 0;
        for (int i = 0; i <= shortData; i++) for (int b = 0; b < blocks; b++) if (i < d[b].length) out[k++] = d[b][i];
        for (int i = 0; i < ecc; i++) for (int b = 0; b < blocks; b++) out[k++] = e[b][i];
        return out;
    }

    private void set(int x, int y, boolean on) {
        dark[y][x] = on;
        fixed[y][x] = true;
    }

    private void finder(int cx, int cy) {
        for (int y = -4; y <= 4; y++) for (int x = -4; x <= 4; x++) {
            int d = Math.max(Math.abs(x), Math.abs(y)), px = cx + x, py = cy + y;
            if (px >= 0 && px < n && py >= 0 && py < n) set(px, py, d != 2 && d != 4);
        }
    }

    private void patterns(int v) {
        for (int i = 0; i < n; i++) {
            set(6, i, i % 2 == 0);
            set(i, 6, i % 2 == 0);
        }
        finder(3, 3);
        finder(n - 4, 3);
        finder(3, n - 4);
        if (v > 1) {
            int count = v / 7 + 2;
            int step = (v * 4 + count * 2 + 1) / (count * 2 - 2) * 2;
            int[] pos = new int[count];
            pos[0] = 6;
            for (int i = count - 1, p = n - 7; i >= 1; i--, p -= step) pos[i] = p;
            for (int i = 0; i < count; i++) for (int j = 0; j < count; j++) {
                if (i == 0 && j == 0 || i == 0 && j == count - 1 || i == count - 1 && j == 0) continue;
                for (int y = -2; y <= 2; y++) for (int x = -2; x <= 2; x++)
                    set(pos[i] + x, pos[j] + y, Math.max(Math.abs(x), Math.abs(y)) != 1);
            }
        }
        // informasi format: level L, mask 0
        int data = 1 << 3, rem = data;
        for (int i = 0; i < 10; i++) rem = rem << 1 ^ (rem >>> 9) * 0x537;
        int bits = (data << 10 | rem) ^ 0x5412;
        for (int i = 0; i <= 5; i++) set(8, i, bit(bits, i));
        set(8, 7, bit(bits, 6));
        set(8, 8, bit(bits, 7));
        set(7, 8, bit(bits, 8));
        for (int i = 9; i < 15; i++) set(14 - i, 8, bit(bits, i));
        for (int i = 0; i < 8; i++) set(n - 1 - i, 8, bit(bits, i));
        for (int i = 8; i < 15; i++) set(8, n - 15 + i, bit(bits, i));
        set(8, n - 8, true);
        if (v >= 7) {
            int r = v;
            for (int i = 0; i < 12; i++) r = r << 1 ^ (r >>> 11) * 0x1F25;
            int word = v << 12 | r;
            for (int i = 0; i < 18; i++) {
                int a = n - 11 + i % 3, b = i / 3;
                set(a, b, bit(word, i));
                set(b, a, bit(word, i));
            }
        }
    }

    private static boolean bit(int v, int i) { return (v >>> i & 1) != 0; }

    private void fill(byte[] code) {
        int k = 0;
        for (int right = n - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int i = 0; i < n; i++)
                for (int j = 0; j < 2; j++) {
                    int x = right - j;
                    int y = ((right + 1) & 2) == 0 ? n - 1 - i : i;
                    if (fixed[y][x]) continue;
                    boolean on = false;
                    if (k < code.length * 8) {
                        on = bit(code[k >>> 3], 7 - (k & 7));
                        k++;
                    }
                    dark[y][x] = on ^ ((x + y) % 2 == 0);
                }
        }
    }
}
