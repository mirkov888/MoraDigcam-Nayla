package com.mora.digcam;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import java.util.ArrayList;
import java.util.Locale;

/** Gambar layar Advance Tape Setup (tanpa View), plus daftar daerah sentuh. Lebar selalu 390 satuan. */
final class SetupArt {
    static final float W = 390;
    static final int CAPTURE = 0, CABLE = 1, CARD = 2, LENS = 3;

    interface Actions {
        void back();
        void recommend();
        void device(int i);
        void set(int field, int value);
        void insertCard(int i);
        void ejectCard();
        void format(boolean full);
        void deleteFile(int i);
        void saveRig();
        void loadRig();
        void accessories();
        void refuse(String why);
        void step(int s);
        void click();
    }

    static final class Hit {
        float l, t, r, b;
        Runnable run;
        /** Slider: field rig dan batasnya; -1 = tombol biasa. */
        int field = -1, min, max;
    }

    int step = CAPTURE, slot = 0, accent = 0xFFFF8A1E;
    /** Lembar bawah: -1 tutup, 0 kabel video, 1 audio, 2 ke HP. */
    int sheet = -1;
    boolean showCheck;
    float scroll, sheetScroll, time, swap = 1, build = 1;
    float contentHeight, contentTop, contentBottom, sheetHeight, sheetTop;
    final ArrayList<Hit> hits = new ArrayList<Hit>();

    private static final int BG = 0xFF101217, CARD_BG = 0xFF1A1D25, EDGE = 0xFF2D313C, CREAM = 0xFFF5EFE6, DIM = 0xFF959AA6, GREEN = 0xFF4FD46A, RED = 0xFFFF5546, BLACK = 0xFF121317, METAL = 0xFFC3C7CF;

    private final GearState s;
    private final Actions a;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Canvas c;
    private float h;
    private boolean inContent;

    SetupArt(GearState state, Actions actions) {
        s = state;
        a = actions;
    }

