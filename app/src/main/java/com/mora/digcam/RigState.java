package com.mora.digcam;

import android.content.Context;
import android.content.SharedPreferences;

/** Satu RigState bersama (tes13): Simulasi Rakit, Aksesoris Rig, Advance Tape Setup,
 *  Kustomisasi, dan layar rekam membaca/menulis state yang sama.
 *  Sumber kebenaran: Gear.Rig per kamera di prefs "alat" (rig_<kamera>) untuk
 *  capture/kabel/microSD/lensa/flash/baterai/kaset/mic/support/monitor,
 *  Kustom per kamera di prefs "tes" untuk panel/mur/stiker/warna,
 *  dan cermin pilihan Rakit (rakitSel) yang selalu disinkronkan dua arah.
 *  Penulis terakhir dicatat supaya varian tanpa padanan persis tidak flip-flop. */
final class RigState {
    private RigState() {}

    // indeks part RakitGame
    static final int PANEL = 0, MUR = 1, KASET = 2, BATT = 3, CAPTURE = 4, KABEL = 5,
            LENSA = 6, MIC = 7, STIKER = 8, SD = 9, LAMPU = 10, GRIP = 11,
            FLASH = 12, SUPPORT = 13, MONITOR = 14, FIELD = 15;
    // panjang varian Rakit mengikuti katalog nyata (expandAll tes9+tes14),
    // bukan angka lama: varian merek baru tidak boleh terpotong/keluar peta.
    static final int[] LEN = lens();
    private static int[] lens() {
        int[] n = new int[RakitGame.VAR.length];
        for (int i = 0; i < n.length; i++) n[i] = RakitGame.VAR[i].length;
        return n;
    }
    /** Ambil peta dengan aman: indeks di luar peta = padanan kategori terdekat,
     *  tidak pernah ArrayIndexOutOfBounds yang membatalkan save+refresh. */
    private static int mapAt(int[] map, int idx, int fallback) {
        if (idx < 0) return fallback;
        if (idx < map.length) return map[idx];
        return map.length > 1 ? map[map.length - 2] : fallback;
    }

    // peta varian Rakit -> indeks Gear; -1 = tidak ada padanan (tetap di state Rakit)
    private static final int[] MAP_KASET = {1, 5, 7, 9, 13, 0, 0, 0, 0, 0, 0, 1, 3, 4, 5, 0, 0, 0, 0, 0};
    private static final int[] MAP_BATT = {3, 2, 1, 4, 5, 8, 12, 29, 32, 33, 23, 1, 6, 7, 9, 10, 11, 13, 14, 16, 18, 19, 20, 21, 22, 32, 33, 30, 34, 35, 36, 37, 38, 0};
    private static final int[] MAP_CAPTURE = {13, 20, 0, 24, 11, 2, 7, 8, 13, 1, 3, 4, 5, 6, 9, 10, 24, 25, 15, -1};
    private static final int[] MAP_KABEL = {3, 13, 0, 1, 2, 6, 7, 11, 15, 16, 0, 0, 0, 1, 3, 3, 13, 10, 10, 10, 6, 11, 11, 7, 7, 7, 7, 0, 13, 2, -1};
    private static final int[] MAP_LENSA = {1, 3, 4, 7, 6, 9, 10, 11, 12, 14, 15, 16, 20, 24, 23, 25, 26, 3, 3, 6, 1, 1, 7, 25, 23, 29, 30, 31, 32, 0};
    private static final int[] MAP_MIC = {1, 5, 6, 0, 8, 11, 11, 0, 1, 2, 3, 4, 6, 7, 1, 0, 11, 11, 5, 6, 6, 8, 12, 13, 14, -1};
    private static final int[] MAP_SD_CARD = {1, 8, 0, 26, 11, 27, 25, 3, 2, 4, 7, 10, 16, 12, 24, 26, -1};
    private static final int[] MAP_SD_GB = {0, 1, 1, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0};
    private static final int[] MAP_LAMPU = {13, 2, 6, 7, 8, 13, 15, 13, 13, 13, 13, 6, 7, 0};
    private static final int[] MAP_FLASH = {1, 5, 13, 2, 4, 6, 1, 1, 13, 13, 4, 1, 0};
    private static final int[] MAP_SUPPORT = {2, 6, 4, 3, 5, 11, 12, 13, 1, 9, 6, 7, 3, 5, 10, 4, 15, 16, 17, 18, 19, 20, 21, 14, 0};
    private static final int[] MAP_MONITOR = {1, 3, 4, 5, 6, 3, 3, 4, 3, 5, 5, 1, 0};
    private static final int[] MAP_FIELD = {9, 10, 8, 9, 10, 10, 10, 10, 9, 9, 10, 10, 8, 10, -1};
    // panel Rakit -> bahan Kustom; mur Rakit -> {murMat, murHead}
    private static final int[] MAP_PANEL = {2, 8, 6, 14, 1, 3, 4, 5, 7, 15, 16, 19, 20, 21, -1};
    private static final int[][] MAP_MUR = {{0, 0}, {1, 2}, {8, 3}, {4, 1}, {2, 0}, {3, 0},
            {5, 0}, {6, 0}, {7, 0}, {9, 0}, {10, 0}, {11, 0}, {-1, -1}};

