package com.mora.digcam;

import android.graphics.*;

/** Stiker die-cut realistis prosedural: border putih, bayangan tepi, finish
 *  matte/glossy/hologram/chrome/worn/peeling/torn/menguning, motif vektor
 *  skate/street/JDM/Y2K/punk/kawaii/tape/hologram. 12 paket x 30 = 360.
 *  Desain orisinal, logo merek tidak disalin. */
final class StickerArt {
    static final String[] PACKS = {"Skate Monster", "Street Graffiti", "JDM Racing", "Y2K Chrome",
        "Punk Zine", "Kawaii Maskot", "Tape Warning", "Hologram Reflective",
        "Racing Number", "Simbol Street", "Hewan Easter Eggs", "Label Servis"};
    static final String[] FINISH = {"Matte", "Glossy", "Hologram", "Reflective", "Chrome",
        "Worn pudar", "Peeling", "Torn sobek", "Menguning"};
    private static final String[][] NAMA = {
        {"Tengkorak Api", "Monster Mata Satu", "Tangan Tulang", "Papan Patah", "Roda Api", "Petir Skate",
         "Mata Melotot", "Mulut Gigi", "SKATE OR DIE", "NO PUSH NO GLORY", "PUSH HARD", "Hantu Ramp",
         "Kucing Skate", "Dice Api", "Bintang Retak", "Anjing Punk", "Ular Ramp", "Jamur Skate",
         "Robot Patah", "Hati Berduri", "Sayap Kecil", "Mahkota Miring", "Alien Skate", "Api Biru",
         "Tengkorak Pink", "Roda Sayap", "Petir Kembar", "Mata Api", "Gigi Emas", "MORA SKATE CLUB"},
        {"Tag MORA", "Throwie Pink", "Wildstyle", "Stensil Mata", "Panah Graffiti", "Mahkota Jalanan",
         "DIGCAM CLUB", "STAY WILD", "NO RULES", "Barcode Jalanan", "Label Harga", "HELLO MORA",
         "Semprotan Cat", "Tetes Cat", "Bintang Tag", "Hati Graffiti", "Petir Tag", "Mata Jalanan",
         "Awan Throwie", "Gelembung Tag", "Raja Jalanan", "Ratu Jalanan", "Api Dinding", "Kucing Dinding",
         "Tangan Semprot", "Kaleng Cat", "Dinding Bata", "Tanda Seru", "Smiley Tag", "MORA CREW"},
        {"Slap Katakana", "Nomor 48", "Checker Flag", "MORA RACING", "NIGHT RUNNER", "TOUGE CLUB",
         "Peringatan Jepang", "Turbo Api", "Ban Drift", "Lampu Belakang", "Spoiler", "Knalpot Api",
         "Setir Balap", "Speedometer", "Bendera Start", "Jalan Malam", "Gunung Touge", "Bintang JDM",
         "Hati JDM", "Petir JDM", "Kucing Balap", "Pesut Balap", "Kaset JDM", "Kamera JDM",
         "Slap Panjang", "Stiker Kaca", "Nomor 17", "Nomor 52", "Drift King", "MORA TOUGE"},
        {"Tribal Chrome", "Cyber Sigil", "Api Chrome", "Bintang Empat", "Rantai Chrome", "Hati Chrome",
         "Kupu Metalik", "Gelembung Y2K", "Gradasi Ungu", "Bintang Pink", "Mata Cyber", "Sayap Chrome",
         "Petir Chrome", "Bulan Chrome", "Matahari Y2K", "Kunci Chrome", "Gembok Hati", "CD Hologram",
         "Telepon Y2K", "Kamera Y2K", "Kaset Chrome", "Robot Y2K", "Alien Chrome", "Jamur Chrome",
         "Api Ungu", "Hati Biru", "Bintang Biru", "Tribal Pink", "Sigil Kecil", "MORA Y2K"},
        {"Fotokopi X", "Potongan Koran", "Smiley Mata X", "Safety Pin", "Rantai Punk", "DIY",
         "TAPE NOT DEAD", "Ransom Note", "Tengkorak Zine", "Anjing Punk", "Kucing Punk", "Api Zine",
         "Petir Zine", "Bintang Zine", "Hati Sobek", "Mata Zine", "Gunting Kertas", "Lem Kertas",
         "Mesin Fotokopi", "Koran Robek", "Tinta Hitam", "Cap DIY", "Stempel MORA", "Barcode Zine",
         "Tanda Larangan", "Suara Keras", "Gitar Patah", "Kaset Punk", "Kamera Punk", "MORA ZINE"},
        {"Pesut Pink", "Kucing CCTV", "Merpati Lucu", "Axolotl", "Capybara", "Kaset Lucu",
         "Kamera Lucu", "Bintang Holo", "Hati Pink", "Kelinci", "Beruang", "Panda",
         "Katak Hujan", "Bebek Karet", "Ikan Koi", "Kupu Kawaii", "Jamur Lucu", "Bulan Lucu",
         "Matahari Lucu", "Awan Lucu", "Es Krim", "Permen", "Donat", "Susu Kotak",
         "Bunga Pink", "Pita Pink", "Hati Sayap", "Pesut Bintang", "Kucing Bintang", "MORA KAWAII"},
        {"MiniDV", "VHS", "REC Merah", "CAUTION HOT", "DO NOT DROP", "FRAGILE",
         "THIS SIDE UP", "Stiker Servis", "Tanggal Servis", "Segel Garansi", "Label Inventaris", "Hi8",
         "Betacam", "Digital8", "Tape Warning", "Jangan Dibuka", "Baterai Panas", "Kabel Kusut",
         "Sinyal Hilang", "NO SIGNAL", "Tracking", "Rewind", "Play", "Pause",
         "Stop", "Eject", "SP Mode", "LP Mode", "Timecode", "MORA TAPE"},
        {"Bintang Holo", "Petir Holo", "Mata Holo", "Logo MORA Holo", "Garis Balap Holo", "Abstrak Holo",
         "Hati Holo", "Kupu Holo", "Api Holo", "Bulan Holo", "Matahari Holo", "Kaset Holo",
         "Kamera Holo", "Pesut Holo", "Kucing Holo", "Dice Holo", "Mahkota Holo", "Jamur Holo",
         "Alien Holo", "Robot Holo", "Rantai Holo", "Sayap Holo", "Bintang Kecil", "Petir Kecil",
         "Lingkaran Holo", "Segitiga Holo", "Gelombang Holo", "Kristal Holo", "Prisma Holo", "MORA HOLO"},
        {"Nomor 48", "Nomor 17", "Nomor 52", "Nomor 7", "Nomor 99", "Sponsor MORA",
         "Sponsor Turbo", "Sponsor Neon", "Sponsor Tape", "Sponsor Pesut", "Checker Kecil", "Garis Balap",
         "Bendera Finish", "Podium", "Trofi", "Medali Emas", "Ban Balap", "Helm Balap",
         "Sarung Tangan", "Sepatu Balap", "Kunci Pas", "Obeng", "Tang", "Baut Balap",
         "Mur Balap", "Rantai Balap", "Gear Balap", "Piston", "Turbo", "MORA GP"},
        {"Dice", "8 Ball", "Mata", "Tangan", "Mahkota", "Jamur",
         "Alien", "Robot", "Api", "Petir", "Hati", "Bintang",
         "Bulan", "Matahari", "Kunci", "Gembok", "Rantai", "Sayap",
         "Tengkorak", "Smiley", "Kucing", "Anjing", "Ular", "Kupu",
         "Bunga", "Daun", "Kristal", "Prisma", "Gelombang", "MORA STREET"},
        {"Merpati CCTV", "Kucing CCTV", "Anjing Jaga", "Ayam Pagi", "Bebek Karet", "Burung Hantu",
         "Ikan Koi", "Kupu-Kupu", "Cicak Dinding", "Rakun Sampah", "Capybara", "Axolotl",
         "Katak Hujan", "Pesut Pink", "Kelinci", "Beruang", "Panda", "Kucing Oren",
         "Anjing Kecil", "Burung Kecil", "Ikan Mas", "Kura-Kura", "Landak", "Tupai",
         "Rubah", "Serigala", "Harimau", "Singa", "Gajah", "MORA ZOO"},
        {"Servis Berkala", "Barcode Servis", "Label Bengkel", "Cap Lulus QC", "Segel Utuh", "Garansi Mora",
         "Tanggal Periksa", "Teknisi Mora", "Suku Cadang", "Oli Kamera", "Bersihkan Lensa", "Cek Baterai",
         "Cek Kaset", "Cek Kabel", "Cek Mur", "Cek Panel", "Label Harga Servis", "Kuitansi Kecil",
         "Antrean 48", "Prioritas", "Selesai", "Ditunggu", "Diambil", "Hati-Hati Kaca",
         "Jangan Tekan", "Simpan Kering", "Jauhkan Magnet", "Label Kotak", "Stempel Bengkel", "MORA SERVICE"}};
    private static final int[] WARNA_PACK = {0xFFFF5A3C, 0xFFFF4FA3, 0xFF2E9BFF, 0xFFB06DFF,
        0xFF22242A, 0xFFFF9EC7, 0xFFFFC93C, 0xFF6DFFE0, 0xFFE8263D, 0xFF39D98A,
        0xFF7AC74F, 0xFFF4E6CF};

