package com.mora.digcam;

import java.util.Locale;
import java.util.Random;

/** Matriks modulasi BEND ADVANCE: 7 sumber x 12 tujuan, 2 LFO. Tanpa kelas Android. */
final class BendLab {
    static final int LFO1 = 0, LFO2 = 1, AUDIO = 2, ENV = 3, ACAK = 4, GERAK = 5, SENTUH = 6, NS = 7, NT = 19;
    static final String[] SOURCES = {"LFO1", "LFO2", "AUDIO", "ENV", "ACAK", "GERAK", "SENTUH"};
    static final String[] TARGETS = {"GARIS", "WARNA", "LELEH", "SEAM", "DRIP", "FALSE COLOR", "POSTERIZE", "STATIC",
            "EDGE DISSOLVE", "FEEDBACK", "ZOOM GLITCH", "RGB SHIFT",
            "DATA MOSH", "PIXEL SORT", "CRT LENGKUNG", "BARREL", "GELOMBANG V", "GELOMBANG H", "ROLLING SHUTTER"};
    static final int MOSH = 12, SORT = 13, CRT = 14, BARREL = 15, WAVEV = 16, WAVEH = 17, ROLL = 18;
    static final int[] COLORS = {0xFFFF7A1E, 0xFFFFC21E, 0xFF2D9CFF, 0xFF17C7B0, 0xFFB56CFF, 0xFF5BD23C, 0xFFFF4F8B};
    static final String[] SHAPES = {"SINE", "SQUARE", "SAW", "RANDOM", "S&H"};
    /** Panjang satu putaran LFO saat sync, dalam ketukan. */
    static final float[] BEATS = {4, 2, 1, .5f, .25f};
    static final String[] BEAT_NAMES = {"4 KETUK", "2 KETUK", "1 KETUK", "1/2", "1/4"};

    /** Blok di rantai ROUTING. */
    static final String[] BLOCKS = {"FALSE COLOR", "SEAM", "DRIP", "LELEH", "POSTERIZE", "STATIC", "FEEDBACK"};
    /** Tujuan matriks yang menggerakkan tiap blok. */
    static final int[] BLOCK_TARGET = {5, 3, 4, 2, 6, 7, 9};
    static final String[] CHANNELS = {"SEMUA", "R", "G", "B", "LUMA"};
    static final int FEEDBACK = 6;

    static final class Block {
        final int type;
        volatile boolean on = true, solo;
        volatile float depth;
        volatile int chan;
        Block(int type) { this.type = type; }
    }

    /** Urutan sinyal; diganti utuh (bukan diubah) supaya aman dibaca thread GL. */
    volatile Block[] chain = defaults();
    /** Feedback: zoom dan putar -1..1, decay 0..1. */
    volatile float fbZoom = .35f, fbRotate = .18f, fbDecay = .1f;
    volatile boolean freeze, clearBuffer;
    /** Datamosh, pixel sort, telat frame per kanal. */
    volatile float bloom = .4f, melt = .3f, sortLimit = .5f;
    volatile int sortDir = 1, delayR, delayG, delayB;
    volatile boolean sortDark;
    /** Sisa detik "Pukul Buffer". */
    volatile float hit;

    static final class Macro {
        String name;
        float value;
        /** Tiap baris: {tujuan, dari, sampai}. */
        final java.util.ArrayList<float[]> links = new java.util.ArrayList<float[]>();
        Macro(String n) { name = n; }
    }

    final Macro[] macros = defaultMacros();

    private static Macro[] defaultMacros() {
        Macro[] m = {new Macro("HANCUR"), new Macro("LUMER"), new Macro("WARNA"), new Macro("SINYAL")};
        int[][] to = {{7, 3, 9}, {4, 2, 12}, {5, 6, 11}, {10, 17, 18}};
        for (int i = 0; i < 4; i++) for (int t : to[i]) m[i].links.add(new float[]{t, 0, t == 9 ? .7f : .8f});
        return m;
    }

