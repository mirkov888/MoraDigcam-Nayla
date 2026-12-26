package com.mora.digcam;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Gambar produk: alat capture (bidang 120x72) dan kabel dengan kedua colokan (120x40). */
final class ProductArt extends Drawable {
    static final int DEVICE = 0, CABLE = 1;
    private static final int YELLOW = 0xFFF2C81E, WHITE = 0xFFF1F1F4, RED = 0xFFE0392C, METAL = 0xFFC3C7CF, DARK = 0xFF14151A, BLACK = 0xFF2A2C32;

    private final int what, index, style, w, h;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Canvas c;

    /** index = alat di Gear.DEVICES atau kabel di Gear.CABLES. */
    ProductArt(int what, int index, int style, int w, int h) {
        this.what = what;
        this.index = index;
        this.style = style;
        this.w = w;
        this.h = h;
        setBounds(0, 0, w, h);
    }

    @Override public int getIntrinsicWidth() { return w; }
    @Override public int getIntrinsicHeight() { return h; }
    @Override public void setAlpha(int a) {}
    @Override public void setColorFilter(ColorFilter f) {}
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

    @Override
    public void draw(Canvas canvas) {
        c = canvas;
        float vw = 120, vh = what == DEVICE ? 72 : 40;
        float k = Math.min(getBounds().width() / vw, getBounds().height() / vh);
        c.save();
        c.translate(getBounds().left + (getBounds().width() - vw * k) / 2, getBounds().top + (getBounds().height() - vh * k) / 2);
        c.scale(k, k);
        if (what == DEVICE) device();
        else cable();
        c.restore();
    }