    static String nama(int pack, int idx) {
        return NAMA[clamp(pack, 0, 11)][clamp(idx, 0, 29)];
    }
    static int packOf(String placed) {
        if (placed == null) return 0;
        for (int i = 0; i < PACKS.length; i++) if (placed.startsWith(PACKS[i])) return i;
        return 0;
    }
    static int idxOf(String placed) {
        if (placed == null) return 0;
        int h = placed.lastIndexOf('#');
        if (h >= 0) try { return clamp(Integer.parseInt(placed.substring(h + 1).trim()) - 1, 0, 29); }
            catch (Exception ignored) {}
        return Math.abs(placed.hashCode()) % 30;
    }
    private static int clamp(int v, int a, int b) { return Math.max(a, Math.min(b, v)); }

    /** Gambar satu stiker die-cut berpusat cx,cy lebar w. finish 0..8. */
    static void draw(Canvas c, float cx, float cy, float w, int pack, int idx, int finish, float rot) {
        pack = clamp(pack, 0, 11); idx = clamp(idx, 0, 29);
        float h = w * 0.78f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        c.save();
        c.rotate(rot, cx, cy);
        // bayangan tepi stiker asli
        p.setColor(0x55000000);
        c.drawRoundRect(cx - w / 2 + w * .03f, cy - h / 2 + h * .06f,
            cx + w / 2 + w * .03f, cy + h / 2 + h * .06f, w * .22f, w * .22f, p);
        // die-cut border putih
        p.setColor(finish == 8 ? 0xFFF3E2B8 : 0xFFFFFFFF);
        c.drawRoundRect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2, w * .22f, w * .22f, p);
        float iw = w * .88f, ih = h * .84f;
        RectF in = new RectF(cx - iw / 2, cy - ih / 2, cx + iw / 2, cy + ih / 2);
        int base = WARNA_PACK[pack];
        float hue = (idx * 47 + pack * 31) % 360;
        int accent = Color.HSVToColor(new float[]{hue, .72f, .96f});
        if (finish == 2 || finish == 3) { // hologram/reflective
            p.setShader(new LinearGradient(in.left, in.top, in.right, in.bottom,
                new int[]{0xFFFF8AC2, 0xFFFFE29A, 0xFF8AFFC1, 0xFF8AC2FF, 0xFFD28AFF}, null, Shader.TileMode.CLAMP));
        } else if (finish == 4) { // chrome
            p.setShader(new LinearGradient(in.left, in.top, in.left, in.bottom,
                new int[]{0xFFFFFFFF, 0xFF9FB4C8, 0xFFF4F8FF, 0xFF5E7186}, null, Shader.TileMode.CLAMP));
        } else {
            p.setShader(new LinearGradient(in.left, in.top, in.right, in.bottom,
                new int[]{lighten(base), base, darken(base)}, null, Shader.TileMode.CLAMP));
        }
        c.drawRoundRect(in, w * .17f, w * .17f, p);
        p.setShader(null);
        c.save();
        Path clip = new Path(); clip.addRoundRect(in, w * .17f, w * .17f, Path.Direction.CW);
        c.clipPath(clip);
        motif(c, cx, cy - ih * .08f, iw * .62f, pack, idx, accent, p);
        // nama stiker kecil di bawah motif
        p.setColor(pack == 4 || pack == 11 ? 0xFF16161A : 0xFFFFFFFF);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextAlign(Paint.Align.CENTER);
        float ts = Math.max(7f, w * .105f);
        p.setTextSize(ts);
        String nm = nama(pack, idx).toUpperCase();
        while (nm.length() > 4 && p.measureText(nm) > iw * .92f) nm = nm.substring(0, nm.length() - 1);
        p.setShadowLayer(2f, 0, 1f, 0x66000000);
        c.drawText(nm, cx, cy + ih * .40f, p);
        p.clearShadowLayer();
        // glossy highlight diagonal
        if (finish == 1 || finish == 2 || finish == 3 || finish == 4) {
            p.setShader(new LinearGradient(in.left, in.top, in.right, in.bottom,
                new int[]{0x66FFFFFF, 0x00FFFFFF, 0x33FFFFFF}, new float[]{0f, .45f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(in, p); p.setShader(null);
        }
        if (finish == 5) { // worn: goresan + pudar
            p.setColor(0x55FFFFFF); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, w * .012f));
            java.util.Random r = new java.util.Random(pack * 100 + idx);
            for (int i = 0; i < 7; i++) {
                float x = in.left + r.nextFloat() * iw, y = in.top + r.nextFloat() * ih;
                c.drawLine(x, y, x + iw * .18f, y - ih * .08f, p);
            }
            p.setStyle(Paint.Style.FILL); p.setColor(0x33FFFFFF); c.drawRect(in, p);
        }
        if (finish == 8) { p.setColor(0x44D8A83C); c.drawRect(in, p); } // menguning
        c.restore();
        if (finish == 6) { // peeling: sudut terlipat
            Path fold = new Path();
            fold.moveTo(cx + w / 2, cy + h / 2 - h * .34f);
            fold.lineTo(cx + w / 2, cy + h / 2);
            fold.lineTo(cx + w / 2 - w * .30f, cy + h / 2);
            fold.close();
            p.setColor(0xFFE8E2D4); c.drawPath(fold, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f); p.setColor(0xFFB9AE98);
            c.drawPath(fold, p); p.setStyle(Paint.Style.FILL);
        }
        if (finish == 7) { // torn: sobekan putih di tepi
            p.setColor(0xFFFFFFFF);
            Path torn = new Path();
            torn.moveTo(cx - w / 2, cy - h * .1f);
            torn.lineTo(cx - w * .34f, cy);
            torn.lineTo(cx - w / 2, cy + h * .16f);
            torn.close(); c.drawPath(torn, p);
        }
        c.restore();
    }

