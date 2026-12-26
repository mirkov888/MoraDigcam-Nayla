package com.mora.digcam;

import android.content.SharedPreferences;
import android.graphics.Color;
import java.util.*;

/** State kustomisasi bodi detail (tes6): dipakai layar KustomBodi dan model 3D RakitGame.
 *  Tersimpan di SharedPreferences "tes" kunci kz_*. */
final class Kustom {
    static final String[] PART = {"Panel kiri", "Panel kanan", "Panel depan", "Grip",
        "Ring lensa", "Shutter / REC", "Dial", "Tutup baterai", "Tutup kaset",
        "Strap lug", "Label nama", "LED"};
    // bahan: nama, warna, alpha dasar, tekstur 0 polos 1 karbon 2 kayu 3 kulit 4 brushed 5 glitter 6 hologram 7 glow 8 stickerbomb
    static final String[] MAT = {"Asli graphite", "Transparan bening", "Ijo neon transparan",
        "Pink neon transparan", "Biru elektrik transparan", "Ungu transparan", "Smoked",
        "Frosted putih", "Pastel pink", "Pastel mint", "Pastel lilac", "Pastel kuning",
        "Krem", "Hitam matte", "Carbon fiber", "Kayu", "Kulit", "Brushed silver",
        "Titanium burnt", "Chrome", "Hologram", "Glow in dark", "UV reactive",
        "Glitter", "Sticker bomb", "Warna custom"};
    static final int[] MAT_COL = {0xFF3A3B45, 0xFFDFF2FF, 0xFF39FF6A, 0xFFFF4FD8, 0xFF2A7DFF,
        0xFF9A5CFF, 0xFF2A2B33, 0xFFF2F2F2, 0xFFFFB6D2, 0xFFB6F2D2, 0xFFD2B6FF, 0xFFFFE9A8,
        0xFFF2E7C9, 0xFF17181C, 0xFF1C1D22, 0xFF8A5A2D, 0xFF5A3A22, 0xFFC0C6CE, 0xFF7A5CFF,
        0xFFE8EEF4, 0xFF6DFFE0, 0xFFB6FF5C, 0xFFB44AFF, 0xFFFF8AC2, 0xFFFF7A1A, 0xFF39FF6A};
    static final int[] MAT_ALPHA = {255, 70, 140, 140, 140, 140, 205, 225, 240, 240, 240, 240,
        255, 255, 250, 255, 255, 255, 255, 255, 210, 235, 200, 245, 255, 255};
    static final int[] MAT_TEX = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 2, 3, 4, 6, 4, 6, 7, 7, 5, 8, 0};
    static final int CUSTOM = MAT.length - 1;

    static final String[] MUR_MAT = {"Titanium", "Titanium burnt", "Titanium hitam", "Stainless",
        "Emas", "Rose gold", "Tembaga", "Kuningan", "Pastel", "Neon", "Glow", "Akrilik transparan"};
    static final int[] MUR_COL = {0xFFC0C6CE, 0xFF7A5CFF, 0xFF24252C, 0xFFD8DEE6, 0xFFFFC93C,
        0xFFF2B8A0, 0xFFC47A4A, 0xFFC8A13A, 0xFFFFB6D2, 0xFF39FF6A, 0xFFB6FF5C, 0xFFDFF2FF};
    static final String[] MUR_HEAD = {"Phillips", "Flat", "Torx", "Hex Allen", "Segitiga",
        "Knurled", "Kupu-kupu", "Rivet"};
    static final String[] PATTERN = {"Polos", "Garis", "Checker", "Camo", "Splatter", "Marmer", "Carbon warna"};
    static final String[] PALET_NAMA = {"Pastel", "Neon", "Retro", "JDM", "Skate", "Kawaii", "Militer", "Chrome Y2K"};
    static final int[][] PALET = {
        {0xFFFFB6D2, 0xFFB6F2D2, 0xFFB6D8FF, 0xFFFFE9A8, 0xFFD2B6FF, 0xFFFFD2B6},
        {0xFF39FF6A, 0xFFFF4FD8, 0xFF2A7DFF, 0xFFFFE93C, 0xFFFF7A1A, 0xFF6DFFE0},
        {0xFFC24A32, 0xFFE8C87A, 0xFF7A8A4A, 0xFF4A6A8A, 0xFFF2E7C9, 0xFF8A5A2D},
        {0xFFE8263D, 0xFF111111, 0xFFFFFFFF, 0xFF2A6FA8, 0xFFFFC93C, 0xFF8A8F99},
        {0xFF111111, 0xFFFFE93C, 0xFFE8263D, 0xFF2EE66B, 0xFF7A5CFF, 0xFFFFFFFF},
        {0xFFFFD2E8, 0xFFFFF2B6, 0xFFB6F2E8, 0xFFD2E8FF, 0xFFFFE8D2, 0xFFE8D2FF},
        {0xFF4A5A3A, 0xFF6A7A4A, 0xFF3A3A2A, 0xFF8A7A5A, 0xFF2A2B22, 0xFFB6A87A},
        {0xFFE8EEF4, 0xFFC0C6CE, 0xFF9AD8FF, 0xFFFFB6E8, 0xFFB6FF5C, 0xFF7A5CFF}};
    static final String[] PRESET = {"Neon Circuit", "Pastel Kawaii", "Besi Hitam", "Clear Emerald"};
    static final String[] KAMERA = {"VX2100", "Hi8 Handycam", "VHS-C", "HP Lawas", "Koleksi Merek"};

    final int[] mat = new int[PART.length];
    final int[] col = new int[PART.length];
    final int[] pat = new int[PART.length];
    final int[] alp = new int[PART.length]; // persen 10..100, pengali alpha bahan
    int thick = 50, tint = 0;              // ketebalan panel, tint -50..50
    boolean grad; int col2 = 0xFFFF4FD8;
    int murMat, murHead, murSize = 1;      // ukuran 0 kecil 1 sedang 2 besar
    boolean rainbow, loose;                // belang pelangi, mur kendur (default mati)
    int strapCol = 0xFF14151B, strapMat;  // 0 kulit 1 kain 2 rantai 3 pastel
    String label = "MORA", serial = "SN 2601-0048", ringText = "MORA 1,8mm F2.8";
    int ledCol = 0xFFE8263D, stickerN = 9;
    String kamera = KAMERA[0];
    boolean on = true;

    Kustom() { reset(); }
    void reset() {
        int[] dm = {2, 2, 0, 13, 13, 13, 0, 0, 0, 13, 25, 25};
        for (int i = 0; i < PART.length; i++) {
            mat[i] = dm[i]; col[i] = MAT_COL[dm[i]]; pat[i] = 0; alp[i] = 100;
        }
        col[10] = 0xFFF4EFFF; col[11] = 0xFFE8263D;
        thick = 50; tint = 0; grad = false; col2 = 0xFFFF4FD8;
        murMat = 0; murHead = 0; murSize = 1; rainbow = false; loose = false;
        strapCol = 0xFF14151B; strapMat = 0;
        label = "MORA"; serial = "SN 2601-0048"; ringText = "MORA 1,8mm F2.8";
        ledCol = 0xFFE8263D; stickerN = 9; on = true;
    }
    int partColor(int i) {
        int c = mat[i] == CUSTOM ? col[i] : MAT_COL[mat[i]];
        if (tint != 0 && i <= 2) {
            float f = tint / 100f;
            c = Color.rgb(clamp255((int) (Color.red(c) * (1 + f))),
                clamp255((int) (Color.green(c) * (1 + f * 0.6f))),
                clamp255((int) (Color.blue(c) * (1 - f))));
        }
        int a = MAT_ALPHA[mat[i]] * alp[i] / 100;
        return Color.argb(Math.max(25, Math.min(255, a)), Color.red(c), Color.green(c), Color.blue(c));
    }
    static int clamp255(int v) { return Math.max(0, Math.min(255, v)); }
    int murColor(int i) {
        if (rainbow) return Color.HSVToColor(new float[]{(i * 90f + 40) % 360, .75f, .95f});
        if (murMat == 1) return new int[]{0xFF4A7DFF, 0xFFB44AFF, 0xFFFF8A2D, 0xFFFF4FA3}[i & 3];
        return MUR_COL[murMat];
    }
    void preset(int idx) {
        reset();
        switch (idx) {
            case 0: // Neon Circuit
                mat[0] = mat[1] = 2; mat[2] = 13; mat[3] = 13; mat[4] = 2; pat[0] = 1;
                murMat = 1; murHead = 2; rainbow = true; ledCol = 0xFF39FF6A; col[11] = ledCol;
                strapCol = 0xFF0E7A3E; label = "MORA NEON"; stickerN = 0; break;
            case 1: // Pastel Kawaii
                mat[0] = 8; mat[1] = 9; mat[2] = 10; mat[3] = 8; mat[4] = 11; mat[6] = 8;
                murMat = 8; murHead = 3; strapCol = 0xFFFFB6D2; strapMat = 3;
                ledCol = 0xFFFF4FA3; col[11] = ledCol; label = "MORA KAWAII"; stickerN = 14; break;
            case 2: // Besi Hitam
                for (int i = 0; i < PART.length; i++) mat[i] = 13;
                mat[10] = CUSTOM; col[10] = 0xFFC0C6CE; mat[11] = CUSTOM; col[11] = 0xFFE8263D;
                murMat = 2; murHead = 0; strapCol = 0xFF0B0B0D; label = "MORA"; stickerN = 0; break;
            default: // Clear Emerald
                mat[0] = mat[1] = 1; mat[2] = 1; alp[0] = alp[1] = 80; mat[3] = 9; mat[4] = 18;
                murMat = 0; murHead = 2; ledCol = 0xFF2EE66B; col[11] = ledCol;
                strapCol = 0xFFB6F2D2; strapMat = 3; label = "MORA CLEAR"; stickerN = 0; break;
        }
    }
    void acak(Random r) {
        for (int i = 0; i < PART.length; i++) {
            mat[i] = r.nextInt(MAT.length - 1);
            col[i] = Color.HSVToColor(new float[]{r.nextInt(360), .55f, .92f});
            pat[i] = r.nextInt(3) == 0 ? r.nextInt(PATTERN.length) : 0;
            alp[i] = 70 + r.nextInt(31);
        }
        murMat = r.nextInt(MUR_MAT.length); murHead = r.nextInt(MUR_HEAD.length);
        murSize = r.nextInt(3); rainbow = r.nextBoolean();
        grad = r.nextBoolean(); col2 = Color.HSVToColor(new float[]{r.nextInt(360), .7f, .95f});
        ledCol = Color.HSVToColor(new float[]{r.nextInt(360), .9f, 1f}); col[11] = ledCol;
        strapCol = Color.HSVToColor(new float[]{r.nextInt(360), .6f, .8f});
        stickerN = r.nextInt(16);
    }
    String encode() {
        StringBuilder sb = new StringBuilder("MORA KUSTOM1");
        for (int i = 0; i < PART.length; i++)
            sb.append(' ').append(mat[i]).append('-').append(pat[i]).append('-')
              .append(alp[i]).append('-').append(Integer.toHexString(col[i] & 0xFFFFFF).toUpperCase(Locale.US));
        sb.append(' ').append(murMat).append('-').append(murHead).append('-').append(murSize)
          .append('-').append(rainbow ? 1 : 0).append('-').append(grad ? 1 : 0)
          .append('-').append(Integer.toHexString(col2 & 0xFFFFFF).toUpperCase(Locale.US))
          .append('-').append(Integer.toHexString(ledCol & 0xFFFFFF).toUpperCase(Locale.US))
          .append('-').append(stickerN);
        return sb.toString();
    }
    static String key(String kamera) {
        return "kz2_" + kamera.replaceAll("[^A-Za-z0-9]+", "_") + "_";
    }
    /** Kamera terpilih bersama Rakit/Pilih/Rekam. */
    static String kameraTerpilih(SharedPreferences tes, SharedPreferences mora) {
        String n = tes.getString("rakitPreset", "");
        if (n.isEmpty() && mora != null) n = mora.getString("presetName", "");
        if (n.isEmpty()) n = "VX2100";
        return n;
    }
    void save(SharedPreferences p) { save(p, kamera); }
    void save(SharedPreferences p, String kameraNama) {
        kamera = kameraNama;
        String pre = key(kameraNama);
        SharedPreferences.Editor e = p.edit();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < PART.length; i++)
            sb.append(mat[i]).append(',').append(col[i]).append(',').append(pat[i]).append(',').append(alp[i]).append(';');
        e.putString(pre + "parts", sb.toString())
         .putInt(pre + "thick", thick).putInt(pre + "tint", tint).putBoolean(pre + "grad", grad)
         .putInt(pre + "col2", col2).putInt(pre + "murMat", murMat).putInt(pre + "murHead", murHead)
         .putInt(pre + "murSize", murSize).putBoolean(pre + "rainbow", rainbow).putBoolean(pre + "loose", loose)
         .putInt(pre + "strapCol", strapCol).putInt(pre + "strapMat", strapMat)
         .putString(pre + "label", label).putString(pre + "serial", serial).putString(pre + "ring", ringText)
         .putInt(pre + "led", ledCol).putInt(pre + "stickerN", stickerN)
         .putString(pre + "kamera", kamera).putBoolean(pre + "on", on)
         .putString("rakitPreset", kameraNama).apply();
    }
    void saveSlot(SharedPreferences p, String key) {
        save(p);
        p.edit().putString(key, encode() + "|" + label + "|" + serial + "|" + ringText).apply();
    }
    static Kustom load(SharedPreferences p) {
        return load(p, kameraTerpilih(p, null));
    }
    static Kustom load(SharedPreferences p, String kameraNama) {
        Kustom k = new Kustom();
        k.kamera = kameraNama;
        String pre = key(kameraNama);
        // belum pernah dikustomisasi untuk kamera ini: warisi desain global lama
        if (!p.contains(pre + "parts") && p.contains("kz_parts")) pre = "kz_";
        String s = p.getString(pre + "parts", "");
        if (!s.isEmpty()) {
            String[] rows = s.split(";");
            for (int i = 0; i < Math.min(rows.length, PART.length); i++) {
                String[] a = rows[i].split(",");
                try {
                    k.mat[i] = Math.min(Integer.parseInt(a[0]), MAT.length - 1);
                    k.col[i] = Integer.parseInt(a[1]);
                    k.pat[i] = Math.min(Integer.parseInt(a[2]), PATTERN.length - 1);
                    k.alp[i] = Integer.parseInt(a[3]);
                } catch (Exception ignored) {}
            }
        }
        k.thick = p.getInt(pre + "thick", 50); k.tint = p.getInt(pre + "tint", 0);
        k.grad = p.getBoolean(pre + "grad", false); k.col2 = p.getInt(pre + "col2", 0xFFFF4FD8);
        k.murMat = p.getInt(pre + "murMat", 0); k.murHead = p.getInt(pre + "murHead", 0);
        k.murSize = p.getInt(pre + "murSize", 1); k.rainbow = p.getBoolean(pre + "rainbow", false);
        k.loose = p.getBoolean(pre + "loose", false);
        k.strapCol = p.getInt(pre + "strapCol", 0xFF14151B); k.strapMat = p.getInt(pre + "strapMat", 0);
        k.label = p.getString(pre + "label", "MORA"); k.serial = p.getString(pre + "serial", "SN 2601-0048");
        k.ringText = p.getString(pre + "ring", "MORA 1,8mm F2.8");
        k.ledCol = p.getInt(pre + "led", 0xFFE8263D); k.stickerN = p.getInt(pre + "stickerN", 9);
        k.kamera = kameraNama; k.on = p.getBoolean(pre + "on", true);
        return k;
    }
}
