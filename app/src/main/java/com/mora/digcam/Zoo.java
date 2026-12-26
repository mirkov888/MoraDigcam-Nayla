package com.mora.digcam;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import java.util.Random;

/**
 * Animal Easter Eggs: 13 hewan digambar prosedural. Koordinat gambar: lebar badan sekitar 100 satuan,
 * titik (0,0) di kaki/bawah hewan, menghadap ke kanan.
 */
final class Zoo {
    static final String[] NAMES = {"Merpati CCTV", "Kucing CCTV", "Anjing Jaga", "Ayam Pagi", "Bebek Karet", "Burung Hantu",
            "Ikan Koi", "Kupu-Kupu", "Cicak Dinding", "Rakun Sampah", "Capybara", "Axolotl", "Katak Hujan"};
    static final int PIGEON = 0, CAT = 1, DOG = 2, HEN = 3, DUCK = 4, OWL = 5, KOI = 6, FLY = 7, GECKO = 8,
            RACCOON = 9, CAPY = 10, AXOLOTL = 11, FROG = 12;
    static final int COUNT = 13;
    static final String[] FREQ = {"JARANG", "SEDANG", "SERING", "SELALU"};
    static final String[] SIZE = {"KECIL", "SEDANG", "BESAR"};
    private static final float[] SCALE = {.75f, 1f, 1.3f};

    // ---------------- pengaturan
    boolean on = true, sound, record = true;
    int freq, size = 1, enabled = (1 << COUNT) - 1;

    // ---------------- hewan yang sedang tampil
    int animal = -1;
    private long born, life, nextAt, poked = -1;
    private int side;
    private float spot;
    private int last = -1;
    private final Random rnd = new Random();

    private boolean has(int i) { return (enabled & 1 << i) != 0; }

    /** Peluang tiap hewan: naik pada preset dan jam yang cocok. */
    static float weight(int i, String preset, int hour) {
        boolean night = hour >= 18 || hour < 6, nv = preset.contains("NIGHT") || preset.contains("NV ");
        boolean cctv = preset.startsWith("CCTV");
        float w = 1;
        if (i == CAPY) w = .3f;
        if (i == OWL) w = (nv ? 6 : night ? 2.5f : .4f);
        if ((i == CAT || i == PIGEON) && cctv) w *= 5;
        if (i == HEN) w = hour >= 5 && hour < 10 ? 3 : .6f;
        if ((i == KOI || i == AXOLOTL || i == DUCK) && (preset.contains("PINK") || preset.contains("PASTEL") || preset.contains("SUMMER") || preset.contains("INSTA"))) w *= 4;
        if (i == FROG && (night || preset.contains("HUJAN") || preset.contains("NIGHT"))) w *= 2.5f;
        return w;
    }

    private long gap() {
        int[][] g = {{45000, 100000}, {20000, 45000}, {8000, 18000}, {0, 1}};
        return g[freq][0] + rnd.nextInt(g[freq][1] - g[freq][0]);
    }

    void reset() { animal = -1; nextAt = 0; }

    /** Majukan waktu; mengembalikan true bila ada yang perlu digambar. */
    boolean step(long now, String preset, int hour) {
        if (!on) { animal = -1; return false; }
        if (animal >= 0 && (now - born > life || !has(animal))) {
            animal = -1;
            nextAt = now + gap();
        }
        if (animal < 0) {
            if (nextAt == 0) nextAt = now + (freq == 3 ? 0 : 4000 + rnd.nextInt(5000));
            if (now < nextAt) return false;
            float[] w = new float[COUNT];
            float sum = 0;
            for (int i = 0; i < COUNT; i++) {
                // preset merpati sudah punya merpatinya sendiri
                if (!has(i) || i == PIGEON && preset.equals("CCTV PIGEON")) continue;
                w[i] = weight(i, preset, hour) * (i == last ? .2f : 1);
                sum += w[i];
            }
            if (sum <= 0) return false;
            float at = rnd.nextFloat() * sum;
            int pick = 0;
            while (pick < COUNT - 1 && (w[pick] == 0 || at >= w[pick])) at -= w[pick++];
            spawn(pick, now);
        }
        return true;
    }

