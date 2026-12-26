package com.mora.digcam;

/** Resep DNA: seluruh panel jadi satu kode huruf besar dan angka (Crockford base32). */
final class RecipeCode {
    private static final String ABC = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";

    int seed, preset;
    BendState bend;
    BendLab lab;

    /** Sidik jari nama preset. */
    static int tag(String name) { return name.hashCode() & 0xFFFF; }

    private static int pc(float v) { return Math.round(Math.max(0, Math.min(1, v)) * 100); }

    private static int signed(float v) { return Math.round(Math.max(-1, Math.min(1, v)) * 100) + 100; }

    static String encode(BendState b, BendLab l, int seed, String preset) {
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        o.write(2);
        short2(o, tag(preset));
        short2(o, seed);
        o.write((b.engaged ? 1 : 0) | (b.locked ? 2 : 0) | (l.on ? 4 : 0));
        o.write(b.toggles);
        short2(o, b.dip);
        o.write(pc(b.garis)); o.write(pc(b.warna)); o.write(pc(b.leleh));
        o.write(Math.round(Math.max(20, Math.min(250, l.bpm))));
        for (BendLab.Lfo f : l.lfo) {
            o.write(f.shape | f.beat << 3 | (f.sync ? 64 : 0));
            short2(o, Math.round(f.rate * 1000));
            o.write(pc(f.depth));
            o.write(pc(f.phase));
        }
        int links = 0;
        for (int[] row : l.depth) for (int d : row) if (d != 0) links++;
        o.write(links);
        for (int s = 0; s < BendLab.NS; s++) for (int t = 0; t < BendLab.NT; t++) if (l.depth[s][t] != 0) {
            o.write(s * BendLab.NT + t);
            o.write(l.depth[s][t] + 100);
        }
        BendLab.Block[] chain = l.chain;
        o.write(chain.length);
        for (BendLab.Block k : chain) {
            o.write(k.type | (k.on ? 8 : 0) | (k.solo ? 16 : 0) | k.chan << 5);
            o.write(pc(k.depth));
        }
        o.write(signed(l.fbZoom)); o.write(signed(l.fbRotate)); o.write(pc(l.fbDecay));
        o.write(pc(l.base[8])); o.write(pc(l.base[10])); o.write(pc(l.base[11]));
        o.write(pc(l.padX)); o.write(pc(l.padY));
        int mask = 0;
        for (int i = 0; i < 4; i++) if (l.corner[i] != null) mask |= 1 << i;
        o.write(mask);
        for (float[] c : l.corner) if (c != null) for (float v : c) o.write(pc(v));
        for (int t = BendLab.MOSH; t < BendLab.NT; t++) o.write(pc(l.base[t]));
        o.write(pc(l.bloom)); o.write(pc(l.melt)); o.write(pc(l.sortLimit));
        o.write(l.sortDir | (l.sortDark ? 4 : 0));
        o.write(l.delayR); o.write(l.delayG); o.write(l.delayB);
        byte[] data = o.toByteArray();
        o.write(crc(data, data.length));
        return "MD" + base32(o.toByteArray());
    }