    private static int rev(int[] map, int gear, int lepas) {
        if (gear <= 0) return lepas;
        for (int i = 0; i < map.length - 1; i++) if (map[i] == gear) return i;
        return lepas;
    }

    private static SharedPreferences tes(Context c) { return c.getSharedPreferences("tes", Context.MODE_PRIVATE); }
    private static SharedPreferences alat(Context c) { return c.getSharedPreferences("alat", Context.MODE_PRIVATE); }

    static boolean unified(Context c) { return tes(c).getBoolean("rigUnified", false); }
    static String writer(Context c) { return tes(c).getString("rigWriter", ""); }

    /** Baca cermin pilihan Rakit dari prefs. */
    static int[] readSel(Context c) {
        int[] sel = new int[LEN.length];
        for (int i = 0; i < sel.length; i++) sel[i] = LEN[i] - 1;
        String s = tes(c).getString("rakitSel", "");
        if (!s.isEmpty()) {
            String[] a = s.split(",");
            for (int i = 0; i < Math.min(a.length, sel.length); i++)
                try { sel[i] = Math.max(0, Math.min(Integer.parseInt(a[i]), LEN[i] - 1)); }
                catch (Exception ignored) {}
        }
        return sel;
    }

    private static void writeSel(Context c, int[] sel, int batt, int tape, String who) {
        StringBuilder sb = new StringBuilder();
        for (int v : sel) sb.append(v).append(',');
        tes(c).edit().putString("rakitSel", sb.toString()).putInt("rakitV", 9)
                .putInt("rakitBatt", batt).putInt("rakitTape", tape)
                .putBoolean("rigUnified", true).putString("rigWriter", who)
                .putLong("rigStamp", System.currentTimeMillis()).apply();
    }

    /** Gear.Rig kamera ini dari prefs "alat". */
    static Gear.Rig gearRig(Context c, String cam) {
        return Gear.Rig.load(alat(c).getString("rig_" + cam, ""));
    }

