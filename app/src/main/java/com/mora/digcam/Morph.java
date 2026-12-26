package com.mora.digcam;

import java.util.ArrayList;
import java.util.Random;

/** XY Morph, Mutasi dan riwayat Undo. Tanpa kelas Android. */
final class Morph {
    static final int N = 16;

    /** Semua nilai yang bisa dicampur: 3 knob, 3 efek INPUT, 7 blok, 3 feedback. */
    static float[] get(BendState b, BendLab l) {
        float[] v = new float[N];
        v[0] = b.garis; v[1] = b.warna; v[2] = b.leleh;
        v[3] = l.base[8]; v[4] = l.base[10]; v[5] = l.base[11];
        boolean[] seen = new boolean[BendLab.BLOCKS.length];
        for (BendLab.Block k : l.chain) if (!seen[k.type]) { seen[k.type] = true; v[6 + k.type] = k.depth; }
        v[13] = (l.fbZoom + 1) / 2; v[14] = (l.fbRotate + 1) / 2; v[15] = l.fbDecay;
        return v;
    }

    static void set(BendState b, BendLab l, float[] v) {
        b.garis = v[0]; b.warna = v[1]; b.leleh = v[2];
        l.base[8] = v[3]; l.base[10] = v[4]; l.base[11] = v[5];
        boolean[] seen = new boolean[BendLab.BLOCKS.length];
        for (BendLab.Block k : l.chain) if (!seen[k.type]) { seen[k.type] = true; k.depth = v[6 + k.type]; }
        l.fbZoom = v[13] * 2 - 1; l.fbRotate = v[14] * 2 - 1; l.fbDecay = v[15];
    }

    static int filled(float[][] c) {
        int n = 0;
        for (float[] x : c) if (x != null) n++;
        return n;
    }

    /** Campur sudut A(kiri atas) B(kanan atas) C(kiri bawah) D(kanan bawah); null kalau belum 2 sudut terisi. */
    static float[] mix(float[][] c, float x, float y) {
        if (filled(c) < 2) return null;
        float[] w = {(1 - x) * (1 - y), x * (1 - y), (1 - x) * y, x * y};
        float sum = 0;
        for (int i = 0; i < 4; i++) if (c[i] == null) w[i] = 0; else sum += w[i];
        if (sum < 1e-4f) {
            // jari tepat di sudut kosong: pakai sudut terisi terdekat
            float best = 9;
            int at = 0;
            for (int i = 0; i < 4; i++) {
                float d = Math.abs(x - i % 2) + Math.abs(y - i / 2);
                if (c[i] != null && d < best) { best = d; at = i; }
            }
            w[at] = sum = 1;
        }
        float[] v = new float[N];
        for (int i = 0; i < 4; i++) if (c[i] != null) for (int k = 0; k < N; k++) v[k] += c[i][k] * w[i] / sum;
        return v;
    }

    /** Ubah sedikit dari keadaan sekarang; amount 0.01..1. */
    static void mutate(BendState b, BendLab l, float amount, Random r) {
        float[] v = get(b, l);
        for (int k = 0; k < N; k++) {
            boolean live = v[k] > 0 || k >= 13;
            // yang masih nol sesekali ikut dinyalakan
            if (!live && r.nextFloat() > amount * .35f) continue;
            v[k] = Math.max(0, Math.min(1, v[k] + (r.nextFloat() * 2 - 1) * amount * (live ? .5f : .9f)));
        }
        set(b, l, v);
        for (int s = 0; s < BendLab.NS; s++) for (int t = 0; t < BendLab.NT; t++)
            if (l.depth[s][t] != 0) {
                int d = l.depth[s][t] + Math.round((r.nextFloat() * 2 - 1) * amount * 50);
                l.depth[s][t] = d == 0 ? 1 : Math.max(-100, Math.min(100, d));
            }
        if (r.nextFloat() < amount * .6f)
            l.depth[r.nextBoolean() ? BendLab.LFO1 : BendLab.ACAK][r.nextInt(BendLab.NT)] = 20 + r.nextInt(60);
        for (BendLab.Lfo f : l.lfo) f.rate = (float) Math.max(.01, Math.min(10, f.rate * Math.pow(2, (r.nextFloat() * 2 - 1) * amount)));
        if (!b.locked && amount > .6f && r.nextFloat() < amount - .4f) b.dip ^= 1 << r.nextInt(10);
    }

    static final class History {
        private final ArrayList<String> list = new ArrayList<String>();
        private int at;

        void start(String now) {
            list.clear();
            list.add(now);
            at = 0;
        }

        void note(String now) {
            if (list.isEmpty()) { start(now); return; }
            if (list.get(at).equals(now)) return;
            while (list.size() > at + 1) list.remove(list.size() - 1);
            list.add(now);
            if (list.size() > 21) list.remove(0);
            at = list.size() - 1;
        }

        String undo() { return at > 0 ? list.get(--at) : null; }

        String redo() { return at + 1 < list.size() ? list.get(++at) : null; }
    }
}
