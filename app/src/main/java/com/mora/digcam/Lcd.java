package com.mora.digcam;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.Locale;

/** Tulisan dan ikon di layar LCD: info kamera, fokus, wajah, lensa, menu, dan mode putar. */
final class Lcd extends View {
    static final int SEARCH = 1, LOCKED = 2, FAILED = 3;

    // status yang diisi activity
    String scene = "", mode = "FOTO", size = "3M", message = "", count = "", exposure = "", playText = "";
    String wb = "", roll = "", media = "", bendTag = "";
    boolean rec, second, playing, video, faceOn = true, glitchable;
    int flashMode, timer, ev, battery = 100, shots, display, focus, chip;
    float zoom = 1, minZoom = 1, maxZoom = 4, tapX = -1, tapY, level = 999;
    long zoomUntil, recStart, bootUntil, tapUntil;
    String[] chips = new String[0];
    float[][] faces = new float[0][];
    int skin; // jenis alat, lihat Skin
    boolean prism, locked;
    String storage = "";
    // menu: tabs != null berarti menu pengaturan; kalau null berarti pilihan konfirmasi
    String[] tabs;
    String[][] items;
    String title = "";
    int tab, cursor;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;

    Lcd(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
    }

    private void text(Canvas c, String s, float x, float y, float size, int color, Paint.Align a) {
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextSize(size * d);
        p.setTextAlign(a);
        p.setColor(color);
        p.setShadowLayer(3, 1, 1, 0xFF000000);
        c.drawText(s, x, y, p);
        p.clearShadowLayer();
    }

    private void box(Canvas c, float l, float t, float r, float b, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawRect(l, t, r, b, p);
    }

    /** SETUP dibagi tepat 2 halaman; tab lain satu halaman. */
    int pageSize() {
        if (items == null || items.length == 0) return 1;
        return tabs != null && tab == 3 ? (items.length + 1) / 2 : items.length;
    }

    int pageCount() {
        return items == null || items.length == 0 ? 1 : (items.length + pageSize() - 1) / pageSize();
    }

    int page() {
        return Math.max(0, Math.min(pageCount() - 1, cursor / pageSize()));
    }

    private int pageStart() { return page() * pageSize(); }

    private int visibleCount() {
        return items == null ? 0 : Math.min(pageSize(), items.length - pageStart());
    }

    /** Pindah halaman SETUP; kursor ke item pertama halaman tujuan. */
    boolean movePage(int dir) {
        int next = page() + dir;
        if (items == null || next < 0 || next >= pageCount()) return false;
        cursor = next * pageSize();
        invalidate();
        return true;
    }

    /** Tinggi baris menu halaman aktif. */
    private float row() {
        int n = Math.max(1, visibleCount());
        return Math.min(36 * d, (getHeight() - (pageCount() > 1 ? 88 : 68) * d) / n);
    }

    int rowAt(float y) {
        if (items == null || y < 42 * d || y >= getHeight() - (pageCount() > 1 ? 46 : 26) * d) return -1;
        int i = (int) ((y - 42 * d) / row());
        return i < visibleCount() ? pageStart() + i : -1;
    }

    /** Tombol besar sendiri di bawah menu: halaman 1 ke 2, halaman 2 balik ke 1. */
    int pageAt(float x, float y) {
        if (items == null || pageCount() < 2 || y < getHeight() - 44 * d) return 0;
        return page() == 0 ? 1 : -1;
    }

    int tabAt(float x, float y) {
        if (items == null || tabs == null || y > 40 * d) return -1;
        return Math.min(tabs.length - 1, (int) (x * tabs.length / getWidth()));
    }

    private float chipLeft(int i) { return getWidth() / 2f - chips.length * 23 * d + i * 46 * d; }

    private float chipY() { return getHeight() - 62 * d; }