    void macro(int i, float v) {
        Macro m = macros[i];
        m.value = v;
        for (float[] l : m.links) dasar((int) l[0], l[1] + (l[2] - l[1]) * v);
    }

    /** Ada efek lanjutan di luar rantai routing. */
    boolean extra() { return delayR > 0 || delayG > 0 || delayB > 0 || hit > 0; }
    /** XY Morph: isi sudut A B C D (null = kosong) dan posisi titik. */
    final float[][] corner = new float[4][];
    float padX = .5f, padY = .5f;

    static Block[] defaults() {
        Block[] c = new Block[BLOCKS.length];
        for (int i = 0; i < c.length; i++) c[i] = new Block(i);
        return c;
    }

    int count(int type) {
        int n = 0;
        for (Block b : chain) if (b.type == type) n++;
        return n;
    }

    /** Geser blok ke posisi baru. */
    void move(int from, int to) {
        Block[] c = chain.clone();
        to = Math.max(0, Math.min(c.length - 1, to));
        Block b = c[from];
        if (to > from) System.arraycopy(c, from + 1, c, from, to - from);
        else System.arraycopy(c, to, c, to + 1, from - to);
        c[to] = b;
        chain = c;
    }

    /** Salin blok tepat di bawahnya, paling banyak 2 per jenis. */
    boolean duplicate(int at) {
        Block[] c = chain;
        if (count(c[at].type) >= 2) return false;
        Block[] n = new Block[c.length + 1];
        System.arraycopy(c, 0, n, 0, at + 1);
        System.arraycopy(c, at + 1, n, at + 2, c.length - at - 1);
        Block b = new Block(c[at].type);
        b.depth = c[at].depth;
        b.chan = c[at].chan;
        n[at + 1] = b;
        chain = n;
        return true;
    }

    void remove(int at) {
        Block[] c = chain;
        if (count(c[at].type) < 2) return;
        Block[] n = new Block[c.length - 1];
        System.arraycopy(c, 0, n, 0, at);
        System.arraycopy(c, at + 1, n, at, c.length - at - 1);
        chain = n;
    }

    private static int blockOf(int t) {
        if (t == 2) return -1;
        for (int i = 0; i < BLOCK_TARGET.length; i++) if (BLOCK_TARGET[i] == t) return i;
        return -1;
    }

    /** Nilai dasar tujuan: kedalaman blok pertama, atau base[] untuk efek di INPUT. */
    float dasar(int t) {
        int type = blockOf(t);
        if (type < 0) return base[t];
        for (Block b : chain) if (b.type == type) return b.depth;
        return 0;
    }

    void dasar(int t, float v) {
        int type = blockOf(t);
        if (type < 0) { base[t] = v; return; }
        for (Block b : chain) if (b.type == type) { b.depth = v; return; }
    }

    static final class Lfo {
        int shape, beat = 2;
        /** Hz, 0.01..10 */
        float rate = .5f, depth = 1, phase;
        boolean sync;
        private double pos;
        private long cycle = -1;
        private float from, to;

        private float wave(Random r, float bpm, float dt) {
            float hz = sync ? bpm / 60f / BEATS[beat] : rate;
            pos += hz * dt;
            double p = pos + phase;
            long n = (long) Math.floor(p);
            float f = (float) (p - n);
            if (n != cycle) {
                cycle = n;
                from = to;
                to = r.nextFloat();
            }
            float w;
            if (shape == 0) w = .5f + .5f * (float) Math.sin(f * 2 * Math.PI);
            else if (shape == 1) w = f < .5f ? 1 : 0;
            else if (shape == 2) w = f;
            else if (shape == 3) w = from + (to - from) * f * f * (3 - 2 * f);
            else w = to;
            return w * depth;
        }
    }

