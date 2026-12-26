package com.mora.digcam;

import android.graphics.*;
import java.util.Random;

/** Gambar detail prosedural tiap part rakit seperti benda asli:
 *  label, reel, sekrup, kontak, port, konektor, tekstur, tulisan spesifikasi.
 *  Dipakai kartu rak part dan dialog detail part besar. */
final class PartArt {
    private static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path PATH = new Path();

    private static void fill(int col) { P.setStyle(Paint.Style.FILL); P.setColor(col); P.setShader(null); }
    private static void stroke(int col, float w) { P.setStyle(Paint.Style.STROKE); P.setColor(col); P.setStrokeWidth(w); P.setShader(null); }
    private static void rr(Canvas c, float x, float y, float w, float h, float r, int col) {
        fill(col); c.drawRoundRect(x, y, x + w, y + h, r, r, P);
    }
    private static void rrS(Canvas c, float x, float y, float w, float h, float r, int col, float sw) {
        stroke(col, sw); c.drawRoundRect(x, y, x + w, y + h, r, r, P);
    }
    private static void circ(Canvas c, float x, float y, float r, int col) { fill(col); c.drawCircle(x, y, r, P); }
    private static void circS(Canvas c, float x, float y, float r, int col, float sw) { stroke(col, sw); c.drawCircle(x, y, r, P); }
    private static void line(Canvas c, float x1, float y1, float x2, float y2, int col, float w) {
        stroke(col, w); P.setStrokeCap(Paint.Cap.ROUND); c.drawLine(x1, y1, x2, y2, P);
    }
    private static void txt(Canvas c, String s, float x, float y, float size, int col, boolean bold, Paint.Align al) {
        fill(col); P.setTextSize(size); P.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        P.setTextAlign(al); c.drawText(s, x, y, P); P.setTextAlign(Paint.Align.LEFT);
    }
    private static void screw(Canvas c, float x, float y, float r, int col, int head) {
        circ(c, x + r * .15f, y + r * .2f, r, 0x55000000);
        P.setStyle(Paint.Style.FILL);
        P.setShader(new RadialGradient(x - r * .4f, y - r * .4f, r * 1.7f,
            new int[]{0xFFFFFFFF, col, 0xFF24252C}, new float[]{0f, .45f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, P); P.setShader(null);
        // ulir: cincin konsentris tipis
        circS(c, x, y, r * .82f, 0x44000000, Math.max(1f, r * .08f));
        stroke(0xFF15151A, Math.max(1.5f, r * .28f)); P.setStrokeCap(Paint.Cap.ROUND);
        if (head == 3) { // flat
            c.drawLine(x - r * .6f, y, x + r * .6f, y, P);
        } else if (head == 2) { // hex
            PATH.reset();
            for (int k = 0; k < 6; k++) {
                double a = k * Math.PI / 3;
                float ex = x + r * .52f * (float) Math.cos(a), ey = y + r * .52f * (float) Math.sin(a);
                if (k == 0) PATH.moveTo(ex, ey); else PATH.lineTo(ex, ey);
            }
            PATH.close(); c.drawPath(PATH, P);
        } else { // Phillips 2 garis / Torx 3 garis
            int arms = head == 1 ? 3 : 2;
            for (int k = 0; k < arms; k++) {
                double a = .5 + k * Math.PI / arms;
                c.drawLine(x - r * .6f * (float) Math.cos(a), y - r * .6f * (float) Math.sin(a),
                    x + r * .6f * (float) Math.cos(a), y + r * .6f * (float) Math.sin(a), P);
            }
        }
    }
    private static void reel(Canvas c, float x, float y, float r, float tapeFill) {
        circ(c, x, y, r, 0xFF2A1B12);                       // gulungan tape cokelat
        circ(c, x, y, r * tapeFill, 0xFF4A2E1B);
        circS(c, x, y, r * .92f, 0xFF6B4A2F, Math.max(1f, r * .06f));
        circ(c, x, y, r * .42f, 0xFFF4F4F4);                // hub putih bergigi
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            line(c, x, y, x + r * .40f * (float) Math.cos(a), y + r * .40f * (float) Math.sin(a),
                0xFF9AA0A8, Math.max(1.5f, r * .13f));
        }
        circ(c, x, y, r * .16f, 0xFF22242A);
    }
    private static void pcb(Canvas c, float x, float y, float w, float h) {
        rr(c, x, y, w, h, 6, 0xFF0E6B34);
        // jejak tembaga
        Random r = new Random(7);
        for (int i = 0; i < 9; i++) {
            float sx = x + w * r.nextFloat(), sy = y + h * r.nextFloat();
            line(c, sx, sy, sx + w * .18f, sy, 0xFF5CFF9D, 1.6f);
            line(c, sx + w * .18f, sy, sx + w * .18f, sy + h * .14f, 0xFF5CFF9D, 1.6f);
            circ(c, sx, sy, 2.2f, 0xFFFFD76A);
        }
        rr(c, x + w * .08f, y + h * .12f, w * .30f, h * .30f, 3, 0xFF14161A);   // chip utama
        txt(c, "MORA DSP", x + w * .23f, y + h * .31f, h * .11f, 0xFFB9C4CC, true, Paint.Align.CENTER);
        for (int i = 0; i < 6; i++) // kaki chip
            line(c, x + w * .08f, y + h * (.16f + i * .045f), x + w * .04f, y + h * (.16f + i * .045f), 0xFFC0C6CE, 1.6f);
        rr(c, x + w * .55f, y + h * .14f, w * .24f, h * .22f, 3, 0xFF1E2126);
        txt(c, "RAM", x + w * .67f, y + h * .28f, h * .10f, 0xFF8A97A5, true, Paint.Align.CENTER);
        for (int i = 0; i < 3; i++) { // kapasitor silinder emas/biru
            float cx = x + w * (.18f + i * .16f), cy = y + h * .74f;
            rr(c, cx - w * .045f, cy - h * .13f, w * .09f, h * .26f, 3, i == 1 ? 0xFF2A6FA8 : 0xFFC8A13A);
            line(c, cx - w * .045f, cy - h * .05f, cx + w * .045f, cy - h * .05f, 0xFF333333, 1.6f);
            txt(c, "470u", cx, cy + h * .07f, h * .08f, 0xFFFFFFFF, false, Paint.Align.CENTER);
        }
        // gear mekanisme
        float gx = x + w * .82f, gy = y + h * .72f, gr = h * .17f;
        circS(c, gx, gy, gr, 0xFFC8A13A, Math.max(2f, gr * .22f));
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            line(c, gx, gy, gx + gr * (float) Math.cos(a), gy + gr * (float) Math.sin(a), 0xFFC8A13A, Math.max(1.5f, gr * .16f));
        }
        circ(c, gx, gy, gr * .25f, 0xFF8A6A1F);
    }