    /** Terapkan pilihan Rakit ke Gear.Rig (in-place). */
    static void selToGear(int[] sel, Gear.Rig rig) {
        int[] v = rig.v;
        int kaset = sel[KASET];
        v[Gear.Rig.TAPE] = MAP_KASET[kaset] > 0 ? MAP_KASET[kaset] : 0;
        if (kaset == 5) v[Gear.Rig.FILM] = 2;       // Film Portra 400
        else if (kaset == 6) v[Gear.Rig.FILM] = 7;  // Film Tri-X
        else if (kaset == 15) v[Gear.Rig.FILM] = 1; // Kodak Portra 160
        else if (kaset == 16) v[Gear.Rig.FILM] = 4; // Kodak Gold 200
        else if (kaset == 17) v[Gear.Rig.FILM] = 8; // Ilford HP5 Plus
        else if (kaset == 18) v[Gear.Rig.FILM] = 13; // CineStill 800T
        else if (kaset == LEN[KASET] - 1) v[Gear.Rig.FILM] = 0;
        v[Gear.Rig.BATT] = mapAt(MAP_BATT, sel[BATT], 0);
        if (sel[BATT] == 7 || sel[BATT] == 27 || sel[GRIP] == 1 || sel[GRIP] == 5) v[Gear.Rig.PLATE] = 1;
        else if (sel[GRIP] == 6) v[Gear.Rig.PLATE] = 0;
        v[Gear.Rig.DEV] = mapAt(MAP_CAPTURE, sel[CAPTURE], 0);
        v[Gear.Rig.VCABLE] = mapAt(MAP_KABEL, sel[KABEL], 0);
        // sambungan ke HP + audio: hanya betulkan bila rantai pasti putus
        if (v[Gear.Rig.DEV] >= 0) {
            int type = Gear.DEVICES[v[Gear.Rig.DEV]].type;
            if (type == 1 && v[Gear.Rig.PHONE] < 2) v[Gear.Rig.PHONE] = 2;
            else if (type == 0 && v[Gear.Rig.PHONE] == 0) v[Gear.Rig.PHONE] = 1;
            else if (type == 2) v[Gear.Rig.PHONE] = 0;
        }
        if (v[Gear.Rig.AUDIO] == 0 && (sel[KABEL] == 1 || sel[KABEL] == 2 || sel[KABEL] == 3))
            v[Gear.Rig.AUDIO] = 2;
        v[Gear.Rig.LENS1] = mapAt(MAP_LENSA, sel[LENSA], 0);
        if (v[Gear.Rig.LENS1] > 0 && v[Gear.Rig.AMT1] == 0) v[Gear.Rig.AMT1] = 100;
        if (sel[FIELD] < LEN[FIELD] - 1) {
            v[Gear.Rig.MIC] = mapAt(MAP_FIELD, sel[FIELD], 0);
            v[Gear.Rig.XLR] = 1;
        } else if (mapAt(MAP_MIC, sel[MIC], 0) >= 0) {
            v[Gear.Rig.MIC] = mapAt(MAP_MIC, sel[MIC], 0);
            if (sel[MIC] == 0 || sel[MIC] == 5 || sel[MIC] == 6) v[Gear.Rig.XLR] = 1;
        }
        if (sel[SD] < LEN[SD] - 1) {
            v[Gear.Rig.CARD] = mapAt(MAP_SD_CARD, sel[SD], 0);
            v[Gear.Rig.CARDGB] = mapAt(MAP_SD_GB, sel[SD], 0);
        } else v[Gear.Rig.CARD] = -1;
        // flash dan lampu berbagi satu field Gear
        if (sel[FLASH] < LEN[FLASH] - 1) v[Gear.Rig.FLASH] = mapAt(MAP_FLASH, sel[FLASH], 0);
        else v[Gear.Rig.FLASH] = mapAt(MAP_LAMPU, sel[LAMPU], 0);
        v[Gear.Rig.SUPPORT] = sel[GRIP] == 1 && sel[SUPPORT] == LEN[SUPPORT] - 1
                ? 9 : mapAt(MAP_SUPPORT, sel[SUPPORT], 0);
        v[Gear.Rig.MONITOR] = mapAt(MAP_MONITOR, sel[MONITOR], 0);
    }