    private void spawn(int i, long now) {
        animal = last = i;
        born = now;
        life = 3500 + rnd.nextInt(4500);
        poked = -1;
        side = rnd.nextBoolean() ? 1 : -1;
        spot = rnd.nextFloat();
    }

    /** Tombol "Panggil Hewan Sekarang": hewan aktif bergantian. */
    int call(long now) {
        for (int k = 1; k <= COUNT; k++) {
            int i = (Math.max(last, -1) + k) % COUNT;
            if (has(i)) { spawn(i, now); life = 8000; return i; }
        }
        return -1;
    }

    /** Posisi saat ini: {x, y} dalam 0..1 lebar/tinggi bingkai, lalu lebar hewan dalam fraksi lebar. */
    float[] pose(long now, float aspect) {
        float t = (now - born) / 1000f, total = life / 1000f;
        float in = Math.min(1, t / .7f), out = Math.min(1, (total - t) / .7f);
        float show = Math.max(0, Math.min(in, out));
        show = show * show * (3 - 2 * show);
        float w = .30f * SCALE[size];
        float x = side < 0 ? .06f + w / 2 + .06f * spot : .94f - w / 2 - .06f * spot;
        float y = .985f;
        float hide = (1 - show) * w * aspect * 1.6f;
        switch (animal) {
            case CAPY: w *= 1.2f; y = .99f + hide; break;
            case CAT: w *= 1.25f; y = .995f + hide; break;
            case OWL: w *= .9f; y = .09f + w * aspect * .95f - (1 - show) * .6f; break;
            case HEN: { // lewat bawah sambil mematuk
                float k = t / total;
                x = side > 0 ? -.2f + 1.4f * k : 1.2f - 1.4f * k;
                w *= .85f;
                break; }
            case DUCK: y = .97f + (float) Math.sin(t * 2.4) * .006f + hide; w *= .8f; break;
            case KOI: x = side > 0 ? -.3f + 1.6f * t / total : 1.3f - 1.6f * t / total; y = .93f; w *= 1.3f; break;
            case FLY: {
                float k = t / total;
                x = side > 0 ? -.15f + 1.3f * k : 1.15f - 1.3f * k;
                y = .42f + .30f * spot + (float) (Math.sin(t * 3.1) * .07 + Math.sin(t * 7.3) * .02);
                w *= .45f;
                break; }
            case GECKO: { // merayap di tepi, berhenti, lalu kabur bila diketuk
                x = side < 0 ? .055f : .945f;
                float walk = Math.min(t, 1.6f) + Math.max(0, t - total * .65f);
                y = .80f - walk * .10f - .25f * spot + (1 - show) * .3f;
                if (poked >= 0) y -= (now - poked) / 1000f * .9f;
                w *= .42f;
                break; }
            case AXOLOTL: x += (float) Math.sin(t * .8) * .10f; y = .86f + (float) Math.sin(t * 1.7) * .025f + hide; w *= .9f; break;
            case RACCOON: y = 1.0f + hide * 1.1f; break;
            default: y += hide;
        }
        if (poked >= 0 && now - poked < 900 && (animal == DUCK || animal == DOG || animal == HEN || animal == PIGEON || animal == FROG))
            y -= (float) Math.abs(Math.sin((now - poked) / 900f * Math.PI * 2)) * .045f;
        return new float[]{x, y, w};
    }

    /** Ketuk di (u,v) 0..1 bingkai; mengembalikan nomor hewan yang kena atau -1. */
    int poke(float u, float v, long now, float aspect) {
        if (animal < 0) return -1;
        float[] p = pose(now, aspect);
        float hw = Math.max(p[2] * .6f, .08f), h = p[2] * aspect;
        float top = p[1] - h * 1.15f, bottom = p[1] + h * .15f;
        if (animal == GECKO) { top = p[1] - h * 2.2f; bottom = p[1] + h * 1.2f; }
        if (Math.abs(u - p[0]) > hw || v < top || v > bottom) return -1;
        poked = now;
        life = Math.max(life, now - born + 1800);
        return animal;
    }