    private static int lighten(int col) {
        return Color.rgb(Math.min(255, Color.red(col) + 55), Math.min(255, Color.green(col) + 55),
            Math.min(255, Color.blue(col) + 55));
    }
    private static int darken(int col) {
        return Color.rgb(Math.max(0, Color.red(col) - 55), Math.max(0, Color.green(col) - 55),
            Math.max(0, Color.blue(col) - 55));
    }

    private static void motif(Canvas c, float cx, float cy, float s, int pack, int idx, int accent, Paint p) {
        int kind = (pack * 5 + idx) % 24;
        // tema paket menggeser motif dominan
        if (pack == 2 || pack == 8) kind = new int[]{15, 16, 17, 3, 9}[idx % 5];
        if (pack == 5 || pack == 10) kind = new int[]{18, 19, 20, 4, 12}[idx % 5];
        if (pack == 6 || pack == 11) kind = new int[]{13, 14, 21, 22}[idx % 4];
        if (pack == 3 || pack == 7) kind = new int[]{3, 4, 9, 23, 2}[idx % 5];
        float r = s * .5f;
        p.setStyle(Paint.Style.FILL);
        switch (kind) {
            case 0: skull(c, cx, cy, r, p); break;
            case 1: eye(c, cx, cy, r, accent, p); break;
            case 2: bolt(c, cx, cy, r, 0xFFFFE23C, p); break;
            case 3: star(c, cx, cy, r, 0xFFFFFFFF, p); break;
            case 4: heart(c, cx, cy, r, 0xFFFF4FA3, p); break;
            case 5: dice(c, cx, cy, r, p); break;
            case 6: ball8(c, cx, cy, r, p); break;
            case 7: crown(c, cx, cy, r, p); break;
            case 8: mushroom(c, cx, cy, r, p); break;
            case 9: flame(c, cx, cy, r, p); break;
            case 10: alien(c, cx, cy, r, p); break;
            case 11: robot(c, cx, cy, r, p); break;
            case 12: cat(c, cx, cy, r, accent, p); break;
            case 13: cassette(c, cx, cy, r, p); break;
            case 14: camera(c, cx, cy, r, p); break;
            case 15: checker(c, cx, cy, r, p); break;
            case 16: numberBadge(c, cx, cy, r, idx, p); break;
            case 17: barcode(c, cx, cy, r, p); break;
            case 18: pesut(c, cx, cy, r, p); break;
            case 19: bird(c, cx, cy, r, accent, p); break;
            case 20: axolotl(c, cx, cy, r, p); break;
            case 21: warning(c, cx, cy, r, p); break;
            case 22: label(c, cx, cy, r, pack, idx, p); break;
            default: tribal(c, cx, cy, r, p); break;
        }
    }