    /** Terapkan Gear.Rig ke pilihan Rakit (in-place), hanya field berpadanan. */
    static void gearToSel(Gear.Rig rig, int[] sel) {
        int[] v = rig.v;
        if (v[Gear.Rig.TAPE] > 0) sel[KASET] = rev(MAP_KASET, v[Gear.Rig.TAPE], LEN[KASET] - 1);
        else if (v[Gear.Rig.FILM] == 2) sel[KASET] = 5;
        else if (v[Gear.Rig.FILM] == 7) sel[KASET] = 6;
        else if (v[Gear.Rig.FILM] == 1) sel[KASET] = 15;
        else if (v[Gear.Rig.FILM] == 4) sel[KASET] = 16;
        else if (v[Gear.Rig.FILM] == 8) sel[KASET] = 17;
        else if (v[Gear.Rig.FILM] == 13) sel[KASET] = 18;
        else if (sel[KASET] < 5) sel[KASET] = LEN[KASET] - 1;
        sel[BATT] = rev(MAP_BATT, v[Gear.Rig.BATT], LEN[BATT] - 1);
        sel[CAPTURE] = v[Gear.Rig.DEV] < 0 ? LEN[CAPTURE] - 1
                : rev(MAP_CAPTURE, v[Gear.Rig.DEV], 2);
        sel[KABEL] = v[Gear.Rig.VCABLE] < 0 ? LEN[KABEL] - 1
                : rev(MAP_KABEL, v[Gear.Rig.VCABLE], LEN[KABEL] - 1);
        sel[LENSA] = rev(MAP_LENSA, v[Gear.Rig.LENS1], LEN[LENSA] - 1);
        int mic = v[Gear.Rig.MIC];
        if (mic == 8 || mic == 9 || mic == 10) {
            sel[FIELD] = mic == 8 ? 2 : mic == 9 ? 3 : 4;
            if (sel[MIC] == 4) sel[MIC] = 3;
        } else {
            sel[FIELD] = LEN[FIELD] - 1;
            sel[MIC] = rev(MAP_MIC, mic, 3);
        }
        if (v[Gear.Rig.CARD] < 0) sel[SD] = LEN[SD] - 1;
        else {
            sel[SD] = rev(MAP_SD_CARD, v[Gear.Rig.CARD], 0);
            // bedakan varian kartu sama beda ukuran
            if (v[Gear.Rig.CARD] == 1 && v[Gear.Rig.CARDGB] >= 1) sel[SD] = 0;
            if (v[Gear.Rig.CARD] == 8 && v[Gear.Rig.CARDGB] == 0) sel[SD] = 0;
        }
        int fl = v[Gear.Rig.FLASH];
        if (fl == 0) { sel[FLASH] = LEN[FLASH] - 1; sel[LAMPU] = LEN[LAMPU] - 1; }
        else if (fl == 1 || fl == 5 || fl == 3 || fl == 4) {
            sel[FLASH] = rev(MAP_FLASH, fl, 0); sel[LAMPU] = LEN[LAMPU] - 1;
        } else {
            sel[LAMPU] = rev(MAP_LAMPU, fl, 0); sel[FLASH] = LEN[FLASH] - 1;
        }
        if (v[Gear.Rig.SUPPORT] == 9) {
            sel[GRIP] = 1; sel[SUPPORT] = LEN[SUPPORT] - 1;
        } else {
            sel[SUPPORT] = rev(MAP_SUPPORT, v[Gear.Rig.SUPPORT], LEN[SUPPORT] - 1);
            if (sel[GRIP] == 1 && v[Gear.Rig.PLATE] == 0) sel[GRIP] = LEN[GRIP] - 1;
        }
        sel[MONITOR] = rev(MAP_MONITOR, v[Gear.Rig.MONITOR], LEN[MONITOR] - 1);
    }

    /** Panel/mur/stiker Rakit -> Kustom kamera ini. */
    static void selToKustom(Context c, String cam, int[] sel) {
        Kustom kz = Kustom.load(tes(c), cam);
        boolean dirty = false;
        if (sel[PANEL] < LEN[PANEL] - 1 && mapAt(MAP_PANEL, sel[PANEL], -1) >= 0) {
            kz.mat[0] = kz.mat[1] = mapAt(MAP_PANEL, sel[PANEL], 2);
            kz.on = true;
            dirty = true;
        }
        if (sel[MUR] < LEN[MUR] - 1 && sel[MUR] < MAP_MUR.length) {
            kz.murMat = MAP_MUR[sel[MUR]][0];
            kz.murHead = MAP_MUR[sel[MUR]][1];
            kz.on = true;
            kz.rainbow = sel[MUR] == 1;
            dirty = true;
        }
        int st = sel[STIKER] == LEN[STIKER] - 1 ? 0 : 24;
        if (kz.stickerN != st) { kz.stickerN = st; dirty = true; }
        if (dirty) kz.save(tes(c), cam);
    }

    /** Panel/mur/stiker Kustom -> pilihan Rakit. */
    static void kustomToSel(Context c, String cam, int[] sel) {
        Kustom kz = Kustom.load(tes(c), cam);
        int panel = rev(MAP_PANEL, kz.mat[0], -1);
        if (panel >= 0) sel[PANEL] = panel;
        for (int i = 0; i < MAP_MUR.length - 1; i++)
            if (MAP_MUR[i][0] == kz.murMat && MAP_MUR[i][1] == kz.murHead) { sel[MUR] = i; break; }
        sel[STIKER] = kz.stickerN > 0 ? 0 : LEN[STIKER] - 1;
    }