    volatile boolean on = true;
    final int[][] depth = new int[NS][NT];
    /** Nilai dasar tujuan 3..11 (GARIS/WARNA/LELEH memakai knob panel). */
    final float[] base = new float[NT];
    final Lfo[] lfo = {new Lfo(), new Lfo()};
    float bpm = 120;
    /** Masukan dari HP. */
    volatile float audio, tilt, touchX;
    private volatile boolean tapped;
    /** Nilai sumber terakhir 0..1 dan nilai tujuan terakhir. */
    final float[] source = new float[NS];
    final float[] out = new float[NT];
    private final Random random = new Random();
    private float env, lastAudio, randFrom, randTo, randPos = 1;
    private long lastTap;

    BendLab() {
        lfo[1].shape = 3;
        lfo[1].rate = 2;
    }

    /** Ketukan di preview memicu envelope. */
    void tap() { tapped = true; }

    void tempoTap(long ms) {
        long gap = ms - lastTap;
        lastTap = ms;
        if (gap > 200 && gap < 2000) bpm = bpm * .4f + 60000f / gap * .6f;
    }

    boolean connected(int t) {
        for (int s = 0; s < NS; s++) if (depth[s][t] != 0) return true;
        return false;
    }

    /** Ada sesuatu yang mengubah gambar. */
    boolean active() {
        if (!on) return false;
        for (int t = 0; t < NT; t++) if (connected(t) || base[t] > 0) return true;
        for (Block b : chain) if (b.on && b.depth > 0) return true;
        return extra();
    }

    boolean uses(int s) {
        if (!on) return false;
        for (int t = 0; t < NT; t++) if (depth[s][t] != 0) return true;
        return false;
    }

    /** Majukan sumber sebanyak dt detik. */
    synchronized void step(float dt) {
        dt = Math.max(0, Math.min(.2f, dt));
        if (hit > 0) hit = Math.max(0, hit - dt);
        source[LFO1] = lfo[0].wave(random, bpm, dt);
        source[LFO2] = lfo[1].wave(random, bpm, dt);
        float a = Math.max(0, Math.min(1, audio));
        source[AUDIO] = a;
        if (tapped || a - lastAudio > .12f) env = 1;
        tapped = false;
        lastAudio = a;
        env *= (float) Math.exp(-dt * 3.5);
        source[ENV] = env;
        randPos += dt * 2.5f;
        if (randPos >= 1) {
            randPos -= (float) Math.floor(randPos);
            randFrom = randTo;
            randTo = random.nextFloat();
        }
        source[ACAK] = randFrom + (randTo - randFrom) * randPos;
        source[GERAK] = Math.max(0, Math.min(1, tilt));
        source[SENTUH] = Math.max(0, Math.min(1, touchX));
    }

    /** Nilai dasar ditambah semua sumber yang terhubung, dibatasi 0..1. */
    float value(int t, float from) {
        float v = from;
        for (int s = 0; s < NS; s++) if (depth[s][t] != 0) v += depth[s][t] / 100f * source[s];
        v = Math.max(0, Math.min(1, v));
        out[t] = v;
        return v;
    }

    synchronized void clear() {
        for (int[] row : depth) java.util.Arrays.fill(row, 0);
        java.util.Arrays.fill(base, 0);
        java.util.Arrays.fill(out, 0);
        for (Block b : chain) b.depth = 0;
    }

