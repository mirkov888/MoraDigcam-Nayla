package com.mora.digcam;

import android.graphics.*;

/** Gambar prosedural kamera merek dan HP lawas. Semua digambar di kotak 100x100 lalu diskalakan. */
final class CameraArt {
    private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static Canvas c;
    private static float ox, oy, u;

    private static void box(float l, float t, float r, float b, float rad, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawRoundRect(new RectF(ox + l * u, oy + t * u, ox + r * u, oy + b * u), rad * u, rad * u, p);
    }

    private static void dot(float x, float y, float r, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawCircle(ox + x * u, oy + y * u, r * u, p);
    }

    private static void poly(int color, float... xy) {
        Path path = new Path();
        path.moveTo(ox + xy[0] * u, oy + xy[1] * u);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(ox + xy[i] * u, oy + xy[i + 1] * u);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawPath(path, p);
    }

    private static void lens(float x, float y, float r) {
        dot(x, y, r, 0xFF9CA0A8);
        dot(x, y, r * .88f, 0xFF17181C);
        dot(x, y, r * .66f, 0xFF34363E);
        dot(x, y, r * .5f, 0xFF10131C);
        dot(x, y, r * .34f, 0xFF22344F);
        dot(x - r * .17f, y - r * .17f, r * .13f, 0xCCBFD8FF);
    }

