package com.mora.digcam;

import android.graphics.*;

/** Gambar semua tombol fisik kamera. Hanya memakai android.graphics. */
final class Draw {
    static int INK = 0xFF2B2D31;
    /** Warna muka tombol: terang, tengah, gelap. */
    static int[] FACE = {0xFFFFFFFF, 0xFFD4D7DC, 0xFFA3A7AF};
    /** Warna aksen, diganti oleh tema. */
    static int ORANGE = 0xFFFF8A1F;

    private static int light(float t) { return Theme.mix(ORANGE, 0xFFFFFFFF, t); }

    private static int dark(float t) { return Theme.mix(ORANGE, 0xFF000000, t); }

    private static final int[] CHROME = {0xFFF4F5F7, 0xFF8A8E96, 0xFFDFE1E5, 0xFFFFFFFF, 0xFF9CA0A8, 0xFF70747C, 0xFFD6D8DD, 0xFFF4F5F7};

    private static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        return p;
    }

    private static Paint line(int color, float width) {
        Paint p = fill(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeCap(Paint.Cap.ROUND);
        return p;
    }

    private static Paint vertical(float y0, float y1, int[] colors, float[] pos) {
        Paint p = fill(0xFFFFFFFF);
        p.setShader(new LinearGradient(0, y0, 0, y1, colors, pos, Shader.TileMode.CLAMP));
        return p;
    }

    private static Paint label(int color, float size) {
        Paint p = fill(color);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        return p;
    }

    private static void circle(Canvas c, float x, float y, float r, Paint p) { c.drawCircle(x, y, r, p); }

    /** Bayangan lembut di bawah benda bulat. */
    private static void shade(Canvas c, float x, float y, float r, float d) {
        for (int i = 4; i >= 1; i--) circle(c, x, y + d * 1.6f, r + d * .55f * i, fill(0x14000000));
    }

    /** Tombol pil. lit = sedang aktif (oranye). */
    static void key(Canvas c, float w, float h, float d, boolean pressed, boolean lit) {
        float r = h / 2;
        RectF shadow = new RectF(d * .5f, d * 2, w - d * .5f, h);
        c.drawRoundRect(shadow, r, r, fill(0x45000000));
        RectF well = new RectF(0, 0, w, h - d * 1.5f);
        c.drawRoundRect(well, r, r, vertical(0, h, new int[]{0xFF4E5157, 0xFFB4B7BD}, null));
        float dy = pressed ? d : 0;
        RectF face = new RectF(d * 1.3f, d * 1.1f + dy, w - d * 1.3f, h - d * 2.6f + dy);
        int[] col = lit ? (pressed ? new int[]{dark(.22f), dark(.06f), light(.25f)} : new int[]{light(.55f), light(.08f), dark(.16f)})
                : (pressed ? new int[]{0xFF9498A0, 0xFFBFC2C8, 0xFFD6D8DD} : FACE);
        c.drawRoundRect(face, r, r, vertical(face.top, face.bottom, col, null));
        if (!pressed) {
            c.drawLine(face.left + r * .8f, face.top + d, face.right - r * .8f, face.top + d, line(0xC0FFFFFF, d));
            c.drawLine(face.left + r * .8f, face.bottom - d * .8f, face.right - r * .8f, face.bottom - d * .8f, line(0x30000000, d));
        }
    }

    /** Gerigi melingkar seperti cincin lensa. */
    private static void knurl(Canvas c, float x, float y, float r0, float r1, int count, float d) {
        Paint dark = line(0x66000000, d * .8f), light = line(0x99FFFFFF, d * .8f);
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count, b = a + Math.PI / count * .9;
            c.drawLine(x + (float) Math.cos(a) * r0, y + (float) Math.sin(a) * r0, x + (float) Math.cos(a) * r1, y + (float) Math.sin(a) * r1, dark);
            c.drawLine(x + (float) Math.cos(b) * r0, y + (float) Math.sin(b) * r0, x + (float) Math.cos(b) * r1, y + (float) Math.sin(b) * r1, light);
        }
    }

    private static Paint chrome(float x, float y) {
        Paint p = fill(0xFFFFFFFF);
        p.setShader(new SweepGradient(x, y, CHROME, null));
        return p;
    }

    /** mode: 0 foto, 1 video siap, 2 sedang merekam. */
    static void shutter(Canvas c, float w, float h, float d, boolean pressed, int mode) {
        float x = w / 2, y = h / 2, r = Math.min(w, h) / 2 - d * 4;
        shade(c, x, y, r, d);
        circle(c, x, y, r, chrome(x, y));
        knurl(c, x, y, r * .87f, r * .99f, 60, d);
        circle(c, x, y, r * .86f, vertical(y - r, y + r, new int[]{0xFF8B8F97, 0xFFF2F3F5}, null));
        circle(c, x, y, r * .79f, fill(0xFF35373D));
        float b = r * (pressed ? .71f : .75f), by = y + (pressed ? d : 0);
        int[] col = mode == 0 ? new int[]{0xFFFFFFFF, 0xFFD6D9DE, 0xFF8D9199} : new int[]{0xFFFF8E7A, 0xFFE0301F, 0xFF8E0F06};
        circle(c, x, by, b, vertical(by - b, by + b, col, null));
        // cekungan untuk jari
        int[] dish = mode == 0 ? new int[]{0xFFAEB2BA, 0xFFF6F7F9} : new int[]{0xFFA5170C, 0xFFF8503E};
        circle(c, x, by, b * .68f, vertical(by - b * .68f, by + b * .68f, dish, null));
        circle(c, x, by, b * .68f, line(0x40000000, d));
        RectF arc = new RectF(x - b * .88f, by - b * .88f, x + b * .88f, by + b * .88f);
        c.drawArc(arc, 215, 110, false, line(0xC8FFFFFF, d * 1.4f));
        if (mode == 2) c.drawRoundRect(new RectF(x - r * .2f, by - r * .2f, x + r * .2f, by + r * .2f), d * 2, d * 2, fill(0xFFFFFFFF));
    }

    /**
     * Tombol arah bulat. down: -1 tidak ada, 0 atas, 1 kanan, 2 bawah, 3 kiri, 4 tengah.
     * flash: 0 off, 1 auto, 2 on, 3 senter.
     */
    static void pad(Canvas c, float w, float h, float d, int down, int flash, int timer, int ev) {
        float x = w / 2, y = h / 2, r = Math.min(w, h) / 2 - d * 4;
        shade(c, x, y, r, d);
        circle(c, x, y, r, chrome(x, y));
        circle(c, x, y, r * .935f, fill(0xFF50535A));
        float wr = r * .905f;
        circle(c, x, y, wr, vertical(y - wr, y + wr, FACE, null));
        circle(c, x, y, wr * .985f, line(0x90FFFFFF, d));
        if (down >= 0 && down < 4) {
            RectF a = new RectF(x - wr, y - wr, x + wr, y + wr);
            c.drawArc(a, -135 + down * 90, 90, true, fill(ORANGE & 0x00FFFFFF | 0x55000000));
            c.drawArc(a, -135 + down * 90, 90, true, fill(0x22000000));
        }
        // garis pemisah empat arah
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i;
            float cs = (float) Math.cos(a), sn = (float) Math.sin(a);
            c.drawLine(x + cs * r * .56f, y + sn * r * .56f, x + cs * r * .86f, y + sn * r * .86f, line(0x50000000, d * 1.1f));
            c.drawLine(x + cs * r * .56f + d, y + sn * r * .56f + d * .5f, x + cs * r * .86f + d, y + sn * r * .86f + d * .5f, line(0xB0FFFFFF, d));
        }
        float t = r * .135f, far = r * .71f, side = r * .70f;
        // atas: DISP
        float iy = y - far - r * .045f;
        c.drawRoundRect(new RectF(x - r * .11f, iy - r * .08f, x + r * .11f, iy + r * .055f), d, d, line(INK, d * 1.3f));
        c.drawLine(x - r * .06f, iy - r * .035f, x + r * .03f, iy - r * .035f, line(INK, d));
        c.drawLine(x - r * .06f, iy + r * .01f, x + r * .06f, iy + r * .01f, line(INK, d));
        c.drawText("DISP", x, y - far + r * .15f, label(INK, t));
        // kanan: timer
        float tx = x + side, ty = y - r * .065f;
        int tc = timer > 0 ? dark(.18f) : INK;
        circle(c, tx, ty, r * .09f, line(tc, d * 1.3f));
        c.drawLine(tx, ty, tx, ty - r * .055f, line(tc, d * 1.2f));
        c.drawLine(tx, ty, tx + r * .045f, ty + r * .02f, line(tc, d * 1.2f));
        c.drawLine(tx - r * .03f, ty - r * .125f, tx + r * .03f, ty - r * .125f, line(tc, d * 1.4f));
        c.drawText(timer > 0 ? timer + "s" : "TIMER", tx, y + r * .165f, label(tc, t));
        // bawah: EV
        float by = y + far - r * .065f;
        RectF box = new RectF(x - r * .095f, by - r * .08f, x + r * .095f, by + r * .08f);
        c.drawRoundRect(box, d, d, line(INK, d * 1.2f));
        Path half = new Path();
        half.moveTo(box.left, box.bottom);
        half.lineTo(box.right, box.top);
        half.lineTo(box.right, box.bottom);
        half.close();
        c.drawPath(half, fill(INK));
        c.drawLine(x - r * .065f, by - r * .03f, x - r * .02f, by - r * .03f, line(INK, d));
        c.drawLine(x - r * .0425f, by - r * .052f, x - r * .0425f, by - r * .008f, line(INK, d));
        c.drawLine(x + r * .025f, by + r * .04f, x + r * .065f, by + r * .04f, line(0xFFF4F5F7, d));
        String evs = ev == 0 ? "EV" : "EV" + (ev > 0 ? "+" : "") + ev;
        c.drawText(evs, x, y + far + r * .14f, label(ev != 0 ? dark(.18f) : INK, t));
        // kiri: flash
        float fx = x - side, fy = y - r * .075f;
        int fc = flash > 0 ? dark(.18f) : INK;
        Path bolt = new Path();
        bolt.moveTo(fx + r * .03f, fy - r * .125f);
        bolt.lineTo(fx - r * .065f, fy + r * .02f);
        bolt.lineTo(fx - r * .005f, fy + r * .02f);
        bolt.lineTo(fx - r * .03f, fy + r * .12f);
        bolt.lineTo(fx + r * .065f, fy - r * .025f);
        bolt.lineTo(fx + r * .005f, fy - r * .025f);
        bolt.close();
        c.drawPath(bolt, fill(fc));
        String[] fs = {"OFF", "AUTO", "ON", "LAMP"};
        c.drawText(fs[flash], fx, y + r * .165f, label(fc, t));
        // tengah: FUNC / OK
        float cr = r * .48f;
        circle(c, x, y, cr, fill(0xFF45474E));
        circle(c, x, y, cr * .95f, chrome(x, y));
        knurl(c, x, y, cr * .80f, cr * .945f, 44, d);
        boolean ok = down == 4;
        float fr = cr * .76f, oy = y + (ok ? d : 0);
        circle(c, x, y, fr * 1.04f, fill(ok ? ORANGE : 0xFF5A5D64));
        circle(c, x, oy, fr * .95f, vertical(oy - fr, oy + fr,
                ok ? new int[]{0xFFA9ADB5, 0xFFD5D8DD} : FACE, null));
        c.drawArc(new RectF(x - fr * .82f, oy - fr * .82f, x + fr * .82f, oy + fr * .82f), 210, 120, false, line(0xD0FFFFFF, d * 1.2f));
        c.drawText("FUNC", x, oy - fr * .16f, label(0xFF6A6D74, r * .1f));
        c.drawText("OK", x, oy + fr * .42f, label(INK, r * .215f));
    }

    /** Tuas zoom: atas T (dekat), bawah W (lebar). down: -1, 0 = T, 1 = W. */
    static void rocker(Canvas c, float w, float h, float d, int down) {
        float r = d * 18;
        c.drawRoundRect(new RectF(d * .5f, d * 2.5f, w - d * .5f, h), r, r, fill(0x45000000));
        c.drawRoundRect(new RectF(0, 0, w, h - d * 2), r, r, vertical(0, h, new int[]{0xFF4E5157, 0xFFB4B7BD}, null));
        RectF face = new RectF(d * 1.5f, d * 1.3f, w - d * 1.5f, h - d * 3.3f);
        float mid = face.centerY();
        int[] col = down == 0 ? new int[]{0xFF969AA2, 0xFFC3C6CC, 0xFFE9EBEE, 0xFFB9BCC3, 0xFFF4F5F7}
                : down == 1 ? new int[]{0xFFFFFFFF, 0xFFCDD0D6, 0xFFE9EBEE, 0xFFBDC0C7, 0xFF92969E}
                : new int[]{FACE[0], FACE[1], Theme.mix(FACE[0], FACE[1], .4f), FACE[1], FACE[2]};
        c.drawRoundRect(face, r - d, r - d, vertical(face.top, face.bottom, col, new float[]{0, .36f, .5f, .64f, 1}));
        c.drawLine(face.left + r * .7f, face.top + d, face.right - r * .7f, face.top + d, line(0xC0FFFFFF, d));
        // gerigi pegangan di tengah
        for (int i = -2; i <= 2; i++) {
            float y = mid + i * d * 3.6f;
            c.drawLine(w * .3f, y, w * .7f, y, line(0x70000000, d * 1.2f));
            c.drawLine(w * .3f, y + d * 1.2f, w * .7f, y + d * 1.2f, line(0xC8FFFFFF, d));
        }
        float t = d * 15;
        float ty = face.top + d * 17, wy = face.bottom - d * 9;
        int tc = down == 0 ? dark(.18f) : INK, wc = down == 1 ? dark(.18f) : INK;
        c.drawText("T", w / 2 - d * 9, ty, label(tc, t));
        c.drawText("W", w / 2 - d * 9, wy, label(wc, t));
        float px = w / 2 + d * 10, l = d * 5;
        float py = ty - d * 5.4f, my = wy - d * 5.4f;
        c.drawLine(px - l, py, px + l, py, line(tc, d * 2.2f));
        c.drawLine(px, py - l, px, py + l, line(tc, d * 2.2f));
        c.drawLine(px - l, my, px + l, my, line(wc, d * 2.2f));
    }

    /** Bingkai layar: cincin krom lalu kaca hitam. */
    static void bezel(Canvas c, float w, float h, float d) {
        float r = d * 16;
        c.drawRoundRect(new RectF(d, d * 2.5f, w - d, h), r, r, fill(0x45000000));
        c.drawRoundRect(new RectF(0, 0, w, h - d), r, r, vertical(0, h, new int[]{0xFFFFFFFF, 0xFF9CA0A8, 0xFF70747C, 0xFFE4E6EA}, new float[]{0, .06f, .94f, 1}));
        c.drawRoundRect(new RectF(d * 2.5f, d * 2.5f, w - d * 2.5f, h - d * 3.5f), r - d * 2, r - d * 2,
                vertical(0, h, new int[]{0xFF2C2D32, 0xFF0B0B0D}, null));
    }

    /** Sekrup kecil di bodi. */
    static void screw(Canvas c, float x, float y, float d) {
        circle(c, x, y, d * 3.6f, fill(0x40000000));
        circle(c, x, y, d * 2.9f, vertical(y - d * 3, y + d * 3, new int[]{0xFFEDEEF1, 0xFF7E828A}, null));
        c.drawLine(x - d * 1.7f, y + d * 1.1f, x + d * 1.7f, y - d * 1.1f, line(0xFF4A4D53, d));
    }
}