    String save() {
        StringBuilder b = new StringBuilder("1;").append(on ? 1 : 0).append(';').append(Math.round(bpm)).append(';');
        for (int s = 0; s < NS; s++) for (int t = 0; t < NT; t++)
            if (depth[s][t] != 0) b.append(s).append('.').append(t).append('.').append(depth[s][t]).append(',');
        b.append(';');
        for (int t = 0; t < NT; t++) b.append(Math.round(base[t] * 100)).append(',');
        for (Lfo l : lfo) b.append(';').append(String.format(Locale.US, "%d,%d,%.3f,%.2f,%.2f,%d", l.shape, l.beat, l.rate, l.depth, l.phase, l.sync ? 1 : 0));
        b.append(';');
        for (Block k : chain) b.append(k.type).append(',').append(k.on ? 1 : 0).append(',').append(k.solo ? 1 : 0).append(',')
                .append(Math.round(k.depth * 100)).append(',').append(k.chan).append('|');
        b.append(';').append(Math.round(fbZoom * 100)).append(',').append(Math.round(fbRotate * 100)).append(',').append(Math.round(fbDecay * 100));
        b.append(';').append(Math.round(padX * 100)).append(',').append(Math.round(padY * 100));
        for (float[] c : corner) {
            b.append('/');
            if (c != null) for (float v : c) b.append(Math.round(v * 100)).append(',');
        }
        b.append(';').append(Math.round(bloom * 100)).append(',').append(Math.round(melt * 100)).append(',').append(Math.round(sortLimit * 100))
                .append(',').append(sortDir).append(',').append(sortDark ? 1 : 0).append(',').append(delayR).append(',').append(delayG).append(',').append(delayB);
        b.append(';');
        for (Macro m : macros) {
            b.append(m.name.replaceAll("[;/:,~\n\t]", " ")).append(':').append(Math.round(m.value * 100));
            for (float[] l : m.links) b.append(':').append((int) l[0]).append(',').append(Math.round(l[1] * 100)).append(',').append(Math.round(l[2] * 100));
            b.append('~');
        }
        return b.toString();
    }

    static BendLab load(String text) {
        BendLab x = new BendLab();
        try {
            String[] f = text.split(";", -1);
            x.on = f[1].equals("1");
            x.bpm = Integer.parseInt(f[2]);
            for (String link : f[3].split(",")) {
                if (link.length() == 0) continue;
                String[] p = link.split("\\.");
                x.depth[Integer.parseInt(p[0])][Integer.parseInt(p[1])] = Math.max(-100, Math.min(100, Integer.parseInt(p[2])));
            }
            String[] bases = f[4].split(",");
            for (int t = 0; t < NT && t < bases.length; t++) if (bases[t].length() > 0) x.base[t] = Integer.parseInt(bases[t]) / 100f;
            for (int i = 0; i < 2; i++) {
                String[] p = f[5 + i].split(",");
                Lfo l = x.lfo[i];
                l.shape = Integer.parseInt(p[0]);
                l.beat = Integer.parseInt(p[1]);
                l.rate = Float.parseFloat(p[2]);
                l.depth = Float.parseFloat(p[3]);
                l.phase = Float.parseFloat(p[4]);
                l.sync = p[5].equals("1");
            }
            if (f.length > 8) {
                String[] rows = f[7].split("\\|");
                Block[] c = new Block[rows.length];
                for (int i = 0; i < rows.length; i++) {
                    String[] p = rows[i].split(",");
                    c[i] = new Block(Math.max(0, Math.min(BLOCKS.length - 1, Integer.parseInt(p[0]))));
                    c[i].on = p[1].equals("1");
                    c[i].solo = p[2].equals("1");
                    c[i].depth = Integer.parseInt(p[3]) / 100f;
                    c[i].chan = Math.max(0, Math.min(4, Integer.parseInt(p[4])));
                }
                x.chain = c;
                String[] q = f[8].split(",");
                x.fbZoom = Integer.parseInt(q[0]) / 100f;
                x.fbRotate = Integer.parseInt(q[1]) / 100f;
                x.fbDecay = Integer.parseInt(q[2]) / 100f;
            }
            if (f.length > 9) {
                String[] parts = f[9].split("/", -1);
                String[] pad = parts[0].split(",");
                x.padX = Integer.parseInt(pad[0]) / 100f;
                x.padY = Integer.parseInt(pad[1]) / 100f;
                for (int i = 0; i < 4 && i + 1 < parts.length; i++) {
                    if (parts[i + 1].length() == 0) continue;
                    String[] p = parts[i + 1].split(",");
                    x.corner[i] = new float[Morph.N];
                    for (int k = 0; k < Morph.N; k++) x.corner[i][k] = Integer.parseInt(p[k]) / 100f;
                }
            }
            if (f.length > 11) {
                String[] p = f[10].split(",");
                x.bloom = Integer.parseInt(p[0]) / 100f;
                x.melt = Integer.parseInt(p[1]) / 100f;
                x.sortLimit = Integer.parseInt(p[2]) / 100f;
                x.sortDir = Integer.parseInt(p[3]) & 3;
                x.sortDark = p[4].equals("1");
                x.delayR = Math.min(12, Integer.parseInt(p[5]));
                x.delayG = Math.min(12, Integer.parseInt(p[6]));
                x.delayB = Math.min(12, Integer.parseInt(p[7]));
                String[] ms = f[11].split("~");
                for (int i = 0; i < 4 && i < ms.length; i++) {
                    String[] q = ms[i].split(":");
                    x.macros[i].name = q[0];
                    x.macros[i].value = Integer.parseInt(q[1]) / 100f;
                    x.macros[i].links.clear();
                    for (int k = 2; k < q.length; k++) {
                        String[] l = q[k].split(",");
                        x.macros[i].links.add(new float[]{Integer.parseInt(l[0]), Integer.parseInt(l[1]) / 100f, Integer.parseInt(l[2]) / 100f});
                    }
                }
            }
            // data 4.2: nilai dasar blok masih tersimpan di base[]
            for (int t = 0; t < NT; t++) if (blockOf(t) >= 0 && x.base[t] > 0) {
                x.dasar(t, x.base[t]);
                x.base[t] = 0;
            }
        } catch (RuntimeException e) {
            return new BendLab();
        }
        return x;
    }