    private static void skull(Canvas c, float x, float y, float r, Paint p) {
        p.setColor(0xFFFFFFFF); c.drawCircle(x, y - r * .15f, r * .72f, p);
        c.drawRoundRect(x - r * .42f, y + r * .25f, x + r * .42f, y + r * .78f, r * .18f, r * .18f, p);
        p.setColor(0xFF16161A);
        c.drawCircle(x - r * .3f, y - r * .18f, r * .2f, p);
        c.drawCircle(x + r * .3f, y - r * .18f, r * .2f, p);
        Path nose = new Path(); nose.moveTo(x, y + r * .05f); nose.lineTo(x - r * .14f, y + r * .32f);
        nose.lineTo(x + r * .14f, y + r * .32f); nose.close(); c.drawPath(nose, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, r * .07f));
        for (int i = -1; i <= 1; i++) c.drawLine(x + i * r * .24f, y + r * .42f, x + i * r * .24f, y + r * .72f, p);
        p.setStyle(Paint.Style.FILL);
        flame(c, x, y - r * .95f, r * .42f, p);
    }
    private static void eye(Canvas c, float x, float y, float r, int accent, Paint p) {
        p.setColor(0xFFFFFFFF); c.drawOval(x - r, y - r * .55f, x + r, y + r * .55f, p);
        p.setColor(accent); c.drawCircle(x, y, r * .42f, p);
        p.setColor(0xFF16161A); c.drawCircle(x, y, r * .2f, p);
        p.setColor(0xFFFFFFFF); c.drawCircle(x - r * .14f, y - r * .16f, r * .09f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, r * .08f)); p.setColor(0xFF16161A);
        for (int i = -2; i <= 2; i++) c.drawLine(x + i * r * .38f, y - r * .5f, x + i * r * .46f, y - r * .78f, p);
        p.setStyle(Paint.Style.FILL);
    }
    private static void bolt(Canvas c, float x, float y, float r, int col, Paint p) {
        Path b = new Path();
        b.moveTo(x + r * .25f, y - r); b.lineTo(x - r * .55f, y + r * .18f); b.lineTo(x - r * .02f, y + r * .18f);
        b.lineTo(x - r * .3f, y + r); b.lineTo(x + r * .6f, y - r * .22f); b.lineTo(x + r * .05f, y - r * .22f);
        b.close();
        p.setColor(0xFF16161A); c.save(); c.translate(r * .07f, r * .07f); c.drawPath(b, p); c.restore();
        p.setColor(col); c.drawPath(b, p);
    }
    private static void star(Canvas c, float x, float y, float r, int col, Paint p) {
        Path s = new Path();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = i % 2 == 0 ? r : r * .45f;
            float px = x + rr * (float) Math.cos(a), py = y + rr * (float) Math.sin(a);
            if (i == 0) s.moveTo(px, py); else s.lineTo(px, py);
        }
        s.close(); p.setColor(col); c.drawPath(s, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.2f, r * .06f)); p.setColor(0xFF16161A);
        c.drawPath(s, p); p.setStyle(Paint.Style.FILL);
    }
    private static void heart(Canvas c, float x, float y, float r, int col, Paint p) {
        Path h = new Path();
        h.moveTo(x, y + r * .85f);
        h.cubicTo(x - r * 1.25f, y + r * .05f, x - r * .72f, y - r * .95f, x, y - r * .35f);
        h.cubicTo(x + r * .72f, y - r * .95f, x + r * 1.25f, y + r * .05f, x, y + r * .85f);
        p.setColor(col); c.drawPath(h, p);
        p.setColor(0x88FFFFFF); c.drawOval(x - r * .55f, y - r * .55f, x - r * .12f, y - r * .18f, p);
    }
    private static void dice(Canvas c, float x, float y, float r, Paint p) {
        p.setColor(0xFFFFFFFF);
        c.drawRoundRect(x - r * .8f, y - r * .8f, x + r * .8f, y + r * .8f, r * .28f, r * .28f, p);
        p.setColor(0xFFE8263D);
        float[][] d = {{-.42f, -.42f}, {.42f, -.42f}, {0, 0}, {-.42f, .42f}, {.42f, .42f}};
        for (float[] q : d) c.drawCircle(x + q[0] * r, y + q[1] * r, r * .16f, p);
    }
    private static void ball8(Canvas c, float x, float y, float r, Paint p) {
        p.setShader(new RadialGradient(x - r * .35f, y - r * .35f, r * 1.6f,
            new int[]{0xFF6A6E7A, 0xFF101116}, null, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r * .9f, p); p.setShader(null);
        p.setColor(0xFFFFFFFF); c.drawCircle(x, y - r * .08f, r * .42f, p);
        p.setColor(0xFF16161A); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(r * .62f); c.drawText("8", x, y + r * .14f, p);
    }
    private static void crown(Canvas c, float x, float y, float r, Paint p) {
        Path k = new Path();
        k.moveTo(x - r, y + r * .55f); k.lineTo(x - r, y - r * .35f); k.lineTo(x - r * .45f, y + r * .05f);
        k.lineTo(x, y - r * .75f); k.lineTo(x + r * .45f, y + r * .05f); k.lineTo(x + r, y - r * .35f);
        k.lineTo(x + r, y + r * .55f); k.close();
        p.setColor(0xFFFFC93C); c.drawPath(k, p);
        p.setColor(0xFFE8263D); c.drawCircle(x, y + r * .28f, r * .16f, p);
        p.setColor(0xFF2E9BFF); c.drawCircle(x - r * .55f, y + r * .3f, r * .12f, p);
        c.drawCircle(x + r * .55f, y + r * .3f, r * .12f, p);
    }
    private static void mushroom(Canvas c, float x, float y, float r, Paint p) {
        p.setColor(0xFFF4E6CF);
        c.drawRoundRect(x - r * .34f, y - r * .05f, x + r * .34f, y + r * .85f, r * .2f, r * .2f, p);
        p.setColor(0xFFE8263D);
        Path cap = new Path(); cap.moveTo(x - r, y + r * .05f);
        cap.cubicTo(x - r, y - r * .95f, x + r, y - r * .95f, x + r, y + r * .05f); cap.close();
        c.drawPath(cap, p);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(x - r * .45f, y - r * .42f, r * .17f, p);
        c.drawCircle(x + r * .3f, y - r * .58f, r * .13f, p);
        c.drawCircle(x + r * .58f, y - r * .2f, r * .11f, p);
        p.setColor(0xFF16161A);
        c.drawCircle(x - r * .14f, y + r * .34f, r * .07f, p);
        c.drawCircle(x + r * .14f, y + r * .34f, r * .07f, p);
    }
    private static void flame(Canvas c, float x, float y, float r, Paint p) {
        Path f = new Path();
        f.moveTo(x, y - r);
        f.cubicTo(x + r * .75f, y - r * .25f, x + r * .85f, y + r * .45f, x, y + r * .9f);
        f.cubicTo(x - r * .85f, y + r * .45f, x - r * .55f, y - r * .3f, x, y - r);
        p.setColor(0xFFFF6A1A); c.drawPath(f, p);
        Path in = new Path();
        in.moveTo(x, y - r * .25f);
        in.cubicTo(x + r * .42f, y + r * .2f, x + r * .4f, y + r * .6f, x, y + r * .88f);
        in.cubicTo(x - r * .4f, y + r * .6f, x - r * .3f, y + r * .15f, x, y - r * .25f);
        p.setColor(0xFFFFE23C); c.drawPath(in, p);
    }
    private static void alien(Canvas c, float x, float y, float r, Paint p) {
        p.setColor(0xFF7BE382);
        c.drawOval(x - r * .72f, y - r * .95f, x + r * .72f, y + r * .8f, p);
        p.setColor(0xFF101116);
        c.save(); c.rotate(-24, x - r * .34f, y - r * .12f);
        c.drawOval(x - r * .58f, y - r * .34f, x - r * .1f, y + r * .1f, p); c.restore();
        c.save(); c.rotate(24, x + r * .34f, y - r * .12f);
        c.drawOval(x + r * .1f, y - r * .34f, x + r * .58f, y + r * .1f, p); c.restore();
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, r * .07f));
        c.drawArc(x - r * .25f, y + r * .18f, x + r * .25f, y + r * .55f, 15, 150, false, p);
        p.setStyle(Paint.Style.FILL);
    }
    private static void robot(Canvas c, float x, float y, float r, Paint p) {
        p.setColor(0xFFB9C4D4);
        c.drawRoundRect(x - r * .78f, y - r * .62f, x + r * .78f, y + r * .72f, r * .28f, r * .28f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, r * .08f)); p.setColor(0xFF5E7186);
        c.drawLine(x, y - r * .62f, x, y - r * .95f, p); p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFE8263D); c.drawCircle(x, y - r * .98f, r * .14f, p);
        p.setColor(0xFF39D5FF);
        c.drawRoundRect(x - r * .52f, y - r * .34f, x - r * .12f, y - r * .02f, r * .12f, r * .12f, p);
        c.drawRoundRect(x + r * .12f, y - r * .34f, x + r * .52f, y - r * .02f, r * .12f, r * .12f, p);
        p.setColor(0xFF3A4152);
        c.drawRoundRect(x - r * .4f, y + r * .28f, x + r * .4f, y + r * .52f, r * .1f, r * .1f, p);
        p.setColor(0xFFFFFFFF);
        for (int i = -1; i <= 1; i++) c.drawRect(x + i * r * .24f - r * .05f, y + r * .33f, x + i * r * .24f + r * .05f, y + r * .47f, p);
    }
    private static void cat(Canvas c, float x, float y, float r, int accent, Paint p) {
        p.setColor(accent);
        Path ear = new Path();
        ear.moveTo(x - r * .78f, y - r * .3f); ear.lineTo(x - r * .85f, y - r); ear.lineTo(x - r * .28f, y - r * .68f);
        ear.lineTo(x + r * .28f, y - r * .68f); ear.lineTo(x + r * .85f, y - r); ear.lineTo(x + r * .78f, y - r * .3f);
        ear.close(); c.drawPath(ear, p);
        c.drawCircle(x, y, r * .78f, p);
        p.setColor(0xFFFFC2D9);
        Path in = new Path(); in.moveTo(x - r * .68f, y - r * .52f); in.lineTo(x - r * .72f, y - r * .86f);
        in.lineTo(x - r * .4f, y - r * .62f); in.close(); c.drawPath(in, p);
        Path in2 = new Path(); in2.moveTo(x + r * .68f, y - r * .52f); in2.lineTo(x + r * .72f, y - r * .86f);
        in2.lineTo(x + r * .4f, y - r * .62f); in2.close(); c.drawPath(in2, p);
        p.setColor(0xFF16161A);
        c.drawCircle(x - r * .3f, y - r * .08f, r * .1f, p);
        c.drawCircle(x + r * .3f, y - r * .08f, r * .1f, p);
        p.setColor(0xFFFF7AA8); c.drawOval(x - r * .1f, y + r * .12f, x + r * .1f, y + r * .26f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.2f, r * .05f)); p.setColor(0xFF16161A);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++)
            c.drawLine(x + s * r * .45f, y + r * (.08f + i * .14f), x + s * r * .95f, y + r * (-.02f + i * .16f), p);
        p.setStyle(Paint.Style.FILL);
    }
    private static void cassette(Canvas c, float x, float y, float r, Paint p) {
        p.setColor(0xFF22242A);
        c.drawRoundRect(x - r, y - r * .66f, x + r, y + r * .66f, r * .16f, r * .16f, p);
        p.setColor(0xFFF4E6CF);
        c.drawRoundRect(x - r * .86f, y - r * .52f, x + r * .86f, y + r * .18f, r * .1f, r * .1f, p);
        p.setColor(0xFF3A2A1A);
        c.drawRoundRect(x - r * .62f, y - r * .4f, x + r * .62f, y + r * .02f, r * .08f, r * .08f, p);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(x - r * .36f, y - r * .19f, r * .17f, p);
        c.drawCircle(x + r * .36f, y - r * .19f, r * .17f, p);
        p.setColor(0xFF16161A); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(r * .3f); c.drawText("MORA DV", x, y + r * .48f, p);
        p.setColor(0xFFE8263D); c.drawCircle(x + r * .78f, y + r * .42f, r * .1f, p);
    }
    private static void camera(Canvas c, float x, float y, float r, Paint p) {
        p.setColor(0xFF2A2C34);
        c.drawRoundRect(x - r, y - r * .55f, x + r, y + r * .62f, r * .2f, r * .2f, p);
        c.drawRoundRect(x - r * .35f, y - r * .85f, x + r * .3f, y - r * .5f, r * .12f, r * .12f, p);
        p.setShader(new RadialGradient(x - r * .15f, y - r * .15f, r * .75f,
            new int[]{0xFFBFE6FF, 0xFF2A6FA8, 0xFF05070C}, null, Shader.TileMode.CLAMP));
        c.drawCircle(x, y + r * .02f, r * .46f, p); p.setShader(null);
        p.setColor(0xFFFFFFFF); c.drawCircle(x - r * .17f, y - r * .16f, r * .11f, p);
        p.setColor(0xFFE8263D); c.drawCircle(x + r * .78f, y - r * .36f, r * .11f, p);
    }
    private static void checker(Canvas c, float x, float y, float r, Paint p) {
        c.save();
        Path clip = new Path();
        clip.moveTo(x - r, y + r * .55f);
        clip.cubicTo(x - r * .3f, y - r * .75f, x + r * .35f, y + r * .75f, x + r, y - r * .55f);
        clip.lineTo(x + r, y + r * .15f);
        clip.cubicTo(x + r * .35f, y + r * 1.1f, x - r * .3f, y - r * .05f, x - r, y + r * .95f);
        clip.close(); c.clipPath(clip);
        float s = r * .34f;
        for (int i = 0; i < 7; i++) for (int j = 0; j < 6; j++) {
            p.setColor((i + j) % 2 == 0 ? 0xFF16161A : 0xFFFFFFFF);
            c.drawRect(x - r + i * s, y - r + j * s, x - r + (i + 1) * s, y - r + (j + 1) * s, p);
        }
        c.restore();
    }
    private static void numberBadge(Canvas c, float x, float y, float r, int idx, Paint p) {
        p.setColor(0xFFFFFFFF); c.drawCircle(x, y, r * .92f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * .16f); p.setColor(0xFFE8263D);
        c.drawCircle(x, y, r * .8f, p); p.setStyle(Paint.Style.FILL);
        String[] nums = {"48", "17", "52", "7", "99", "24", "36", "60"};
        p.setColor(0xFF16161A); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(r * .95f);
        c.drawText(nums[idx % nums.length], x, y + r * .34f, p);
    }
    private static void barcode(Canvas c, float x, float y, float r, Paint p) {
        p.setColor(0xFFFFFFFF);
        c.drawRoundRect(x - r, y - r * .62f, x + r, y + r * .62f, r * .12f, r * .12f, p);
        p.setColor(0xFF16161A);
        float bx = x - r * .82f;
        java.util.Random rnd = new java.util.Random(48);
        while (bx < x + r * .78f) {
            float bw = r * (.04f + rnd.nextFloat() * .1f);
            if (rnd.nextBoolean()) c.drawRect(bx, y - r * .42f, bx + bw, y + r * .3f, p);
            bx += bw + r * .045f;
        }
        p.setTypeface(Typeface.MONOSPACE); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(r * .26f);
        c.drawText("8 901234 567890", x, y + r * .54f, p);
    }
    private static void pesut(Canvas c, float x, float y, float r, Paint p) {
        p.setColor(0xFFFF9EC7);
        Path body = new Path();
        body.moveTo(x - r, y + r * .35f);
        body.cubicTo(x - r * .55f, y - r * .75f, x + r * .45f, y - r * .8f, x + r * .82f, y - r * .05f);
        body.lineTo(x + r * 1.05f, y - r * .42f);
        body.lineTo(x + r * .98f, y + r * .28f);
        body.cubicTo(x + r * .45f, y + r * .72f, x - r * .55f, y + r * .78f, x - r, y + r * .35f);
        c.drawPath(body, p);
        p.setColor(0xFFFFC2D9); c.drawOval(x - r * .72f, y - r * .05f, x + r * .25f, y + r * .55f, p);
        p.setColor(0xFF16161A); c.drawCircle(x - r * .52f, y - r * .22f, r * .09f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, r * .07f));
        c.drawArc(x - r * .82f, y - r * .12f, x - r * .3f, y + r * .4f, 10, 130, false, p);
        p.setStyle(Paint.Style.FILL);
        star(c, x + r * .42f, y - r * .62f, r * .3f, 0xFFFFE23C, p);
    }
    private static void bird(Canvas c, float x, float y, float r, int accent, Paint p) {
        p.setColor(accent); c.drawCircle(x, y + r * .12f, r * .72f, p);
        c.drawCircle(x + r * .42f, y - r * .48f, r * .42f, p);
        p.setColor(0xFFFFB02E);
        Path beak = new Path(); beak.moveTo(x + r * .78f, y - r * .52f);
        beak.lineTo(x + r * 1.12f, y - r * .36f); beak.lineTo(x + r * .76f, y - r * .24f); beak.close();
        c.drawPath(beak, p);
        p.setColor(0xFFFFFFFF); c.drawOval(x - r * .55f, y - r * .05f, x + r * .28f, y + r * .62f, p);
        p.setColor(0xFF16161A); c.drawCircle(x + r * .52f, y - r * .58f, r * .09f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, r * .07f)); p.setColor(0xFFFFB02E);
        c.drawLine(x - r * .18f, y + r * .8f, x - r * .18f, y + r * 1.02f, p);
        c.drawLine(x + r * .2f, y + r * .8f, x + r * .2f, y + r * 1.02f, p);
        p.setStyle(Paint.Style.FILL);
    }
    private static void axolotl(Canvas c, float x, float y, float r, Paint p) {
        p.setColor(0xFFFF8FB8);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * .16f); p.setStrokeCap(Paint.Cap.ROUND);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++)
            c.drawLine(x + s * r * .62f, y - r * (.42f - i * .3f), x + s * r * 1.02f, y - r * (.62f - i * .3f), p);
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFC2D9);
        c.drawOval(x - r * .78f, y - r * .68f, x + r * .78f, y + r * .72f, p);
        p.setColor(0xFF16161A);
        c.drawCircle(x - r * .32f, y - r * .14f, r * .1f, p);
        c.drawCircle(x + r * .32f, y - r * .14f, r * .1f, p);
        p.setColor(0xFFFF8FB8);
        c.drawCircle(x - r * .55f, y + r * .18f, r * .16f, p);
        c.drawCircle(x + r * .55f, y + r * .18f, r * .16f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, r * .07f)); p.setColor(0xFF16161A);
        c.drawArc(x - r * .24f, y - r * .02f, x + r * .24f, y + r * .42f, 15, 150, false, p);
        p.setStyle(Paint.Style.FILL);
    }
    private static void warning(Canvas c, float x, float y, float r, Paint p) {
        Path t = new Path();
        t.moveTo(x, y - r); t.lineTo(x + r, y + r * .78f); t.lineTo(x - r, y + r * .78f); t.close();
        p.setColor(0xFFFFC93C); c.drawPath(t, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * .14f); p.setColor(0xFF16161A);
        c.drawPath(t, p); p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(r * 1.05f);
        c.drawText("!", x, y + r * .62f, p);
    }
    private static void label(Canvas c, float x, float y, float r, int pack, int idx, Paint p) {
        p.setColor(0xFFFFFFFF);
        c.drawRoundRect(x - r, y - r * .66f, x + r, y + r * .66f, r * .14f, r * .14f, p);
        p.setColor(pack == 6 ? 0xFFE8263D : 0xFF2E7D8C);
        c.drawRoundRect(x - r, y - r * .66f, x + r, y - r * .22f, r * .14f, r * .14f, p);
        p.setColor(0xFFFFFFFF); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(r * .34f); c.drawText(pack == 6 ? "CAUTION" : "MORA SERVICE", x, y - r * .3f, p);
        p.setColor(0xFF8A8F9A);
        for (int i = 0; i < 3; i++)
            c.drawRoundRect(x - r * .78f, y - r * .02f + i * r * .26f, x + r * (.78f - i * .18f),
                y + r * .1f + i * r * .26f, r * .06f, r * .06f, p);
        p.setColor(0xFFE8263D); c.drawCircle(x + r * .72f, y + r * .42f, r * .18f, p);
        p.setColor(0xFFFFFFFF); p.setTextSize(r * .24f); c.drawText("QC", x + r * .72f, y + r * .5f, p);
    }
    private static void tribal(Canvas c, float x, float y, float r, Paint p) {
        p.setShader(new LinearGradient(x - r, y - r, x + r, y + r,
            new int[]{0xFFFFFFFF, 0xFFB06DFF, 0xFF39D5FF, 0xFFFF4FA3}, null, Shader.TileMode.CLAMP));
        for (int s = -1; s <= 1; s += 2) {
            Path t = new Path();
            t.moveTo(x, y - r * .85f);
            t.cubicTo(x + s * r * .95f, y - r * .55f, x + s * r * .25f, y - r * .05f, x + s * r * .95f, y + r * .35f);
            t.cubicTo(x + s * r * .4f, y + r * .3f, x + s * r * .3f, y + r * .72f, x, y + r * .9f);
            t.cubicTo(x + s * r * .18f, y + r * .25f, x + s * r * .12f, y - r * .3f, x, y - r * .85f);
            c.drawPath(t, p);
        }
        p.setShader(null);
        star(c, x, y - r * .05f, r * .34f, 0xFFFFFFFF, p);
    }
}