    /** null kalau kode salah ketik atau rusak. */
    static RecipeCode decode(String text) {
        StringBuilder clean = new StringBuilder();
        for (char c : text.toUpperCase(java.util.Locale.US).toCharArray()) {
            if (c == 'O') c = '0';
            if (c == 'I' || c == 'L') c = '1';
            if (ABC.indexOf(c) >= 0) clean.append(c);
        }
        // huruf M bagian dari abjad, D juga: dua huruf awal adalah penanda
        if (clean.length() < 10 || !clean.substring(0, 2).equals("MD")) return null;
        byte[] data = unbase32(clean.substring(2));
        if (data.length < 20 || (data[data.length - 1] & 255) != crc(data, data.length - 1)) return null;
        try {
            int[] at = {0};
            int ver = get(data, at);
            if (ver != 1 && ver != 2) return null;
            int columns = ver == 1 ? 12 : BendLab.NT;
            RecipeCode r = new RecipeCode();
            r.preset = get2(data, at);
            r.seed = get2(data, at);
            BendState b = new BendState();
            BendLab l = new BendLab();
            int flags = get(data, at);
            b.engaged = (flags & 1) != 0;
            b.locked = (flags & 2) != 0;
            l.on = (flags & 4) != 0;
            b.toggles = get(data, at) & 31;
            b.dip = get2(data, at) & 1023;
            b.garis = get(data, at) / 100f; b.warna = get(data, at) / 100f; b.leleh = get(data, at) / 100f;
            l.bpm = get(data, at);
            for (BendLab.Lfo f : l.lfo) {
                int x = get(data, at);
                f.shape = Math.min(4, x & 7);
                f.beat = Math.min(4, x >> 3 & 7);
                f.sync = (x & 64) != 0;
                f.rate = Math.max(.01f, Math.min(10, get2(data, at) / 1000f));
                f.depth = get(data, at) / 100f;
                f.phase = get(data, at) / 100f;
            }
            for (int n = get(data, at); n > 0; n--) {
                int cell = get(data, at), d = get(data, at) - 100;
                l.depth[cell / columns][cell % columns] = Math.max(-100, Math.min(100, d));
            }
            BendLab.Block[] chain = new BendLab.Block[get(data, at)];
            for (int i = 0; i < chain.length; i++) {
                int x = get(data, at);
                chain[i] = new BendLab.Block(x & 7);
                chain[i].on = (x & 8) != 0;
                chain[i].solo = (x & 16) != 0;
                chain[i].chan = Math.min(4, x >> 5);
                chain[i].depth = get(data, at) / 100f;
                if (chain[i].type >= BendLab.BLOCKS.length) return null;
            }
            l.chain = chain;
            l.fbZoom = (get(data, at) - 100) / 100f; l.fbRotate = (get(data, at) - 100) / 100f; l.fbDecay = get(data, at) / 100f;
            l.base[8] = get(data, at) / 100f; l.base[10] = get(data, at) / 100f; l.base[11] = get(data, at) / 100f;
            l.padX = get(data, at) / 100f; l.padY = get(data, at) / 100f;
            int mask = get(data, at);
            for (int i = 0; i < 4; i++) if ((mask & 1 << i) != 0) {
                l.corner[i] = new float[Morph.N];
                for (int k = 0; k < Morph.N; k++) l.corner[i][k] = get(data, at) / 100f;
            }
            if (ver == 2) {
                for (int t = BendLab.MOSH; t < BendLab.NT; t++) l.base[t] = get(data, at) / 100f;
                l.bloom = get(data, at) / 100f; l.melt = get(data, at) / 100f; l.sortLimit = get(data, at) / 100f;
                int x = get(data, at);
                l.sortDir = x & 3;
                l.sortDark = (x & 4) != 0;
                l.delayR = Math.min(12, get(data, at)); l.delayG = Math.min(12, get(data, at)); l.delayB = Math.min(12, get(data, at));
            }
            r.bend = b;
            r.lab = l;
            return r;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static void short2(java.io.ByteArrayOutputStream o, int v) {
        o.write(v >> 8 & 255);
        o.write(v & 255);
    }

    private static int get(byte[] d, int[] at) { return d[at[0]++] & 255; }

    private static int get2(byte[] d, int[] at) { return get(d, at) << 8 | get(d, at); }

    private static int crc(byte[] d, int n) {
        int c = 0x5A;
        for (int i = 0; i < n; i++) {
            c ^= d[i] & 255;
            for (int k = 0; k < 8; k++) c = (c & 128) != 0 ? (c << 1 ^ 0x07) & 255 : c << 1 & 255;
        }
        return c;
    }

    private static String base32(byte[] d) {
        StringBuilder s = new StringBuilder();
        int buf = 0, bits = 0;
        for (byte x : d) {
            buf = buf << 8 | (x & 255);
            bits += 8;
            while (bits >= 5) { bits -= 5; s.append(ABC.charAt(buf >> bits & 31)); }
        }
        if (bits > 0) s.append(ABC.charAt(buf << (5 - bits) & 31));
        return s.toString();
    }

    private static byte[] unbase32(String s) {
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        int buf = 0, bits = 0;
        for (int i = 0; i < s.length(); i++) {
            buf = (buf << 5 | ABC.indexOf(s.charAt(i))) & 0xFFFFF;
            bits += 5;
            if (bits >= 8) { bits -= 8; o.write(buf >> bits & 255); }
        }
        return o.toByteArray();
    }
}
