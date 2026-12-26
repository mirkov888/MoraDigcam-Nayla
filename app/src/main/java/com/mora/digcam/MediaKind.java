package com.mora.digcam;

import java.util.Locale;

/** Benda fisik tiap preset di Rak Media: bentuk, format, kapasitas, dan mode yang cocok. */
final class MediaKind {
    static final int FILM = 0, INSTANT = 1, DISP = 2, TAPE = 3, CARD = 4, TUBE = 5, REEL = 6, CAMERA = 7, PHONE = 8;
    /** Tab rak. */
    static final String[] TABS = {"FOTO", "VIDEO", "CCTV", "EKSPERIMEN", "HP LAWAS"};

    static int of(Preset p) {
        String n = p.name;
        if (p.shape >= 0) return p.shape >= 100 ? PHONE : CAMERA;
        // kelompok tambahan punya benda media yang pasti
        if (p.group.equals("ANTIK") || p.group.equals("FILM STOK")) return FILM;
        if (p.group.equals("SAINS") || p.group.equals("CETAK")) return TUBE;
        if (p.group.equals("VIDEO")) return TAPE;
        if (p.group.equals("SINEMA")) return REEL;
        if (p.group.equals("LENSA") || p.group.equals("TOY")) return CARD;
        if (n.startsWith("CCTV") || n.contains("SR11") || n.contains("SX43") || n.equals("MAVICA")) return CARD;
        if (BendState.bendable(n) || n.equals("NIGHT VISION") || n.equals("THERMAL")) return TUBE;
        String skin = Skin.of(n).label;
        if (skin.startsWith("INSTANT")) return INSTANT;
        if (skin.startsWith("SEKALI")) return DISP;
        if (skin.startsWith("CINE")) return REEL;
        if (skin.startsWith("HANDYCAM") || skin.startsWith("VCR") || skin.startsWith("BROADCAST") && p.cat == Preset.TAPE || p.cat == Preset.TAPE) return TAPE;
        if (p.cat == Preset.FILM) return FILM;
        if (p.cat == Preset.DIGICAM || p.cat == Preset.REKAM) return CARD;
        return TUBE;
    }

    static int tab(Preset p) {
        if (p.tabHint >= 0) return p.tabHint;
        if (p.name.startsWith("CCTV") || p.name.equals("PISTOL RIG")) return 2;
        int k = of(p);
        if (p.name.contains("SR11") || p.name.contains("SX43")) return 1;
        if (k == TUBE) return 3;
        if (k == TAPE || k == REEL) return 1;
        if (p.cat == Preset.REKAM) return 2;
        return 0;
    }

    static boolean photo(Preset p) { return of(p) != TAPE && !(of(p) == CAMERA && p.cat == Preset.TAPE); }

    static boolean video(Preset p) {
        int k = of(p);
        return k == TAPE || k == CARD || k == TUBE || k == REEL || k == CAMERA || k == PHONE;
    }

    /** Kapasitas penuh: lembar/foto untuk film dan instant, detik untuk kaset; -1 = tanpa batas. */
    static int capacity(Preset p) {
        if (p.group.equals("ANTIK")) return -1;
        if (p.shape >= 0) return p.cap;
        switch (of(p)) {
            case FILM: return 36;
            case INSTANT: return 10;
            case DISP: return 27;
            case TAPE: return 3600;
            default: return -1;
        }
    }

    static String format(Preset p) {
        String n = p.name;
        if (p.group.equals("ANTIK")) return "Pelat / kertas foto";
        if (p.group.equals("VIDEO")) return "Kaset / media video";
        if (p.shape >= 100) return p.year + " \u00B7 " + p.spec;
        if (p.shape >= 9 && p.shape <= 12) return p.brand + " \u00B7 " + p.year + " \u00B7 microSD";
        if (p.shape >= 0) return p.brand + " \u00B7 " + p.year;
        switch (of(p)) {
            case FILM: return n.startsWith("HASSEL") || n.startsWith("ROLLEI") || n.startsWith("MAMIYA") || n.startsWith("HOLGA") || n.startsWith("DIANA") ? "Roll 120" : "Film 35mm";
            case INSTANT: return "Pack instant";
            case DISP: return "Kamera sekali pakai";
            case REEL: return "Film cine 8/16mm";
            case TAPE:
                if (n.contains("HI8") || n.startsWith("CCD-TRV")) return "Hi8 P6-120";
                if (n.contains("VHS-C")) return "VHS-C";
                if (n.startsWith("BETA")) return "Betamax / Betacam";
                if (n.contains("VHS") || n.startsWith("PANASONIC M") || n.equals("TAPE CAM") || n.equals("ANALOG HORROR") || n.equals("DIRTY HEAD")) return "Kaset VHS";
                if (n.contains("D8") || n.contains("TRV2")) return "Digital8";
                return "MiniDV DVM60";
            case CARD: return n.startsWith("CCTV") || p.cat == Preset.REKAM ? "Kartu SD rekaman" : "Kartu SD / CF";
            default: return "Modul eksperimen";
        }
    }

    /** Sisa kapasitas untuk OSD; kosong untuk media tanpa batas. */
    static String left(Preset p, int left) {
        if (p.group.equals("ANTIK")) return "";
        if (p.shape >= 0) return p.cap < 0 ? "" : p.shape >= 100 ? left + " FOTO" : left + (p.shape == 5 ? " SHEETS" : " EXP");
        switch (of(p)) {
            case FILM:
            case DISP: return left + " EXP";
            case INSTANT: return left + " SHEETS";
            case TAPE: return String.format(Locale.US, "%d MIN", (left + 59) / 60);
            default: return "";
        }
    }

    /** Warna benda dari data preset: ikut suhu, tint, dan saturasinya. */
    static int color(Preset p) {
        float[] hsv = {Math.abs(p.name.hashCode()) % 360, .62f, .86f};
        if (p.v[14] > .5f) hsv[1] = .05f;
        else if (p.v[3] > .03f) hsv[0] = 18 + Math.abs(p.name.hashCode()) % 30;
        else if (p.v[3] < -.02f) hsv[0] = 190 + Math.abs(p.name.hashCode()) % 40;
        return android.graphics.Color.HSVToColor(hsv);
    }
}