    private Bitmap bmp;
    private Canvas canvas;

    /** Lapisan transparan seukuran bingkai (lebar 360, sengaja sedikit lembut). */
    Bitmap frame(long now, float aspect, boolean night) {
        int w = 360, h = Math.round(360 / aspect);
        if (bmp == null || bmp.getWidth() != w || bmp.getHeight() != h) {
            bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            canvas = new Canvas(bmp);
        }
        bmp.eraseColor(0);
        if (animal >= 0) {
            float[] p = pose(now, aspect);
            canvas.save();
            canvas.translate(p[0] * w, p[1] * h);
            float s = p[2] * w / 100f;
            boolean flip = animal == GECKO ? false : side > 0 && animal != HEN && animal != KOI && animal != FLY
                    || side < 0 && (animal == HEN || animal == KOI || animal == FLY);
            canvas.scale(flip ? -s : s, s);
            draw(canvas, animal, (now - born) / 1000f, poked < 0 ? -1 : (now - poked) / 1000f, night);
            canvas.restore();
        }
        return bmp;
    }

    // ------------------------------------------------------------------ gambar

    private static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF R = new RectF();

    private static void fill(int c) { P.setStyle(Paint.Style.FILL); P.setColor(c); }
    private static void stroke(int c, float w) { P.setStyle(Paint.Style.STROKE); P.setStrokeWidth(w); P.setStrokeCap(Paint.Cap.ROUND); P.setColor(c); }
    private static void oval(Canvas c, float x, float y, float rx, float ry, int color) {
        fill(color);
        R.set(x - rx, y - ry, x + rx, y + ry);
        c.drawOval(R, P);
    }
    private static void line(Canvas c, float x1, float y1, float x2, float y2, int color, float w) { stroke(color, w); c.drawLine(x1, y1, x2, y2, P); }
    private static void tri(Canvas c, float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        Path t = new Path();
        t.moveTo(x1, y1); t.lineTo(x2, y2); t.lineTo(x3, y3); t.close();
        fill(color);
        c.drawPath(t, P);
    }
    private static void curve(Canvas c, float x1, float y1, float cx, float cy, float x2, float y2, int color, float w) {
        Path t = new Path();
        t.moveTo(x1, y1); t.quadTo(cx, cy, x2, y2);
        stroke(color, w);
        c.drawPath(t, P);
    }
    /** Mata bulat; open 0..1 untuk berkedip. */
    private static void eye(Canvas c, float x, float y, float r, int iris, float open, boolean glow) {
        if (open < .3f) { line(c, x - r, y, x + r, y, 0xFF1A1414, r * .45f); return; }
        if (glow) oval(c, x, y, r * 2.1f, r * 2.1f * open, iris & 0x55FFFFFF);
        oval(c, x, y, r, r * open, iris);
        oval(c, x, y, r * .5f, r * .62f * open, 0xFF151010);
        oval(c, x - r * .25f, y - r * .3f, r * .22f, r * .22f, 0xFFFFFFFF);
    }

    private static float sin(double a) { return (float) Math.sin(a); }