    // ---------------------------------------------------------------- dasar
    private void fill(int col) { p.setStyle(Paint.Style.FILL); p.setColor(col); }
    private void line(int col, float width) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(width); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(col); }
    private void box(float l, float t, float r, float b, float round) { c.drawRoundRect(new RectF(l, t, r, b), round, round, p); }
    private void dot(float x, float y, float r) { c.drawCircle(x, y, r, p); }

    private void curve(float x1, float y1, float ax, float ay, float bx, float by, float x2, float y2) {
        Path path = new Path();
        path.moveTo(x1, y1);
        path.cubicTo(ax, ay, bx, by, x2, y2);
        c.drawPath(path, p);
    }

    private void text(String s, float x, float y, float size, int col, float max) {
        fill(col);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER);
        float wide = p.measureText(s);
        if (wide > max) p.setTextSize(size * max / wide);
        c.drawText(s, x, y, p);
    }

    private static int shade(int col, float k) {
        int to = k > 0 ? 255 : 0;
        float a = Math.abs(k);
        int r = (col >> 16) & 255, g = (col >> 8) & 255, b = col & 255;
        return 0xFF000000 | Math.round(r + (to - r) * a) << 16 | Math.round(g + (to - g) * a) << 8 | Math.round(b + (to - b) * a);
    }

    private static int lum(int col) { return (((col >> 16) & 255) * 3 + ((col >> 8) & 255) * 6 + (col & 255)) / 10; }

    /** Badan berkilau: bayangan, warna, pantulan, tepi. */
    private void shell(float l, float t, float r, float b, float round, int col) {
        fill(0x55000000); box(l + 1.5f, t + 2.5f, r + 1.5f, b + 2.5f, round);
        fill(col); box(l, t, r, b, round);
        fill(0x30FFFFFF); box(l + 1.5f, t + 1.2f, r - 1.5f, t + (b - t) * .36f, round * .7f);
        line(lum(col) < 80 ? shade(col, .42f) : shade(col, -.3f), .8f); box(l, t, r, b, round);
    }

    // ---------------------------------------------------------------- colokan (ujung menghadap kanan, pangkal di x,y)
    private void rca(float x, float y, int col) {
        fill(col); box(x, y - 3.4f, x + 9, y + 3.4f, 1.6f);
        fill(shade(col, -.3f)); box(x + 2.5f, y - 3.4f, x + 3.6f, y + 3.4f, 0); box(x + 5, y - 3.4f, x + 6.1f, y + 3.4f, 0);
        fill(METAL); box(x + 9, y - 2.6f, x + 12, y + 2.6f, .6f); box(x + 12, y - 1, x + 17, y + 1, .9f);
    }

    private void svideo(float x, float y) {
        fill(BLACK); box(x, y - 4.2f, x + 10, y + 4.2f, 2);
        fill(METAL); box(x + 10, y - 3.6f, x + 15, y + 3.6f, 1.5f);
        fill(DARK); dot(x + 12, y - 1.6f, .7f); dot(x + 12, y + 1.6f, .7f); dot(x + 14, y - 1.6f, .7f); dot(x + 14, y + 1.6f, .7f);
    }

    /** Satu kepala kabel; kind = indeks Gear.CABLES. Menghadap kanan dari (x,y). */
    private void head(int kind, float x, float y) {
        switch (kind) {
            case 0: rca(x, y, YELLOW); break;
            case 1: case 14: svideo(x, y); break;
            case 2:
                rca(x, y - 9, RED); rca(x, y, 0xFF45C060); rca(x, y + 9, 0xFF3C78FF); break;
            case 3:
                shell(x, y - 4.5f, x + 11, y + 4.5f, 1.5f, BLACK); fill(METAL); box(x + 11, y - 2.4f, x + 17, y + 2.4f, .5f); fill(DARK); box(x + 13, y - 1, x + 17, y + 1, 0); break;
            case 4:
                shell(x, y - 6, x + 11, y + 6, 1.5f, BLACK); fill(METAL); box(x + 11, y - 4.2f, x + 16, y + 4.2f, .8f); box(x + 16, y - 3, x + 18, y + 3, 1.5f); break;
            case 5:
                shell(x, y - 6, x + 11, y + 6, 1.5f, BLACK); fill(METAL); box(x + 11, y - 4.5f, x + 18, y + 4.5f, .6f); fill(DARK); box(x + 14, y - 2, x + 18, y + 2, 0); break;
            case 6:
                shell(x, y - 5, x + 8, y + 5, 2, BLACK); fill(METAL); box(x + 8, y - 4.6f, x + 16, y + 4.6f, 1); fill(DARK); box(x + 11, y - 4.6f, x + 12, y - 1, 0); dot(x + 14, y + 2.5f, 1); break;
            case 7: case 8: case 9: {
                float half = kind == 7 ? 4.6f : kind == 8 ? 3.4f : 2.4f;
                shell(x, y - half - 1.4f, x + 11, y + half + 1.4f, 2, BLACK);
                fill(METAL); box(x + 11, y - half, x + 17, y + half, 1.2f); fill(0xFFE8B83C); box(x + 13, y - .5f, x + 17, y + .5f, 0);
                break;
            }
            case 10:
                shell(x, y - 5.5f, x + 9, y + 5.5f, 2, BLACK); fill(METAL); box(x + 9, y - 4.2f, x + 19, y + 4.2f, .6f);
                fill(DARK); box(x + 12, y - 2.6f, x + 14.5f, y - .6f, 0); box(x + 12, y + .6f, x + 14.5f, y + 2.6f, 0); break;
            case 11:
                shell(x, y - 4.6f, x + 10, y + 4.6f, 2.5f, BLACK); fill(METAL); box(x + 10, y - 3, x + 17, y + 3, 3); break;
            case 12:
                shell(x, y - 4.6f, x + 10, y + 4.6f, 2, BLACK); fill(METAL); box(x + 10, y - 2.6f, x + 16, y + 2.6f, .8f); break;
            case 13:
                shell(x, y - 4, x + 9, y + 4, 2, BLACK); fill(METAL); box(x + 9, y - 1.8f, x + 19, y + 1.8f, 1.8f);
                fill(DARK); box(x + 11, y - 1.8f, x + 11.8f, y + 1.8f, 0); box(x + 14, y - 1.8f, x + 14.8f, y + 1.8f, 0); box(x + 16.5f, y - 1.8f, x + 17.3f, y + 1.8f, 0); break;
            case 15:
                shell(x, y - 8, x + 14, y + 8, 2, BLACK); fill(0xFFE8B83C); for (int i = 0; i < 6; i++) box(x + 14, y - 6 + i * 2.2f, x + 18, y - 5 + i * 2.2f, 0); break;
            case 16:
                shell(x, y - 4, x + 10, y + 4, 2, 0xFFD8D8DC); fill(METAL); box(x + 10, y - 3, x + 15, y + 3, .5f); box(x + 15, y - .7f, x + 19, y + .7f, .5f); break;
            case 17:
                shell(x, y - 5.5f, x + 12, y + 5.5f, 1.5f, 0xFF70747C); fill(METAL); box(x + 12, y - 3.8f, x + 17, y + 3.8f, .5f); break;
            default:
                shell(x, y - 8, x + 8, y + 8, 1, 0xFF8A8E96); fill(RED); box(x, y - 8, x + 8, y - 6.5f, 0);
        }
    }

    private void cable() {
        int col = Gear.STYLE_COLORS[style];
        line(shade(col, -.45f), 5.2f); curve(30, 20, 52, 42, 68, -2, 90, 20);
        line(col, 3.6f); curve(30, 20, 52, 42, 68, -2, 90, 20);
        line(0x66FFFFFF, .9f); curve(30, 19.2f, 52, 41.2f, 68, -2.8f, 90, 19.2f);
        head(index, 90, 20);
        c.save();
        c.translate(30, 20);
        c.scale(-1, 1);
        head(index, 0, 0);
        c.restore();
    }

    // ---------------------------------------------------------------- alat
    private void device() {
        Gear.Device d = Gear.DEVICES[index];
        String word = d.name.split(" ")[0];
        int col = d.color;
        int ink = lum(col) > 150 ? DARK : WHITE;
        if (d.name.startsWith("Rantai")) {
            line(WHITE, 3); curve(6, 36, 20, 60, 30, 12, 44, 36); curve(70, 36, 82, 58, 96, 14, 108, 36);
            for (int i = 0; i < 4; i++) { shell(8 + i * 27, 26, 30 + i * 27, 46, 4, WHITE); fill(METAL); box(29 + i * 27, 31, 34 + i * 27, 41, 1); }
            text("TB3", 19, 39, 7, DARK, 18); text("TB2", 46, 39, 7, DARK, 18); text("FW800", 73, 39, 7, DARK, 19); text("6\u21924", 100, 39, 7, DARK, 18);
        } else if (d.ports == Gear.LINK) {
            line(BLACK, 3.4f); curve(46, 34, 66, 20, 70, 58, 86, 40);
            shell(8, 18, 46, 54, 6, col); fill(0xFF9BBC0F); box(15, 24, 39, 38, 2); text("LINK", 27, 46, 8, ink, 30);
            shell(86, 30, 108, 50, 3, BLACK); fill(0xFFE8B83C); for (int i = 0; i < 5; i++) box(108, 33 + i * 3.2f, 112, 34.6f + i * 3.2f, 0);
        } else if (d.ports == Gear.FLOPPY) {
            shell(18, 16, 102, 58, 5, col); fill(DARK); box(28, 28, 92, 34, 2); shell(44, 8, 76, 30, 2, 0xFF2C54A0); fill(METAL); box(52, 8, 68, 18, 0);
            fill(0xFF45C060); dot(92, 48, 2.2f); text("1,44 MB", 52, 50, 9, ink, 50);
        } else if (d.type == 2) {
            // DVR genggam: layar, tombol, slot kartu, kabel AV
            line(BLACK, 2.6f); curve(26, 40, 10, 40, 16, 62, 6, 62);
            c.save(); c.translate(8, 62); c.scale(-.55f, .55f); rca(-6, 0, YELLOW); c.restore();
            boolean antenna = d.name.contains("FPV") || d.name.contains("ImmersionRC");
            if (antenna) { line(BLACK, 3); curve(88, 14, 92, 6, 96, 6, 100, 2); }
            shell(24, 10, 96, 64, 7, col);
            fill(DARK); box(29, 15, 74, 50, 2);
            fill(0xFF2E5C96); box(31, 17, 72, 48, 1);
            fill(0xFF4C8A4C); box(31, 38, 72, 48, 0); fill(0xFFF2F3F6); dot(61, 25, 4);
            text("\u25cf REC", 41, 24, 6, 0xFFFF5A4C, 20);
            fill(RED); dot(85, 22, 4); fill(METAL); dot(85, 34, 4); dot(85, 46, 4);
            fill(DARK); box(96, 30, 99, 46, .5f);
            text(word, 52, 60, 8, ink, 46);
        } else if (d.type == 1) {
            boolean rack = d.name.contains("700");
            float top = rack ? 24 : 16, bottom = rack ? 52 : 56;
            line(BLACK, 3.2f); curve(12, 40, -2, 44, 4, 68, 20, 66);
            shell(10, top, 112, bottom, rack ? 2 : 5, col);
            if (rack) { fill(METAL); dot(14, top + 4, 1.4f); dot(14, bottom - 4, 1.4f); dot(108, top + 4, 1.4f); dot(108, bottom - 4, 1.4f); }
            text(word.toUpperCase(java.util.Locale.US), 40, top + 12, 9, ink, 48);
            String model = d.name.substring(word.length()).trim();
            text(model, 40, top + 21, 7, ink, 48);
            fill(0xFF45C060); dot(72, top + 8, 2); fill(0xFFFFB020); dot(80, top + 8, 2);
            // barisan port: DV, S-Video, RCA
            fill(DARK); box(66, bottom - 14, 76, bottom - 6, 1); dot(85, bottom - 10, 4.6f);
            fill(YELLOW); dot(96, bottom - 10, 3.6f); fill(WHITE); dot(104, bottom - 10, 3.2f);
            fill(DARK); dot(96, bottom - 10, 1.4f); dot(104, bottom - 10, 1.2f);
        } else {
            // dongle USB dengan ekor kabel AV
            boolean hdmi = (d.ports & Gear.HDMI) != 0, sv = (d.ports & Gear.SVIDEO) != 0;
            boolean slim = d.name.startsWith("Elgato") || d.name.startsWith("StarTech") || d.name.startsWith("Diamond");
            float t = slim ? 26 : 22, b = slim ? 46 : 50;
            line(0xFF8B909C, 2.2f);
            curve(66, 36, 80, 36, 76, 10, 92, 10);
            curve(66, 36, 82, 36, 78, 27, 92, 27);
            curve(66, 36, 82, 36, 78, 45, 92, 45);
            if (sv) curve(66, 36, 80, 36, 76, 62, 92, 62);
            rca(92, 10, YELLOW); rca(92, 27, WHITE); rca(92, 45, RED);
            if (sv) svideo(92, 62);
            shell(2, 29, 18, 43, 1.5f, METAL);
            fill(DARK); box(5, 32, 9, 35, 0); box(5, 37, 9, 40, 0);
            shell(16, t, 68, b, slim ? 9 : 6, col);
            text(word, 42, (t + b) / 2 + 1, 11, ink, 44);
            text(d.name.contains("284") ? "UPSCALER" : d.name.contains("159") ? "HDMI + AV" : "USB 2.0", 42, b - 4, 5.5f, ink, 40);
            fill(0xFF45C060); dot(62, t + 5, 1.6f);
            if (hdmi) { fill(DARK); box(30, t + 2, 44, t + 5, 1); }
        }
    }
}