    // ------------------------------------------------------------------ dasar
    private void fill(int col) { p.setStyle(Paint.Style.FILL); p.setColor(col); }
    private void line(int col, float w) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(col); }
    private void box(float l, float t, float r, float b, float round) { c.drawRoundRect(new RectF(l, t, r, b), round, round, p); }
    private void dot(float x, float y, float r) { c.drawCircle(x, y, r, p); }
    private void seg(float x1, float y1, float x2, float y2) { c.drawLine(x1, y1, x2, y2, p); }

    private void poly(int col, float... v) {
        Path path = new Path();
        path.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) path.lineTo(v[i], v[i + 1]);
        path.close();
        fill(col);
        c.drawPath(path, p);
    }

    /** align: -1 kiri, 0 tengah, 1 kanan. Teks dikecilkan kalau melewati max. */
    private void text(String t, float x, float y, float size, int col, int align, boolean bold, float max) {
        fill(col);
        p.setFakeBoldText(bold);
        p.setTextSize(size);
        p.setTextAlign(align < 0 ? Paint.Align.LEFT : align > 0 ? Paint.Align.RIGHT : Paint.Align.CENTER);
        float wide = p.measureText(t);
        if (max > 0 && wide > max) p.setTextSize(size * max / wide);
        c.drawText(t, x, y, p);
        p.setFakeBoldText(false);
    }

    /** Bungkus teks jadi paling banyak dua baris. */
    private void text2(String t, float x, float y, float size, int col, int align, boolean bold, float max) {
        p.setTextSize(size);
        p.setFakeBoldText(bold);
        if (p.measureText(t) <= max) { text(t, x, y, size, col, align, bold, max); return; }
        int cut = -1;
        for (int i = t.indexOf(' '); i > 0; i = t.indexOf(' ', i + 1)) if (p.measureText(t.substring(0, i)) <= max) cut = i;
        if (cut < 0) { text(t, x, y, size, col, align, bold, max); return; }
        text(t.substring(0, cut), x, y, size, col, align, bold, max);
        text(t.substring(cut + 1), x, y + size * 1.15f, size, col, align, bold, max);
    }

    private static int shade(int col, float k) {
        int to = k > 0 ? 255 : 0;
        float v = Math.abs(k);
        int r = (col >> 16) & 255, g = (col >> 8) & 255, b = col & 255;
        return 0xFF000000 | Math.round(r + (to - r) * v) << 16 | Math.round(g + (to - g) * v) << 8 | Math.round(b + (to - b) * v);
    }

    private static int alpha(int col, int a) { return (col & 0x00FFFFFF) | a << 24; }

    private Hit hit(float l, float t, float r, float b, Runnable run) {
        if (inContent) {
            // hanya bagian yang terlihat yang bisa disentuh
            t = Math.max(t, contentTop + scroll);
            b = Math.min(b, contentBottom + scroll);
            t -= scroll;
            b -= scroll;
            if (b <= t) return null;
        }
        Hit x = new Hit();
        x.l = l; x.t = t; x.r = r; x.b = b;
        x.run = run;
        hits.add(x);
        return x;
    }

    private boolean visible(float t, float b) { return b > contentTop + scroll && t < contentBottom + scroll; }

    private void card(float l, float t, float r, float b, boolean on) {
        fill(on ? shade(accent, -.78f) : CARD_BG);
        box(l, t, r, b, 12);
        line(on ? accent : EDGE, on ? 2.4f : 1);
        box(l, t, r, b, 12);
    }

    private void tick(float x, float y, int col) {
        fill(col); dot(x, y, 9);
        line(BLACK, 2.2f); seg(x - 4, y, x - 1, y + 3.5f); seg(x - 1, y + 3.5f, x + 4.5f, y - 3);
    }

    private void cross(float x, float y) {
        fill(RED); dot(x, y, 9);
        line(0xFFFFFFFF, 2.2f); seg(x - 3.5f, y - 3.5f, x + 3.5f, y + 3.5f); seg(x + 3.5f, y - 3.5f, x - 3.5f, y + 3.5f);
    }

    private void button(float l, float t, float r, float b, String label, boolean primary, float size, Runnable run) {
        fill(primary ? accent : CARD_BG); box(l, t, r, b, 12);
        line(accent, 1.4f); box(l, t, r, b, 12);
        text(label, (l + r) / 2, (t + b) / 2 + size * .36f, size, primary ? BLACK : accent, 0, true, r - l - 12);
        hit(l, t, r, b, run);
    }

    private float chip(float x, float y, String label, boolean on, Runnable run) {
        p.setTextSize(12);
        p.setFakeBoldText(true);
        float w = p.measureText(label) + 24;
        fill(on ? accent : CARD_BG); box(x, y, x + w, y + 34, 17);
        line(on ? accent : EDGE, 1); box(x, y, x + w, y + 34, 17);
        text(label, x + w / 2, y + 21.5f, 12, on ? BLACK : CREAM, 0, true, 0);
        hit(x, y - 5, x + w, y + 39, run);
        return x + w + 8;
    }

    /** Deretan chip yang turun baris; kembali y sesudahnya. */
    private float chips(float y, String[] names, int selected, final int field, final int offset) {
        float x = 14;
        for (int i = 0; i < names.length; i++) {
            p.setTextSize(12);
            p.setFakeBoldText(true);
            if (x + p.measureText(names[i]) + 24 > W - 10) { x = 14; y += 42; }
            final int n = i;
            x = chip(x, y, names[i], i == selected, new Runnable() { public void run() { a.set(field, n + offset); } });
        }
        return y + 44;
    }

    private float heading(float y, String t) {
        fill(accent); dot(19, y + 11, 4);
        text(t, 30, y + 16, 14, CREAM, -1, true, W - 44);
        return y + 30;
    }

    private float slider(float y, String name, final int field, int min, int max, String unit) {
        int v = s.rig.v[field];
        text(name, 16, y + 12, 12, DIM, -1, false, 260);
        text(v + unit, W - 16, y + 12, 13, accent, 1, true, 0);
        float l = 24, r = W - 24, yy = y + 32, k = (v - min) / (float) (max - min);
        fill(EDGE); box(l, yy - 3, r, yy + 3, 3);
        fill(accent); box(l, yy - 3, l + (r - l) * k, yy + 3, 3);
        fill(CREAM); dot(l + (r - l) * k, yy, 10);
        fill(accent); dot(l + (r - l) * k, yy, 4);
        Hit x = hit(8, yy - 22, W - 8, yy + 22, null);
        if (x != null) { x.field = field; x.min = min; x.max = max; }
        return y + 56;
    }

    // ------------------------------------------------------------------ layar
    float stageBottom() { return step == CABLE ? 356 : 316; }

    boolean hasCard() { return Gear.needsCard(s.rig); }

    void draw(Canvas canvas, float height) {
        c = canvas;
        h = height;
        hits.clear();
        inContent = false;
        fill(BG); c.drawRect(0, 0, W, h, p);
        if (step == CARD && !hasCard()) step = CABLE;
        header();
        stage(64, stageBottom());
        stepper(stageBottom() + 8);
        contentTop = stageBottom() + 62;
        contentBottom = h - 72;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - (contentBottom - contentTop))));
        c.save();
        c.clipRect(0, contentTop, W, contentBottom);
        c.translate(0, -scroll);
        inContent = true;
        float y = contentTop + 2;
        if (step == CAPTURE) y = capture(y);
        else if (step == CABLE) y = cables(y);
        else if (step == CARD) y = cards(y);
        else y = lenses(y);
        inContent = false;
        c.restore();
        contentHeight = y - contentTop + 12;
        bottomBar();
        if (sheet >= 0) sheet();
    }

    private void header() {
        fill(CARD_BG); box(10, 10, 54, 54, 12);
        line(CREAM, 2.6f); seg(37, 23, 27, 32); seg(27, 32, 37, 41);
        hit(4, 4, 60, 60, new Runnable() { public void run() { a.back(); } });
        text("ADVANCE TAPE SETUP", 64, 29, 16, CREAM, -1, true, 190);
        text(s.camera(), 64, 48, 12, accent, -1, true, 180);
        fill(accent); box(262, 10, 380, 54, 12);
        text("PASANG", 321, 29, 12, BLACK, 0, true, 108);
        text("REKOMENDASI", 321, 45, 12, BLACK, 0, true, 108);
        hit(262, 8, 382, 56, new Runnable() { public void run() { a.recommend(); } });
    }

    // ------------------------------------------------------------------ panggung rig
    private void stage(float top, float bottom) {
        fill(0xFF161920); box(8, top, W - 8, bottom, 16);
        line(EDGE, 1); box(8, top, W - 8, bottom, 16);
        line(0x0CFFFFFF, 1);
        for (float x = 28; x < W - 8; x += 24) seg(x, top + 34, x, bottom - 6);

        final Gear.Chain ch = s.chain();
        boolean free = s.cls == Gear.FREE;
        int dev = s.rig.v[Gear.Rig.DEV], cable = s.rig.v[Gear.Rig.VCABLE];
        boolean ok = free || ch.ok;

        // chip indikator
        float x = 16;
        x = stat(x, top + 8, "SINYAL", free ? "--" : ch.percent + "%", ok ? GREEN : RED);
        x = stat(x, top + 8, "AUDIO", free ? "--" : ch.audio.toUpperCase(Locale.US), ch.audio.equals("Bisu") ? RED : ch.audio.equals("Stereo") || free ? GREEN : accent);
        stat(x, top + 8, "LATENCY", free || !ch.ok ? "--" : ch.latency + "ms", CREAM);

        float mid = top + (bottom - top) * .50f;
        float b1 = Math.min(1, build * 5), b2 = Math.min(1, Math.max(0, build * 5 - 1)), b3 = Math.min(1, Math.max(0, build * 5 - 2)),
                b4 = Math.min(1, Math.max(0, build * 5 - 3)), b5 = Math.min(1, Math.max(0, build * 5 - 4));
        float camR = 112, devL = 150, devR = 262, phoneL = 312;

        // kabel di belakang benda
        if (b2 > 0 && dev >= 0 && cable >= 0) {
            int bit = Integer.parseInt(Gear.field(Gear.CABLES, cable)[1]);
            boolean fits = free || (Gear.CAMERA_PORTS[s.cls] & bit) != 0;
            boolean in = (Gear.DEVICES[dev].ports & bit) != 0;
            boolean good = fits && in;
            boolean composite = bit == Gear.RCA;
            cableRun(camR - 8, mid - 6, devL + 6, mid - 6, composite ? 0xFFF2C81E : -1, good, b2, 6);
            connector(camR - 8, mid - 6, cable, false);
            connector(devL + 6, mid - 6, cable, true);
            boolean analog = !free && bit != Gear.FW && bit != Gear.HDMI && s.cls != Gear.CCTV && s.cls != Gear.GAMEBOY && s.cls != Gear.MAVICA;
            if (analog) {
                int au = s.rig.v[Gear.Rig.AUDIO];
                if (au >= 1) cableRun(camR - 8, mid + 10, devL + 6, mid + 10, au == 3 ? 0xFFF1F1F4 : 0xFFE0392C, true, b2, 4);
                if (au >= 2) cableRun(camR - 8, mid + 24, devL + 6, mid + 24, au == 3 ? 0xFFE0392C : 0xFFF1F1F4, true, b2, 4);
                if (au == 0) { cableRun(camR - 8, mid + 18, devL - 14, mid + 40, 0xFF6A6E78, false, b2, 3); cross(devL - 12, mid + 42); }
            }
            if (!good) warn((camR + devL) / 2, mid - 30);
        } else if (b2 > 0) {
            dashed(camR - 6, mid, devL + 4, mid, 0xFF5A5F6B, 2.5f);
            text("?", (camR + devL) / 2, mid - 8, 18, DIM, 0, true, 0);
        }
        if (b4 > 0 && dev >= 0) {
            Gear.Device d = Gear.DEVICES[dev];
            if (d.type == 2) {
                text("rekam ke", (devR + phoneL) / 2 + 2, mid - 10, 9, DIM, 0, false, 50);
                text("microSD", (devR + phoneL) / 2 + 2, mid + 4, 11, s.rig.v[Gear.Rig.CARD] < 0 ? RED : GREEN, 0, true, 50);
                dashed(devR - 4, mid + 16, phoneL + 4, mid + 16, 0xFF5A5F6B, 2);
            } else if (s.rig.v[Gear.Rig.PHONE] > 0 || d.type == 3) {
                cableRun(devR - 6, mid + 4, phoneL + 6, mid + 4, -1, ok, b4, 5);
                connector(phoneL + 6, mid + 4, 11, true);
            } else {
                dashed(devR - 4, mid, phoneL + 4, mid, RED, 2.5f);
                warn((devR + phoneL) / 2, mid - 20);
            }
        }

        // benda
        if (b1 > 0) camera(70, mid, b1);
        if (b3 > 0) {
            if (dev >= 0) {
                ProductArt art = new ProductArt(ProductArt.DEVICE, dev, 0, 128, 77);
                c.save();
                c.translate(devL - 8 + (1 - swap) * 60, mid - 39 + (1 - b3) * 20);
                art.draw(c);
                c.restore();
            } else {
                dashedBox(devL, mid - 30, devR, mid + 30);
                text("?", (devL + devR) / 2, mid + 9, 28, DIM, 0, true, 0);
            }
            hit(devL, mid - 42, devR, mid + 42, new Runnable() { public void run() { a.step(CAPTURE); } });
        }
        if (b5 > 0) phone(phoneL, mid, ok && (free || dev >= 0), b5);
        hit(camR - 4, mid - 30, devL - 2, mid + 44, new Runnable() { public void run() { a.step(CABLE); openSheet(0); } });
        hit(devR + 2, mid - 30, phoneL - 2, mid + 30, new Runnable() { public void run() { a.step(CABLE); openSheet(2); } });

        float ly = bottom - 26;
        text(s.camera(), 64, ly, 11, CREAM, 0, true, 104);
        text(dev >= 0 ? Gear.DEVICES[dev].name : "belum ada capture", (devL + devR) / 2, ly, 11, dev >= 0 ? CREAM : RED, 0, true, 120);
        text("HP", phoneL + 28, ly, 11, CREAM, 0, true, 0);
        int batt = s.rig.v[Gear.Rig.BATT];
        String bt = !s.powered() ? "baterai bawaan" : batt == 0 ? "tanpa baterai \u203a" : "baterai " + s.shown(batt) + "% \u203a";
        text(bt, 64, ly + 15, 10, s.powered() && batt == 0 ? RED : DIM, 0, false, 104);
        hit(8, mid - 40, camR - 8, bottom, new Runnable() { public void run() { a.accessories(); } });
        String why = free ? "Kamera ini tidak butuh capture" : ch.ok ? (ch.audio.equals("Bisu") && s.cls != Gear.CCTV && s.cls != Gear.GAMEBOY && s.cls != Gear.MAVICA ? "Kabel audio belum terpasang: suara bisu" : "Rantai tersambung") : ch.why;
        text(why, (devL + W - 12) / 2, ly + 15, 10, ok && !why.contains("bisu") ? GREEN : RED, 0, true, 250);
    }

    private float stat(float x, float y, String k, String v, int col) {
        p.setTextSize(11);
        p.setFakeBoldText(true);
        float wk = p.measureText(k), w = wk + p.measureText(v) + 26;
        fill(0xFF0D0F13); box(x, y, x + w, y + 24, 12);
        line(alpha(col, 0x88), 1); box(x, y, x + w, y + 24, 12);
        text(k, x + 10, y + 16, 11, DIM, -1, true, 0);
        text(v, x + w - 10, y + 16, 11, col, 1, true, 0);
        return x + w + 6;
    }

    private void warn(float x, float y) {
        poly(accent, x, y - 11, x + 12, y + 9, x - 12, y + 9);
        text("!", x, y + 7, 13, BLACK, 0, true, 0);
    }

    private void dashed(float x1, float y1, float x2, float y2, int col, float w) {
        line(col, w);
        float len = (float) Math.hypot(x2 - x1, y2 - y1);
        for (float d = 0; d < len; d += 11) {
            float k = d / len, k2 = Math.min(1, (d + 5) / len);
            seg(x1 + (x2 - x1) * k, y1 + (y2 - y1) * k, x1 + (x2 - x1) * k2, y1 + (y2 - y1) * k2);
        }
    }

    private void dashedBox(float l, float t, float r, float b) {
        dashed(l, t, r, t, DIM, 1.6f); dashed(r, t, r, b, DIM, 1.6f); dashed(r, b, l, b, DIM, 1.6f); dashed(l, b, l, t, DIM, 1.6f);
    }

    private static float bez(float a, float b, float cc, float d, float t) {
        float u = 1 - t;
        return u * u * u * a + 3 * u * u * t * b + 3 * u * t * t * cc + t * t * t * d;
    }

    /** Kabel fisik melengkung. col -1 = ikut gaya pilihan. */
    private void cableRun(float x1, float y1, float x2, float y2, int col, boolean good, float grow, float w) {
        int style = s.rig.v[Gear.Rig.STYLE];
        boolean own = col == -1;
        if (own) col = Gear.STYLE_COLORS[style];
        float sag = s.rig.v[Gear.Rig.LONG] == 1 ? 46 : 26;
        int n = 26;
        float[] xs = new float[n + 1], ys = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n * grow;
            xs[i] = bez(x1, x1 + (x2 - x1) * .3f, x1 + (x2 - x1) * .7f, x2, t);
            ys[i] = bez(y1, y1 + sag, y2 + sag, y2, t);
            if (own && style == 14) ys[i] += (float) Math.sin(t * 19) * 5;
        }
        if (!good) {
            line(RED, w);
            for (int i = 0; i < n; i += 3) seg(xs[i], ys[i], xs[i + 1], ys[i + 1]);
            return;
        }
        line(0x66000000, w + 1); for (int i = 0; i < n; i++) seg(xs[i] + 2, ys[i] + 4, xs[i + 1] + 2, ys[i + 1] + 4);
        if (own && (style == 3 || style == 4)) { line(alpha(col, 0x44), w * 2.6f); for (int i = 0; i < n; i++) seg(xs[i], ys[i], xs[i + 1], ys[i + 1]); }
        sample(xs, ys, own ? style : -1, col, w);
        if (grow >= 1) {
            float t = (time * .7f) % 1;
            fill(0xFFFFFFFF); dot(bez(x1, x1 + (x2 - x1) * .3f, x1 + (x2 - x1) * .7f, x2, t), bez(y1, y1 + sag, y2 + sag, y2, t) + (own && style == 14 ? (float) Math.sin(t * 19) * 5 : 0), w * .55f);
        }
    }

    /** Gambar badan kabel menurut gaya di sepanjang titik. */
    private void sample(float[] xs, float[] ys, int style, int col, float w) {
        int n = xs.length - 1;
        if (style == 1) {
            // spiral
            line(shade(col, -.35f), w * .5f);
            for (int i = 0; i < n; i++) seg(xs[i], ys[i], xs[i + 1], ys[i + 1]);
            line(col, w * .5f);
            float px = xs[0], py = ys[0];
            for (int i = 1; i <= n * 5; i++) {
                float f = i / 5f;
                int k = Math.min(n - 1, (int) f);
                float m = f - k, x = xs[k] + (xs[k + 1] - xs[k]) * m + (float) Math.cos(i * 1.25f) * w * .9f, y = ys[k] + (ys[k + 1] - ys[k]) * m + (float) Math.sin(i * 1.25f) * w * 1.1f;
                if (i > 1) seg(px, py, x, y);
                px = x;
                py = y;
            }
            return;
        }
        line(shade(col, -.45f), w + 1.6f); for (int i = 0; i < n; i++) seg(xs[i], ys[i], xs[i + 1], ys[i + 1]);
        line(style == 2 ? alpha(col, 0x88) : col, w); for (int i = 0; i < n; i++) seg(xs[i], ys[i], xs[i + 1], ys[i + 1]);
        if (style == 0) {
            int[] rainbow = {0xFFFF4F4F, 0xFFFFB020, 0xFFFFE640, 0xFF45D070, 0xFF3CA0FF, 0xFFA060FF};
            for (int i = 0; i < n; i++) { line(rainbow[i % 6], w * .85f); seg(xs[i], ys[i], (xs[i] + xs[i + 1]) / 2, (ys[i] + ys[i + 1]) / 2); }
        } else if (style == 2) {
            line(0xFFE89A5C, w * .35f); for (int i = 0; i < n; i++) seg(xs[i], ys[i], xs[i + 1], ys[i + 1]);
        } else if (style == 15) {
            line(0xFF8A8E98, w * 1.5f); for (int i = 4; i < n; i += 7) seg(xs[i], ys[i], xs[i] + .5f, ys[i] + .5f);
        }
        line(0x66FFFFFF, w * .22f); for (int i = 0; i < n; i++) seg(xs[i], ys[i] - w * .22f, xs[i + 1], ys[i + 1] - w * .22f);
    }

    /** Ujung konektor kecil di sambungan. */
    private void connector(float x, float y, int kind, boolean right) {
        int tip = kind == 0 || kind == 5 + 100 ? 0xFFF2C81E : METAL;
        float d = right ? 1 : -1;
        fill(kind == 0 ? 0xFFF2C81E : 0xFF2B2E36); box(Math.min(x - d * 9, x + d * 2), y - 6, Math.max(x - d * 9, x + d * 2), y + 6, 2.5f);
        fill(tip == METAL ? METAL : METAL); box(Math.min(x + d * 2, x + d * 9), y - (kind == 3 ? 2.5f : 3.5f), Math.max(x + d * 2, x + d * 9), y + (kind == 3 ? 2.5f : 3.5f), 1);
        if (kind == 1) { fill(BLACK); dot(x + d * 5, y - 1.5f, 1); dot(x + d * 5, y + 1.5f, 1); }
    }

    // ------------------------------------------------------------------ kamera
    private void lensGlass(float x, float y, float r) {
        fill(0xFF0E0F13); dot(x, y, r);
        line(0xFF80858F, r * .12f); dot(x, y, r * .86f);
        fill(s.rig.v[Gear.Rig.LENS1] > 0 ? 0xFF2F7BD0 : 0xFF243A63); dot(x, y, r * .62f);
        fill(0xFF0B1224); dot(x, y, r * .34f);
        fill(0xCCFFFFFF); dot(x - r * .24f, y - r * .26f, r * .12f);
        fill(0x88B070FF); dot(x + r * .22f, y + r * .2f, r * .08f);
    }

    private void body(float l, float t, float r, float b, float round, int col) {
        fill(0x55000000); box(l + 3, t + 4, r + 3, b + 4, round);
        fill(col); box(l, t, r, b, round);
        fill(0x26FFFFFF); box(l + 3, t + 2, r - 3, t + (b - t) * .34f, round * .7f);
        line(shade(col, .3f), 1); box(l, t, r, b, round);
    }

    /** Kamera digambar menurut bentuk aslinya, pusat (x,y), menghadap kiri. */
    private void camera(float x, float y, float grow) {
        String n = s.camera().toUpperCase(Locale.US);
        y += (1 - grow) * 20;
        int silver = 0xFFAEB3BD, dark = 0xFF33363F;
        if (s.cls == Gear.CCTV) {
            line(0xFF70747C, 5); seg(x + 8, y + 12, x + 24, y + 36); seg(x + 12, y + 38, x + 36, y + 38);
            body(x - 36, y - 18, x + 40, y + 16, 15, 0xFFD6D9DE);
            fill(0xFF80858F); box(x - 46, y - 24, x + 4, y - 17, 2);
            lensGlass(x - 32, y - 1, 16);
        } else if (s.cls == Gear.MAVICA) {
            body(x - 40, y - 28, x + 42, y + 30, 7, dark);
            lensGlass(x - 12, y + 2, 22);
            fill(silver); box(x + 16, y - 20, x + 34, y - 10, 2);
            fill(0xFF2C54A0); box(x + 30, y + 6, x + 42, y + 24, 1);
        } else if (s.cls == Gear.GAMEBOY) {
            body(x - 28, y - 38, x + 28, y + 40, 8, 0xFF7A4FB0);
            fill(0xFF9BBC0F); box(x - 20, y - 28, x + 20, y + 2, 3);
            fill(BLACK); box(x - 19, y + 16, x - 5, y + 20, 1); box(x - 14, y + 11, x - 10, y + 25, 1);
            fill(RED); dot(x + 10, y + 22, 4); dot(x + 19, y + 14, 4);
            body(x - 10, y - 52, x + 10, y - 38, 4, silver); lensGlass(x, y - 45, 6);
        } else if (s.cls == Gear.BETACAM) {
            body(x - 30, y - 24, x + 46, y + 24, 6, dark);
            fill(0xFF1D1F25); box(x - 6, y - 40, x + 30, y - 30, 3); box(x, y - 32, x + 6, y - 24, 0); box(x + 20, y - 32, x + 26, y - 24, 0);
            body(x - 46, y - 14, x - 30, y + 14, 3, 0xFF22242A);
            lensGlass(x - 42, y, 13);
            fill(RED); box(x + 30, y - 16, x + 40, y - 11, 1);
            text("BETACAM", x + 8, y + 8, 9, silver, 0, true, 48);
        } else if (s.cls == Gear.TUBECAM) {
            body(x - 28, y - 26, x + 46, y + 26, 5, 0xFF6A6F7A);
            body(x - 48, y - 18, x - 28, y + 18, 4, 0xFF33363F);
            lensGlass(x - 42, y, 17);
            fill(0xFFFFB020); dot(x + 34, y - 14, 3);
            line(silver, 3); seg(x + 6, y + 26, x - 8, y + 44); seg(x + 6, y + 26, x + 20, y + 44);
        } else if (n.startsWith("VX") || n.startsWith("DVX") || n.contains("PVX") || n.contains("TRV900")) {
            // prosumer 3CCD: gagang atas, lensa besar
            line(0xFF23252C, 7); seg(x - 16, y - 22, x - 6, y - 40); seg(x - 6, y - 40, x + 24, y - 40); seg(x + 24, y - 40, x + 32, y - 22);
            body(x - 26, y - 24, x + 44, y + 24, 9, silver);
            body(x - 46, y - 19, x - 24, y + 17, 5, 0xFF2A2C33);
            lensGlass(x - 36, y - 1, 18);
            fill(0xFF23252C); box(x - 2, y - 14, x + 36, y + 16, 7);
            text(n.startsWith("DVX") ? "DVX100" : n.startsWith("VX2") ? "VX2100" : "VX1000", x + 17, y + 2, 9, CREAM, 0, true, 34);
            text("MiniDV", x + 17, y + 12, 7, silver, 0, false, 34);
            fill(RED); dot(x + 36, y - 18, 3);
        } else if (n.contains("VHS")) {
            body(x - 30, y - 24, x + 44, y + 28, 6, dark);
            body(x - 46, y - 14, x - 30, y + 14, 4, 0xFF22242A);
            lensGlass(x - 40, y, 14);
            fill(0xFF17181D); box(x - 14, y - 14, x + 30, y + 14, 3);
            text("VHS-C", x + 8, y + 4, 11, accent, 0, true, 40);
            body(x + 14, y - 38, x + 46, y - 24, 3, 0xFF22242A);
        } else if (s.cls != Gear.FREE || s.video) {
            // handycam mendatar: tabung lensa, viewfinder, tali tangan
            body(x - 30, y - 20, x + 42, y + 20, 15, silver);
            body(x - 46, y - 16, x - 26, y + 16, 7, 0xFF3A3D46);
            lensGlass(x - 36, y, 15);
            body(x + 22, y - 32, x + 46, y - 16, 5, 0xFF2A2C33);
            line(0xFF1B1D22, 8); seg(x - 4, y + 22, x + 28, y + 24);
            fill(0xFF2A2C33); box(x - 8, y - 10, x + 30, y + 8, 6);
            text(n.contains("HI8") || n.contains("TRV") ? "Hi8" : "DV", x + 11, y + 4, 12, CREAM, 0, true, 34);
            fill(RED); dot(x + 36, y - 6, 3);
        } else {
            body(x - 40, y - 24, x + 40, y + 26, 9, silver);
            fill(0xFF33363F); box(x - 30, y - 34, x - 6, y - 23, 3);
            lensGlass(x, y + 2, 22);
            fill(0xFFFFF0C0); box(x + 20, y - 18, x + 34, y - 9, 2);
        }
        lensMounted(x, y);
    }

    /** Lensa dan flash yang dipasang tampil di kamera. */
    private void lensMounted(float x, float y) {
        int lens = s.rig.v[Gear.Rig.LENS1], flash = s.rig.v[Gear.Rig.FLASH];
        if (lens > 0) {
            int kind = Integer.parseInt(Gear.field(Gear.LENSES, lens)[1]);
            float lx = x - 47;
            fill(0xFF17181D); box(lx - 7, y - 20, lx + 3, y + 18, 4);
            line(accent, 1.4f); box(lx - 7, y - 20, lx + 3, y + 18, 4);
            fill(kind == 1 ? 0x996FC0FF : 0x664A90D9); box(lx - (kind == 1 ? 12 : 9), y - 15, lx - 5, y + 13, 7);
        }
        if (flash > 0) {
            String[] f = Gear.field(Gear.FLASHES, flash);
            int col = rgb(f[2]), type = Integer.parseInt(f[1]);
            fill(alpha(col, 0x33)); dot(x - 20, y - 36, 20);
            if (type == 2 || type == 3) { line(col, 4); dot(x - 44, y, 23); }
            else { fill(0xFF2A2C33); box(x - 30, y - 44, x - 10, y - 30, 3); fill(col); box(x - 27, y - 41, x - 13, y - 33, 2); fill(0xFF55585F); box(x - 23, y - 30, x - 17, y - 22, 0); }
        }
    }

    private static int rgb(String t) {
        String[] f = t.split(" ");
        int col = 0xFF000000;
        for (int k = 0; k < 3; k++) col |= Math.round(Float.parseFloat(f[k]) * 255) << (16 - 8 * k);
        return col;
    }

    private void phone(float x, float y, boolean ok, float grow) {
        y += (1 - grow) * 20;
        body(x, y - 62, x + 58, y + 56, 11, 0xFF3B4254);
        float l = x + 4, t = y - 54, r = x + 54, b = y + 46;
        if (ok) scene(l, t, r, b, lensKind(Gear.Rig.LENS1), flashKind(), true);
        else {
            fill(0xFF22242A); c.drawRect(l, t, r, b, p);
            int seed = (int) (time * 12);
            for (int i = 0; i < 90; i++) {
                int q = (i * 7919 + seed * 104729) & 0x7FFFFFFF;
                fill(0x44FFFFFF); c.drawRect(l + q % 47, t + (q / 47) % 97, l + q % 47 + 3, t + (q / 47) % 97 + 2, p);
            }
            text("NO", (l + r) / 2, y - 6, 13, 0xFFFFFFFF, 0, true, 0);
            text("SIGNAL", (l + r) / 2, y + 9, 11, 0xFFFFFFFF, 0, true, 46);
        }
        fill(0xFF0B0C10); box(x + 20, y - 59, x + 38, y - 55, 2);
    }

    private int lensKind(int field) { return Integer.parseInt(Gear.field(Gear.LENSES, s.rig.v[field])[1]); }

    private int flashKind() {
        int f = s.rig.v[Gear.Rig.FLASH];
        return f == 0 ? 0 : Integer.parseInt(Gear.field(Gear.FLASHES, f)[1]);
    }

    /** Pemandangan kecil: langit, gunung, pohon, orang; diubah menurut lensa dan flash. */
    private void scene(float l, float t, float r, float b, int lens, int flash, boolean tinted) {
        float w = r - l, hh = b - t, cx = (l + r) / 2, ground = t + hh * .66f;
        float z = lens == 2 ? 1.35f : lens == 1 ? .72f : 1;
        c.save();
        c.clipRect(l, t, r, b);
        boolean night = lens == 12, mono = lens == 13;
        fill(night ? 0xFF0B3A14 : mono ? 0xFFB8B8B8 : 0xFF3F77C4); c.drawRect(l, t, r, b, p);
        fill(night ? 0xFF13561F : mono ? 0xFFD8D8D8 : 0xFF7FAEDC); c.drawRect(l, t + hh * .42f, r, ground, p);
        fill(night ? 0xFFB8FFC0 : 0xFFFFF0B0); dot(l + w * .78f, t + hh * .2f, Math.min(w, hh) * .09f * z);
        poly(night ? 0xFF1C6E2A : mono ? 0xFF707070 : 0xFF4A5C86, l, ground, l + w * .28f, ground - hh * .3f * z, l + w * .52f, ground, l + w * .72f, ground - hh * .22f * z, r, ground);
        fill(night ? 0xFF1F7A30 : mono ? 0xFF9A9A9A : 0xFF4C8A4C); c.drawRect(l, ground, r, b, p);
        float ph = hh * .34f * z, py = Math.min(b - 2, ground + hh * .2f);
        fill(night ? 0xFF8CFF9A : mono ? 0xFF404040 : 0xFFC8503C); box(cx - ph * .22f, py - ph * .6f, cx + ph * .22f, py, ph * .16f);
        fill(night ? 0xFFB8FFC0 : mono ? 0xFF606060 : 0xFFE8B48C); dot(cx, py - ph * .76f, ph * .19f);
        if (lens == 1) { line(BLACK, Math.max(w, hh) * .34f); c.drawCircle(cx, (t + b) / 2, Math.min(w, hh) * .5f + Math.max(w, hh) * .17f, p); }
        else if (lens == 3) { fill(BLACK); c.drawRect(l, t, r, t + hh * .16f, p); c.drawRect(l, b - hh * .16f, r, b, p); line(0xAA5AA0FF, hh * .045f); seg(l, t + hh * .3f, r, t + hh * .3f); }
        else if (lens == 4) { poly(0x66FF4060, l, b, cx, t, cx + w * .18f, t, l + w * .25f, b); poly(0x6640D0FF, r, b, cx, t, cx - w * .1f, t, r - w * .25f, b); }
        else if (lens == 5) { line(0xAAFFFFFF, 1); for (int i = 0; i < 6; i++) seg(cx, (t + b) / 2, cx + (float) Math.cos(i * 1.047f) * w, (t + b) / 2 + (float) Math.sin(i * 1.047f) * w); }
        else if (lens == 6) { fill(0x55FFFFFF); c.drawRect(cx - w * .04f, t, cx + w * .04f, b, p); }
        else if (lens == 7) { fill(0x66B8D0F0); c.drawRect(l, t, r, t + hh * .24f, p); c.drawRect(l, b - hh * .24f, r, b, p); }
        else if (lens == 8 || lens == 19) { fill(0x33FFFFFF); dot(cx, (t + b) / 2, w * .5f); dot(cx, (t + b) / 2, w * .28f); }
        else if (lens == 9 || lens == 10) { line(0xCC000000, w * .2f); box(l - 2, t - 2, r + 2, b + 2, w * .2f); }
        else if (lens == 11) { line(BLACK, Math.max(w, hh)); c.drawCircle(cx, (t + b) / 2, Math.min(w, hh) * .42f + Math.max(w, hh) * .5f, p); }
        else if (lens == 14) { fill(0x22A070FF); c.drawRect(l, t, r, b, p); }
        else if (lens == 15) { fill(0x55102A78); c.drawRect(l, t, r, t + hh * .42f, p); }
        else if (lens == 16) { fill(0x77000000); c.drawRect(l, t, r, b, p); }
        else if (lens == 17) { fill(0x55FFF4D8); dot(l + w * .78f, t + hh * .2f, w * .22f); fill(0x22FFFFFF); c.drawRect(l, t, r, b, p); }
        else if (lens == 18) { line(0xEEFFFFFF, 1.2f); float sx = l + w * .78f, sy = t + hh * .2f, k = w * .22f; seg(sx - k, sy - k, sx + k, sy + k); seg(sx + k, sy - k, sx - k, sy + k); seg(sx - k, sy, sx + k, sy); }
        else if (lens == 20) { fill(0x551890C0); c.drawRect(l, t, r, b, p); line(0x88FFFFFF, 1); dot(l + w * .2f, t + hh * .6f, 3); dot(l + w * .28f, t + hh * .4f, 2); }
        if (flash == 6) { fill(0x5540FF70); c.drawRect(l, t, r, b, p); fill(0x44FFFFFF); dot(cx, py - ph * .5f, w * .3f); }
        else if (flash == 7) { fill(0x776020FF); c.drawRect(l, t, r, b, p); }
        else if (flash == 8) { fill(0x55FF30C0); c.drawRect(l, t, cx, b, p); fill(0x5520C0FF); c.drawRect(cx, t, r, b, p); }
        else if (flash == 9) { line(0xCC40FF50, 1); for (float i = l; i < r; i += w / 5) seg(i, t, i, b); for (float i = t; i < b; i += hh / 6) seg(l, i, r, i); }
        else if (flash > 0 && tinted) { int col = rgb(Gear.field(Gear.FLASHES, s.rig.v[Gear.Rig.FLASH])[2]); fill(alpha(col, 0x30)); dot(cx, py - ph * .5f, w * .45f); dot(cx, py - ph * .5f, w * .25f); }
        c.restore();
    }

    // ------------------------------------------------------------------ stepper
    private void stepper(float y) {
        boolean sd = hasCard();
        final int[] ids = sd ? new int[]{CAPTURE, CABLE, CARD, LENS} : new int[]{CAPTURE, CABLE, LENS};
        String[] names = sd ? new String[]{"CAPTURE", "KABEL", "microSD", "LENSA"} : new String[]{"PILIH CAPTURE", "RANGKAI KABEL", "LENSA & FLASH"};
        Gear.Chain ch = s.chain();
        float w = (W - 16) / ids.length;
        for (int i = 0; i < ids.length; i++) {
            final int id = ids[i];
            float l = 8 + i * w;
            boolean on = step == id;
            boolean done = !on && (id == CAPTURE ? s.rig.v[Gear.Rig.DEV] >= 0 : id == CABLE ? s.cls != Gear.FREE && ch.ok : id == CARD ? s.rig.v[Gear.Rig.CARD] >= 0 : s.rig.v[Gear.Rig.LENS1] > 0 || s.rig.v[Gear.Rig.FLASH] > 0);
            fill(on ? accent : CARD_BG); box(l + 2, y, l + w - 2, y + 46, 12);
            float bx = l + 18;
            if (done) tick(bx, y + 23, GREEN);
            else { fill(on ? BLACK : EDGE); dot(bx, y + 23, 9); text("" + (i + 1), bx, y + 27, 11, on ? accent : DIM, 0, true, 0); }
            p.setTextSize(11); p.setFakeBoldText(true);
            text2(names[i], l + 32, p.measureText(names[i]) > w - 38 ? y + 21 : y + 27, 11, on ? BLACK : done ? CREAM : DIM, -1, true, w - 38);
            hit(l, y - 2, l + w, y + 48, new Runnable() { public void run() { a.step(id); } });
        }
    }

    // ------------------------------------------------------------------ langkah 1
    private boolean compatible(Gear.Device d) {
        if (s.cls == Gear.FREE) return true;
        if (s.cls == Gear.BETACAM) return d.type == 1 && (d.ports & (Gear.COMP | Gear.BNC)) != 0;
        return (d.ports & Gear.CAMERA_PORTS[s.cls]) != 0;
    }

    private static String ports(int bits) {
        String[] names = {"RCA", "S-Video", "Component", "FireWire", "BNC", "HDMI", "Link", "Floppy"};
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < names.length; i++) if ((bits & (1 << i)) != 0) b.append(b.length() > 0 ? " \u00b7 " : "").append(names[i]);
        return b.toString();
    }

    private float capture(float y) {
        String[] groups = {"EASYCAP USB", "FIREWIRE DV", "MINI DVR", "KHUSUS"};
        String[] tag = {"EASYCAP", "FIREWIRE", "MINI DVR", "KHUSUS"};
        for (int g = 0; g < 4; g++) {
            if (g == 3 && s.cls != Gear.GAMEBOY && s.cls != Gear.MAVICA) continue;
            y = heading(y, groups[g]);
            int col = 0;
            for (int i = 0; i < Gear.DEVICES.length; i++) {
                final Gear.Device d = Gear.DEVICES[i];
                if (d.type != g) continue;
                final int n = i;
                float l = col == 0 ? 10 : W / 2 + 4, r = col == 0 ? W / 2 - 4 : W - 10, height = 176;
                if (visible(y, y + height)) {
                    boolean on = s.rig.v[Gear.Rig.DEV] == i, fit = compatible(d);
                    card(l, y, r, y + height, on);
                    ProductArt art = new ProductArt(ProductArt.DEVICE, i, 0, 156, 94);
                    c.save();
                    c.translate((l + r) / 2 - 78, y + 4);
                    art.draw(c);
                    c.restore();
                    text2(d.name, l + 10, y + 112, 12.5f, CREAM, -1, true, r - l - 20);
                    fill(alpha(accent, 0x33)); box(l + 10, y + 134, l + 76, y + 149, 5);
                    text(tag[g], l + 43, y + 145, 9, accent, 0, true, 62);
                    int q = Math.max(20, Math.round(100 - d.noise * 120 - d.drop * 100));
                    text(q + "% \u00b7 " + d.latency + "ms", r - 10, y + 145, 10, q > 85 ? GREEN : q > 65 ? accent : RED, 1, true, 0);
                    text(ports(d.ports), l + 10, y + 165, 10, DIM, -1, false, r - l - 20);
                    if (!fit) {
                        fill(0xB0101217); box(l, y, r, y + height, 12);
                        fill(0xE0101217); box(l + 8, y + 38, r - 8, y + 66, 8);
                        text(s.cls == Gear.BETACAM ? "butuh capture pro" : "port tidak cocok", (l + r) / 2, y + 56, 11, RED, 0, true, r - l - 24);
                    }
                    if (on) tick(r - 14, y + 14, accent);
                    hit(l, y, r, y + height, new Runnable() { public void run() { a.device(n); } });
                }
                col ^= 1;
                if (col == 0) y += height + 8;
            }
            if (col == 1) y += 184;
            y += 6;
        }
        return y;
    }

    // ------------------------------------------------------------------ langkah 2
    void openSheet(int which) {
        sheet = which;
        sheetScroll = 0;
    }

    private float link(float y, String title, String value, boolean good, int cableArt, final int which) {
        card(10, y, W - 10, y + 62, false);
        if (cableArt >= 0) {
            ProductArt art = new ProductArt(ProductArt.CABLE, cableArt, s.rig.v[Gear.Rig.STYLE], 108, 36);
            c.save(); c.translate(16, y + 13); art.draw(c); c.restore();
        } else dashed(26, y + 31, 112, y + 31, DIM, 2);
        text(title, 134, y + 25, 11, DIM, -1, false, 190);
        text(value, 134, y + 44, 13, CREAM, -1, true, 190);
        if (good) tick(W - 32, y + 31, GREEN); else cross(W - 32, y + 31);
        hit(10, y, W - 10, y + 62, new Runnable() { public void run() { openSheet(which); a.click(); } });
        return y + 70;
    }

    private float cables(float y) {
        final int[] v = s.rig.v;
        Gear.Chain ch = s.chain();
        y = heading(y, "SAMBUNGAN \u00b7 ketuk untuk ganti");
        int cable = v[Gear.Rig.VCABLE], dev = v[Gear.Rig.DEV];
        int bit = cable < 0 ? 0 : Integer.parseInt(Gear.field(Gear.CABLES, cable)[1]);
        boolean good = cable >= 0 && dev >= 0 && (Gear.DEVICES[dev].ports & bit) != 0 && (s.cls == Gear.FREE || (Gear.CAMERA_PORTS[s.cls] & bit) != 0);
        y = link(y, "Gambar: kamera ke capture", cable < 0 ? "Belum dipasang" : Gear.name(Gear.CABLES[cable]), good, cable, 0);
        String[] audio = {"Dilepas: suara bisu", "RCA satu: mono", "RCA merah + putih", "Terbalik (L/R)"};
        y = link(y, "Suara: kamera ke capture", audio[v[Gear.Rig.AUDIO]], v[Gear.Rig.AUDIO] >= 2 || bit == Gear.FW || bit == Gear.HDMI, v[Gear.Rig.AUDIO] == 0 ? -1 : 0, 1);
        if (dev < 0 || Gear.DEVICES[dev].type < 2) {
            String[] phone = {"Belum dipasang", "USB-C / OTG", "Dongle FireWire", "HDMI + adapter"};
            int ph = v[Gear.Rig.PHONE];
            boolean pg = dev >= 0 && (Gear.DEVICES[dev].type == 1 ? ph >= 2 : ph == 1 || ph == 2);
            y = link(y, "Capture ke HP", phone[ph], pg, ph == 0 ? -1 : ph == 1 ? 11 : ph == 2 ? 4 : 7, 2);
        }
        if (s.cls == Gear.TUBECAM) { text("Sync generator", 16, y + 14, 12, DIM, -1, false, 0); y = chips(y + 20, new String[]{"Lepas", "Pasang"}, v[Gear.Rig.SYNC], Gear.Rig.SYNC, 0); }
        if (showCheck) {
            y = heading(y + 4, "CEK RANTAI");
            if (s.cls == Gear.FREE) { text("Kamera ini tidak memakai rantai capture.", 16, y + 12, 12, DIM, -1, false, 0); y += 24; }
            for (String x : ch.checks) {
                boolean okx = x.startsWith("\u2713");
                if (okx) tick(24, y + 12, GREEN); else cross(24, y + 12);
                text(x.substring(2), 42, y + 16, 12, okx ? CREAM : RED, -1, false, W - 56);
                y += 28;
            }
        }
        y = heading(y + 6, "GAYA KABEL");
        float w = (W - 20 - 24) / 4;
        for (int i = 0; i < Gear.STYLES.length; i++) {
            final int n = i;
            float l = 10 + (i % 4) * (w + 8), t = y + (i / 4) * 88;
            if (!visible(t, t + 82)) continue;
            card(l, t, l + w, t + 80, v[Gear.Rig.STYLE] == i);
            float[] xs = new float[15], ys = new float[15];
            for (int k = 0; k < 15; k++) { xs[k] = l + 12 + k * (w - 24) / 14f; ys[k] = t + 27 + (float) Math.sin(k / 14f * 6.28f) * (i == 14 ? 15 : 9) + (i == 14 ? (float) Math.sin(k * 2.1f) * 5 : 0); }
            if (i == 3 || i == 4) { line(alpha(Gear.STYLE_COLORS[i], 0x55), 14); for (int k = 0; k < 14; k++) seg(xs[k], ys[k], xs[k + 1], ys[k + 1]); }
            sample(xs, ys, i, Gear.STYLE_COLORS[i], 6);
            text2(Gear.STYLES[i], l + w / 2, t + 58, 10, v[Gear.Rig.STYLE] == i ? accent : CREAM, 0, true, w - 8);
            hit(l, t, l + w, t + 80, new Runnable() { public void run() { a.set(Gear.Rig.STYLE, n); } });
        }
        y += ((Gear.STYLES.length + 3) / 4) * 88;
        y = heading(y + 4, "PANJANG KABEL");
        y = chips(y, new String[]{"Normal", "10 meter (noise naik)"}, v[Gear.Rig.LONG], Gear.Rig.LONG, 0);
        float x = chip(14, y + 4, "Muat rig tersimpan", false, new Runnable() { public void run() { a.loadRig(); } });
        chip(x, y + 4, "Aksesoris rig", false, new Runnable() { public void run() { a.accessories(); } });
        return y + 48;
    }

    private void sheet() {
        fill(0xAA000000); c.drawRect(0, 0, W, h, p);
        hits.clear();
        sheetTop = h * .34f;
        hit(0, 0, W, sheetTop, new Runnable() { public void run() { sheet = -1; } });
        fill(0xFF171A21); box(0, sheetTop, W, h + 20, 22);
        line(accent, 1.4f); box(0, sheetTop, W, h + 20, 22);
        String[] titles = {"KABEL GAMBAR", "KABEL AUDIO", "SAMBUNGAN KE HP"};
        text(titles[sheet], 18, sheetTop + 32, 15, CREAM, -1, true, 0);
        button(W - 98, sheetTop + 10, W - 14, sheetTop + 46, "TUTUP", false, 12, new Runnable() { public void run() { sheet = -1; } });
        float top = sheetTop + 56;
        sheetScroll = Math.max(0, Math.min(sheetScroll, Math.max(0, sheetHeight - (h - top))));
        c.save();
        c.clipRect(0, top, W, h);
        float y = top - sheetScroll, w = (W - 28) / 2;
        String[] names;
        int[] art, val;
        if (sheet == 1) { names = new String[]{"Dilepas", "RCA satu (mono)", "RCA merah + putih", "Terbalik"}; art = new int[]{-1, 0, 0, 0}; val = new int[]{0, 1, 2, 3}; }
        else if (sheet == 2) { names = new String[]{"Belum", "USB-C / OTG", "Dongle FireWire", "HDMI + adapter"}; art = new int[]{-1, 11, 4, 7}; val = new int[]{0, 1, 2, 3}; }
        else {
            ArrayList<Integer> list = new ArrayList<Integer>();
            for (int i = 0; i < Gear.CABLES.length; i++) if (!Gear.field(Gear.CABLES, i)[1].equals("0")) list.add(i);
            names = new String[list.size()]; art = new int[list.size()]; val = new int[list.size()];
            for (int i = 0; i < list.size(); i++) { val[i] = art[i] = list.get(i); names[i] = Gear.name(Gear.CABLES[val[i]]); }
        }
        final int field = sheet == 0 ? Gear.Rig.VCABLE : sheet == 1 ? Gear.Rig.AUDIO : Gear.Rig.PHONE;
        for (int i = 0; i < names.length; i++) {
            float l = 10 + (i % 2) * (w + 8), t = y + (i / 2) * 94;
            if (t > h || t + 86 < top) continue;
            final int value = val[i];
            final String name = names[i];
            final boolean fits = sheet != 0 || s.cls == Gear.FREE || (Gear.CAMERA_PORTS[s.cls] & Integer.parseInt(Gear.field(Gear.CABLES, value)[1])) != 0;
            boolean on = s.rig.v[field] == value;
            card(l, t, l + w, t + 86, on);
            if (art[i] >= 0) {
                ProductArt pa = new ProductArt(ProductArt.CABLE, art[i], s.rig.v[Gear.Rig.STYLE], 150, 50);
                c.save(); c.translate(l + (w - 150) / 2, t + 6); pa.draw(c); c.restore();
            } else dashed(l + 40, t + 30, l + w - 40, t + 30, DIM, 2);
            text(name, l + w / 2, t + 76, 11, on ? accent : CREAM, 0, true, w - 10);
            if (!fits) { fill(0xB0171A21); box(l, t, l + w, t + 86, 12); text("tidak ada port di kamera", l + w / 2, t + 36, 10, RED, 0, true, w - 14); }
            if (on) tick(l + w - 13, t + 13, accent);
            hit(l, Math.max(t, top), l + w, t + 86, new Runnable() { public void run() {
                if (!fits) a.refuse(name + " tidak bisa dicolok: kamera ini tidak punya port-nya.");
                else { a.set(field, value); sheet = -1; }
            }});
        }
        sheetHeight = ((names.length + 1) / 2) * 94 + 24;
        c.restore();
    }

    // ------------------------------------------------------------------ microSD
    /** Kartu microSD dengan sudut takik, warna dan merek. */
    private void sd(float x, float y, float w, float hh, int n, int gb) {
        String[] f = Gear.field(Gear.CARDS, n);
        int col = 0xFF000000 | Integer.parseInt(f[4], 16);
        poly(0x66000000, x + 3, y + 4, x + w * .72f + 3, y + 4, x + w + 3, y + hh * .24f + 4, x + w + 3, y + hh + 4, x + 3, y + hh + 4);
        poly(0xFF2E3038, x, y, x + w * .72f, y, x + w * .82f, y + hh * .14f, x + w * .82f, y + hh * .24f, x + w, y + hh * .34f, x + w, y + hh, x, y + hh);
        poly(col, x + 3, y + 3, x + w * .72f - 1, y + 3, x + w * .8f, y + hh * .18f, x + w * .8f, y + hh * .4f, x + 3, y + hh * .4f);
        text(f[0].split(" ")[0], x + 7, y + hh * .26f, hh * .17f, 0xFFFFFFFF, -1, true, w * .68f);
        String model = f[0].substring(f[0].split(" ")[0].length()).trim();
        text(model, x + 7, y + hh * .57f, hh * .12f, 0xFFE8D8A0, -1, true, w - 14);
        text(gb + " GB", x + 7, y + hh * .82f, hh * .2f, 0xFFFFFFFF, -1, true, w - 14);
        text(f[3].split(" ")[0], x + w - 6, y + hh * .95f, hh * .11f, METAL, 1, true, w * .4f);
    }

    private static int firstSize(int n) { return Integer.parseInt(Gear.field(Gear.CARDS, n)[1].split(",")[0]); }

    private float cards(float y) {
        final int[] v = s.rig.v;
        int n = v[Gear.Rig.CARD];
        // slot DVR: kartu meluncur masuk
        card(10, y, W - 10, y + 128, false);
        float in = n < 0 ? 0 : swap;
        if (n >= 0) sd(200 - in * 68, y + 34, 62, 74, n, s.cardSize());
        body(22, y + 20, 150, y + 112, 12, 0xFF24262D);
        lensGlass(56, y + 66, 26);
        text("Mini DVR", 112, y + 96, 11, accent, 0, true, 60);
        fill(BLACK); box(142, y + 34, 148, y + 108, 2);
        fill(n < 0 ? 0xFF303236 : swap < 1 && (int) (time * 8) % 2 == 0 ? 0xFF1B3A22 : GREEN); dot(132, y + 32, 4);
        text(n < 0 ? "Slot terbuka" : swap < 1 ? "Memasukkan..." : "Kartu terpasang", 222, y + 34, 14, n < 0 ? accent : GREEN, -1, true, 150);
        if (n < 0) text2("Ketuk kartu di bawah untuk memasukkan", 222, y + 56, 11, DIM, -1, false, 148);
        else {
            text(s.formatted() ? s.minutesFree() + " menit tersisa" : "BELUM DIFORMAT", 222, y + 56, 12, s.formatted() ? CREAM : RED, -1, true, 150);
            button(222, y + 74, 356, y + 112, "KELUARKAN", false, 12, new Runnable() { public void run() { a.ejectCard(); } });
        }
        y += 138;
        if (n < 0) {
            fill(0xFF3A1614); box(10, y, W - 10, y + 40, 10);
            text("TANPA MICROSD DVR TIDAK BISA SIMPAN VIDEO", W / 2, y + 25, 13, RED, 0, true, W - 36);
            y += 50;
        } else {
            y = heading(y, Gear.name(Gear.CARDS[n]) + " \u00b7 " + (s.cardSize() <= 32 ? "FAT32" : "exFAT"));
            String[][] stat = {{"Sisa", String.format(Locale.US, "%.1f GB", s.freeMB() / 1000f)}, {"Rekam", s.minutesFree() + " mnt"}, {"Tulis", Math.round(s.cardSpeed()) + " MB/s"}};
            for (int i = 0; i < 3; i++) {
                float l = 10 + i * 125;
                card(l, y, l + 120, y + 48, false);
                text(stat[i][0], l + 60, y + 18, 10, DIM, 0, false, 0);
                text(stat[i][1], l + 60, y + 38, 14, i == 2 && s.cardSpeed() < s.needSpeed() ? RED : CREAM, 0, true, 110);
            }
            y += 56;
            String[] sizes = Gear.field(Gear.CARDS, n)[1].split(",");
            if (sizes.length > 1) {
                String[] names = new String[sizes.length];
                for (int i = 0; i < sizes.length; i++) names[i] = sizes[i] + " GB";
                y = chips(y, names, Math.min(sizes.length - 1, v[Gear.Rig.CARDGB]), Gear.Rig.CARDGB, 0);
            }
            y = chips(y, Gear.DVR_RATES, v[Gear.Rig.RATE], Gear.Rig.RATE, 0);
            if (s.cardSpeed() < s.needSpeed()) { text("Kartu lambat: frame jatuh dan rekaman berhenti.", 16, y + 10, 11, RED, -1, true, W - 30); y += 22; }
            button(10, y, W / 2 - 4, y + 42, "FORMAT CEPAT", false, 12, new Runnable() { public void run() { a.format(false); } });
            button(W / 2 + 4, y, W - 10, y + 42, "FORMAT PENUH", false, 12, new Runnable() { public void run() { a.format(true); } });
            y += 52;
            String[] files = s.files();
            long sum = 0;
            y = heading(y, "ISI KARTU (simulasi)");
            for (int i = 0; i < files.length; i++) {
                final int k = i;
                String[] f = files[i].split(":");
                sum += Long.parseLong(f[1]);
                boolean broken = sum > s.realSize() * 1000L;
                card(10, y, W - 10, y + 40, false);
                text("DVR_" + (1000 + i) + ".AVI" + (broken ? " RUSAK" : ""), 20, y + 25, 12, broken ? RED : CREAM, -1, true, 150);
                text(f[0] + " dtk \u00b7 " + f[1] + " MB \u00b7 hapus", W - 20, y + 25, 11, DIM, 1, false, 180);
                hit(10, y, W - 10, y + 40, new Runnable() { public void run() { a.deleteFile(k); } });
                y += 46;
            }
            if (files.length == 0) { text("Kosong. File di galeri HP tidak pernah tersentuh.", 16, y + 10, 11, DIM, -1, false, W - 30); y += 24; }
            if (s.usedMB() > s.realSize() * 1000L) { text("KARTU PALSU: kapasitas asli " + s.realSize() + " GB", 16, y + 12, 12, RED, -1, true, W - 30); y += 26; }
        }
        y = heading(y + 4, "PILIH KARTU microSD");
        float w = (W - 20 - 16) / 3;
        for (int i = 0; i < Gear.CARDS.length; i++) {
            final int k = i;
            float l = 10 + (i % 3) * (w + 8), t = y + (i / 3) * 140;
            if (!visible(t, t + 132)) continue;
            card(l, t, l + w, t + 132, n == i);
            sd(l + w / 2 - 31, t + 8, 62, 76, i, firstSize(i));
            String[] f = Gear.field(Gear.CARDS, i);
            text2(f[0], l + w / 2, t + 102, 10.5f, CREAM, 0, true, w - 8);
            text(f[1].replace(",", "/") + " GB", l + w / 2, t + 126, 9.5f, DIM, 0, false, w - 8);
            if (n == i) tick(l + w - 12, t + 12, accent);
            hit(l, t, l + w, t + 132, new Runnable() { public void run() { a.insertCard(k); } });
        }
        return y + ((Gear.CARDS.length + 2) / 3) * 140;
    }

    // ------------------------------------------------------------------ langkah 3
    private float lenses(float y) {
        final int[] v = s.rig.v;
        y = heading(y, "LENSA VIRTUAL");
        float x = chip(14, y, "Lensa 1", slot == 0, new Runnable() { public void run() { slot = 0; a.click(); } });
        chip(x, y, "Lensa 2 (tumpuk)", slot == 1, new Runnable() { public void run() { slot = 1; a.click(); } });
        y += 42;
        final int field = slot == 0 ? Gear.Rig.LENS1 : Gear.Rig.LENS2;
        float w = (W - 20 - 24) / 4;
        for (int i = 0; i < Gear.LENSES.length; i++) {
            final int k = i;
            float l = 10 + (i % 4) * (w + 8), t = y + (i / 4) * 108;
            if (!visible(t, t + 100)) continue;
            final String why = Gear.lensBlock(i, s.cls);
            boolean on = v[field] == i;
            card(l, t, l + w, t + 100, on);
            int kind = Integer.parseInt(Gear.field(Gear.LENSES, i)[1]);
            scene(l + 6, t + 6, l + w - 6, t + 66, kind, 0, false);
            if (i == 0) { line(DIM, 2); dot(l + w / 2, t + 36, 13); seg(l + w / 2 - 9, t + 45, l + w / 2 + 9, t + 27); }
            text2(Gear.name(Gear.LENSES[i]), l + w / 2, t + 79, 9.5f, on ? accent : CREAM, 0, true, w - 6);
            if (why != null) { fill(0xB0101217); box(l, t, l + w, t + 100, 12); text("mount CCTV", l + w / 2, t + 40, 9, RED, 0, true, w - 8); }
            if (on) tick(l + w - 11, t + 11, accent);
            hit(l, t, l + w, t + 100, new Runnable() { public void run() { if (why != null) a.refuse(why); else a.set(field, k); } });
        }
        y += ((Gear.LENSES.length + 3) / 4) * 108;
        y = slider(y, "Kekuatan lensa " + (slot + 1), slot == 0 ? Gear.Rig.AMT1 : Gear.Rig.AMT2, 0, 100, "%");
        y = heading(y + 4, "FLASH DAN LAMPU");
        for (int i = 0; i < Gear.FLASHES.length; i++) {
            final int k = i;
            float l = 10 + (i % 4) * (w + 8), t = y + (i / 4) * 108;
            if (!visible(t, t + 100)) continue;
            boolean on = v[Gear.Rig.FLASH] == i;
            card(l, t, l + w, t + 100, on);
            fill(0xFF07080B); box(l + 6, t + 6, l + w - 6, t + 66, 8);
            String[] f = Gear.field(Gear.FLASHES, i);
            flashArt(l + w / 2, t + 36, Integer.parseInt(f[1]), rgb(f[2]));
            text2(f[0], l + w / 2, t + 79, 9.5f, on ? accent : CREAM, 0, true, w - 6);
            if (on) tick(l + w - 11, t + 11, accent);
            hit(l, t, l + w, t + 100, new Runnable() { public void run() { a.set(Gear.Rig.FLASH, k); } });
        }
        y += ((Gear.FLASHES.length + 3) / 4) * 108;
        y = slider(y, "Kekuatan flash", Gear.Rig.POWER, 0, 100, "%");
        y = slider(y, "Suhu warna (dingin \u2194 hangat)", Gear.Rig.TEMP, -50, 50, "");
        y = slider(y, "BPM strobo", Gear.Rig.BPM, 40, 400, " bpm");
        text("Lampu berkedip bisa memicu kejang. Saat ON, kedip dibatasi 3x/detik.", 16, y + 6, 10.5f, RED, -1, false, W - 30);
        y = chips(y + 16, new String[]{"Peringatan OFF", "Peringatan ON"}, v[Gear.Rig.WARN], Gear.Rig.WARN, 0);
        float cx = chip(14, y + 4, "Muat rig tersimpan", false, new Runnable() { public void run() { a.loadRig(); } });
        chip(cx, y + 4, "Aksesoris rig", false, new Runnable() { public void run() { a.accessories(); } });
        return y + 48;
    }

    private void flashArt(float x, float y, int type, int col) {
        if (type == 0) { line(DIM, 2); dot(x, y, 13); seg(x - 9, y + 9, x + 9, y - 9); return; }
        if (type == 2 || type == 3) { line(alpha(col, 0x44), 13); dot(x, y, 18); line(col, 5); dot(x, y, 18); fill(0xFF1A1C22); dot(x, y, 8); return; }
        if (type == 9) { line(col, 1); for (int i = -2; i <= 2; i++) { seg(x + i * 11, y - 25, x + i * 11, y + 25); seg(x - 28, y + i * 11, x + 28, y + i * 11); } return; }
        if (type == 8) { line(alpha(col, 0x55), 9); seg(x - 22, y + 14, x - 8, y - 14); seg(x - 8, y - 14, x + 8, y + 14); seg(x + 8, y + 14, x + 22, y - 14); line(col, 3); seg(x - 22, y + 14, x - 8, y - 14); seg(x - 8, y - 14, x + 8, y + 14); seg(x + 8, y + 14, x + 22, y - 14); return; }
        if (type == 6 || type == 7) { fill(alpha(col, 0x33)); dot(x, y, 27); fill(0xFF23252C); box(x - 24, y - 13, x + 24, y + 13, 5); fill(col); for (int i = 0; i < 8; i++) dot(x - 16 + (i % 4) * 11, y - 5 + (i / 4) * 11, 3); return; }
        fill(alpha(col, 0x2A)); dot(x, y - 4, 26); fill(alpha(col, 0x44)); dot(x, y - 4, 17);
        line(col, 1.2f); for (int i = 0; i < 8; i++) { float an = i * .785f; seg(x + (float) Math.cos(an) * 12, y - 4 + (float) Math.sin(an) * 12, x + (float) Math.cos(an) * (i % 2 == 0 ? 30 : 22), y - 4 + (float) Math.sin(an) * (i % 2 == 0 ? 30 : 22)); }
        fill(0xFF3A3D46); box(x - 15, y - 10, x + 15, y + 10, 4); fill(col); box(x - 10, y - 6, x + 10, y + 6, 3);
    }

    // ------------------------------------------------------------------ bilah bawah
    private void bottomBar() {
        float t = h - 64, b = h - 14;
        fill(0xFF0C0E12); c.drawRect(0, h - 74, W, h, p);
        if (step == CAPTURE) {
            int dev = s.rig.v[Gear.Rig.DEV];
            text(dev < 0 ? "Belum memilih" : "Terpilih", 14, t + 18, 10, DIM, -1, false, 0);
            text(dev < 0 ? "Ketuk satu kartu" : Gear.DEVICES[dev].name, 14, t + 37, 12, CREAM, -1, true, 140);
            button(166, t, W - 12, b, "LANJUT RANGKAI KABEL \u203a", true, 13, new Runnable() { public void run() { a.step(CABLE); } });
        } else if (step == CABLE) {
            button(12, t, W / 2 - 4, b, "CEK RANTAI", true, 13, new Runnable() { public void run() { showCheck = !showCheck; a.click(); scroll = showCheck ? 200 : 0; } });
            button(W / 2 + 4, t, W - 12, b, "SIMPAN RANGKAIAN", false, 13, new Runnable() { public void run() { a.saveRig(); } });
        } else if (step == CARD) button(12, t, W - 12, b, "LANJUT LENSA & FLASH \u203a", true, 14, new Runnable() { public void run() { a.step(LENS); } });
        else {
            button(12, t, 250, b, "PASANG SETUP REKOMENDASI", true, 12, new Runnable() { public void run() { a.recommend(); } });
            button(258, t, W - 12, b, "Simpan preset", false, 12, new Runnable() { public void run() { a.saveRig(); } });
        }
    }
}