    /** Gambar part di kotak x,y,w,h. var = indeks varian RakitGame.VAR[part]. */
    static void draw(Canvas c, int part, int var, float x, float y, float w, float h) {
        float u = Math.min(w, h);
        int[] known = {4, 4, 2, 3, 3, 3, 4, 3, 0, 3, 1, 1, 1, 2, 1, 1};
        int rawVar = var;
        if (part >= 0 && part < known.length) var = Math.min(var, known[part]);
        // latar kartu gelap + bayangan lantai
        rr(c, x, y, w, h, u * .10f, 0xFF1B1626);
        fill(0x55000000); c.drawOval(x + w * .12f, y + h * .84f, x + w * .88f, y + h * .97f, P);
        switch (part) {
            case 0: panel(c, var, x, y, w, h); break;
            case 1: mur(c, var, x, y, w, h); break;
            case 2: kaset(c, var, x, y, w, h); break;
            case 3: baterai(c, var, x, y, w, h); break;
            case 4: capture(c, var, x, y, w, h); break;
            case 5: kabel(c, var, x, y, w, h); break;
            case 6: lensa(c, var, x, y, w, h); break;
            case 7: mic(c, var, x, y, w, h); break;
            case 8: stiker(c, x, y, w, h); break;
            case 9: microsd(c, var, x, y, w, h); break;
            case 10: lampu(c, var, x, y, w, h); break;
            case 11: grip(c, var, x, y, w, h); break;
            case 12: flash(c, var, x, y, w, h); break;
            case 13: support(c, var, x, y, w, h); break;
            case 14: monitor(c, var, x, y, w, h); break;
            case 15: fieldrec(c, var, x, y, w, h); break;
            default: txt(c, "?", x + w / 2, y + h / 2, u * .4f, 0xFFFFFFFF, true, Paint.Align.CENTER);
        }
        if (part >= 0 && part < known.length && rawVar > known[part]
                && rawVar < RakitGame.VAR[part].length) {
            rr(c, x + w * .06f, y + h * .80f, w * .88f, h * .16f, 8, 0xE614101F);
            txt(c, RakitGame.VAR[part][rawVar], x + w / 2, y + h * .915f, h * .105f,
                0xFFFFC27A, true, Paint.Align.CENTER);
        }
    }

