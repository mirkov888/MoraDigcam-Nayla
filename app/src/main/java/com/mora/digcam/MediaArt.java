package com.mora.digcam;

import android.graphics.*;

/** Gambar benda media: semua prosedural, berdiri di atas garis "base", lebar dan tinggi maksimal s. */
final class MediaArt {
    private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    private static void flat(int color) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
    }

    private static void box(Canvas c, float l, float t, float r, float b, float radius, int color) {
        flat(color);
        c.drawRoundRect(new RectF(l, t, r, b), radius, radius, p);
    }

    /** Kotak bergradasi: across = kiri ke kanan (silinder), kalau tidak atas ke bawah. */
    private static void grad(Canvas c, float l, float t, float r, float b, float radius, boolean across, int... col) {
        flat(0xFF000000);
        p.setShader(new LinearGradient(l, t, across ? r : l, across ? t : b, col, null, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(l, t, r, b), radius, radius, p);
        p.setShader(null);
    }

    private static void dot(Canvas c, float x, float y, float r, int color) {
        flat(color);
        c.drawCircle(x, y, r, p);
    }

    private static void ring(Canvas c, float x, float y, float r, float width, int color) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setColor(color);
        c.drawCircle(x, y, r, p);
    }

    private static void line(Canvas c, float x1, float y1, float x2, float y2, float width, int color) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setColor(color);
        c.drawLine(x1, y1, x2, y2, p);
    }

    private static void poly(Canvas c, int color, float... xy) {
        Path path = new Path();
        path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i], xy[i + 1]);
        path.close();
        flat(color);
        c.drawPath(path, p);
    }

    private static void text(Canvas c, String s, float x, float y, float size, int color, float max) {
        flat(color);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(size);
        float wide = p.measureText(s);
        if (wide > max) p.setTextSize(size * max / wide);
        c.drawText(s, x, y, p);
    }

    private static int mix(int a, int b, float t) { return Theme.mix(a, b, t); }

    static void draw(Canvas c, Preset pr, float cx, float base, float s) {
        int hue = MediaKind.color(pr);
        int dark = mix(hue, 0xFF000000, .5f), lite = mix(hue, 0xFFFFFFFF, .35f), pale = mix(hue, 0xFFFFFFFF, .85f);
        if (pr.shape >= 0) { CameraArt.draw(c, pr, cx, base, s); return; }
        switch (MediaKind.of(pr)) {
            case MediaKind.FILM: film(c, pr, cx, base, s, hue, dark, lite, pale); break;
            case MediaKind.INSTANT: instant(c, pr, cx, base, s, hue, pale); break;
            case MediaKind.DISP: disposable(c, pr, cx, base, s, hue, dark, lite, pale); break;
            case MediaKind.TAPE: tape(c, pr, cx, base, s, hue, pale); break;
            case MediaKind.REEL: reel(c, pr, cx, base, s, hue, pale); break;
            case MediaKind.CARD: card(c, pr, cx, base, s, hue, dark, lite, pale); break;
            default:
                if (BendState.bendable(pr.name)) module(c, pr, cx, base, s, hue, pale);
                else valve(c, pr, cx, base, s, hue, pale);
        }
        p.setShader(null);
    }

    /** Tabung film 35mm dengan ekor film berlubang. */
    private static void film(Canvas c, Preset pr, float cx, float base, float s, int hue, int dark, int lite, int pale) {
        float w = s * .56f, l = cx - w * .62f, r = l + w, t = base - s * .9f;
        boolean roll120 = MediaKind.format(pr).equals("Roll 120");
        // ekor film
        float fx = r - s * .02f, ft = t + s * .26f, fb = base - s * .12f;
        if (!roll120) {
            poly(c, 0xFF5A3A22, fx, ft, fx + s * .26f, ft, fx + s * .26f, ft + (fb - ft) * .55f, fx + s * .18f, ft + (fb - ft) * .68f, fx + s * .18f, fb, fx, fb);
            for (float y = ft + s * .03f; y < fb - s * .03f; y += s * .085f) {
                box(c, fx + s * .045f, y, fx + s * .085f, y + s * .04f, s * .008f, 0xFFE8D8C0);
            }
        }
        // poros
        grad(c, cx - w * .12f - s * .065f, base - s, cx - w * .12f + s * .065f, t + s * .04f, s * .012f, true, 0xFF15161A, 0xFF5A5D66, 0xFF15161A);
        // badan silinder
        grad(c, l, t + s * .08f, r, base - s * .05f, s * .02f, true, dark, lite, hue, dark);
        // label
        grad(c, l, t + s * .26f, r, base - s * .22f, 0, true, mix(pale, 0xFF000000, .25f), 0xFFFFFFFF, pale, mix(pale, 0xFF000000, .3f));
        box(c, l, t + s * .26f, r, t + s * .31f, 0, 0xFF17181C);
        for (float y = 0; y < s * .05f; y += s * .022f) box(c, l, base - s * .27f - y, r, base - s * .27f - y + s * .008f, 0, dark);
        text(c, pr.name, (l + r) / 2, t + s * .47f, s * .1f, 0xFF141416, w * .9f);
        text(c, roll120 ? "120" : "135-36", (l + r) / 2, t + s * .57f, s * .065f, 0xFF55504A, w * .8f);
        // tutup logam
        for (int i = 0; i < 2; i++) {
            float y = i == 0 ? t + s * .03f : base - s * .09f;
            grad(c, l - s * .025f, y, r + s * .025f, y + s * .09f, s * .02f, true,
                    0xFF2A2C32, 0xFFD5D8DE, 0xFF6A6E78, 0xFF9CA0AA, 0xFF22242A);
            line(c, l - s * .02f, y + s * .03f, r + s * .02f, y + s * .03f, s * .008f, 0x66000000);
        }
    }

    /** Kotak pack instant dengan satu lembar foto mengintip. */
    private static void instant(Canvas c, Preset pr, float cx, float base, float s, int hue, int pale) {
        float l = cx - s * .42f, r = cx + s * .34f, t = base - s * .72f, d = s * .09f;
        // lembar foto di atas
        c.save();
        c.rotate(-7, cx, t);
        box(c, cx - s * .24f, t - s * .23f, cx + s * .18f, t + s * .2f, s * .012f, 0xFFFBF9F4);
        grad(c, cx - s * .21f, t - s * .2f, cx + s * .15f, t + s * .1f, 0, false, mix(hue, 0xFFFFFFFF, .55f), mix(hue, 0xFF000000, .25f));
        c.restore();
        poly(c, 0xFFCFC8BA, r, t, r + d, t - d * .7f, r + d, base - d * .7f, r, base);
        poly(c, 0xFFEDE8DE, l, t, l + d, t - d * .35f, r + d, t - d * .7f, r, t);
        grad(c, l, t, r, base, s * .015f, false, 0xFFFBF9F4, 0xFFE4DED2);
        int[] rainbow = {0xFFE0393E, 0xFFF5882A, 0xFFF7CB2D, 0xFF5CB948, 0xFF2D8FD6};
        for (int i = 0; i < 5; i++) {
            float x = l + s * .07f + i * s * .05f;
            box(c, x, t, x + s * .05f, t + s * .27f, 0, rainbow[i]);
        }
        ring(c, r - s * .17f, t + s * .15f, s * .085f, s * .03f, 0xFF2A2A2E);
        dot(c, r - s * .17f, t + s * .15f, s * .045f, 0xFF3A5A80);
        dot(c, r - s * .185f, t + s * .135f, s * .014f, 0xFFFFFFFF);
        box(c, l + s * .05f, t + s * .34f, r - s * .05f, base - s * .13f, s * .02f, pale);
        text(c, pr.name, (l + r) / 2, t + s * .49f, s * .1f, 0xFF141416, (r - l) * .8f);
        text(c, "10 SHEETS  \u00B7  COLOR", (l + r) / 2, base - s * .045f, s * .055f, 0xFF77716A, (r - l) * .9f);
    }

    /** Kamera sekali pakai berbungkus karton. */
    private static void disposable(Canvas c, Preset pr, float cx, float base, float s, int hue, int dark, int lite, int pale) {
        float l = cx - s * .5f, r = cx + s * .5f, t = base - s * .62f;
        // tombol jepret dan roda kokang
        box(c, l + s * .1f, t - s * .05f, l + s * .26f, t + s * .03f, s * .02f, 0xFFC9CCD2);
        for (int i = 0; i < 8; i++) box(c, r - s * .27f + i * s * .022f, t - s * .045f, r - s * .258f + i * s * .022f, t + s * .02f, 0, 0xFF2A2A2E);
        grad(c, l, t, r, base, s * .06f, false, 0xFF4A4D55, 0xFF17181C);
        grad(c, l, t + s * .13f, r, base - s * .05f, s * .03f, false, lite, hue, dark);
        // flash dan jendela bidik
        box(c, l + s * .07f, t + s * .025f, l + s * .3f, t + s * .12f, s * .012f, 0xFFF4F0E0);
        for (int i = 1; i < 5; i++) line(c, l + s * (.07f + i * .046f), t + s * .03f, l + s * (.07f + i * .046f), t + s * .115f, s * .006f, 0xFFB8B4A0);
        box(c, r - s * .28f, t + s * .025f, r - s * .08f, t + s * .12f, s * .012f, 0xFF0C0D10);
        box(c, r - s * .26f, t + s * .04f, r - s * .19f, t + s * .075f, s * .006f, 0xFF5A82B0);
        // lensa
        float lx = cx + s * .2f, ly = t + s * .36f;
        dot(c, lx, ly, s * .2f, 0xFF101114);
        ring(c, lx, ly, s * .17f, s * .022f, 0xFF8A8E98);
        dot(c, lx, ly, s * .11f, 0xFF1C2F4E);
        dot(c, lx, ly, s * .065f, 0xFF0A1122);
        dot(c, lx - s * .04f, ly - s * .045f, s * .025f, 0xCCFFFFFF);
        box(c, l + s * .05f, t + s * .2f, cx - s * .05f, t + s * .47f, s * .02f, pale);
        text(c, pr.name, (l + cx) / 2, t + s * .33f, s * .085f, 0xFF141416, s * .37f);
        text(c, "27 EXP \u00B7 FLASH", (l + cx) / 2, t + s * .43f, s * .055f, 0xFF4A453F, s * .37f);
    }

    /** Kaset: VHS panjang, MiniDV/Hi8/Digital8 kecil, dengan jendela gulungan. */
    private static void tape(Canvas c, Preset pr, float cx, float base, float s, int hue, int pale) {
        String f = MediaKind.format(pr);
        boolean vhs = f.contains("VHS") || f.startsWith("Beta");
        boolean clear = f.startsWith("Hi8") || f.startsWith("Digital8");
        float w = vhs ? s * 1.02f : s * .9f, h = vhs ? s * .62f : s * .66f, d = s * .05f;
        float l = cx - w / 2, r = cx + w / 2, t = base - h;
        poly(c, 0xFF3A3D45, l, t, l + d, t - d, r + d * .6f, t - d, r, t);
        poly(c, 0xFF101114, r, t, r + d * .6f, t - d, r + d * .6f, base - d, r, base);
        grad(c, l, t, r, base, s * .035f, false, clear ? 0xFF4A5262 : 0xFF33353C, clear ? 0xFF222833 : 0xFF141519);
        // label bergaris
        float lt = t + h * .08f, lb = t + h * .45f;
        box(c, l + w * .07f, lt, r - w * .07f, lb, s * .018f, pale);
        box(c, l + w * .07f, lt, r - w * .07f, lt + h * .07f, s * .018f, hue);
        line(c, l + w * .12f, lb - h * .07f, r - w * .12f, lb - h * .07f, s * .004f, 0xFF9A948A);
        text(c, pr.name, cx, lt + h * .23f, s * .095f, 0xFF141416, w * .76f);
        // jendela dan gulungan
        float wt = t + h * .52f, wb = t + h * .86f, ry = (wt + wb) / 2, rr = h * .15f;
        box(c, l + w * .12f, wt, r - w * .12f, wb, rr, 0xFF08090B);
        box(c, cx - w * .1f, ry - rr * .55f, cx + w * .1f, ry + rr * .55f, s * .008f, 0xFF4A3322);
        for (int k = -1; k <= 1; k += 2) {
            float x = cx + k * w * .23f;
            dot(c, x, ry, rr, k < 0 ? 0xFF4A3322 : 0xFF2C1E14);
            dot(c, x, ry, rr * .62f, 0xFFE8E8EC);
            for (int i = 0; i < 6; i++) {
                double a = Math.PI * i / 3;
                line(c, x, ry, x + (float) Math.cos(a) * rr * .55f, ry + (float) Math.sin(a) * rr * .55f, s * .014f, 0xFF55575E);
            }
            dot(c, x, ry, rr * .2f, 0xFF101114);
        }
        for (int k = 0; k < 4; k++) dot(c, k % 2 == 0 ? l + w * .035f : r - w * .035f, k < 2 ? t + h * .06f : base - h * .07f, s * .011f, 0xFF8A8E96);
        text(c, f, cx, base - h * .035f, s * .05f, 0xFFB8BCC6, w * .7f);
        poly(c, 0x1CFFFFFF, l, t, l + w * .42f, t, l + w * .18f, base, l, base);
    }

    /** Gulungan film cine dengan strip yang menjuntai. */
    private static void reel(Canvas c, Preset pr, float cx, float base, float s, int hue, int pale) {
        float r = s * .44f, y = base - r;
        box(c, cx, base - s * .09f, cx + s * .5f, base, s * .006f, 0xFF4A2E1C);
        for (float x = cx + s * .04f; x < cx + s * .48f; x += s * .065f) {
            box(c, x, base - s * .082f, x + s * .025f, base - s * .065f, 0, 0xFFE8D8C0);
            box(c, x, base - s * .025f, x + s * .025f, base - s * .008f, 0, 0xFFE8D8C0);
        }
        flat(0xFF000000);
        p.setShader(new LinearGradient(cx - r, y - r, cx + r, y + r, new int[]{0xFFE8EAF0, 0xFF6A6E78, 0xFFB8BCC4, 0xFF44474F}, null, Shader.TileMode.CLAMP));
        c.drawCircle(cx, y, r, p);
        p.setShader(null);
        ring(c, cx, y, r * .92f, s * .012f, 0x66000000);
        dot(c, cx, y, r * .82f, 0xFF3A2416);
        ring(c, cx, y, r * .68f, s * .01f, 0xFF5A3A24);
        // tiga lubang jari-jari
        for (int i = 0; i < 3; i++) {
            double a = Math.PI * 2 * i / 3 - Math.PI / 2;
            dot(c, cx + (float) Math.cos(a) * r * .55f, y + (float) Math.sin(a) * r * .55f, r * .25f, 0xFF17100B);
        }
        dot(c, cx, y, r * .36f, hue);
        ring(c, cx, y, r * .36f, s * .015f, 0xFFD8DBE2);
        dot(c, cx, y, r * .08f, 0xFF17181C);
        box(c, cx - s * .3f, y + r * .42f, cx + s * .3f, y + r * .72f, s * .02f, pale);
        text(c, pr.name, cx, y + r * .63f, s * .088f, 0xFF141416, s * .54f);
    }

    /** Kartu SD bertepi miring dengan pin emas. */
    private static void card(Canvas c, Preset pr, float cx, float base, float s, int hue, int dark, int lite, int pale) {
        float w = s * .66f, l = cx - w / 2, r = cx + w / 2, t = base - s * .9f, cut = s * .15f;
        poly(c, 0x99000000, l + s * .03f, t + s * .02f, r - cut + s * .03f, t + s * .02f, r + s * .03f, t + cut, r + s * .03f, base, l + s * .03f, base);
        Path body = new Path();
        body.moveTo(l, t);
        body.lineTo(r - cut, t);
        body.lineTo(r, t + cut);
        body.lineTo(r, base - s * .03f);
        body.lineTo(r - s * .03f, base);
        body.lineTo(l + s * .03f, base);
        body.lineTo(l, base - s * .03f);
        body.close();
        flat(0xFF000000);
        p.setShader(new LinearGradient(l, t, r, base, new int[]{lite, hue, dark}, null, Shader.TileMode.CLAMP));
        c.drawPath(body, p);
        p.setShader(null);
        for (int i = 0; i < 7; i++) {
            float x = l + s * .045f + i * s * .072f;
            box(c, x - s * .008f, t + s * .03f, x + s * .052f, t + s * .19f, s * .008f, 0x88000000);
            grad(c, x, t + s * .045f, x + s * .04f, t + s * .175f, s * .006f, true, 0xFF9A7418, 0xFFFFE28A, 0xFFB8902C);
        }
        // kunci tulis
        box(c, l - s * .012f, t + s * .28f, l + s * .025f, t + s * .42f, s * .006f, 0xFFF4F4F4);
        box(c, l + s * .07f, t + s * .28f, r - s * .06f, base - s * .07f, s * .025f, pale);
        box(c, l + s * .07f, base - s * .2f, r - s * .06f, base - s * .17f, 0, hue);
        text(c, pr.name, cx, t + s * .5f, s * .1f, 0xFF141416, w * .72f);
        text(c, pr.cat == Preset.REKAM ? "SD \u00B7 REC" : "SD 256 MB", cx, t + s * .62f, s * .062f, 0xFF55504A, w * .72f);
        text(c, "MORA", cx, base - s * .095f, s * .07f, 0xFF2A2A2E, w * .6f);
        poly(c, 0x22FFFFFF, l, t, l + w * .4f, t, l, t + s * .55f);
    }

    /** Modul sirkuit untuk preset bend: PCB, chip, saklar, kabel. */
    private static void module(Canvas c, Preset pr, float cx, float base, float s, int hue, int pale) {
        float l = cx - s * .42f, r = cx + s * .42f, t = base - s * .82f;
        int[] wire = {0xFFE0453A, 0xFFF7CB2D, 0xFF2D8FD6};
        for (int i = 0; i < 3; i++) {
            float x = l + s * (.17f + i * .07f);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * .028f);
            p.setColor(wire[i]);
            c.drawArc(new RectF(x, t - s * (.16f - i * .03f), x + s * .34f, t + s * .2f), 180, 180, false, p);
        }
        grad(c, l, t, r, base, s * .03f, false, 0xFF1E8A52, 0xFF0A4A2C);
        for (int i = 0; i < 6; i++) {
            float y = t + s * (.07f + i * .13f);
            line(c, l + s * .05f, y, l + s * .14f, y, s * .007f, 0xFF5CD890);
            line(c, l + s * .14f, y, l + s * .19f, y + s * .05f, s * .007f, 0xFF5CD890);
            dot(c, l + s * .19f, y + s * .05f, s * .012f, 0xFFE8C860);
        }
        // chip
        float chl = cx + s * .04f, cht = t + s * .08f;
        for (int i = 0; i < 5; i++) {
            float y = cht + s * (.025f + i * .04f);
            line(c, chl - s * .035f, y, chl + s * .29f, y, s * .012f, 0xFFD0D4DC);
        }
        box(c, chl, cht, chl + s * .25f, cht + s * .22f, s * .012f, 0xFF17181C);
        dot(c, chl + s * .04f, cht + s * .04f, s * .012f, 0xFF8A8E96);
        // label
        box(c, l + s * .06f, t + s * .38f, r - s * .06f, t + s * .56f, s * .02f, pale);
        box(c, l + s * .06f, t + s * .38f, l + s * .1f, t + s * .56f, 0, hue);
        text(c, pr.name, cx + s * .02f, t + s * .505f, s * .095f, 0xFF141416, s * .66f);
        // DIP kecil dan LED
        box(c, l + s * .09f, base - s * .2f, l + s * .5f, base - s * .06f, s * .012f, 0xFF1F66C8);
        for (int i = 0; i < 6; i++) {
            float x = l + s * (.115f + i * .063f), y = (pr.name.hashCode() >> i & 1) == 0 ? base - s * .18f : base - s * .13f;
            box(c, x, y, x + s * .035f, y + s * .05f, 0, 0xFFF4F4F4);
        }
        dot(c, r - s * .14f, base - s * .13f, s * .065f, 0x55FF5A2A);
        dot(c, r - s * .14f, base - s * .13f, s * .035f, 0xFFFF6A30);
        for (int k = 0; k < 4; k++) dot(c, k % 2 == 0 ? l + s * .03f : r - s * .03f, k < 2 ? t + s * .03f : base - s * .03f, s * .016f, 0xFFC8CCD4);
    }

    /** Tabung kaca menyala untuk preset eksperimen lainnya. */
    private static void valve(Canvas c, Preset pr, float cx, float base, float s, int hue, int pale) {
        float w = s * .56f, l = cx - w / 2, r = cx + w / 2, t = base - s * .95f;
        flat(0xFF000000);
        p.setShader(new RadialGradient(cx, t + s * .4f, s * .42f, mix(hue, 0xFFFFFFFF, .2f) & 0xAAFFFFFF, hue & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(cx, t + s * .4f, s * .42f, p);
        p.setShader(null);
        box(c, l, t, r, base - s * .18f, w * .48f, 0x33CFE8FF);
        // filamen
        line(c, cx - s * .09f, base - s * .2f, cx - s * .09f, t + s * .27f, s * .012f, 0xFFB8BCC4);
        line(c, cx + s * .09f, base - s * .2f, cx + s * .09f, t + s * .27f, s * .012f, 0xFFB8BCC4);
        for (int i = 0; i < 6; i++) {
            float x = cx - s * .09f + i * s * .03f;
            line(c, x, t + s * (i % 2 == 0 ? .27f : .2f), x + s * .03f, t + s * (i % 2 == 0 ? .2f : .27f), s * .016f, 0xFFFFC86A);
        }
        grad(c, l + s * .05f, t + s * .08f, l + s * .11f, base - s * .3f, s * .03f, false, 0x99FFFFFF, 0x11FFFFFF);
        grad(c, l - s * .02f, base - s * .2f, r + s * .02f, base - s * .03f, s * .025f, true, 0xFF2A2C32, 0xFFC8CCD4, 0xFF6A6E78, 0xFF25272D);
        for (int i = 0; i < 4; i++) box(c, l + s * (.07f + i * .13f), base - s * .03f, l + s * (.1f + i * .13f), base, 0, 0xFFD8B04A);
        box(c, l - s * .03f, t + s * .42f, r + s * .03f, t + s * .6f, s * .02f, pale);
        text(c, pr.name, cx, t + s * .545f, s * .095f, 0xFF141416, w * .96f);
    }
}