    int chipAt(float x, float y) {
        if (items != null || playing || display == 2 || Math.abs(y - chipY()) > 20 * d) return -1;
        for (int i = 0; i < chips.length; i++)
            if (x >= chipLeft(i) && x < chipLeft(i) + 46 * d) return i;
        return -1;
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (items != null) menu(c, w, h);
        else if (playing) playback(c, w, h);
        else camera(c, w, h);
        boot(c, w, h);
    }

    /** Animasi layar menyala. */
    private void boot(Canvas c, float w, float h) {
        long left = bootUntil - SystemClock.elapsedRealtime();
        if (left <= 0) return;
        int a = (int) Math.min(255, left * 255 / 350);
        box(c, 0, 0, w, h, Color.argb(a, 8, 8, 10));
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(Color.argb(a, 244, 239, 230));
        p.setTextSize(34 * d);
        c.drawText("M O R A", w / 2, h / 2, p);
        p.setColor(Color.argb(a, 255, 138, 31));
        p.setTextSize(13 * d);
        c.drawText("DIGCAM DC-3", w / 2, h / 2 + 26 * d, p);
        postInvalidateOnAnimation();
    }

    private void playback(Canvas c, float w, float h) {
        box(c, 0, 0, w, 30 * d, 0x77000000);
        box(c, 0, h - 28 * d, w, h, 0x77000000);
        text(c, video ? "▶ VIDEO" : "▶ PLAY", 12 * d, 20 * d, 14, Color.WHITE, Paint.Align.LEFT);
        text(c, playText, w - 12 * d, 20 * d, 13, Color.WHITE, Paint.Align.RIGHT);
        if (video) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x88000000);
            c.drawCircle(w / 2, h / 2, 30 * d, p);
            text(c, "▶", w / 2 + 3 * d, h / 2 + 9 * d, 26, Color.WHITE, Paint.Align.CENTER);
        }
        text(c, "◀ ▶ geser    OK: buka    MENU: bagikan/hapus", w / 2, h - 9 * d, 12, Color.WHITE, Paint.Align.CENTER);
        if (!message.isEmpty()) text(c, message, w / 2, h * .8f, 15, Color.WHITE, Paint.Align.CENTER);
    }

    private void camera(Canvas c, float w, float h) {
        if (locked) {
            if (!message.isEmpty()) text(c, message, w / 2, h - 12 * d, 14, Color.WHITE, Paint.Align.CENTER);
            return;
        }
        if (display == 1) {
            for (int i = 1; i < 3; i++) {
                box(c, w * i / 3, 0, w * i / 3 + 2, h, 0x80FFFFFF);
                box(c, 0, h * i / 3, w, h * i / 3 + 2, 0x80FFFFFF);
            }
            if (level < 900) horizon(c, w, h);
        }
        if (faceOn) faceBoxes(c, w, h);
        if (focus > 0) brackets(c, w, h);
        if (!count.isEmpty()) text(c, count, w / 2, h / 2 + 30 * d, 90, Color.WHITE, Paint.Align.CENTER);
        if (!message.isEmpty()) text(c, message, w / 2, h * .70f, 15, Color.WHITE, Paint.Align.CENTER);
        if (rec) {
            long s = (SystemClock.elapsedRealtime() - recStart) / 1000;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFF2D20);
            c.drawCircle(w - 78 * d, 62 * d, 5 * d, p);
            text(c, String.format(Locale.US, "%02d:%02d", s / 60, s % 60), w - 12 * d, 67 * d, 15, Color.WHITE, Paint.Align.RIGHT);
            if (glitchable) text(c, "sentuh layar = glitch", w / 2, h - 44 * d, 11, Color.WHITE, Paint.Align.CENTER);
            postInvalidateDelayed(500);
        }
        zoomBar(c, w);
        if (display == 2) return;
        if (prism) {
            text(c, "PRISM  " + (rec ? "\u25CF REC" : "STBY"), w / 2, 46 * d, 14, rec ? 0xFFFF4535 : 0xFF9DFF70, Paint.Align.CENTER);
            text(c, "BAT " + battery + "%  \u00B7  SISA " + storage, w / 2, 62 * d, 11, Color.WHITE, Paint.Align.CENTER);
        } else device(c, w, h);
        chipRow(c);
        if (!media.isEmpty()) text(c, media, w - 12 * d, h - 28 * d, 14, Color.WHITE, Paint.Align.RIGHT);
        if (!bendTag.isEmpty()) text(c, bendTag, w / 2, 80 * d, 12, 0xFFFF9A2E, Paint.Align.CENTER);
        text(c, mode, 12 * d, 22 * d, 14, Color.WHITE, Paint.Align.LEFT);
        text(c, "[" + shots + "]", w - 48 * d, 22 * d, 13, Color.WHITE, Paint.Align.RIGHT);
        battery(c, w);
        if (!roll.isEmpty()) text(c, roll, w - 12 * d, 44 * d, 12, Draw.ORANGE, Paint.Align.RIGHT);
        float y = 42 * d;
        text(c, size, 12 * d, y, 12, Color.WHITE, Paint.Align.LEFT); y += 18 * d;
        String[] fs = {"⚡ OFF", "⚡ AUTO", "⚡ ON", "⚡ SENTER"};
        text(c, fs[flashMode], 12 * d, y, 12, flashMode > 0 ? Draw.ORANGE : Color.WHITE, Paint.Align.LEFT); y += 18 * d;
        if (timer > 0) { text(c, "TIMER " + timer + "s", 12 * d, y, 12, Draw.ORANGE, Paint.Align.LEFT); y += 18 * d; }
        if (ev != 0) { text(c, "EV " + (ev > 0 ? "+" : "") + ev, 12 * d, y, 12, Color.WHITE, Paint.Align.LEFT); y += 18 * d; }
        if (!wb.isEmpty()) text(c, "WB " + wb, 12 * d, y, 12, Color.WHITE, Paint.Align.LEFT);
        text(c, scene, 12 * d, h - 28 * d, 15, Draw.ORANGE, Paint.Align.LEFT);
        text(c, exposure, 12 * d, h - 10 * d, 11, Color.WHITE, Paint.Align.LEFT);
        if (second) text(c, "● JEPRET KE-2", w / 2, 80 * d, 14, Draw.ORANGE, Paint.Align.CENTER);
    }

    private void stroke(int color, float width) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width * d);
        p.setColor(color);
    }

    private void corners(Canvas c, float l, float t, float r, float b, float k) {
        for (int i = 0; i < 4; i++) {
            float x = i % 2 == 0 ? l : r, y = i < 2 ? t : b;
            c.drawLine(x, y, x + (i % 2 == 0 ? k : -k), y, p);
            c.drawLine(x, y, x, y + (i < 2 ? k : -k), p);
        }
    }

    /** Hiasan jendela bidik sesuai alat. Hanya di layar, tidak ikut ke foto/video. */
    private void device(Canvas c, float w, float h) {
        float cx = w / 2, cy = h / 2, top = 48 * d;
        int white = 0xB0FFFFFF;
        if (skin == Skin.SLR) {
            stroke(white, 1);
            c.drawCircle(cx, cy, 38 * d, p);
            c.drawCircle(cx, cy, 14 * d, p);
            c.drawLine(cx - 14 * d, cy, cx + 14 * d, cy, p);
            for (int i = -2; i <= 2; i++) c.drawLine(w - 14 * d, cy + i * 22 * d, w - (i == 0 ? 30 : 22) * d, cy + i * 22 * d, p);
        } else if (skin == Skin.RANGE) {
            stroke(0xD0FFE9B0, 2);
            corners(c, w * .09f, h * .11f, w * .91f, h * .84f, 26 * d);
            stroke(0x90FFE9B0, 1);
            c.drawRect(cx - 20 * d, cy - 13 * d, cx + 20 * d, cy + 13 * d, p);
        } else if (skin == Skin.MEDIUM) {
            float s = Math.min(w, h) * .84f;
            stroke(0x80FFFFFF, 1);
            c.drawRect(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2, p);
            c.drawLine(cx - s / 2, cy, cx + s / 2, cy, p);
            c.drawLine(cx, cy - s / 2, cx, cy + s / 2, p);
        } else if (skin == Skin.CINE) {
            stroke(white, 1.5f);
            c.drawRoundRect(new RectF(w * .07f, h * .09f, w * .93f, h * .86f), 18 * d, 18 * d, p);
            c.drawLine(cx - 10 * d, cy, cx + 10 * d, cy, p);
            c.drawLine(cx, cy - 10 * d, cx, cy + 10 * d, p);
            text(c, "24 FPS", cx, top, 12, Color.WHITE, Paint.Align.CENTER);
        } else if (skin == Skin.CAMCORDER) {
            stroke(white, 2);
            corners(c, w * .28f, h * .34f, w * .72f, h * .64f, 14 * d);
            text(c, rec ? "\u25CF REC  SP" : "STBY  SP", cx, top, 13, rec ? 0xFFFF4535 : Color.WHITE, Paint.Align.CENTER);
        } else if (skin == Skin.BROADCAST) {
            stroke(0x70FFFFFF, 1);
            c.drawRect(w * .05f, h * .05f, w * .95f, h * .95f, p);
            stroke(0x50FFFFFF, 1);
            c.drawRect(w * .10f, h * .10f, w * .90f, h * .90f, p);
            long s = rec ? (SystemClock.elapsedRealtime() - recStart) / 1000 : 0;
            text(c, String.format(Locale.US, "TC 00:%02d:%02d", s / 60, s % 60), cx, top, 12, Color.WHITE, Paint.Align.CENTER);
        } else if (skin == Skin.CCTV) {
            stroke(white, 1.5f);
            corners(c, w * .04f, h * .05f, w * .96f, h * .95f, 20 * d);
            text(c, "CAM 01  " + (rec ? "REC" : "LIVE"), cx, top, 13, rec ? 0xFFFF4535 : 0xFF9DFFB0, Paint.Align.CENTER);
        } else if (skin == Skin.NIGHT) {
            stroke(0xB070FF50, 1.5f);
            c.drawCircle(cx, cy, Math.min(w, h) * .30f, p);
            float k = Math.min(w, h) * .38f, gap = 12 * d;
            c.drawLine(cx - k, cy, cx - gap, cy, p);
            c.drawLine(cx + gap, cy, cx + k, cy, p);
            c.drawLine(cx, cy - k, cx, cy - gap, p);
            c.drawLine(cx, cy + gap, cx, cy + k, p);
            text(c, "IR ON", cx, top, 12, 0xFF9DFF70, Paint.Align.CENTER);
        } else if (skin == Skin.HANDHELD) {
            stroke(0xFF8BAC0F, 6);
            c.drawRect(3 * d, 3 * d, w - 3 * d, h - 3 * d, p);
            stroke(0xFF0F380F, 2);
            c.drawRect(8 * d, 8 * d, w - 8 * d, h - 8 * d, p);
            text(c, "SHOOT  VIEW  PRINT", cx, top, 12, 0xFF9BCF3F, Paint.Align.CENTER);
        } else if (skin == Skin.PISTOL) {
            stroke(0xC0FF3A2A, 1.5f);
            corners(c, w * .12f, h * .14f, w * .88f, h * .80f, 22 * d);
            c.drawCircle(cx, cy, 6 * d, p);
            text(c, "\u25CF " + (rec ? "REC" : "ARMED"), cx, top, 13, 0xFFFF4535, Paint.Align.CENTER);
        } else if (skin == Skin.INSTANT) {
            text(c, "\u25A0 FILM SIAP", cx, top, 12, Color.WHITE, Paint.Align.CENTER);
        }
    }

    private void chipRow(Canvas c) {
        for (int i = 0; i < chips.length; i++) {
            float x = chipLeft(i) + 23 * d, y = chipY();
            p.setStyle(Paint.Style.FILL);
            p.setColor(i == chip ? Draw.ORANGE & 0x00FFFFFF | 0xE6000000 : 0x80000000);
            c.drawCircle(x, y, 17 * d, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(d);
            p.setColor(0x99FFFFFF);
            c.drawCircle(x, y, 17 * d, p);
            text(c, chips[i], x, y + 4 * d, chips[i].length() > 4 ? 9 : 11, Color.WHITE, Paint.Align.CENTER);
        }
    }

    private void faceBoxes(Canvas c, float w, float h) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * d);
        p.setColor(0xFFFFE14D);
        for (float[] f : faces) {
            float l = f[0] * w, t = f[1] * h, r = f[2] * w, b = f[3] * h, k = (r - l) * .22f;
            for (int i = 0; i < 4; i++) {
                float x = i % 2 == 0 ? l : r, y = i < 2 ? t : b;
                c.drawLine(x, y, x + (i % 2 == 0 ? k : -k), y, p);
                c.drawLine(x, y, x, y + (i < 2 ? k : -k), p);
            }
        }
    }

    /** Waterpass: garis hijau kalau HP sudah lurus. */
    private void horizon(Canvas c, float w, float h) {
        float a = (float) Math.toRadians(level);
        float dx = (float) Math.cos(a) * w * .22f, dy = (float) Math.sin(a) * w * .22f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.5f * d);
        p.setColor(Math.abs(level) < 1.2f ? 0xFF4CFF62 : 0xFFFFFFFF);
        c.drawLine(w / 2 - dx, h / 2 - dy, w / 2 + dx, h / 2 + dy, p);
        c.drawLine(w / 2 - w * .34f, h / 2, w / 2 - w * .25f, h / 2, p);
        c.drawLine(w / 2 + w * .25f, h / 2, w / 2 + w * .34f, h / 2, p);
    }

    private void battery(Canvas c, float w) {
        float bx = w - 38 * d, by = 11 * d;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f * d);
        p.setColor(Color.WHITE);
        c.drawRect(bx, by, bx + 24 * d, by + 12 * d, p);
        box(c, bx + 24 * d, by + 3 * d, bx + 27 * d, by + 9 * d, Color.WHITE);
        int bars = battery > 66 ? 3 : battery > 33 ? 2 : 1;
        for (int i = 0; i < bars; i++)
            box(c, bx + (2 + i * 7) * d, by + 2 * d, bx + (8 + i * 7) * d, by + 10 * d, bars == 1 ? 0xFFFF4535 : Color.WHITE);
    }

    private void zoomBar(Canvas c, float w) {
        if (SystemClock.elapsedRealtime() >= zoomUntil) return;
        float x0 = w * .3f, x1 = w * .7f, zy = 22 * d;
        box(c, x0 - 16 * d, zy - 10 * d, x1 + 16 * d, zy + 8 * d, 0x88000000);
        box(c, x0, zy - 2 * d, x1, zy + d, Color.WHITE);
        float zx = x0 + (x1 - x0) * (zoom - minZoom) / Math.max(.1f, maxZoom - minZoom);
        box(c, zx - 3 * d, zy - 8 * d, zx + 3 * d, zy + 6 * d, Draw.ORANGE);
        text(c, "W", x0 - 9 * d, zy + 4 * d, 11, Color.WHITE, Paint.Align.CENTER);
        text(c, "T", x1 + 9 * d, zy + 4 * d, 11, Color.WHITE, Paint.Align.CENTER);
        text(c, String.format(Locale.US, "x%.1f", zoom), w / 2, zy + 26 * d, 13, Color.WHITE, Paint.Align.CENTER);
        postInvalidateDelayed(300);
    }

    /** Kotak fokus: putih = mencari, hijau = terkunci, merah = gagal. */
    private void brackets(Canvas c, float w, float h) {
        boolean tap = tapX >= 0;
        float s = (tap ? 30 : 44) * d, l = (tap ? 10 : 14) * d;
        float cx = tap ? tapX * w : w / 2, cy = tap ? tapY * h : h / 2;
        p.setColor(focus == LOCKED ? 0xFF4CFF62 : focus == FAILED ? 0xFFFF4535 : Color.WHITE);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.5f * d);
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) {
            c.drawLine(cx + a * s, cy + b * s, cx + a * (s - l), cy + b * s, p);
            c.drawLine(cx + a * s, cy + b * s, cx + a * s, cy + b * (s - l), p);
        }
    }

    private String fit(String s, float size, float maxWidth) {
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextSize(size * d);
        if (p.measureText(s) <= maxWidth) return s;
        String out = s;
        while (out.length() > 1 && p.measureText(out + "…") > maxWidth)
            out = out.substring(0, out.length() - 1);
        return out + "…";
    }

    private void menu(Canvas c, float w, float h) {
        box(c, 0, 0, w, h, Theme.now.menu);
        if (tabs != null) {
            for (int i = 0; i < tabs.length; i++) {
                float l = w * i / tabs.length, r = w * (i + 1) / tabs.length;
                box(c, l, 0, r - d, 36 * d, i == tab ? Theme.now.tab : Theme.now.tabOff);
                text(c, tabs[i], (l + r) / 2, 24 * d, 15, i == tab ? Color.WHITE : 0xFFB6BCCB, Paint.Align.CENTER);
            }
            box(c, 0, 36 * d, w, 38 * d, Theme.now.tab);
        } else {
            box(c, 0, 0, w, 36 * d, Theme.now.tab);
            text(c, title, 14 * d, 24 * d, 15, Color.WHITE, Paint.Align.LEFT);
        }
        float r = row();
        float size = Math.max(12, Math.min(16, r / d * .72f));
        float valueSize = Math.max(11, size - 1.5f);
        int start = pageStart(), end = start + visibleCount();
        for (int i = start; i < end; i++) {
            float y = 42 * d + (i - start) * r;
            if (i == cursor) box(c, 6 * d, y, w - 6 * d, y + r - 2 * d, Draw.ORANGE);
            else box(c, 10 * d, y + r - d, w - 10 * d, y + r, 0x22FFFFFF);
            float base = y + r / 2 + size * d * .34f;
            String value = items[i].length > 1 ? items[i][1] : "";
            float valueWidth = value.length() == 0 ? 0 : Math.min(w * .42f, value.length() * valueSize * d * .52f);
            text(c, fit(items[i][0], size, w - 34 * d - valueWidth), 14 * d, base, size, Color.WHITE, Paint.Align.LEFT);
            if (value.length() > 0)
                text(c, fit(value, valueSize, w * .42f), w - 14 * d, base, valueSize,
                        i == cursor ? Color.WHITE : Theme.mix(Draw.ORANGE, 0xFFFFFFFF, .45f), Paint.Align.RIGHT);
        }
        if (tabs != null && pageCount() > 1) {
            float top = h - 42 * d;
            p.setStyle(Paint.Style.FILL);
            p.setColor(Draw.ORANGE);
            c.drawRoundRect(new RectF(8 * d, top, w - 8 * d, h - 5 * d), 10 * d, 10 * d, p);
            String label = page() == 0
                    ? "SETUP 1/2   •   HALAMAN 2  ›"
                    : "‹  HALAMAN 1   •   SETUP 2/2";
            text(c, label, w / 2, h - 17 * d, 15, Color.WHITE, Paint.Align.CENTER);
        } else if (tabs != null) {
            text(c, "◀▶ tab   OK ubah   MENU tutup", w / 2, h - 8 * d, 11.5f, 0xFFB6BCCB, Paint.Align.CENTER);
        }
    }
}