    private static void panel(Canvas c, int var, float x, float y, float w, float h) {
        float px = x + w * .08f, py = y + h * .12f, pw = w * .84f, ph = h * .72f;
        pcb(c, px + pw * .04f, py + ph * .06f, pw * .92f, ph * .88f);
        int[] cols = {0x6639FF6A, 0xDDFFB6D2, 0xCC3A3A42, 0xF217181C, 0x33DFF2FF};
        int col = cols[Math.min(var, 4)];
        rr(c, px, py, pw, ph, 10, col);
        if (var == 3) { // karbon anyaman
            for (int i = 0; i < 10; i++) {
                line(c, px + i * pw / 10, py + ph, px + i * pw / 10 + pw * .12f, py, 0xFF3E4048, 2f);
                line(c, px + i * pw / 10, py, px + i * pw / 10 + pw * .12f, py + ph, 0xFF2A2C33, 2f);
            }
        }
        // pantulan kaca diagonal
        PATH.reset(); PATH.moveTo(px + pw * .18f, py + ph); PATH.lineTo(px + pw * .48f, py);
        PATH.lineTo(px + pw * .62f, py); PATH.lineTo(px + pw * .32f, py + ph); PATH.close();
        fill(0x2EFFFFFF); c.drawPath(PATH, P);
        rrS(c, px, py, pw, ph, 10, var == 0 ? 0xFF39FF6A : 0xFF8A8F99, 3f);
        String[] nama = {"PANEL NEON", "PASTEL PINK", "SMOKE", "KARBON", "BENING"};
        txt(c, nama[Math.min(var, 4)], px + pw / 2, py + ph + h * .13f, h * .11f, 0xFFF4EFFF, true, Paint.Align.CENTER);
        screw(c, px + pw * .07f, py + ph * .12f, h * .045f, 0xFFC0C6CE, 0);
        screw(c, px + pw * .93f, py + ph * .12f, h * .045f, 0xFFC0C6CE, 0);
        screw(c, px + pw * .07f, py + ph * .88f, h * .045f, 0xFFC0C6CE, 0);
        screw(c, px + pw * .93f, py + ph * .88f, h * .045f, 0xFFC0C6CE, 0);
    }
    private static void mur(Canvas c, int var, float x, float y, float w, float h) {
        int[] cols = {0xFFC0C6CE, 0xFFB44AFF, 0xFFFFB6D2, 0xFFFFC93C, 0xFF2A2B33};
        String[] nama = {"TITANIUM PHILLIPS", "BURNT TORX", "PASTEL HEX", "EMAS FLAT", "HITAM PHILLIPS"};
        int col = cols[Math.min(var, 4)];
        // tiga mur berjejer + satu besar, ulir terlihat di mur miring bawah
        screw(c, x + w * .30f, y + h * .42f, h * .24f, col, var);
        screw(c, x + w * .62f, y + h * .34f, h * .17f, var == 1 ? 0xFF4A7DFF : col, var);
        screw(c, x + w * .78f, y + h * .58f, h * .14f, var == 1 ? 0xFFFF8A2D : col, var);
        // badan ulir mur besar
        float bx = x + w * .30f, by = y + h * .66f;
        for (int i = 0; i < 4; i++)
            line(c, bx - w * .10f, by + i * h * .045f, bx + w * .10f, by + i * h * .045f + h * .02f, 0xFF8A8F99, 2.5f);
        txt(c, nama[Math.min(var, 4)], x + w / 2, y + h * .96f, h * .10f, 0xFFF4EFFF, true, Paint.Align.CENTER);
    }
    private static void kaset(Canvas c, int var, float x, float y, float w, float h) {
        String[] nama = {"MiniDV 60", "Hi8 90", "VHS-C 30"};
        int[] accent = {0xFF2A6FA8, 0xFFC24A32, 0xFF7A4A21};
        float kw = w * (var == 2 ? .88f : .80f), kh = h * (var == 2 ? .68f : .74f);
        float kx = x + (w - kw) / 2, ky = y + h * .10f;
        rr(c, kx, ky, kw, kh, 8, 0xFF191A20);
        rrS(c, kx, ky, kw, kh, 8, 0xFF4A4B55, 2f);
        // label atas + garis warna merek
        rr(c, kx + kw * .05f, ky + kh * .06f, kw * .90f, kh * .30f, 5, 0xFFF2E7C9);
        rr(c, kx + kw * .05f, ky + kh * .06f, kw * .90f, kh * .09f, 4, accent[var]);
        txt(c, "MORA " + nama[var], kx + kw / 2, ky + kh * .27f, kh * .15f, 0xFF22242A, true, Paint.Align.CENTER);
        txt(c, var == 0 ? "DVM60 · SP 60min" : var == 1 ? "Metal MP · 90min" : "TC-30 · PAL",
            kx + kw / 2, ky + kh * .345f, kh * .10f, 0xFF6B5A3A, false, Paint.Align.CENTER);
        // jendela reel transparan
        rr(c, kx + kw * .08f, ky + kh * .42f, kw * .84f, kh * .40f, 6, 0xFF26282F);
        reel(c, kx + kw * .30f, ky + kh * .62f, kh * .17f, .95f);
        reel(c, kx + kw * .70f, ky + kh * .62f, kh * .17f, .55f);
        line(c, kx + kw * .30f, ky + kh * .78f, kx + kw * .70f, ky + kh * .78f, 0xFF4A2E1B, 3f);
        // sekrup sudut + panah arah + tab proteksi
        screw(c, kx + kw * .06f, ky + kh * .90f, kh * .045f, 0xFFC0C6CE, 0);
        screw(c, kx + kw * .94f, ky + kh * .90f, kh * .045f, 0xFFC0C6CE, 0);
        txt(c, "▶ REC", kx + kw * .16f, ky + kh * .95f, kh * .11f, 0xFFFF8A8A, true, Paint.Align.CENTER);
        rr(c, kx + kw * .78f, ky + kh * .86f, kw * .14f, kh * .09f, 3, 0xFFE8263D);
    }
    private static void baterai(Canvas c, int var, float x, float y, float w, float h) {
        String[] nama = {"NP-F970", "NP-F750", "NP-F550", "NP-FZ100"};
        String[] cap = {"6600mAh · 47,5Wh", "4400mAh · 31,7Wh", "2000mAh · 14,4Wh", "2280mAh · 16,4Wh"};
        float bh = h * (var == 0 ? .80f : var == 1 ? .68f : var == 2 ? .54f : .62f);
        float bw = w * .52f, bx = x + (w - bw) / 2, by = y + h * .92f - bh;
        rr(c, bx, by, bw, bh, 8, 0xFF24252C);
        rrS(c, bx, by, bw, bh, 8, 0xFF55565F, 2f);
        // rel dudukan + kontak emas atas
        rr(c, bx + bw * .10f, by - h * .035f, bw * .80f, h * .05f, 3, 0xFF3A3B44);
        for (int i = 0; i < 3; i++)
            rr(c, bx + bw * (.22f + i * .22f), by - h * .055f, bw * .13f, h * .045f, 2, 0xFFFFC93C);
        // label
        rr(c, bx + bw * .08f, by + bh * .10f, bw * .84f, bh * .52f, 5, 0xFFF4F4F4);
        rr(c, bx + bw * .08f, by + bh * .10f, bw * .84f, bh * .13f, 4, 0xFF111111);
        txt(c, "MORA", bx + bw / 2, by + bh * .205f, bh * .11f, 0xFFFFFFFF, true, Paint.Align.CENTER);
        txt(c, nama[var], bx + bw / 2, by + bh * .40f, bh * .16f, 0xFF111111, true, Paint.Align.CENTER);
        txt(c, cap[var], bx + bw / 2, by + bh * .53f, bh * .10f, 0xFF555555, false, Paint.Align.CENTER);
        txt(c, "InfoLITHIUM 7,2V", bx + bw / 2, by + bh * .73f, bh * .10f, 0xFFB9C4CC, true, Paint.Align.CENTER);
        // indikator LED + tombol cek
        for (int i = 0; i < 4; i++) circ(c, bx + bw * (.28f + i * .15f), by + bh * .86f, bh * .035f,
            i < 3 ? 0xFF2EE66B : 0xFF3A3B44);
        rr(c, bx + bw * .38f, by + bh * .91f, bw * .24f, bh * .06f, 3, 0xFF3A3B44);
    }
    private static void capture(Canvas c, int var, float x, float y, float w, float h) {
        if (var == 2) { // EasyCAP kuning
            float bw = w * .62f, bh = h * .44f, bx = x + w * .08f, by = y + h * .30f;
            rr(c, bx, by, bw, bh, 12, 0xFFF2C41C);
            rrS(c, bx, by, bw, bh, 12, 0xFFB8860B, 2.5f);
            txt(c, "EasyCAP", bx + bw / 2, by + bh * .42f, bh * .30f, 0xFF222222, true, Paint.Align.CENTER);
            txt(c, "USB 2.0 VIDEO", bx + bw / 2, by + bh * .68f, bh * .18f, 0xFF6B5A00, true, Paint.Align.CENTER);
            circ(c, bx + bw * .88f, by + bh * .22f, bh * .07f, 0xFF2EE66B);
            // kabel RCA tiga warna keluar kanan + konektor
            int[] rc = {0xFFFFD23C, 0xFFFFFFFF, 0xFFE8263D};
            for (int i = 0; i < 3; i++) {
                float cy = by + bh * (.25f + i * .25f);
                PATH.reset(); PATH.moveTo(bx + bw, cy);
                PATH.cubicTo(bx + bw + w * .10f, cy, x + w * .82f, cy + h * .06f, x + w * .88f, cy + h * .06f);
                stroke(rc[i], 4f); c.drawPath(PATH, P);
                rr(c, x + w * .88f, cy + h * .06f - h * .045f, w * .07f, h * .09f, 3, 0xFF22242A);
                circ(c, x + w * .965f, cy + h * .06f, h * .035f, rc[i]);
            }
            // USB plug kiri
            rr(c, bx - w * .07f, by + bh * .36f, w * .07f, bh * .28f, 2, 0xFFC0C6CE);
            return;
        }
        if (var == 1) { // PowerPlay
            float bw = w * .80f, bh = h * .76f, bx = x + w * .10f, by = y + h * .10f;
            rr(c, bx, by, bw, bh, 12, 0xFF17181D);
            rrS(c, bx, by, bw, bh, 12, 0xFF55565F, 2.5f);
            rr(c, bx + bw * .06f, by + bh * .08f, bw * .56f, bh * .58f, 6, 0xFF0E3A24); // LCD 2,4"
            txt(c, "● REC 720p60", bx + bw * .34f, by + bh * .30f, bh * .13f, 0xFF2EE66B, true, Paint.Align.CENTER);
            txt(c, "PAL 720x576", bx + bw * .34f, by + bh * .48f, bh * .11f, 0xFFBFFFD2, false, Paint.Align.CENTER);
            txt(c, "▓▓▓░ 78%", bx + bw * .34f, by + bh * .62f, bh * .11f, 0xFFFFC93C, true, Paint.Align.CENTER);
            // tombol MENU/OK/REC
            String[] btn = {"MENU", "OK", "REC"};
            for (int i = 0; i < 3; i++) {
                float cy = by + bh * (.20f + i * .24f);
                circ(c, bx + bw * .80f, cy, bh * .09f, i == 2 ? 0xFFE8263D : 0xFF33343C);
                txt(c, btn[i], bx + bw * .80f, cy + bh * .04f, bh * .09f, 0xFFFFFFFF, true, Paint.Align.CENTER);
            }
            txt(c, "PowerPlay · 2x18500", bx + bw / 2, by + bh * .82f, bh * .12f, 0xFFF4EFFF, true, Paint.Align.CENTER);
            // slot microSD + USB-C bawah
            rr(c, bx + bw * .08f, by + bh * .90f, bw * .26f, bh * .05f, 2, 0xFF000000);
            txt(c, "microSD", bx + bw * .21f, by + bh * .885f, bh * .08f, 0xFF8A97A5, false, Paint.Align.CENTER);
            rr(c, bx + bw * .62f, by + bh * .90f, bw * .18f, bh * .05f, 3, 0xFF000000);
            txt(c, "USB-C", bx + bw * .71f, by + bh * .885f, bh * .08f, 0xFF8A97A5, false, Paint.Align.CENTER);
            return;
        }
        if (var == 3) { // Mini DVR
            float bw = w * .78f, bh = h * .58f, bx = x + w * .11f, by = y + h * .20f;
            rr(c, bx, by, bw, bh, 10, 0xFF1C1C22);
            rrS(c, bx, by, bw, bh, 10, 0xFF55565F, 2.5f);
            rr(c, bx + bw * .06f, by + bh * .12f, bw * .52f, bh * .56f, 5, 0xFF232A33);
            txt(c, "Mini DVR", bx + bw * .32f, by + bh * .38f, bh * .20f, 0xFF7AC7FF, true, Paint.Align.CENTER);
            txt(c, "H.264 · AV IN", bx + bw * .32f, by + bh * .58f, bh * .14f, 0xFFB9C4CC, false, Paint.Align.CENTER);
            circ(c, bx + bw * .78f, by + bh * .30f, bh * .13f, 0xFFE8263D);
            txt(c, "REC", bx + bw * .78f, by + bh * .35f, bh * .13f, 0xFFFFFFFF, true, Paint.Align.CENTER);
            rr(c, bx + bw * .66f, by + bh * .56f, bw * .24f, bh * .16f, 4, 0xFF33343C);
            txt(c, "MODE", bx + bw * .78f, by + bh * .67f, bh * .12f, 0xFFFFFFFF, true, Paint.Align.CENTER);
            rr(c, bx + bw * .08f, by + bh * .84f, bw * .30f, bh * .07f, 2, 0xFF000000);
            txt(c, "microSD", bx + bw * .23f, by + bh * .815f, bh * .11f, 0xFF8A97A5, false, Paint.Align.CENTER);
            return;
        }
        // FireWire converter
        float bw = w * .82f, bh = h * .52f, bx = x + w * .09f, by = y + h * .24f;
        rr(c, bx, by, bw, bh, 10, 0xFF2E2F38);
        rrS(c, bx, by, bw, bh, 10, 0xFF6A6F7A, 2.5f);
        txt(c, "DV CONVERTER", bx + bw / 2, by + bh * .34f, bh * .24f, 0xFFF4EFFF, true, Paint.Align.CENTER);
        txt(c, "FireWire IEEE1394", bx + bw / 2, by + bh * .58f, bh * .18f, 0xFF7AC7FF, true, Paint.Align.CENTER);
        // port 4pin + 6pin + LED
        rr(c, bx + bw * .10f, by + bh * .72f, bw * .20f, bh * .16f, 3, 0xFF000000);
        txt(c, "4pin", bx + bw * .20f, by + bh * .70f, bh * .13f, 0xFF8A97A5, false, Paint.Align.CENTER);
        rr(c, bx + bw * .42f, by + bh * .72f, bw * .26f, bh * .16f, 3, 0xFF000000);
        txt(c, "6pin", bx + bw * .55f, by + bh * .70f, bh * .13f, 0xFF8A97A5, false, Paint.Align.CENTER);
        circ(c, bx + bw * .85f, by + bh * .80f, bh * .07f, 0xFF2EE66B);
        txt(c, "DV IN", bx + bw * .85f, by + bh * .70f, bh * .13f, 0xFF8A97A5, false, Paint.Align.CENTER);
    }
    private static void kabel(Canvas c, int var, float x, float y, float w, float h) {
        if (var == 2) { // RCA tiga warna
            int[] rc = {0xFFFFD23C, 0xFFFFFFFF, 0xFFE8263D};
            String[] lb = {"VIDEO", "L", "R"};
            for (int i = 0; i < 3; i++) {
                float cy = y + h * (.28f + i * .24f);
                PATH.reset(); PATH.moveTo(x + w * .10f, cy);
                PATH.cubicTo(x + w * .35f, cy - h * .10f, x + w * .55f, cy + h * .10f, x + w * .78f, cy);
                stroke(rc[i], 5f); c.drawPath(PATH, P);
                rr(c, x + w * .78f, cy - h * .055f, w * .10f, h * .11f, 4, 0xFF22242A); // bodi plug
                rr(c, x + w * .88f, cy - h * .035f, w * .07f, h * .07f, 3, 0xFFC0C6CE); // cincin logam
                circ(c, x + w * .965f, cy, h * .022f, 0xFFFFC93C);                     // pin tengah
                txt(c, lb[i], x + w * .83f, cy - h * .075f, h * .09f, rc[i], true, Paint.Align.CENTER);
            }
            return;
        }
        if (var == 3) { // S-Video
            PATH.reset(); PATH.moveTo(x + w * .08f, y + h * .55f);
            PATH.cubicTo(x + w * .35f, y + h * .25f, x + w * .55f, y + h * .85f, x + w * .74f, y + h * .50f);
            stroke(0xFF22242A, 7f); c.drawPath(PATH, P);
            stroke(0xFF55565F, 2.5f); c.drawPath(PATH, P);
            circ(c, x + w * .83f, y + h * .50f, h * .20f, 0xFF17181D);
            circS(c, x + w * .83f, y + h * .50f, h * .20f, 0xFFC0C6CE, 3f);
            for (int i = 0; i < 4; i++) { // 4 pin mini-DIN
                float px = x + w * .83f + (i % 2 == 0 ? -h * .07f : h * .07f);
                float py = y + h * .50f + (i < 2 ? -h * .07f : h * .07f);
                circ(c, px, py, h * .028f, 0xFFFFC93C);
            }
            txt(c, "S-VIDEO 4pin", x + w * .45f, y + h * .95f, h * .11f, 0xFFF4EFFF, true, Paint.Align.CENTER);
            return;
        }
        if (var == 1) { // TRRS
            PATH.reset(); PATH.moveTo(x + w * .08f, y + h * .60f);
            PATH.cubicTo(x + w * .35f, y + h * .30f, x + w * .55f, y + h * .85f, x + w * .72f, y + h * .50f);
            stroke(0xFFC24A32, 6f); c.drawPath(PATH, P);
            rr(c, x + w * .72f, y + h * .44f, w * .10f, h * .12f, 4, 0xFF22242A);
            // jack 3,5mm 4 ruas TRRS
            float jx = x + w * .82f, jy = y + h * .50f;
            for (int i = 0; i < 4; i++) {
                rr(c, jx + i * w * .035f, jy - h * .035f, w * .026f, h * .07f, 2,
                    i % 2 == 0 ? 0xFFC0C6CE : 0xFF111111);
            }
            txt(c, "TRRS 4-conductor", x + w * .45f, y + h * .95f, h * .11f, 0xFFF4EFFF, true, Paint.Align.CENTER);
            return;
        }
        // FireWire 4pin
        PATH.reset(); PATH.moveTo(x + w * .08f, y + h * .60f);
        PATH.cubicTo(x + w * .35f, y + h * .25f, x + w * .55f, y + h * .85f, x + w * .72f, y + h * .50f);
        stroke(0xFF2A6FA8, 7f); c.drawPath(PATH, P);
        rr(c, x + w * .72f, y + h * .42f, w * .12f, h * .16f, 4, 0xFF22242A);
        rr(c, x + w * .84f, y + h * .455f, w * .09f, h * .09f, 3, 0xFFC0C6CE);
        rr(c, x + w * .865f, y + h * .48f, w * .04f, h * .04f, 2, 0xFF111111);
        txt(c, "FireWire 4pin DV", x + w * .45f, y + h * .95f, h * .11f, 0xFFF4EFFF, true, Paint.Align.CENTER);
    }
    private static void lensa(Canvas c, int var, float x, float y, float w, float h) {
        String[] nama = {"FISHEYE 180°", "WIDE 0,6x", "TELE 2x", "ANAMORPHIC 1,33x", "MACRO 1:1"};
        String[] ring = {"f=1,8mm F2.8", "0,6x F2.0", "2,0x F2.8", "1,33x squeeze", "1:1 F2.8"};
        float cx = x + w / 2, cy = y + h * .46f;
        float r = h * (var == 0 ? .40f : var == 2 ? .34f : .37f);
        if (var == 3) { // anamorphic oval
            fill(0xFF17181D); c.drawOval(cx - r * 1.25f, cy - r, cx + r * 1.25f, cy + r, P);
            stroke(0xFF55565F, 3f); c.drawOval(cx - r * 1.25f, cy - r, cx + r * 1.25f, cy + r, P);
        } else {
            circ(c, cx, cy, r, 0xFF17181D);
            circS(c, cx, cy, r, 0xFF55565F, 3f);
        }
        // gigi ring fokus
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            float ex = cx + r * .97f * (float) Math.cos(a), ey = cy + r * .97f * (float) Math.sin(a);
            line(c, ex, ey, cx + r * .88f * (float) Math.cos(a), cy + r * .88f * (float) Math.sin(a), 0xFF4A4B55, 2.5f);
        }
        circS(c, cx, cy, r * .80f, 0xFF33343C, 2f);
        // kaca coating gradasi + pantulan
        P.setStyle(Paint.Style.FILL);
        P.setShader(new RadialGradient(cx - r * .3f, cy - r * .3f, r * .85f,
            new int[]{0xFFDFF2FF, 0xFF2A6FA8, 0xFF3A1E5C, 0xFF05070C}, null, Shader.TileMode.CLAMP));
        if (var == 3) c.drawOval(cx - r * .95f, cy - r * .62f, cx + r * .95f, cy + r * .62f, P);
        else c.drawCircle(cx, cy, r * .62f, P);
        P.setShader(null);
        fill(0xCCFFFFFF);
        c.drawOval(cx - r * .42f, cy - r * .48f, cx - r * .05f, cy - r * .18f, P);
        if (var == 3) line(c, cx - r * 1.1f, cy, cx + r * 1.1f, cy, 0xAA7AC7FF, 3f); // flare anamorphic
        txt(c, ring[var], cx, cy + r + h * .13f, h * .11f, 0xFFB9C4CC, true, Paint.Align.CENTER);
        txt(c, nama[var], cx, y + h * .97f, h * .10f, 0xFFF4EFFF, true, Paint.Align.CENTER);
    }
    private static void mic(Canvas c, int var, float x, float y, float w, float h) {
        if (var == 1) { // lavalier
            PATH.reset(); PATH.moveTo(x + w * .20f, y + h * .85f);
            PATH.cubicTo(x + w * .30f, y + h * .45f, x + w * .55f, y + h * .80f, x + w * .68f, y + h * .38f);
            stroke(0xFF22242A, 3.5f); c.drawPath(PATH, P);
            circ(c, x + w * .72f, y + h * .34f, h * .13f, 0xFF17181D);       // kapsul
            circS(c, x + w * .72f, y + h * .34f, h * .13f, 0xFF55565F, 2.5f);
            for (int i = 0; i < 5; i++)
                line(c, x + w * .72f - h * .09f, y + h * (.26f + i * .04f),
                    x + w * .72f + h * .09f, y + h * (.26f + i * .04f), 0xFF4A4B55, 1.6f);
            rr(c, x + w * .60f, y + h * .46f, w * .24f, h * .07f, 3, 0xFFC0C6CE); // klip baju
            txt(c, "LAVALIER + KLIP", x + w / 2, y + h * .97f, h * .10f, 0xFFF4EFFF, true, Paint.Align.CENTER);
            return;
        }
        if (var == 2) { // wireless receiver + transmitter
            rr(c, x + w * .12f, y + h * .22f, w * .32f, h * .56f, 8, 0xFF17181D);
            rrS(c, x + w * .12f, y + h * .22f, w * .32f, h * .56f, 8, 0xFF55565F, 2f);
            rr(c, x + w * .17f, y + h * .30f, w * .22f, h * .20f, 4, 0xFF0E3A24);
            txt(c, "CH1 -12dB", x + w * .28f, y + h * .43f, h * .10f, 0xFF2EE66B, true, Paint.Align.CENTER);
            circ(c, x + w * .28f, y + h * .62f, h * .06f, 0xFFE8263D);
            txt(c, "RX", x + w * .28f, y + h * .90f, h * .11f, 0xFFB9C4CC, true, Paint.Align.CENTER);
            rr(c, x + w * .56f, y + h * .22f, w * .32f, h * .56f, 8, 0xFF23242B);
            rrS(c, x + w * .56f, y + h * .22f, w * .32f, h * .56f, 8, 0xFF55565F, 2f);
            circ(c, x + w * .72f, y + h * .38f, h * .11f, 0xFF0B0B0D);
            circS(c, x + w * .72f, y + h * .38f, h * .11f, 0xFF55565F, 2f);
            txt(c, "TX", x + w * .72f, y + h * .90f, h * .11f, 0xFFB9C4CC, true, Paint.Align.CENTER);
            // gelombang radio
            for (int i = 1; i <= 3; i++)
                circS(c, x + w * .50f, y + h * .30f, h * .07f * i, 0x667AC7FF, 2.5f);
            return;
        }
        if (var == 3) { // bawaan: lubang mic bodi
            rr(c, x + w * .18f, y + h * .28f, w * .64f, h * .44f, 12, 0xFF24252C);
            rrS(c, x + w * .18f, y + h * .28f, w * .64f, h * .44f, 12, 0xFF55565F, 2f);
            for (int r2 = 0; r2 < 3; r2++) for (int i = 0; i < 7; i++)
                circ(c, x + w * (.30f + i * .065f), y + h * (.40f + r2 * .11f), h * .022f, 0xFF0B0B0D);
            txt(c, "MIC BAWAAN STEREO", x + w / 2, y + h * .88f, h * .11f, 0xFFF4EFFF, true, Paint.Align.CENTER);
            return;
        }
        // shotgun XLR
        float cy = y + h * .42f;
        rr(c, x + w * .08f, cy - h * .13f, w * .62f, h * .26f, h * .13f, 0xFF33343C); // foam windscreen
        Random r = new Random(3);
        for (int i = 0; i < 40; i++)
            circ(c, x + w * (.12f + r.nextFloat() * .54f), cy - h * .10f + r.nextFloat() * h * .20f, 1.8f, 0xFF4A4B55);
        rr(c, x + w * .70f, cy - h * .10f, w * .16f, h * .20f, 4, 0xFF17181D);        // bodi
        txt(c, "MORA", x + w * .78f, cy + h * .04f, h * .10f, 0xFFFFFFFF, true, Paint.Align.CENTER);
        // shock mount + kabel XLR
        line(c, x + w * .40f, cy + h * .13f, x + w * .40f, y + h * .78f, 0xFF55565F, 4f);
        rr(c, x + w * .30f, y + h * .78f, w * .20f, h * .07f, 3, 0xFF22242A);
        PATH.reset(); PATH.moveTo(x + w * .86f, cy);
        PATH.cubicTo(x + w * .95f, cy + h * .20f, x + w * .80f, y + h * .80f, x + w * .88f, y + h * .88f);
        stroke(0xFFC24A32, 4f); c.drawPath(PATH, P);
        circ(c, x + w * .88f, y + h * .88f, h * .07f, 0xFF17181D);                  // XLR plug
        for (int i = 0; i < 3; i++) circ(c, x + w * .88f + (i - 1) * h * .035f, y + h * .88f, 2f, 0xFFFFC93C);
        txt(c, "SHOTGUN XLR", x + w / 2, y + h * .97f, h * .10f, 0xFFF4EFFF, true, Paint.Align.CENTER);
    }
    private static void stiker(Canvas c, float x, float y, float w, float h) {
        rr(c, x + w * .10f, y + h * .14f, w * .80f, h * .68f, 12, 0xFF24252C); // bodi kamera
        Random r = new Random(9);
        String[] kata = {"SKATE", "MORA", "JDM 48", "REC", "TAPE", "★", "DIY", "モラ"};
        for (int i = 0; i < 10; i++) {
            float sx = x + w * (.14f + r.nextFloat() * .58f), sy = y + h * (.20f + r.nextFloat() * .48f);
            float sw = w * (.20f + r.nextFloat() * .14f), sh = h * .13f;
            c.save(); c.rotate(r.nextInt(41) - 20, sx + sw / 2, sy + sh / 2);
            rr(c, sx - 2, sy - 2, sw + 4, sh + 4, sh / 2, 0xFFFFFFFF);           // die-cut border
            rr(c, sx, sy, sw, sh, sh / 2, Color.HSVToColor(new float[]{r.nextInt(360), .72f, .95f}));
            txt(c, kata[i % kata.length], sx + sw / 2, sy + sh * .72f, sh * .58f, 0xFFFFFFFF, true, Paint.Align.CENTER);
            c.restore();
        }
        txt(c, "360 STIKER BOMB", x + w / 2, y + h * .96f, h * .11f, 0xFFF4EFFF, true, Paint.Align.CENTER);
    }
    private static void microsd(Canvas c, int var, float x, float y, float w, float h) {
        String[] nama = {"128GB", "256GB", "64GB", "32GB"};
        String[] cls = {"V30 U3 A2", "V60 U3 A2", "U3 A1", "Class 4"};
        int[] col = {0xFFC24A32, 0xFF111111, 0xFF2A6FA8, 0xFF55565F};
        float cw = w * .46f, ch = h * .72f, cx = x + (w - cw) / 2, cy = y + h * .08f;
        PATH.reset(); // bentuk microSD: sudut kanan atas terpotong
        PATH.moveTo(cx, cy); PATH.lineTo(cx + cw * .78f, cy); PATH.lineTo(cx + cw, cy + ch * .18f);
        PATH.lineTo(cx + cw, cy + ch); PATH.lineTo(cx, cy + ch); PATH.close();
        fill(col[var]); c.drawPath(PATH, P);
        stroke(0xFF8A8F99, 2f); c.drawPath(PATH, P);
        txt(c, "MORA", cx + cw / 2, cy + ch * .22f, ch * .15f, 0xFFFFFFFF, true, Paint.Align.CENTER);
        txt(c, nama[var], cx + cw / 2, cy + ch * .44f, ch * .24f, 0xFFFFFFFF, true, Paint.Align.CENTER);
        txt(c, cls[var], cx + cw / 2, cy + ch * .60f, ch * .14f, 0xFFFFE9A8, true, Paint.Align.CENTER);
        txt(c, var == 3 ? "microSDHC" : "microSDXC", cx + cw / 2, cy + ch * .74f, ch * .11f, 0xFFD8D8D8, false, Paint.Align.CENTER);
        // kontak emas bawah
        for (int i = 0; i < 8; i++)
            rr(c, cx + cw * (.08f + i * .105f), cy + ch * .88f, cw * .07f, ch * .09f, 2, 0xFFFFC93C);
    }
    private static void lampu(Canvas c, int var, float x, float y, float w, float h) {
        if (var == 1) { // LED ring
            float cx = x + w / 2, cy = y + h * .44f, r = h * .34f;
            circS(c, cx, cy, r, 0xFFFFF3C4, h * .13f);
            circS(c, cx, cy, r, 0xFF55565F, 2f);
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                circ(c, cx + r * (float) Math.cos(a), cy + r * (float) Math.sin(a), h * .028f, 0xFFFFFFFF);
            }
            line(c, cx, cy + r, cx, y + h * .92f, 0xFF33343C, 6f);
            txt(c, "LED RING", cx, y + h * .97f, h * .10f, 0xFFF4EFFF, true, Paint.Align.CENTER);
            return;
        }
        float bw = w * .72f, bh = h * .56f, bx = x + (w - bw) / 2, by = y + h * .14f;
        rr(c, bx, by, bw, bh, 10, 0xFF17181D);
        rrS(c, bx, by, bw, bh, 10, 0xFF55565F, 2.5f);
        rr(c, bx + bw * .06f, by + bh * .08f, bw * .88f, bh * .84f, 7, 0xFFFFF3C4); // diffuser
        for (int r2 = 0; r2 < 4; r2++) for (int i = 0; i < 6; i++)                  // diode LED
            circ(c, bx + bw * (.16f + i * .135f), by + bh * (.24f + r2 * .18f), bh * .055f, 0xFFFFFFFF);
        // barn door + knob dimmer
        line(c, bx, by, bx - w * .06f, by - h * .06f, 0xFF33343C, 5f);
        line(c, bx + bw, by, bx + bw + w * .06f, by - h * .06f, 0xFF33343C, 5f);
        circ(c, x + w / 2, by + bh + h * .10f, h * .07f, 0xFF33343C);
        txt(c, "LED PANEL 3200-5600K", x + w / 2, y + h * .97f, h * .10f, 0xFFF4EFFF, true, Paint.Align.CENTER);
    }
    private static void grip(Canvas c, int var, float x, float y, float w, float h) {
        if (var == 1) { // cage
            float bx = x + w * .16f, by = y + h * .16f, bw = w * .68f, bh = h * .60f;
            rrS(c, bx, by, bw, bh, 10, 0xFF8A8F99, 6f);
            rrS(c, bx + bw * .12f, by + bh * .14f, bw * .76f, bh * .72f, 8, 0xFF55565F, 3f);
            for (int i = 0; i < 5; i++) { // lubang 1/4" berulir
                circ(c, bx + bw * (.12f + i * .19f), by, h * .035f, 0xFF0B0B0D);
                circS(c, bx + bw * (.12f + i * .19f), by, h * .035f, 0xFFC0C6CE, 1.6f);
            }
            rr(c, bx + bw * .30f, by - h * .10f, bw * .40f, h * .08f, 4, 0xFF33343C); // top handle
            txt(c, "CAGE + TOP HANDLE", x + w / 2, y + h * .94f, h * .11f, 0xFFF4EFFF, true, Paint.Align.CENTER);
            return;
        }
        // grip kulit + strap jahitan
        float bx = x + w * .14f, by = y + h * .26f, bw = w * .52f, bh = h * .46f;
        rr(c, bx, by, bw, bh, 14, 0xFF3A2A1E);
        rrS(c, bx, by, bw, bh, 14, 0xFF6B4A2F, 2.5f);
        // jahitan putus-putus
        stroke(0xFFFFE9A8, 2f);
        P.setPathEffect(new DashPathEffect(new float[]{6f, 5f}, 0f));
        c.drawRoundRect(bx + bw * .08f, by + bh * .12f, bx + bw * .92f, by + bh * .88f, 10, 10, P);
        P.setPathEffect(null);
        txt(c, "MORA GRIP", bx + bw / 2, by + bh * .56f, bh * .20f, 0xFFFFE9A8, true, Paint.Align.CENTER);
        PATH.reset(); PATH.moveTo(bx + bw, by + bh * .15f);
        PATH.cubicTo(x + w * .95f, y + h * .20f, x + w * .95f, y + h * .80f, bx + bw, by + bh * .85f);
        stroke(0xFF17181D, 9f); c.drawPath(PATH, P);
        stroke(0xFFFFE9A8, 1.8f);
        P.setPathEffect(new DashPathEffect(new float[]{5f, 5f}, 0f));
        c.drawPath(PATH, P); P.setPathEffect(null);
        txt(c, "GRIP + STRAP KULIT", x + w / 2, y + h * .96f, h * .10f, 0xFFF4EFFF, true, Paint.Align.CENTER);
    }
    private static void flash(Canvas c, int var, float x, float y, float w, float h) {
        float bw = w * .46f, bh = h * .62f, bx = x + (w - bw) / 2, by = y + h * .20f;
        rr(c, bx, by, bw, bh, 10, 0xFF1C1C22);
        rrS(c, bx, by, bw, bh, 10, 0xFF55565F, 2.5f);
        // kepala flash miring + fresnel
        rr(c, bx - bw * .06f, by - h * .13f, bw * 1.12f, h * .20f, 8, 0xFF24252C);
        rr(c, bx + bw * .06f, by - h * .10f, bw * .88f, h * .14f, 5, 0xFFFFF3C4);
        for (int i = 0; i < 5; i++)
            line(c, bx + bw * (.16f + i * .17f), by - h * .10f, bx + bw * (.16f + i * .17f), by + h * .04f, 0xFFE8D9A8, 2f);
        rr(c, bx + bw * .12f, by + bh * .16f, bw * .76f, bh * .30f, 5, 0xFF0E3A24); // LCD
        txt(c, var == 0 ? "TTL 1/1" : "SLAVE S1", bx + bw / 2, by + bh * .36f, bh * .16f, 0xFF2EE66B, true, Paint.Align.CENTER);
        circ(c, bx + bw * .30f, by + bh * .62f, bh * .09f, 0xFFE8263D);              // tombol test
        circ(c, bx + bw * .70f, by + bh * .62f, bh * .09f, 0xFF33343C);
        txt(c, var == 0 ? "FLASH XENON GN60" : "SLAVE FLASH", x + w / 2, y + h * .96f, h * .10f, 0xFFF4EFFF, true, Paint.Align.CENTER);
        // kilat
        PATH.reset();
        float fx = bx + bw * 1.25f, fy = by - h * .05f;
        PATH.moveTo(fx, fy); PATH.lineTo(fx + w * .07f, fy + h * .14f); PATH.lineTo(fx + w * .02f, fy + h * .14f);
        PATH.lineTo(fx + w * .09f, fy + h * .30f); PATH.lineTo(fx - w * .03f, fy + h * .12f);
        PATH.lineTo(fx + w * .015f, fy + h * .12f); PATH.close();
        fill(0xFFFFC93C); c.drawPath(PATH, P);
    }
    private static void support(Canvas c, int var, float x, float y, float w, float h) {
        float cx = x + w / 2;
        if (var == 1) { // gimbal
            rr(c, cx - w * .20f, y + h * .10f, w * .40f, h * .22f, 8, 0xFF24252C); // kamera kecil
            circ(c, cx - w * .08f, y + h * .21f, h * .07f, 0xFF2A6FA8);
            PATH.reset(); PATH.moveTo(cx + w * .20f, y + h * .21f);
            PATH.cubicTo(cx + w * .34f, y + h * .30f, cx + w * .30f, y + h * .48f, cx + w * .12f, y + h * .52f);
            stroke(0xFF8A8F99, 7f); c.drawPath(PATH, P);
            circ(c, cx + w * .12f, y + h * .52f, h * .07f, 0xFF33343C);            // motor roll
            rr(c, cx + w * .02f, y + h * .56f, w * .20f, h * .34f, 9, 0xFF17181D); // handle
            circ(c, cx + w * .12f, y + h * .66f, h * .045f, 0xFFE8263D);
            txt(c, "GIMBAL 3-AXIS", cx, y + h * .97f, h * .10f, 0xFFF4EFFF, true, Paint.Align.CENTER);
            return;
        }
        if (var == 2) { // monopod
            line(c, cx, y + h * .16f, cx, y + h * .88f, 0xFF8A8F99, 8f);
            for (int i = 0; i < 3; i++)
                rr(c, cx - w * .07f, y + h * (.34f + i * .20f), w * .14f, h * .05f, 3, 0xFF33343C);
            rr(c, cx - w * .16f, y + h * .06f, w * .32f, h * .10f, 5, 0xFF24252C);
            txt(c, "MONOPOD", cx, y + h * .97f, h * .10f, 0xFFF4EFFF, true, Paint.Align.CENTER);
            return;
        }
        // tripod fluid head
        rr(c, cx - w * .17f, y + h * .08f, w * .34f, h * .13f, 6, 0xFF24252C);
        circ(c, cx, y + h * .27f, h * .08f, 0xFF33343C);
        line(c, cx + w * .10f, y + h * .24f, cx + w * .34f, y + h * .12f, 0xFF8A8F99, 5f); // pan bar
        for (int i = -1; i <= 1; i++) {
            float fx = cx + i * w * .30f;
            line(c, cx, y + h * .34f, fx, y + h * .90f, 0xFF55565F, 7f);
            line(c, cx + i * w * .10f, y + h * .58f, fx, y + h * .90f, 0xFF33343C, 4f);
            rr(c, fx - w * .05f, y + h * .88f, w * .10f, h * .05f, 3, 0xFF17181D);          // kaki karet
        }
        txt(c, "TRIPOD FLUID HEAD", cx, y + h * .98f, h * .10f, 0xFFF4EFFF, true, Paint.Align.CENTER);
    }
    private static void monitor(Canvas c, int var, float x, float y, float w, float h) {
        float bw = w * .84f, bh = h * .58f, bx = x + (w - bw) / 2, by = y + h * .12f;
        rr(c, bx, by, bw, bh, 10, 0xFF0B0B0D);
        rrS(c, bx, by, bw, bh, 10, 0xFF55565F, 2.5f);
        // layar: gradasi + false color strip + waveform
        P.setStyle(Paint.Style.FILL);
        P.setShader(new LinearGradient(bx, by, bx, by + bh,
            new int[]{0xFF2A4A6B, 0xFF7AC7FF, 0xFF1E3A24}, null, Shader.TileMode.CLAMP));
        c.drawRoundRect(bx + bw * .04f, by + bh * .07f, bx + bw * .96f, by + bh * .93f, 6, 6, P);
        P.setShader(null);
        int[] fc = {0xFF7A1FA2, 0xFF2A6FA8, 0xFF2EE66B, 0xFFFFC93C, 0xFFE8263D};
        for (int i = 0; i < 5; i++)
            rr(c, bx + bw * .06f + i * bw * .055f, by + bh * .80f, bw * .045f, bh * .10f, 2, fc[i]);
        PATH.reset();
        for (int i = 0; i <= 12; i++) {
            float px = bx + bw * (.55f + i * .032f);
            float py = by + bh * (.78f - .35f * (float) Math.abs(Math.sin(i * 1.3)));
            if (i == 0) PATH.moveTo(px, py); else PATH.lineTo(px, py);
        }
        stroke(0xFFFFFFFF, 2f); c.drawPath(PATH, P);
        txt(c, "● REC 4K", bx + bw * .10f, by + bh * .24f, bh * .15f, 0xFFFFFFFF, true, Paint.Align.LEFT);
        // tally + kaki
        circ(c, bx + bw * .92f, by + bh * .16f, bh * .05f, 0xFFE8263D);
        line(c, x + w / 2, by + bh, x + w / 2, y + h * .86f, 0xFF33343C, 6f);
        txt(c, var == 0 ? "ATOMOS NINJA V ProRes" : "FEELWORLD 6\" 4K", x + w / 2, y + h * .97f,
            h * .10f, 0xFFF4EFFF, true, Paint.Align.CENTER);
    }
    private static void fieldrec(Canvas c, int var, float x, float y, float w, float h) {
        float bw = w * .56f, bh = h * .72f, bx = x + (w - bw) / 2, by = y + h * .16f;
        // kapsul XY di atas
        line(c, bx + bw * .38f, by, bx + bw * .20f, by - h * .10f, 0xFF8A8F99, 7f);
        line(c, bx + bw * .62f, by, bx + bw * .80f, by - h * .10f, 0xFF8A8F99, 7f);
        circ(c, bx + bw * .18f, by - h * .11f, h * .055f, 0xFF33343C);
        circ(c, bx + bw * .82f, by - h * .11f, h * .055f, 0xFF33343C);
        rr(c, bx, by, bw, bh, 12, 0xFF1C1C22);
        rrS(c, bx, by, bw, bh, 12, 0xFF55565F, 2.5f);
        rr(c, bx + bw * .10f, by + bh * .08f, bw * .80f, bh * .30f, 6, 0xFF0E3A24); // LCD meter
        for (int i = 0; i < 2; i++) {
            float my = by + bh * (.16f + i * .12f);
            rr(c, bx + bw * .16f, my, bw * .68f, bh * .07f, 3, 0xFF12351F);
            rr(c, bx + bw * .16f, my, bw * (i == 0 ? .52f : .40f), bh * .07f, 3,
                i == 0 ? 0xFF2EE66B : 0xFFFFC93C);
        }
        txt(c, var == 0 ? "ZOOM H6" : "TASCAM X6", bx + bw / 2, by + bh * .52f, bh * .15f, 0xFFFFFFFF, true, Paint.Align.CENTER);
        // knob gain + XLR bawah
        for (int i = 0; i < 2; i++) {
            float kx = bx + bw * (.30f + i * .40f), ky = by + bh * .68f;
            circ(c, kx, ky, bh * .11f, 0xFF33343C);
            circS(c, kx, ky, bh * .11f, 0xFF8A8F99, 2f);
            line(c, kx, ky, kx + bh * .07f, ky - bh * .07f, 0xFFFFFFFF, 3f);
        }
        for (int i = 0; i < 2; i++) {
            float kx = bx + bw * (.30f + i * .40f), ky = by + bh * .90f;
            circ(c, kx, ky, bh * .08f, 0xFF0B0B0D);
            for (int k = 0; k < 3; k++) circ(c, kx + (k - 1) * bh * .035f, ky, 2f, 0xFFFFC93C);
        }
        txt(c, "XLR · PHANTOM 48V", x + w / 2, y + h * .98f, h * .09f, 0xFFB9C4CC, true, Paint.Align.CENTER);
    }
}