    static void draw(Canvas c, int a, float t, float poke, boolean night) {
        float blink = t % 3.7f < .16f || poke >= 0 && poke < .8f && (a == CAT || a == CAPY) ? 0 : 1;
        switch (a) {
            case PIGEON: {
                oval(c, -34, -14, 34, 9, 0xFF2F3038);
                oval(c, 0, -34, 40, 28, 0xFF55576A);
                oval(c, -8, -38, 22, 12, 0xFF8A8C9A);
                oval(c, 25, -54, 13, 23, 0xFF2D4E40);
                oval(c, 30, -73, 14, 14, 0xFF53556A);
                tri(c, 40, -74, 55, -68, 40, -67, 0xFF8C6633);
                eye(c, 34, -76, 3.6f, 0xFFF27310, blink, false);
                line(c, -4, -9, -6, 0, 0xFFC76B6B, 3); line(c, 10, -9, 12, 0, 0xFFC76B6B, 3);
                break; }
            case CAT: {
                float tail = sin(t * 1.6) * 14;
                curve(c, -30, -14, -70, -20, -58 + tail * .4f, -62 + tail, 0xFFE0832A, 13);
                oval(c, 0, -24, 38, 30, 0xFFEC9234);
                oval(c, 2, -14, 20, 18, 0xFFFFE2BC);
                for (int i = 0; i < 3; i++) curve(c, -32 + i * 9, -44 + i * 3, -24 + i * 9, -38, -24 + i * 8, -30, 0xFFB95F14, 4);
                tri(c, -22, -78, -18, -106, 0, -88, 0xFFEC9234); tri(c, 26, -78, 24, -106, 6, -88, 0xFFEC9234);
                tri(c, -17, -83, -15, -98, -5, -87, 0xFFF4A7A0); tri(c, 21, -83, 20, -98, 10, -87, 0xFFF4A7A0);
                oval(c, 2, -68, 30, 25, 0xFFF09A3C);
                oval(c, 3, -58, 15, 11, 0xFFFFEBD0);
                eye(c, -10, -72, 6.5f, 0xFFB7D94A, blink, night);
                eye(c, 15, -72, 6.5f, 0xFFB7D94A, blink, night);
                tri(c, -1, -63, 7, -63, 3, -58, 0xFFD96B72);
                boolean yawn = t % 6f > 4.6f && t % 6f < 5.6f || poke >= 0 && poke < 1;
                if (yawn) { oval(c, 3, -51, 6, 7, 0xFF5A1E22); oval(c, 3, -48, 4, 3, 0xFFE8838B); }
                else curve(c, -3, -54, 3, -50, 9, -54, 0xFF7A3A18, 1.8f);
                for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 2; i++) line(c, 3 + s * 12, -59 + i * 4, 3 + s * 38, -63 + i * 9, 0xCCFFF6E8, 1.3f);
                oval(c, -16, -2, 11, 6, 0xFFFFE2BC); oval(c, 20, -2, 11, 6, 0xFFFFE2BC);
                break; }
            case DOG: {
                curve(c, -32, -12, -54, -14, -52, -36 + sin(t * 9) * 7, 0xFF8A552D, 9);
                oval(c, -6, -26, 32, 30, 0xFF9C6234);
                oval(c, 8, -16, 17, 20, 0xFFD9B183);
                line(c, 0, -20, -2, -3, 0xFF9C6234, 10); line(c, 18, -20, 19, -3, 0xFF9C6234, 10);
                oval(c, 0, -2, 9, 5, 0xFFD9B183); oval(c, 21, -2, 9, 5, 0xFFD9B183);
                oval(c, 8, -64, 26, 24, 0xFFA96B39);
                float ear = sin(t * 3.3) * 3;
                oval(c, -19, -66 + ear, 9, 21, 0xFF6E3F1F); oval(c, 33, -66 - ear, 9, 21, 0xFF6E3F1F);
                oval(c, 14, -54, 18, 13, 0xFFE2BE92);
                eye(c, 0, -71, 5, 0xFF5A3318, blink, night);
                eye(c, 19, -71, 5, 0xFF5A3318, blink, night);
                oval(c, 20, -59, 7, 5, 0xFF221A16);
                boolean bark = poke >= 0 && poke < .9f || t % 5f > 4.4f;
                if (bark) oval(c, 16, -45, 8, 8, 0xFF4A1A1C);
                oval(c, 17, -43 + sin(t * 8) * 1.5f, 5, bark ? 6 : 9, 0xFFEE7A8A);
                if (bark) for (int i = -1; i <= 1; i++) line(c, 40, -52 + i * 9, 50, -52 + i * 13, 0xDDFFFFFF, 2.4f);
                break; }
            case HEN: {
                float peck = Math.max(0, sin(t * 4.2)) * (t % 2.4f < 1.2f ? 1 : 0);
                line(c, -6, -18, -8 + sin(t * 9) * 6, 0, 0xFFE5A01E, 3.5f); line(c, 10, -18, 12 - sin(t * 9) * 6, 0, 0xFFE5A01E, 3.5f);
                tri(c, -24, -44, -52, -70, -46, -30, 0xFFE9E7E0); tri(c, -24, -40, -56, -52, -40, -24, 0xFFF4F2EC);
                oval(c, -2, -34, 32, 23, 0xFFFAF8F2);
                oval(c, -8, -34, 19, 12, 0xFFE9E6DC);
                c.save();
                c.translate(18, -40);
                c.rotate(peck * 70);
                oval(c, 8, -14, 9, 18, 0xFFFAF8F2);
                for (int i = 0; i < 3; i++) oval(c, 6 + i * 6, -40 - (i == 1 ? 3 : 0), 4.5f, 6, 0xFFD8291E);
                oval(c, 12, -29, 13, 12, 0xFFFDFBF6);
                tri(c, 22, -32, 37, -27, 22, -23, 0xFFF0AA20);
                oval(c, 22, -19, 4, 7, 0xFFD8291E);
                eye(c, 15, -31, 3.2f, 0xFF3A2010, blink, false);
                c.restore();
                break; }
            case DUCK: {
                for (int i = 0; i < 2; i++) {
                    float k = (t * .7f + i * .5f) % 1;
                    stroke((int) (170 * (1 - k)) << 24 | 0xBFE6FF, 2.2f);
                    R.set(-42 - k * 26, -12 - k * 8, 42 + k * 26, 6 + k * 8);
                    c.drawOval(R, P);
                }
                c.save();
                c.rotate(sin(t * 2.4) * 5);
                tri(c, -28, -34, -54, -46, -38, -16, 0xFFF6C50E);
                oval(c, -2, -22, 36, 22, 0xFFFFD816);
                oval(c, -10, -24, 18, 11, 0xFFF2BC0A);
                oval(c, 18, -52, 20, 20, 0xFFFFDE2E);
                oval(c, 40, -47, 14, 6, 0xFFF77B16); oval(c, 38, -42, 10, 4, 0xFFDE5F0B);
                eye(c, 24, -57, 4.2f, 0xFF3A2A14, blink, false);
                oval(c, 10, -62, 7, 4, 0x88FFFFFF);
                if (poke >= 0 && poke < .8f) for (int i = -1; i <= 1; i++) line(c, 50, -64 + i * 9, 60, -68 + i * 13, 0xDDFFFFFF, 2.4f);
                c.restore();
                break; }
            case OWL: {
                line(c, -66, 2, 62, -4, 0xFF4E3522, 9); line(c, 30, -3, 54, -18, 0xFF4E3522, 4.5f);
                oval(c, 48, -20, 9, 5, 0xFF4C7A35);
                oval(c, 0, -34, 27, 34, 0xFF7A5836);
                oval(c, 0, -27, 17, 24, 0xFFD6BE93);
                for (int i = 0; i < 9; i++) curve(c, -12 + i % 3 * 9, -40 + i / 3 * 11, -9 + i % 3 * 9, -34 + i / 3 * 11, -6 + i % 3 * 9, -40 + i / 3 * 11, 0xFF9A7A52, 1.8f);
                oval(c, -24, -30, 8, 24, 0xFF5E4128); oval(c, 24, -30, 8, 24, 0xFF5E4128);
                float turn = sin(t * .9) * 9;
                tri(c, -26 + turn * .4f, -76, -25 + turn * .4f, -101, -7 + turn * .4f, -87, 0xFF6E4C2E);
                tri(c, 26 + turn * .4f, -76, 25 + turn * .4f, -101, 7 + turn * .4f, -87, 0xFF6E4C2E);
                oval(c, turn * .4f, -71, 28, 23, 0xFF8A6540);
                oval(c, -10 + turn, -72, 12, 12, 0xFFE9D6AE); oval(c, 10 + turn, -72, 12, 12, 0xFFE9D6AE);
                eye(c, -10 + turn, -72, 8, night ? 0xFFEFFF6A : 0xFFF5A623, blink, night);
                eye(c, 10 + turn, -72, 8, night ? 0xFFEFFF6A : 0xFFF5A623, blink, night);
                tri(c, turn - 4, -65, turn + 4, -65, turn, -55, 0xFFD29220);
                line(c, -12, -2, -8, 3, 0xFFD29220, 3); line(c, 8, -3, 12, 2, 0xFFD29220, 3);
                break; }
            case KOI: {
                for (int i = 0; i < 3; i++) {
                    c.save();
                    c.translate(-42 + i * 46, -18 - (i == 1 ? 30 : i * 4) + sin(t * 1.7 + i * 2) * 5);
                    if (poke >= 0 && poke < 1.2f) c.rotate(poke * 300);
                    float wag = sin(t * 6 + i * 2.1) * 6;
                    float k = i == 1 ? .8f : 1;
                    c.scale(k, k);
                    tri(c, -18, 0, -36, -10 + wag, -34, 10 + wag, 0xC8FF8A2A);
                    oval(c, 0, 0, 24, 9.5f, 0xE6FFF6EC);
                    oval(c, -6, -2, 9, 6, 0xEEF2661A); oval(c, 12, 1, 7, 5.5f, 0xEEF2661A);
                    if (i == 2) oval(c, -14, 3, 5, 3, 0xEE2A2020);
                    oval(c, 2, 9, 7, 3.5f, 0x99FFC48A); oval(c, 2, -9, 7, 3.5f, 0x99FFC48A);
                    oval(c, 17, -3, 2.2f, 2.2f, 0xFF151010);
                    c.restore();
                }
                for (int i = 0; i < 5; i++) {
                    float k = (t * .45f + i * .21f) % 1;
                    stroke((int) (190 * (1 - k)) << 24 | 0xE8F8FF, 1.6f);
                    c.drawCircle(-50 + i * 27, -30 - k * 40, 2 + i % 3, P);
                }
                for (int i = 0; i < 2; i++) curve(c, -70, -4 - i * 46, 0, -14 - i * 46 + sin(t * 2 + i) * 6, 70, -4 - i * 46, 0x55CDEEFF, 1.6f);
                break; }
            case FLY: {
                float flap = .25f + .75f * Math.abs(sin(t * (poke >= 0 && poke < 1 ? 24 : 11)));
                for (int s = -1; s <= 1; s += 2) {
                    c.save();
                    c.scale(s * flap, 1);
                    oval(c, 30, -62, 30, 24, 0xFF3B1C62); oval(c, 29, -61, 24, 19, 0xFF9B4DE0); oval(c, 34, -64, 12, 10, 0xFFFF9A2E);
                    oval(c, 23, -26, 21, 19, 0xFF3B1C62); oval(c, 22, -27, 16, 14, 0xFFFF8A1E); oval(c, 25, -23, 7, 6, 0xFFC77BFF);
                    oval(c, 48, -68, 3, 3, 0xFFFFFFFF); oval(c, 46, -54, 2.4f, 2.4f, 0xFFFFFFFF);
                    c.restore();
                }
                oval(c, 0, -46, 4.5f, 26, 0xFF241430);
                oval(c, 0, -73, 7, 7, 0xFF241430);
                curve(c, -3, -78, -10, -92, -18, -92, 0xFF241430, 2); curve(c, 3, -78, 10, -92, 18, -92, 0xFF241430, 2);
                break; }
            case GECKO: {
                int body = 0xFFB9A170, dark = 0xFF8C754A;
                float w = sin(t * 7) * (poke >= 0 || t < 1.6f ? 1 : .15f);
                curve(c, 0, 40, -30 * sin(t * 2.6), 90, 22 * sin(t * 2.6), 130, dark, 11);
                for (int s = -1; s <= 1; s += 2) {
                    float lift = s * w * 14;
                    line(c, 0, -28, s * 34, -40 + lift, dark, 9); line(c, 0, 26, s * 34, 40 - lift, dark, 9);
                    for (int i = -1; i <= 1; i++) {
                        oval(c, s * 34 + i * 8, -47 + lift + Math.abs(i) * 4, 4.5f, 4.5f, body);
                        oval(c, s * 34 + i * 8, 47 - lift - Math.abs(i) * 4, 4.5f, 4.5f, body);
                    }
                }
                oval(c, 0, 0, 20, 46, body);
                for (int i = 0; i < 6; i++) oval(c, (i % 2 * 2 - 1) * 6, -26 + i * 11, 3.5f, 4, dark);
                oval(c, 0, -60, 21, 24, body);
                eye(c, -14, -66, 7, 0xFFE0C23C, blink, night);
                eye(c, 14, -66, 7, 0xFFE0C23C, blink, night);
                break; }
            case RACCOON: {
                float peek = poke >= 0 && poke < 1 ? 1 : .5f + .5f * sin(t * 1.5);
                float y = -18 * peek;
                curve(c, 30, -20, 68, -18, 58, -60, 0xFF77716E, 14);
                for (int i = 0; i < 3; i++) oval(c, 57 + i * 2 - (i == 0 ? 3 : 0), -28 - i * 12, 7, 3.5f, 0xFF2E2A2A);
                tri(c, -30, y - 70, -34, y - 100, -8, y - 84, 0xFF77716E); tri(c, 30, y - 70, 34, y - 100, 8, y - 84, 0xFF77716E);
                oval(c, 0, y - 62, 34, 28, 0xFF9A9490);
                oval(c, -14, y - 66, 15, 11, 0xFF2E2A2A); oval(c, 14, y - 66, 15, 11, 0xFF2E2A2A);
                oval(c, 0, y - 50, 14, 11, 0xFFEDE8E0);
                eye(c, -13, y - 66, 5.5f, night ? 0xFFE8FF8A : 0xFF6A4A30, blink, night);
                eye(c, 13, y - 66, 5.5f, night ? 0xFFE8FF8A : 0xFF6A4A30, blink, night);
                oval(c, 0, y - 53, 5, 3.8f, 0xFF1E1818);
                // tong sampah di depan
                Path can = new Path();
                can.moveTo(-34, -42); can.lineTo(34, -42); can.lineTo(27, 6); can.lineTo(-27, 6); can.close();
                fill(0xFF6F8089); c.drawPath(can, P);
                for (int i = -2; i <= 2; i++) line(c, i * 12, -36, i * 10, 0, 0xFF55646C, 3);
                oval(c, 0, -43, 38, 7, 0xFF93A4AD);
                oval(c, -24, -46, 8, 6, 0xFF2E2A2A); oval(c, 24, -46, 8, 6, 0xFF2E2A2A);
                break; }
            case CAPY: {
                boolean slow = t % 6f > 5.2f || poke >= 0 && poke < 1;
                oval(c, -12, -26, 46, 30, 0xFF9A7048);
                oval(c, -26, -22, 24, 24, 0xFF8C643F);
                Path head = new Path();
                head.moveTo(2, -50); head.quadTo(8, -78, 34, -74); head.quadTo(58, -70, 56, -46);
                head.quadTo(54, -26, 28, -28); head.quadTo(6, -30, 2, -50); head.close();
                fill(0xFFAB7F54); c.drawPath(head, P);
                oval(c, 8, -74, 6, 8, 0xFF7A5434); oval(c, 22, -77, 6, 8, 0xFF7A5434);
                oval(c, 46, -44, 12, 14, 0xFF7E593A);
                oval(c, 49, -51, 2.6f, 2, 0xFF2E1D12);
                curve(c, 40, -35, 47, -32, 54, -37, 0xFF4A3020, 2);
                eye(c, 27, -60, 4, 0xFF4A2A16, slow ? 0 : 1, false);
                oval(c, 17, -87, 11, 10, 0xFFFF9A1E);
                oval(c, 14, -90, 3, 2.4f, 0xFFFFC46A);
                oval(c, 22, -97, 6, 3, 0xFF4C8A32);
                oval(c, 8, -2, 11, 5, 0xFF6E4B30); oval(c, 30, -2, 11, 5, 0xFF6E4B30);
                break; }
            case AXOLOTL: {
                float wig = sin(t * 3) * 4;
                c.save();
                c.translate(0, sin(t * 2) * 2);
                curve(c, -8, -26, -40, -18 + wig, -62, -34 - wig, 0xFFF59AB8, 17);
                curve(c, -14, -32, -40, -28 + wig, -58, -42 - wig, 0x88FFC6DA, 6);
                oval(c, -2, -28, 28, 17, 0xFFFFABC6);
                line(c, -10, -18, -16, -5 + wig * .5f, 0xFFF59AB8, 6); line(c, 10, -18, 14, -5 - wig * .5f, 0xFFF59AB8, 6);
                for (int i = 0; i < 3; i++) {
                    float g = sin(t * 2.6 + i) * 4;
                    curve(c, 14, -46, 4 - i * 6, -64 - g, -2 - i * 10, -66 + i * 9 + g, 0xFFE85C8E, 5);
                    curve(c, 44, -46, 58 + i * 3, -64 - g, 62 + i * 5, -62 + i * 11 + g, 0xFFE85C8E, 5);
                }
                oval(c, 29, -36, 26, 21, 0xFFFFB8D0);
                eye(c, 19, -40, 3.8f, 0xFF3A2030, blink, false);
                eye(c, 41, -40, 3.8f, 0xFF3A2030, blink, false);
                curve(c, 22, -30, 30, poke >= 0 && poke < 1 ? -20 : -25, 38, -30, 0xFFC0486E, 2);
                oval(c, 14, -31, 4, 2.5f, 0x99FF6F98); oval(c, 46, -31, 4, 2.5f, 0x99FF6F98);
                for (int i = 0; i < 3; i++) {
                    float k = (t * .5f + i * .33f) % 1;
                    stroke((int) (200 * (1 - k)) << 24 | 0xE8F8FF, 1.6f);
                    c.drawCircle(50 + i * 5, -52 - k * 36, 2 + i, P);
                }
                c.restore();
                break; }
            case FROG: {
                oval(c, 0, -4, 58, 12, 0xFF2F6B33);
                line(c, -50, -4, 50, -4, 0xFF4C8C46, 1.8f);
                oval(c, -28, -18, 16, 13, 0xFF3E8F3A); oval(c, 28, -18, 16, 13, 0xFF3E8F3A);
                oval(c, 0, -28, 31, 24, 0xFF56B048);
                float puff = t % 2.6f < .9f || poke >= 0 && poke < 1 ? Math.abs(sin(t * 7)) : 0;
                oval(c, 0, -22, 17 + puff * 8, 12 + puff * 8, 0xFFD6EFA0);
                oval(c, -18, -52, 12, 12, 0xFF56B048); oval(c, 18, -52, 12, 12, 0xFF56B048);
                eye(c, -18, -54, 7.5f, 0xFFF2C530, blink, night);
                eye(c, 18, -54, 7.5f, 0xFFF2C530, blink, night);
                curve(c, -17, -38, 0, -31, 17, -38, 0xFF245220, 2.4f);
                line(c, -14, -14, -20, -5, 0xFF3E8F3A, 5); line(c, 14, -14, 20, -5, 0xFF3E8F3A, 5);
                break; }
        }
    }
}