    /** Rakit menulis: cermin sel + Gear.Rig + persen baterai + sisa kaset + Kustom. */
    static void pushRakit(Context c, String cam, int[] sel, int batt, int tapeMin) {
        Gear.Rig rig = gearRig(c, cam);
        selToGear(sel, rig);
        SharedPreferences a = alat(c);
        SharedPreferences.Editor e = a.edit().putString("rig_" + cam, rig.save());
        int gb = rig.v[Gear.Rig.BATT];
        if (gb > 0) e.putFloat("bat_" + gb, Math.max(0, Math.min(100, batt))).remove("isi_" + gb);
        int gt = rig.v[Gear.Rig.TAPE];
        if (gt > 0) {
            int total = Integer.parseInt(Gear.field(Gear.TAPES, gt)[2]) * 60;
            e.putInt("pita_" + gt, Math.max(0, Math.min(total, total - tapeMin * 60)));
        }
        e.apply();
        selToKustom(c, cam, sel);
        writeSel(c, sel, batt, tapeMin, "rakit");
    }

    /** Aksesoris/Advance menulis (GearState.save): cerminkan ke pilihan Rakit. */
    static void pullGear(Context c, String cam, GearState gs) {
        if (cam == null || cam.isEmpty()) return;
        int[] sel = readSel(c);
        gearToSel(gs.rig, sel);
        kustomToSel(c, cam, sel);
        int batt = gs.rig.v[Gear.Rig.BATT] > 0 ? gs.shown(gs.rig.v[Gear.Rig.BATT])
                : tes(c).getInt("rakitBatt", 93);
        int tape = gs.rig.v[Gear.Rig.TAPE] > 0
                ? Math.max(0, (gs.tapeTotal() - gs.tapeSeconds()) / 60)
                : tes(c).getInt("rakitTape", 58);
        writeSel(c, sel, batt, tape, "gear");
    }

    /** Kustomisasi menulis: panel/mur/stiker tercermin ke pilihan Rakit. */
    static void pullKustom(Context c, String cam) {
        int[] sel = readSel(c);
        kustomToSel(c, cam, sel);
        writeSel(c, sel, tes(c).getInt("rakitBatt", 93), tes(c).getInt("rakitTape", 58), "kustom");
    }

    /** Migrasi sekali: gabung state lama Rakit + Gear + Kustom tanpa hilang,
     *  lalu Rakit membuka dengan hasil gabungan. Mengembalikan {batt, tapeMin}. */
    static int[] migrate(Context c, String cam, int[] sel) {
        GearState gs = new GearState(c);
        Preset preset = Preset.ALL[Preset.index(cam, 0)];
        gs.use(preset);
        if (!unified(c)) {
            boolean gearAda = alat(c).contains("rig_" + cam);
            if (gearAda) gearToSel(gs.rig, sel);
            kustomToSel(c, cam, sel);
            int batt = gs.rig.v[Gear.Rig.BATT] > 0 ? gs.shown(gs.rig.v[Gear.Rig.BATT]) : 93;
            int tape = gs.rig.v[Gear.Rig.TAPE] > 0
                    ? Math.max(0, (gs.tapeTotal() - gs.tapeSeconds()) / 60) : 58;
            pushRakit(c, cam, sel, batt, tape);
            return new int[]{batt, tape};
        }
        if ("gear".equals(writer(c))) {
            gearToSel(gs.rig, sel);
            kustomToSel(c, cam, sel);
        } else if ("kustom".equals(writer(c))) {
            kustomToSel(c, cam, sel);
        }
        return new int[]{tes(c).getInt("rakitBatt", 93), tes(c).getInt("rakitTape", 58)};
    }

    /** Baris status bersama untuk header Aksesoris/Advance/Rakit. */
    static String status(Context c, String cam) {
        GearState gs = new GearState(c);
        gs.use(Preset.ALL[Preset.index(cam, 0)]);
        String s = gs.status();
        String chain = gs.cls == Gear.FREE ? "SINYAL bebas"
                : gs.noSignal() ? "NO SIGNAL: " + gs.chain().why : "SINYAL OK " + gs.chain().percent + "%";
        return chain + (s.isEmpty() ? "" : " · " + s) + " · Rig terhubung";
    }
}
