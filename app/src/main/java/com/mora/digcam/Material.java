package com.mora.digcam;

import android.graphics.*;
import java.util.Random;

/** Sepuluh material bodi dan panel, semuanya digambar dengan Canvas. */
final class Material {
    private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    static final String[] NAMES = {"Besi Hitam", "Clear Emerald", "Acid Window", "Ice Cream", "Hologram Glitter",
            "Pastel Pink", "Lilac Ungu", "Mint Teal", "Clear Pastel Mix", "Cyberpunk"};

    private static void fill(int color) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
    }

    private static void stroke(int color, float width) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(width);
        p.setColor(color);
    }

    private static void wash(Canvas c, float l, float t, float r, float b, int[] col) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(l, t, r, b, col, null, Shader.TileMode.CLAMP));
        c.drawRect(l, t, r, b, p);
        p.setShader(null);
    }

    /** Gambar material m (1..10) seluas w x h; u = satu dp. */
    static void draw(Canvas c, float w, float h, int m, float u) {
        c.save();
        c.clipRect(0, 0, w, h);
        Random r = new Random(m * 31);
        switch (m) {
            case 1:
                wash(c, 0, 0, w, h, new int[]{0xFF3B3D42, 0xFF1B1C20, 0xFF2A2B30});
                brush(c, w, h, u, r, 0x14FFFFFF);
                stroke(0xFFB8241C, 2 * u);
                c.drawLine(0, u * 4, w * .62f, u * 4, p);
                c.drawLine(w * .62f, u * 4, w * .70f, u * 11, p);
                c.drawLine(w * .70f, u * 11, w, u * 11, p);
                ribbon(c, u * 2, h * .08f, h * .92f, u, new int[]{0xFFE0453A, 0xFFF59A23, 0xFFF4D93B, 0xFF4BB45A, 0xFF2F7FD6, 0xFF8B4FC4});
                tape(c, 0, u * 10, u * 70, u * 20, 0xE02F62C8, -8);
                break;
            case 2:
                wash(c, 0, 0, w, h, new int[]{0xFF0F7A4E, 0xFF06402B, 0xFF0B6141});
                pcb(c, 0, 0, w, h, u, r, 0x7048D98F, 0xC0101512);
                ribbon(c, u * 3, h * .12f, h * .78f, u, new int[]{0xFFE8872A, 0xFFF2A04A, 0xFFD97514, 0xFFF2A04A, 0xFFE8872A});
                rca(c, u * 20, h - u * 16, u);
                gloss(c, w, h);
                break;
            case 3:
                wash(c, 0, 0, w, h, new int[]{0xFFDCD6C8, 0xFFB7B0A0, 0xFFCFC9BA});
                brush(c, w, h, u, r, 0x22FFFFFF);
                fill(0xFFB6F21C);
                c.drawRoundRect(new RectF(-u * 10, h * .30f, w * .28f, h - u * 8), u * 14, u * 14, p);
                pcb(c, 0, h * .31f, w * .27f, h - u * 12, u, r, 0xA05C8A00, 0xE01C2410);
                sticker(c, w - u * 42, h - u * 14, "OK", 0xFF2E8B3A, 0xFFFFFFFF, u, -5);
                break;
            case 4:
                fill(0xFFE8188C);
                c.drawRect(0, 0, w, h, p);
                Path wave = new Path();
                wave.moveTo(0, h * .58f);
                wave.cubicTo(w * .3f, h * .66f, w * .6f, h * .40f, w, h * .48f);
                wave.lineTo(w, h);
                wave.lineTo(0, h);
                wave.close();
                fill(0xFF17C6CE);
                c.drawPath(wave, p);
                coil(c, u * 9, h * .02f, h * .96f, 0xFFF2721B, u);
                gloss(c, w, h);
                break;
            case 5:
                wash(c, 0, 0, w, h, new int[]{0xFFC01F7E, 0xFF7E0F55, 0xFFD13A92});
                for (int i = 0; i < 900; i++) {
                    fill(i % 3 == 0 ? 0xB0FFFFFF : i % 3 == 1 ? 0x90FF8FD0 : 0x70500030);
                    c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, u * (.4f + r.nextFloat() * .8f), p);
                }
                Path holo = new Path();
                holo.moveTo(w * .66f, 0);
                holo.lineTo(w, 0);
                holo.lineTo(w, h * .80f);
                holo.lineTo(w * .48f, h * .62f);
                holo.close();
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF000000);
                p.setShader(new LinearGradient(w * .5f, 0, w, h * .7f,
                        new int[]{0xE08FF2FF, 0xE0B6A8FF, 0xE0FFC6EC, 0xE0FFF2A8, 0xE07FE0FF}, null, Shader.TileMode.CLAMP));
                c.drawPath(holo, p);
                p.setShader(null);
                sticker(c, u * 8, h - u * 16, "\u2605 HOLO", 0xFFF4F4F8, 0xFF3A2A8A, u, -10);
                break;
            case 6:
                fill(0xFFF8BCD0);
                c.drawRect(0, 0, w, h, p);
                fill(0xFFFBF7F8);
                c.drawRoundRect(new RectF(u * 8, h * .24f, w - u * 8, h - u * 26), u * 16, u * 16, p);
                coil(c, w - u * 9, h * .45f, h, 0xFFF07FA6, u);
                sticker(c, u * 14, h - u * 9, "cute feed \u2661", 0xFFFFFFFF, 0xFFD05080, u, -4);
                break;
            case 7:
                wash(c, 0, 0, w, h, new int[]{0xFFA98BE0, 0xFF7C5CC0, 0xFF9B7CD4});
                gloss(c, w, h);
                fill(0x40FFFFFF);
                c.drawRoundRect(new RectF(u * 8, h * .24f, w - u * 8, h - u * 26), u * 16, u * 16, p);
                ribbon(c, w - u * 12, h * .35f, h, u, new int[]{0xFF6A3CB8, 0xFF8E62D8, 0xFF5A2FA0, 0xFF8E62D8, 0xFF6A3CB8});
                sticker(c, u * 14, h - u * 9, "MORA \u00B7 LILAC", 0xFFFFFFFF, 0xFF6A3CB8, u, 0);
                break;
            case 8:
                wash(c, 0, 0, w, h, new int[]{0xFFA9E4D2, 0xFF5FBFB0, 0xFF8FD6C4});
                fill(0xFFF3EDD8);
                c.drawRoundRect(new RectF(u * 8, h * .24f, w - u * 8, h - u * 26), u * 16, u * 16, p);
                coil(c, w - u * 9, h * .40f, h * .92f, 0xFFF2C41C, u);
                rca(c, u * 20, h - u * 12, u);
                break;
            case 9:
                wash(c, 0, 0, w, h, new int[]{0xFFF6C3DC, 0xFFEDEAF2, 0xFFB2E8EC});
                pcb(c, 0, 0, w, h, u, r, 0x50308A70, 0x90205040);
                int[] rainbow = {0xFFF0588C, 0xFFFFA040, 0xFFF5D838, 0xFF58C878, 0xFF38A8E8, 0xFF9868D8};
                ribbon(c, u * 2, h * .06f, h * .96f, u, rainbow);
                ribbon(c, w - u * 16, h * .30f, h, u, rainbow);
                fill(0x50FFFFFF);
                c.drawRoundRect(new RectF(u * 8, h * .02f, w - u * 8, h - u * 8), u * 22, u * 22, p);
                gloss(c, w, h);
                break;
            default:
                wash(c, 0, 0, w, h, new int[]{0xFFA6ACB4, 0xFF5B6068, 0xFF8A9099});
                brush(c, w, h, u, r, 0x18FFFFFF);
                fill(0xFF17181B);
                c.drawRoundRect(new RectF(u * 8, u * 6, w - u * 16, h - u * 30), u * 10, u * 10, p);
                fill(0xFF9BF21E);
                c.drawRoundRect(new RectF(w - u * 14, h * .12f, w - u * 3, h * .82f), u * 5, u * 5, p);
                pcb(c, w - u * 14, h * .12f, w - u * 3, h * .82f, u * .5f, r, 0xC0306000, 0xE0102000);
                for (float x = u * 10; x < w * .6f; x += u * 14) {
                    stroke(0xFFC8F031, u * 4);
                    c.drawLine(x, u * 12, x + u * 6, u * 7, p);
                }
                sticker(c, u * 16, h - u * 11, "\u26A0 HIGH VOLTAGE", 0xFFFFD21C, 0xFF141414, u, 0);
                sticker(c, w * .60f, h - u * 11, "MORA // BEND 10", 0xFF141414, 0xFF9BF21E, u, -4);
        }
        c.restore();
    }

    private static void brush(Canvas c, float w, float h, float u, Random r, int color) {
        stroke(color, 1);
        for (float y = 0; y < h; y += u * 1.6f) {
            float x = r.nextFloat() * w;
            c.drawLine(x - w * .5f, y, x + w * r.nextFloat(), y, p);
        }
    }

    private static void gloss(Canvas c, float w, float h) {
        Path s = new Path();
        s.moveTo(0, 0);
        s.lineTo(w * .55f, 0);
        s.lineTo(0, h * .40f);
        s.close();
        fill(0x1CFFFFFF);
        c.drawPath(s, p);
    }

    private static void pcb(Canvas c, float l, float t, float rr, float b, float u, Random r, int trace, int chip) {
        float w = rr - l, h = b - t;
        stroke(trace, u);
        for (int i = 0; i < 46; i++) {
            float x = l + r.nextFloat() * w, y = t + r.nextFloat() * h, a = u * (8 + r.nextInt(30));
            float x2 = Math.min(rr, x + a), y2 = Math.min(b, y + u * r.nextInt(20));
            c.drawLine(x, y, x2, y, p);
            c.drawLine(x2, y, x2, y2, p);
            c.drawCircle(x2, y2, u * 1.6f, p);
        }
        for (int i = 0; i < 7; i++) {
            float x = l + r.nextFloat() * w * .8f, y = t + r.nextFloat() * h * .92f;
            float s = Math.min(w * .18f, u * (10 + r.nextInt(16)));
            stroke(0xB0C8CCD0, u);
            for (float k = u * 2; k < s; k += u * 4) {
                c.drawLine(x + k, y - u * 2.5f, x + k, y + s * .7f + u * 2.5f, p);
            }
            fill(chip);
            c.drawRect(x, y, x + s, y + s * .7f, p);
        }
    }

    private static void ribbon(Canvas c, float x, float top, float bottom, float u, int[] col) {
        for (int i = 0; i < col.length; i++) {
            Path s = new Path();
            float o = i * u * 2.4f, mid = (top + bottom) / 2;
            s.moveTo(x + o, top);
            s.cubicTo(x + o + u * 9, top + (mid - top) * .6f, x + o - u * 6, mid, x + o + u * 2, bottom);
            stroke(col[i], u * 2.2f);
            c.drawPath(s, p);
        }
    }

    private static void coil(Canvas c, float x, float top, float bottom, int color, float u) {
        for (float y = top; y < bottom; y += u * 5) {
            stroke(Theme.mix(color, 0xFF000000, .3f), u * 4);
            c.drawOval(new RectF(x - u * 7, y, x + u * 7, y + u * 7), p);
            stroke(color, u * 3);
            c.drawArc(new RectF(x - u * 7, y - u, x + u * 7, y + u * 6), 10, 160, false, p);
        }
    }

    private static void rca(Canvas c, float x, float y, float u) {
        int[] col = {0xFFF2C41C, 0xFFF4F4F4, 0xFFD8332A};
        for (int i = 0; i < 3; i++) {
            fill(0xFFC9A04A);
            c.drawCircle(x + i * u * 19, y, u * 8, p);
            fill(col[i]);
            c.drawCircle(x + i * u * 19, y, u * 5.5f, p);
            fill(0xFF101010);
            c.drawCircle(x + i * u * 19, y, u * 2, p);
        }
    }

    private static void tape(Canvas c, float x, float y, float w, float h, int color, float deg) {
        c.save();
        c.rotate(deg, x, y);
        fill(color);
        c.drawRect(x - w * .1f, y, x + w, y + h, p);
        c.restore();
    }

    private static void sticker(Canvas c, float x, float y, String s, int bg, int ink, float u, float deg) {
        c.save();
        c.rotate(deg, x, y);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(u * 8);
        fill(bg);
        c.drawRoundRect(new RectF(x - u * 4, y - u * 10, x + p.measureText(s) + u * 4, y + u * 4), u * 3, u * 3, p);
        fill(ink);
        c.drawText(s, x, y, p);
        c.restore();
    }
}