    static final String[] PRESETS = {"Acid Rain", "CCTV Rusak", "Thermal Melt", "Datamosh Skate", "RGB Hantu", "Seam Belah",
            "Drip Neon", "Feedback Tunnel", "Audio Bassline", "Giroskop Mabuk", "Pixel Sort Sunset", "Bend Pelan Aman"};

    private void d(int t, float v) { dasar(t, v); }

    /** Preset Bend Lab bawaan. */
    static BendLab preset(int n) {
        BendLab l = new BendLab();
        switch (n) {
            case 0: l.d(4, .6f); l.d(5, .7f); l.d(11, .25f); l.depth[LFO1][11] = 30; break;
            case 1: l.d(7, .45f); l.d(17, .2f); l.d(18, .35f); l.d(14, .5f); l.depth[ACAK][0] = 60; l.depth[ACAK][10] = 35; break;
            case 2: l.d(5, .9f); l.d(2, .6f); l.d(6, .2f); l.depth[LFO1][2] = 30; break;
            case 3: l.d(12, .85f); l.bloom = .6f; l.d(11, .2f); l.depth[ENV][10] = 40; break;
            case 4: l.delayR = 6; l.delayB = 11; l.d(11, .35f); l.depth[GERAK][11] = 60; break;
            case 5: l.d(3, .3f); l.depth[LFO1][3] = 55; l.lfo[0].rate = .25f; l.d(11, .2f); break;
            case 6: l.d(4, .75f); l.d(5, .5f); l.depth[AUDIO][4] = 40; l.d(9, .3f); break;
            case 7: l.d(9, .85f); l.fbZoom = .8f; l.fbRotate = .3f; l.fbDecay = .05f; l.d(8, .35f); break;
            case 8: l.depth[AUDIO][4] = 90; l.depth[AUDIO][10] = 60; l.depth[ENV][7] = 50; l.depth[AUDIO][11] = 70; break;
            case 9: l.depth[GERAK][11] = 100; l.depth[GERAK][16] = 60; l.depth[GERAK][17] = 60; l.d(9, .35f); break;
            case 10: l.d(13, .8f); l.sortLimit = .55f; l.sortDir = 0; l.d(11, .12f); break;
            default: l.d(9, .25f); l.d(11, .12f); l.depth[LFO1][3] = 25; l.lfo[0].rate = .08f; l.d(14, .25f); break;
        }
        return l;
    }
}
