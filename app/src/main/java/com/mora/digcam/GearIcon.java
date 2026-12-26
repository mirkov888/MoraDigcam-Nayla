package com.mora.digcam;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Ikon alat yang digambar sendiri di bidang 24x24. */
final class GearIcon extends Drawable {
    static final int CAPTURE = 0, FIREWIRE = 1, DVR = 2, GAMELINK = 3, FLOPPY = 4, CABLE = 5, SDCARD = 6, LENS = 7, FLASH = 8, BATTERY = 9,
            TAPE = 10, FILM = 11, MIC = 12, SUPPORT = 13, MONITOR = 14, SPEAKER = 15, PHONE = 16, ASSIST = 17, NONE = 18;

    private final int kind, color, variant, size;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Canvas c;

    GearIcon(int kind, int color, int variant, int size) {
        this.kind = kind;
        this.color = color;
        this.variant = variant;
        this.size = size;
        setBounds(0, 0, size, size);
    }

    @Override public int getIntrinsicWidth() { return size; }
    @Override public int getIntrinsicHeight() { return size; }
    @Override public void setAlpha(int a) {}
    @Override public void setColorFilter(ColorFilter f) {}
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

    private void fill(int col) { p.setStyle(Paint.Style.FILL); p.setColor(col); }
    private void line(int col, float w) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(col); }
    private void box(float l, float t, float r, float b, float round) { c.drawRoundRect(new RectF(l, t, r, b), round, round, p); }
    private void dot(float x, float y, float r) { c.drawCircle(x, y, r, p); }
    private void seg(float x1, float y1, float x2, float y2) { c.drawLine(x1, y1, x2, y2, p); }

    private void poly(float... v) {
        Path path = new Path();
        path.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) path.lineTo(v[i], v[i + 1]);
        path.close();
        c.drawPath(path, p);
    }

    /** Campur warna dengan putih (k>0) atau hitam (k<0); ikon gelap tetap terbaca di latar gelap. */
    private static int shade(int col, float k) {
        int to = k > 0 ? 255 : 0;
        float a = Math.abs(k);
        int r = (col >> 16) & 255, g = (col >> 8) & 255, b = col & 255;
        return 0xFF000000 | Math.round(r + (to - r) * a) << 16 | Math.round(g + (to - g) * a) << 8 | Math.round(b + (to - b) * a);
    }

    private static int lum(int col) { return (((col >> 16) & 255) * 3 + ((col >> 8) & 255) * 6 + (col & 255)) / 10; }

    @Override
    public void draw(Canvas canvas) {
        c = canvas;
        c.save();
        c.translate(getBounds().left, getBounds().top);
        c.scale(getBounds().width() / 24f, getBounds().height() / 24f);
        int body = color, edge = lum(color) < 70 ? shade(color, .55f) : shade(color, .3f);
        int ink = lum(color) > 150 ? 0xFF202228 : 0xFFF2F3F6;
        switch (kind) {
            case CAPTURE:
                fill(body); box(3, 8, 17, 16, 2.5f);
                line(edge, 1); box(3, 8, 17, 16, 2.5f);
                fill(0xFFB8BCC4); box(17, 9.5f, 22, 14.5f, .5f);
                fill(0xFFF2C81E); dot(2.5f, 9.5f, 1.4f);
                fill(0xFFF4F4F4); dot(2.5f, 12, 1.4f);
                fill(0xFFE0392C); dot(2.5f, 14.5f, 1.4f);
                fill(ink); box(6, 11, 13, 13, 1);
                break;
            case FIREWIRE:
                fill(body); box(2, 7, 22, 17, 1.5f);
                line(edge, 1); box(2, 7, 22, 17, 1.5f);
                fill(0xFF111216); poly(5, 10, 9, 10, 10, 11.5f, 10, 14, 5, 14);
                fill(ink); dot(14, 12, 1.6f); dot(18.5f, 12, 1.6f);
                fill(0xFF54D66A); dot(20, 9, .8f);
                break;
            case DVR:
                fill(body); box(3, 4, 21, 20, 2);
                line(edge, 1); box(3, 4, 21, 20, 2);
                fill(0xFF3C78C8); box(5, 6, 19, 14, .8f);
                fill(0xFFF2F3F6); poly(10.5f, 8, 10.5f, 12, 14.5f, 10);
                fill(0xFFE0392C); dot(7, 17, 1.2f);
                fill(ink); box(11, 16.3f, 13.5f, 17.7f, .4f); box(15.5f, 16.3f, 18, 17.7f, .4f);
                break;
            case GAMELINK:
                fill(body); box(5, 3, 19, 21, 2);
                fill(0xFF9BBC0F); box(7, 5, 17, 12, .5f);
                fill(0xFFF2F3F6); box(8, 15, 10, 19, .3f); box(7, 16, 11, 18, .3f);
                fill(0xFFE0392C); dot(14, 17.5f, 1.2f); dot(16.5f, 15.5f, 1.2f);
                break;
            case FLOPPY:
                fill(0xFF2C54A0); poly(3, 3, 18, 3, 21, 6, 21, 21, 3, 21);
                fill(0xFFB8BCC4); box(7, 3, 16, 9, .3f);
                fill(0xFF2C54A0); box(12.5f, 4, 14.5f, 8, .2f);
                fill(0xFFF2F3F6); box(6, 12, 18, 21, .5f);
                line(0xFF70747C, .8f); seg(8, 15, 16, 15); seg(8, 18, 16, 18);
                break;
            case CABLE: cable(); break;
            case SDCARD:
                fill(body); poly(6, 2, 15, 2, 19, 6, 19, 22, 6, 22);
                line(edge, 1); poly(6, 2, 15, 2, 19, 6, 19, 22, 6, 22);
                fill(0xFFE8B83C); for (int i = 0; i < 4; i++) box(7.5f + i * 2.2f, 3.5f, 8.9f + i * 2.2f, 7.5f, .2f);
                fill(ink); box(8, 11, 17, 13.5f, .4f); box(8, 16, 14, 18, .4f);
                break;
            case LENS: lens(); break;
            case FLASH: flash(); break;
            case BATTERY:
                fill(0xFFB8BCC4); box(9, 2, 15, 5, .8f);
                fill(body);
                if (variant == 2) { poly(7, 4.5f, 17, 4.5f, 20, 13, 17, 22, 7, 22, 4, 13); line(edge, 1); poly(7, 4.5f, 17, 4.5f, 20, 13, 17, 22, 7, 22, 4, 13); }
                else { box(6, 4.5f, 18, 22, 2); line(edge, 1); box(6, 4.5f, 18, 22, 2); }
                if (variant == 2) { line(ink, 1.8f); seg(12, 9, 12, 14.5f); fill(ink); dot(12, 18, 1.2f); }
                else if (variant == 1) { line(ink, 1.8f); seg(9.5f, 11, 9.5f, 10); seg(9.5f, 10, 14.5f, 10); seg(14.5f, 10, 14.5f, 13); seg(14.5f, 13, 12, 15); seg(12, 15, 12, 16); fill(ink); dot(12, 19, 1.1f); }
                else { fill(ink); poly(13.5f, 8, 8.5f, 14.5f, 11.5f, 14.5f, 10.5f, 19.5f, 15.5f, 12.5f, 12.5f, 12.5f); }
                break;
            case TAPE:
                fill(body); box(2, 6, 22, 19, 1.5f);
                line(edge, 1); box(2, 6, 22, 19, 1.5f);
                fill(0xFFF2F3F6); box(4, 8, 20, 11, .4f);
                fill(0xFF14151A); box(5, 12, 19, 17, 2.5f);
                line(0xFFF2F3F6, 1.1f); dot(8.5f, 14.5f, 1.5f); dot(15.5f, 14.5f, 1.5f);
                if (variant == 1) { fill(0xFF7FA050); dot(17, 8, 1.6f); dot(4.5f, 17, 1.3f); }
                break;
            case FILM:
                fill(0xFF70747C); box(8, 2, 14, 5, .8f);
                fill(body); box(5, 4.5f, 17, 22, 1.5f);
                line(edge, 1); box(5, 4.5f, 17, 22, 1.5f);
                fill(0xFF6B3A1E); poly(17, 9, 22, 9, 22, 19, 17, 20);
                fill(0xFFF2F3F6); box(18.3f, 10.5f, 19.8f, 12, .2f); box(18.3f, 16, 19.8f, 17.5f, .2f);
                fill(ink); box(7, 10, 15, 12.5f, .4f); box(7, 15, 12, 16.5f, .4f);
                break;
            case MIC: mic(); break;
            case SUPPORT: support(); break;
            case MONITOR:
                fill(0xFF2B2E36); box(2, 4, 22, 17, 1.5f);
                fill(body); box(4, 6, 20, 15, .5f);
                line(0xFFF2F3F6, 1); seg(6, 13, 9, 9); seg(9, 9, 12, 12); seg(12, 12, 15, 8); seg(15, 8, 18, 11);
                line(0xFFB8BCC4, 1.6f); seg(12, 17, 12, 20); seg(8, 20.5f, 16, 20.5f);
                break;
            case SPEAKER:
                fill(body); poly(4, 9, 8, 9, 13, 4.5f, 13, 19.5f, 8, 15, 4, 15);
                line(body, 1.8f);
                if (variant == 0) { seg(16, 9, 21, 15); seg(21, 9, 16, 15); }
                else { seg(16, 10, 17, 12); seg(17, 12, 16, 14); if (variant > 1) { seg(19, 7, 21, 12); seg(21, 12, 19, 17); } }
                break;
            case PHONE:
                fill(body); box(6, 2, 18, 22, 2.5f);
                fill(0xFF14151A); box(7.5f, 4.5f, 16.5f, 18.5f, .8f);
                fill(ink); dot(12, 20.3f, .9f);
                break;
            case ASSIST:
                line(body, 1.6f); box(3, 5, 21, 19, 1.5f);
                fill(body);
                if (variant == 0) { fill(0xFF3C78FF); box(5, 7, 9, 17, 0); fill(0xFF54D66A); box(10, 7, 14, 17, 0); fill(0xFFFF5A4C); box(15, 7, 19, 17, 0); }
                else if (variant == 1) { line(body, 1.6f); seg(6, 17, 12, 7); seg(11, 17, 17, 7); }
                else if (variant == 2) { line(0xFFFF5A4C, 1.6f); dot(12, 12, 3.5f); seg(12, 7, 12, 8); seg(12, 16, 12, 17); }
                else { poly(8, 17, 8, 7, 19, 17); }
                break;
            default:
                line(0xFF70747C, 1.8f); dot(12, 12, 8); seg(6.5f, 17.5f, 17.5f, 6.5f);
        }
        c.restore();
    }

    /** variant: indeks di Gear.CABLES. */
    private void cable() {
        line(color, 2.6f);
        Path path = new Path();
        path.moveTo(3, 21);
        path.cubicTo(3, 14, 13, 20, 12, 12);
        c.drawPath(path, p);
        fill(shade(color, -.25f)); box(9, 9, 15, 13, 1);
        int v = variant;
        if (v == 3 || v == 4 || v == 5 || v == 10 || v == 11 || v == 12 || v == 7 || v == 8 || v == 9) {
            fill(0xFFB8BCC4);
            float half = v == 9 || v == 8 ? 2.2f : v == 3 ? 2.5f : 3.5f;
            box(12 - half, v == 11 ? 2 : 3, 12 + half, 9, v == 11 ? 2 : .6f);
            fill(0xFF14151A); box(12 - half + 1, 4, 12 + half - 1, 6, .2f);
        } else if (v == 6) {
            fill(0xFFB8BCC4); box(9.5f, 3, 14.5f, 9, 2); fill(0xFF14151A); dot(12, 4.5f, 1); fill(0xFFB8BCC4); dot(9.5f, 6, 1); dot(14.5f, 6, 1);
        } else if (v == 1 || v == 14) {
            fill(0xFF2B2E36); dot(12, 5.5f, 4.2f); fill(0xFFE8E9EE); dot(10.3f, 4.5f, .8f); dot(13.7f, 4.5f, .8f); dot(10.8f, 7.2f, .8f); dot(13.2f, 7.2f, .8f);
        } else if (v == 2) {
            int[] rgb = {0xFFE0392C, 0xFF54D66A, 0xFF3C78FF};
            for (int i = 0; i < 3; i++) { fill(rgb[i]); box(6 + i * 4.3f, 4, 9.2f + i * 4.3f, 9, 1); fill(0xFFD8D8DC); box(7 + i * 4.3f, 2, 8.2f + i * 4.3f, 4, .3f); }
        } else if (v == 13) {
            fill(0xFFD8D8DC); box(10.5f, 1.5f, 13.5f, 9, 1.4f); line(0xFF14151A, .7f); seg(10.5f, 3.5f, 13.5f, 3.5f); seg(10.5f, 5.3f, 13.5f, 5.3f); seg(10.5f, 7.1f, 13.5f, 7.1f);
        } else if (v == 15 || v == 17 || v == 18) {
            fill(v == 15 ? 0xFF2B2E36 : 0xFF70747C); box(5, 3, 19, 9, .8f);
            fill(0xFFE8B83C); for (int i = 0; i < 6; i++) box(6.2f + i * 2, 4, 7.2f + i * 2, 6.5f, .1f);
        } else {
            // RCA dan antena
            fill(0xFFF2C81E); box(9.5f, 6, 14.5f, 9, .6f);
            fill(0xFFD8D8DC); box(11, 1.5f, 13, 6, .8f);
        }
    }

    /** variant: jenis efek lensa (kolom kedua Gear.LENSES). */
    private void lens() {
        if (variant == 0) { line(0xFF70747C, 1.8f); dot(12, 12, 8); seg(6.5f, 17.5f, 17.5f, 6.5f); return; }
        fill(0xFF2B2E36); dot(12, 12, 10.5f);
        line(0xFF8A8E96, 1); dot(12, 12, 10);
        fill(color); dot(12, 12, 7);
        line(0xFFF2F3F6, 1.3f);
        switch (variant) {
            case 1: seg(8, 9, 9.5f, 7.5f); dot(12, 12, 4.5f); break;
            case 2: seg(9, 12, 15, 12); if (color != 0) seg(12, 9, 12, 15); break;
            case 3: seg(5.5f, 12, 18.5f, 12); break;
            case 4: poly(12, 7.5f, 16, 15, 8, 15); break;
            case 5: for (int i = 0; i < 3; i++) { float x = (float) Math.cos(i * Math.PI / 3) * 5.5f, y = (float) Math.sin(i * Math.PI / 3) * 5.5f; seg(12 - x, 12 - y, 12 + x, 12 + y); } break;
            case 6: seg(12, 5.5f, 12, 18.5f); break;
            case 7: seg(7, 9.5f, 17, 9.5f); seg(7, 14.5f, 17, 14.5f); break;
            case 8: case 19: dot(12, 12, 2.5f); dot(12, 12, 5); break;
            case 9: fill(0xFF14151A); dot(12, 12, 2); break;
            case 12: fill(0xFF54FF6A); dot(12, 12, 4); break;
            case 17: fill(0x99FFFFFF); dot(9.5f, 10, 2.5f); dot(14, 13.5f, 3); break;
            case 18: seg(7, 12, 17, 12); seg(12, 7, 12, 17); seg(8.5f, 8.5f, 15.5f, 15.5f); seg(15.5f, 8.5f, 8.5f, 15.5f); break;
            case 20: seg(7, 11, 9.5f, 13); seg(9.5f, 13, 12, 11); seg(12, 11, 14.5f, 13); seg(14.5f, 13, 17, 11); break;
            case 10: box(9, 9, 15, 15, 1); break;
            case 11: seg(9, 8, 14, 13); seg(9, 16.5f, 16, 16.5f); seg(14, 13, 11, 16); break;
            case 13: fill(0xFF5A0A12); dot(12, 12, 7); line(0xFFFF5A4C, 1.3f); dot(12, 12, 3); break;
            case 14: fill(0x88B070FF); dot(12, 12, 7); seg(9, 9, 9, 13); seg(9, 13, 12, 15.5f); seg(12, 15.5f, 15, 13); seg(15, 13, 15, 9); break;
            case 15: for (int i = -1; i <= 1; i++) seg(9 + i * 3, 15, 15 + i * 3, 9); break;
            case 16: fill(0xDD14151A); dot(12, 12, 7); break;
            default: seg(8, 10, 10.5f, 7.5f); seg(9, 13, 13.5f, 8.5f);
        }
    }

    /** variant: jenis flash (kolom kedua Gear.FLASHES). */
    private void flash() {
        if (variant == 0) { line(0xFF70747C, 1.8f); dot(12, 12, 8); seg(6.5f, 17.5f, 17.5f, 6.5f); return; }
        int glow = lum(color) < 90 ? shade(color, .35f) : color;
        if (variant == 2 || variant == 3) {
            line(glow, 3); dot(12, 12, 7.5f); fill(0xFF2B2E36); dot(12, 12, 4);
        } else if (variant == 9) {
            line(glow, 1); for (int i = 0; i < 4; i++) { seg(4 + i * 5.3f, 3, 4 + i * 5.3f, 21); seg(3, 4 + i * 5.3f, 21, 4 + i * 5.3f); }
        } else if (variant == 8) {
            line(glow, 2.4f); seg(5, 18, 9, 6); seg(9, 6, 14, 17); seg(14, 17, 19, 5);
        } else if (variant == 6 || variant == 7) {
            fill(0xFF2B2E36); box(3, 6, 21, 18, 2); fill(glow);
            for (int i = 0; i < 8; i++) dot(6.5f + (i % 4) * 3.7f, i < 4 ? 10 : 14.5f, 1.4f);
        } else {
            fill(0xFF44474F); box(5, 11, 19, 21, 2); fill(glow); box(6.5f, 12.5f, 17.5f, 17, 1);
            line(glow, 1.6f); seg(12, 8, 12, 3); seg(7, 9, 4, 5); seg(17, 9, 20, 5);
            if (variant == 10) { seg(2.5f, 11, 1, 11); seg(21.5f, 11, 23, 11); }
        }
    }

    /** variant: indeks di Gear.MICS. */
    private void mic() {
        if (variant == 8 || variant == 9 || variant == 10) {
            fill(color); box(7, 9, 17, 22, 2);
            fill(0xFF14151A); box(8.5f, 11, 15.5f, 15, .5f);
            fill(0xFFE0392C); dot(12, 19, 1.5f);
            line(0xFFD8D8DC, 2); seg(9.5f, 8, 7.5f, 3); seg(14.5f, 8, 16.5f, 3);
        } else if (variant >= 1 && variant <= 4) {
            fill(color); box(3, 6, 21, 11, 2.5f);
            line(0x88000000, .8f); for (int i = 0; i < 6; i++) seg(6 + i * 2.5f, 7, 6 + i * 2.5f, 10);
            line(0xFFD8D8DC, 1.8f); seg(12, 11, 12, 16); fill(0xFFD8D8DC); box(8.5f, 16, 15.5f, 19, .8f);
        } else if (variant >= 5 && variant <= 7) {
            fill(color); box(7, 4, 17, 14, 2.5f);
            fill(0xFF14151A); dot(12, 8, 2.5f);
            line(0xFFD8D8DC, 1.4f); seg(12, 14, 12, 18); seg(12, 18, 7, 21);
            if (variant > 5) { seg(19, 5, 21, 9); seg(21, 9, 19, 13); }
        } else {
            fill(color); box(8.5f, 2.5f, 15.5f, 14, 3.5f);
            line(0xFFD8D8DC, 1.7f); seg(5.5f, 11, 7, 15); seg(7, 15, 12, 17); seg(12, 17, 17, 15); seg(17, 15, 18.5f, 11); seg(12, 17, 12, 21); seg(8, 21.5f, 16, 21.5f);
        }
    }

    /** variant: indeks di Gear.SUPPORTS. */
    private void support() {
        fill(color); box(8, 3, 16, 8, 1.2f); fill(0xFF14151A); dot(12, 5.5f, 1.7f);
        line(color, 1.8f);
        if (variant == 0) { seg(7, 9, 7, 16); seg(17, 9, 17, 16); seg(7, 16, 10, 21); seg(17, 16, 14, 21); }
        else if (variant <= 2) { seg(12, 8, 12, 13); seg(12, 12, 5, 22); seg(12, 12, 19, 22); seg(12, 12, 12, 22); if (variant == 2) seg(16, 7, 21, 11); }
        else if (variant == 3) { fill(color); for (int i = 0; i < 4; i++) { dot(11 - i * 2, 10 + i * 3.4f, 1.6f); dot(13 + i * 2, 10 + i * 3.4f, 1.6f); } }
        else if (variant == 4) { seg(12, 8, 12, 22); }
        else if (variant == 5) { seg(2, 12, 22, 12); seg(2, 16, 22, 16); seg(12, 8, 12, 12); seg(4, 16, 4, 20); seg(20, 16, 20, 20); }
        else if (variant <= 7) { seg(12, 8, 18, 10); seg(18, 10, 18, 14); seg(18, 14, 12, 14); seg(12, 14, 12, 22); }
        else if (variant == 8) { seg(4, 11, 20, 11); seg(5, 11, 3, 21); seg(12, 8, 12, 11); seg(19, 11, 19, 19); }
        else if (variant == 9) { box(5, 2, 19, 11, 1); seg(19, 6, 22, 6); }
        else if (variant == 10) { seg(5, 2, 19, 2); seg(5, 2, 8, 6); seg(19, 2, 16, 6); }
        else if (variant == 11) { seg(12, 8, 12, 12); seg(3, 14, 12, 12); seg(21, 14, 12, 12); box(8, 12, 16, 19, 1); }
        else if (variant == 12) { Path h = new Path(); h.moveTo(3, 19); h.cubicTo(3, 7, 21, 7, 21, 19); c.drawPath(h, p); seg(2, 19, 22, 19); }
        else if (variant == 13) { seg(12, 8, 12, 17); fill(color); poly(5, 22, 19, 22, 16, 17, 8, 17); }
        else { seg(4, 9, 20, 9); seg(4, 9, 4, 6); seg(20, 9, 20, 6); seg(1.5f, 5, 7, 5); seg(17, 5, 22.5f, 5); seg(9, 9, 7, 16); seg(15, 9, 17, 16); }
    }
}
