package com.mora.digcam;

import java.util.Locale;
import java.util.Random;

/** Resep circuit bend: 5 toggle, 3 knob, DIP 10 saklar. */
final class BendState {
    static final int S1 = 1, S2 = 2, S3 = 4, GELAP = 8, LELEH = 16;
    /** false = preset masih memakai pola aslinya. */
    boolean engaged, locked;
    int toggles, dip;
    float garis = .5f, warna = .5f, leleh = .5f;

    static boolean bendable(String preset) {
        return preset.startsWith("CIRCUIT") || preset.endsWith(" BENT") || preset.equals("AUDIO BEND") || preset.equals("PISTOL RIG");
    }

    boolean on(int bit) { return (toggles & bit) != 0; }

    /** Saklar DIP 1..10. */
    boolean sw(int n) { return (dip >> (n - 1) & 1) != 0; }

    String code() {
        char[] c = new char[10];
        for (int i = 0; i < 10; i++) c[i] = sw(i + 1) ? '1' : '0';
        return new String(c);
    }

    boolean setCode(String s) {
        if (s.length() != 10) return false;
        int d = 0;
        for (int i = 0; i < 10; i++) {
            char ch = s.charAt(i);
            if (ch != '0' && ch != '1') return false;
            if (ch == '1') d |= 1 << i;
        }
        dip = d;
        return true;
    }

    String save() {
        return String.format(Locale.US, "%d;%d;%s;%d;%d;%d;%d", engaged ? 1 : 0, toggles, code(),
                Math.round(garis * 100), Math.round(warna * 100), Math.round(leleh * 100), locked ? 1 : 0);
    }

    static BendState load(String s) {
        BendState b = new BendState();
        try {
            String[] f = s.split(";");
            b.engaged = f[0].equals("1");
            b.toggles = Integer.parseInt(f[1]) & 31;
            b.setCode(f[2]);
            b.garis = Integer.parseInt(f[3]) / 100f;
            b.warna = Integer.parseInt(f[4]) / 100f;
            b.leleh = Integer.parseInt(f[5]) / 100f;
            b.locked = f[6].equals("1");
        } catch (RuntimeException ignored) {
            return new BendState();
        }
        return b;
    }

    /** Acak dari nomor seed: seed sama = resep sama. */
    void shuffle(int seed) {
        Random r = new Random(seed * 7919L + 17);
        engaged = true;
        toggles = r.nextInt(32);
        // GELAP jarang, supaya hasil acak tidak sering hitam
        if (r.nextInt(5) > 0) toggles &= ~GELAP;
        garis = r.nextInt(101) / 100f;
        warna = r.nextInt(101) / 100f;
        leleh = r.nextInt(101) / 100f;
        if (!locked) {
            int d = 0, n = 1 + r.nextInt(4);
            for (int i = 0; i < n; i++) d |= 1 << r.nextInt(10);
            dip = d;
        }
    }

    void reset() {
        engaged = true;
        toggles = 0;
        garis = warna = leleh = .5f;
        if (!locked) dip = 0;
    }

    /** Parameter shader: 16 nilai utama, lalu DIP 9 dan 10. */
    float[] params() {
        float[] x = {on(S1) ? 1 : 0, garis, on(S2) ? 1 : 0, warna, on(GELAP) ? 1 : 0, on(LELEH) ? 1 : 0, leleh, on(S3) ? 1 : 0,
                sw(1) ? 1 : 0, sw(2) ? 1 : 0, sw(3) ? 1 : 0, sw(4) ? 1 : 0, sw(5) ? 1 : 0, sw(6) ? 1 : 0, sw(7) ? 1 : 0, sw(8) ? 1 : 0,
                sw(9) ? 1 : 0, sw(10) ? 1 : 0};
        return x;
    }
}