    private static void text(String s, float x, float y, float size, int color, float max) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(size * u);
        float wide = p.measureText(s);
        if (wide > max * u) p.setTextSize(size * u * max * u / wide);
        c.drawText(s, ox + x * u, oy + y * u, p);
    }

    /** Warna bodi: dipilih dari nama supaya tiap kamera tetap sama. */
    private static int body(Preset pr, int... pick) { return pick[Math.abs(pr.name.hashCode()) % pick.length]; }

    static void draw(Canvas canvas, Preset pr, float cx, float base, float s) {
        c = canvas;
        u = s / 100f;
        ox = cx - s / 2;
        oy = base - s;
        if (pr.shape >= 100) phone(pr);
        else camera(pr);
    }

    private static void camera(Preset pr) {
        int black = 0xFF202125, silver = 0xFFC6C8CC, leather = 0xFF2B2622;
        String brand = pr.brand;
        switch (pr.shape) {
            case 0: { // rangefinder
                box(3, 40, 97, 96, 7, black);
                box(3, 40, 97, 57, 6, silver);
                box(8, 34, 24, 42, 2, silver);
                box(10, 45, 26, 54, 2, 0xFF17222E);
                box(70, 45, 80, 54, 2, 0xFF17222E);
                box(5, 60, 95, 92, 3, leather);
                lens(56, 72, 23);
                break;
            }
            case 1: { // SLR
                int top = body(pr, silver, black);
                poly(top, 33, 40, 40, 24, 62, 24, 70, 40);
                box(3, 38, 97, 96, 6, black);
                box(3, 38, 97, 54, 4, top);
                box(9, 31, 23, 39, 2, top);
                box(77, 33, 88, 39, 2, top);
                lens(50, 70, 27);
                box(79, 58, 92, 92, 4, leather);
                break;
            }
            case 2: { // compact
                int col = body(pr, silver, black, 0xFF3E4450, 0xFF7B2F36, 0xFF2D5C8C);
                box(4, 46, 96, 96, 9, col);
                box(14, 40, 30, 48, 2, silver);
                box(68, 52, 90, 62, 2, 0xFFE9EDF2);
                box(10, 52, 24, 60, 2, 0xFF17222E);
                lens(46, 73, 21);
                box(84, 68, 92, 90, 3, 0x55000000);
                break;
            }
            case 3: { // bridge / swivel
                box(6, 42, 62, 96, 8, black);
                box(58, 34, 96, 80, 10, body(pr, silver, 0xFF35373D));
                lens(77, 56, 17);
                box(10, 48, 50, 78, 3, 0xFF22303E);
                box(10, 34, 26, 43, 2, silver);
                break;
            }
            case 4: { // camcorder
                box(14, 42, 76, 92, 10, silver);
                box(68, 50, 96, 86, 7, black);
                lens(90, 68, 14);
                box(2, 46, 16, 80, 3, black);
                box(24, 30, 66, 40, 5, black);
                box(28, 38, 34, 46, 1, black);
                box(56, 38, 62, 46, 1, black);
                box(20, 52, 62, 82, 4, 0xFF8E939C);
                dot(30, 62, 3.5f, 0xFFD8342A);
                break;
            }
            case 5: { // instant
                int col = body(pr, 0xFFFFC3D6, 0xFFB9E3F2, 0xFFD8F0C8, 0xFFF4EFE2);
                box(10, 26, 90, 96, 22, col);
                lens(50, 66, 22);
                box(64, 32, 82, 46, 3, 0xFFF3F6FA);
                box(20, 32, 34, 44, 3, 0xFF17222E);
                box(38, 90, 62, 93, 1, 0x66000000);
                break;
            }
            case 6: { // mirrorless
                box(4, 40, 96, 96, 7, black);
                box(34, 30, 60, 42, 4, black);
                box(70, 34, 86, 41, 2, silver);
                lens(46, 68, 26);
                box(78, 44, 94, 94, 6, 0xFF33353C);
                break;
            }
            case 7: { // cinema
                box(16, 46, 74, 92, 4, black);
                box(70, 54, 86, 84, 2, 0xFF34363C);
                box(84, 48, 98, 90, 3, 0xFF17181C);
                box(24, 28, 70, 36, 3, 0xFF44474F);
                box(30, 34, 36, 48, 1, 0xFF44474F);
                box(58, 34, 64, 48, 1, 0xFF44474F);
                box(2, 52, 18, 74, 4, 0xFF34363C);
                lens(44, 68, 13);
                break;
            }
            case 9: { // action cam GoPro/DJI: bodi kotak, lensa cembung, layar depan, mount bawah
                boolean dji = brand.equalsIgnoreCase("DJI");
                box(12, 34, 88, 88, 10, dji ? 0xFF2A2D33 : 0xFF20242B);
                box(12, 34, 88, 44, 8, dji ? 0xFF3A3E46 : 0xFF303640);
                box(18, 48, 48, 78, 7, 0xFF15171C);
                lens(33, 63, 15);
                box(55, 50, 82, 72, 4, 0xFF101820);
                box(58, 53, 79, 69, 2, dji ? 0xFF164E63 : 0xFF0E4D92);
                text(dji ? "DJI" : "GoPro", 68, 63, 8, 0xFFFFFFFF, 22);
                dot(80, 40, 3, 0xFFFF3B30);
                box(42, 28, 58, 35, 3, 0xFF111318); // tombol shutter atas
                box(32, 88, 68, 94, 3, 0xFF17191F); // folding fingers / magnetic mount
                box(44, 94, 56, 98, 2, 0xFF343842);
                text(pr.spec, 50, 82, 5.8f, 0xFFD7DEE8, 66);
                break;
            }
            case 10: { // Pocket / Osmo Mobile: kepala gimbal + handle
                boolean mobile = pr.name.contains("MOBILE");
                box(38, 48, 62, 98, 9, 0xFF24272E);
                box(43, 58, 57, 76, 3, 0xFF101820);
                box(45, 60, 55, 74, 2, 0xFF164E63);
                dot(50, 84, 4, 0xFFFF3B30);
                dot(50, 93, 3, 0xFF8E939C);
                box(46, 38, 54, 50, 3, 0xFF343842); // motor yaw
                if (mobile) {
                    box(18, 18, 82, 46, 7, 0xFF15171C); // HP di clamp
                    box(22, 22, 78, 42, 4, 0xFF1D4ED8);
                    lens(70, 29, 6);
                    box(44, 14, 56, 48, 3, 0xFF343842);
                } else {
                    box(28, 16, 72, 42, 12, 0xFF2A2D33); // kepala Pocket
                    lens(50, 29, 13);
                    dot(66, 22, 3, 0xFFFF3B30);
                }
                text("DJI", 50, 54, 7, 0xFFFFFFFF, 20);
                break;
            }
            case 11: { // drone Mavic: bodi tengah, 4 lengan/propeller, gimbal kamera bawah
                box(34, 42, 66, 68, 10, 0xFF30343C);
                poly(0xFF24272E, 38, 48, 12, 28, 20, 22, 44, 42);
                poly(0xFF24272E, 62, 48, 88, 28, 80, 22, 56, 42);
                poly(0xFF24272E, 38, 62, 14, 82, 22, 88, 44, 68);
                poly(0xFF24272E, 62, 62, 86, 82, 78, 88, 56, 68);
                for (float[] m : new float[][]{{16,25},{84,25},{18,85},{82,85}}) {
                    box(m[0] - 15, m[1] - 2, m[0] + 15, m[1] + 2, 2, 0xFF9CA0A8);
                    dot(m[0], m[1], 5, 0xFF17191F);
                }
                box(42, 62, 58, 80, 6, 0xFF17191F);
                lens(50, 71, 9);
                dot(40, 48, 3, 0xFFFF3B30);
                dot(60, 48, 3, 0xFF2EE66B);
                text("DJI", 50, 56, 8, 0xFFFFFFFF, 24);
                break;
            }
            case 12: { // GoPro Max 360: dua lensa fisheye berlawanan
                box(24, 24, 76, 92, 14, 0xFF20242B);
                box(24, 24, 76, 38, 10, 0xFF303640);
                lens(50, 48, 20);
                box(34, 72, 66, 86, 4, 0xFF101820);
                text("360", 50, 82, 10, 0xFFFFFFFF, 28);
                dot(68, 32, 3, 0xFFFF3B30);
                box(38, 92, 62, 97, 2, 0xFF17191F);
                break;
            }
            default: { // medium format
                box(8, 34, 92, 96, 6, black);
                box(28, 22, 72, 36, 3, 0xFF34363C);
                lens(46, 66, 29);
                box(76, 42, 88, 62, 2, silver);
                break;
            }
        }
        box(12, 83, 88, 95, 2, 0xD9F4EFE4);
        text(pr.name, 50, 91.5f, 8.5f, 0xFF1B1712, 72);
        text(brand + " " + pr.year, 50, 20, 8, 0xFFF0DFC0, 90);
    }

    private static void screen(Preset pr, float l, float t, float r, float b) {
        box(l, t, r, b, 2, 0xFF9FD0E8);
        box(l, (t + b) / 2 + 6, r, b, 2, 0xFF5F9A66);
        float mid = (l + r) / 2, y = (t + b) / 2;
        text(pr.name, mid, y - 2, 6.4f, 0xFF10202C, r - l - 3);
        text(pr.year, mid, y + 8, 7, 0xFFFFFFFF, r - l - 3);
    }

    private static void keys(float l, float t, float r, int rows, int color) {
        float w = (r - l) / 3;
        for (int y = 0; y < rows; y++)
            for (int x = 0; x < 3; x++) box(l + x * w + 1, t + y * 6, l + (x + 1) * w - 1, t + y * 6 + 4, 1.5f, color);
    }

    private static void phone(Preset pr) {
        int col = body(pr, 0xFFBFC3CA, 0xFF2A2C32, 0xFF3D4A6B, 0xFFE8E8EC);
        if (pr.name.equals("LUMIA 1020")) col = 0xFFF2C21A;
        int key = col == 0xFF2A2C32 || col == 0xFF3D4A6B ? 0xFF9AA0AA : 0xFF4A4E57;
        switch (pr.shape) {
            case 100: // candybar
                box(29, 4, 71, 98, 11, col);
                screen(pr, 33, 14, 67, 55);
                box(42, 58, 58, 66, 4, key);
                keys(34, 70, 66, 4, key);
                box(43, 7, 57, 10, 1.5f, 0xFF17181C);
                break;
            case 101: // slider
                box(30, 30, 70, 98, 8, 0xFF5C616B);
                keys(34, 72, 66, 4, 0xFFD6DAE2);
                box(29, 4, 71, 68, 8, col);
                screen(pr, 33, 11, 67, 56);
                box(40, 59, 60, 65, 3, key);
                break;
            case 104: // ponsel kamera zoom
                box(8, 34, 92, 96, 10, col);
                lens(60, 65, 26);
                screen(pr, 12, 42, 36, 74);
                box(14, 28, 30, 36, 2, key);
                break;
            case 105: // lensa besar bulat
                box(27, 3, 73, 98, 7, col);
                dot(50, 30, 20, 0xFF17181C);
                lens(50, 30, 15);
                dot(62, 20, 2.5f, 0xFFF4F4F4);
                screen(pr, 31, 54, 69, 92);
                break;
            default: // layar sentuh
                box(27, 3, 73, 98, 9, col);
                screen(pr, 30, 12, 70, 85);
                box(42, 6, 58, 8.5f, 1, 0xFF17181C);
                dot(50, 91.5f, 4, key);
                lens(65, 7.5f, 3);
                break;
        }
    }
}
