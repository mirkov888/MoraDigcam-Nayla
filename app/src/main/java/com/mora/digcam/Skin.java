package com.mora.digcam;

/** Tampilan mengikuti jenis alat: bodi, warna tombol, label, dan tulisan di LCD. */
final class Skin {
    static final int NONE = 0, SLR = 1, RANGE = 2, MEDIUM = 3, CINE = 4, CAMCORDER = 5, VCR = 6,
            BROADCAST = 7, CCTV = 8, NIGHT = 9, HANDHELD = 10, INSTANT = 11, PISTOL = 12;

    final String brand, label, presets;
    final Theme theme; // null = tema pilihan pengguna
    final int texture, osd;
    final boolean darkKeys;

    private Skin(String brand, String label, Theme theme, int texture, int osd, boolean darkKeys, String presets) {
        this.brand = brand;
        this.label = label;
        this.theme = theme;
        this.texture = texture;
        this.osd = osd;
        this.darkKeys = darkKeys;
        this.presets = presets;
    }

    private static Theme t(String n, int top, int low, int brand, int small, int accent, int menu, int tab) {
        return new Theme(n, new int[]{top, low, Theme.mix(top, low, .4f), Theme.mix(low, 0xFF000000, .15f), brand, small},
                accent, menu, tab, Theme.mix(tab, 0xFF000000, .5f), 0xFF151515, 0xFF222222);
    }

    private static final Skin DIGICAM = new Skin("MORA", "DIGCAM  DC-3\n12 MEGA PIXELS", null, 0, NONE, false, "");

    private static final Skin[] ALL = {
        new Skin("MORA", "REFLEX  SLR\n35mm FILM",
            t("SLR", 0xFF34343A, 0xFF18181C, 0xFFE8E8EA, 0xFFB9BAC0, 0xFFC8362E, 0xF2141417, 0xFF8A231D), 1, SLR, false,
            "CANON AE-1|NIKON FM2|PENTAX K1000|FILM 200|GOLD 200|HIJAU 400|FILM 800|NEON 800|MONO"),
        new Skin("MORA", "COMPACT  35\nRANGEFINDER",
            t("RANGE", 0xFFD9D6CE, 0xFF8F8A80, 0xFF23221F, 0xFF46433D, 0xFFB52D25, 0xF21C1B18, 0xFF7A221C), 1, RANGE, false,
            "LEICA M6|CONTAX T2|MJU II|YASHICA T4|1998 CAM|YAN"),
        new Skin("MORA", "MEDIUM  6x6\nTWIN LENS",
            t("MEDIUM", 0xFF4A4038, 0xFF221C18, 0xFFF0E6D4, 0xFFCDBFA6, 0xFFC9A04A, 0xF21B1612, 0xFF7C5F22), 1, MEDIUM, false,
            "HASSELBLAD|ROLLEIFLEX|MAMIYA RB67"),
        new Skin("MORA", "TOY CAMERA\n120 PLASTIK",
            t("TOY", 0xFF2FB7B0, 0xFF12706C, 0xFFFFF6D8, 0xFFE8FFFD, 0xFFFF6B2C, 0xF20B2B2A, 0xFF148680), 2, NONE, false,
            "HOLGA 120|DIANA F+|LOMO|CROSS PROCESS|FISHEYE"),
        new Skin("MORA", "SEKALI PAKAI\n27 EXP FLASH",
            t("DISPOSABLE", 0xFFFFD23F, 0xFFE39B00, 0xFF12361F, 0xFF24502F, 0xFF14803C, 0xF20E2414, 0xFF14803C), 2, NONE, false,
            "DISPOSABLE|QUICKSNAP"),
        new Skin("MORA", "INSTANT\nFILM CAMERA",
            t("INSTANT", 0xFFF6F1E6, 0xFFDDD3C0, 0xFF2A2622, 0xFF5B5249, 0xFF2D8FD6, 0xF2231F1B, 0xFF2670A8), 5, INSTANT, false,
            "INSTANT|SX-70|POLAROID 600|INSTAX MINI"),
        new Skin("MORA", "KAMERA KAYU\nSEJAK 1890",
            t("ANTIQUE", 0xFF9A6536, 0xFF4E2D14, 0xFFF6E3B8, 0xFFE5CB96, 0xFFC8912F, 0xF2241408, 0xFF7A4A18), 3, MEDIUM, false,
            "PINHOLE|DAGUERREO|TINTYPE|CYANOTYPE|SEPIA 1920"),
        new Skin("MORA", "CINE  16 / 8mm\nFILM MOVIE",
            t("CINE", 0xFF5C5F5A, 0xFF2C2E2B, 0xFFF1EFE4, 0xFFCBC9BC, 0xFFD9A21B, 0xF2171816, 0xFF8A6710), 1, CINE, true,
            "SUPER 8|BOLEX H16|ARRIFLEX SR|BEAULIEU 4008|CANON 814|KODAK SUPER8|KRASNOGORSK K3"),
        new Skin("MORA", "HANDYCAM\nDIGITAL ZOOM",
            t("CAMCORDER", 0xFFAEB4BE, 0xFF5D636E, 0xFF101318, 0xFF242A33, 0xFF2F6BD8, 0xF2101724, 0xFF24519F), 0, CAMCORDER, false,
            "DV 98|HI8 CAM|HANDYCAM SR11|SX43 CCD|VX1000|VX2100|TRV TAPELESS|DVX100|PVX2170|TRV9|TRV107|TRV240E D8|CCD-TRV21E|PC330|FISHEYE CAM|NV-GS320|CCD SMEAR|CAMCORDER LCD|MINIDV TC BREAK"),
        new Skin("MORA", "VCR MOVIE\nVHS  HQ",
            t("VCR", 0xFF2E2F33, 0xFF0F1012, 0xFFF2F2F2, 0xFFE0453A, 0xFFE0352B, 0xF2101012, 0xFF9C231C), 0, CAMCORDER, true,
            "VHS|TAPE CAM|JVC VHS-C|PANASONIC M7|BETA 80|DIRTY HEAD|ANALOG HORROR"),
        new Skin("MORA", "BROADCAST\nON AIR",
            t("BROADCAST", 0xFF8C8A80, 0xFF55534B, 0xFF12120E, 0xFF22221C, 0xFFE06A10, 0xF21A1A16, 0xFF8F4610), 4, BROADCAST, false,
            "CANON XL1|BETACAM SP|IKEGAMI TUBE|ANAMORPHIC|SPLIT DIOPTER|LENSBABY"),
        new Skin("MORA", "CCTV  SYSTEM\nCHANNEL 01",
            t("CCTV", 0xFFE7E6DF, 0xFFB7B5AA, 0xFF23241F, 0xFF4A4C43, 0xFF2E8B57, 0xF2101512, 0xFF23633F), 4, CCTV, false,
            "CCTV CLEAN|CCTV FISHEYE|CCTV TUBE|CCTV PIGEON"),
        new Skin("MORA", "NIGHT SIGHT\nINFRARED",
            t("NIGHT", 0xFF4F5A3A, 0xFF252B1A, 0xFFDCE8B8, 0xFFB7C48E, 0xFF5FA832, 0xF20F1409, 0xFF3D6B22), 4, NIGHT, true,
            "NIGHT VISION|THERMAL|AEROCHROME"),
        new Skin("MORA BOY", "POCKET CAMERA\nDOT MATRIX",
            t("HANDHELD", 0xFFC9C6BD, 0xFF98958C, 0xFF2D2A7A, 0xFF4C4894, 0xFFA8246B, 0xF20F2A12, 0xFF2F5E2A), 2, HANDHELD, false,
            "PIXEL|PXL2000|ASCII CAMERA|MAVICA"),
        new Skin("MORA", "GLITCH LAB\nSIGNAL BENDER",
            t("LAB", 0xFF3B2466, 0xFF120B24, 0xFF6DFFE0, 0xFFFF7AD9, 0xFFE0349B, 0xF2120A20, 0xFF6B2AA8), 2, BROADCAST, true,
            "CIRCUIT BENT|CIRCUIT 1|CIRCUIT 2|CIRCUIT 3|CIRCUIT 4|CIRCUIT 5|CIRCUIT A400|AUDIO BEND|TOY BENT|SMX-F300 BENT|COOLPIX 3100 BENT|SYNC MELT|DATAMOSH|PIXEL SORT|KALEIDOSCOPE|RISOGRAPH"),
        new Skin("MORA", "PISTOL GRIP\nSURVEILLANCE",
            t("PISTOL", 0xFF2A2C30, 0xFF0D0E10, 0xFFE8E8E8, 0xFFFF4A3D, 0xFFD8231A, 0xF20E0E10, 0xFF8E140F), 6, PISTOL, true,
            "PISTOL RIG"),
        new Skin("MORA", "CRT RESCAN\nOPEN CHASSIS",
            t("CRT", 0xFF7A3FB0, 0xFF3A1560, 0xFFFFF0FF, 0xFFE2BFFF, 0xFF35D0A0, 0xF21C0C2E, 0xFF6A2AA0), 4, NONE, true,
            "HVX202 ZOMBIE TV"),
        new Skin("MORA", "USB CAPTURE\nAV MONITOR",
            t("CAPTURE", 0xFF2E333B, 0xFF1A1D22, 0xFFE6E8EC, 0xFF9AA3AF, 0xFF2E8CE6, 0xF2121519, 0xFF1F5E9A), 0, NONE, true,
            "EASYCAP CHAIN"),
    };

    private static Skin phone(String brand, String label, int top, int low, int ink, int accent) {
        return new Skin(brand, label, t(brand, top, low, ink, ink, accent, 0xF2101216, Theme.mix(accent, 0xFF000000, .35f)), 0, NONE, false, "");
    }

    private static final Skin SYMBIAN = phone("NOKIA", "SYMBIAN\nKEYPAD CAMERA", 0xFFD5DBE6, 0xFF8793A8, 0xFF10224A, 0xFF1D4FB0),
            CYBERSHOT = phone("SONY ERICSSON", "CYBER-SHOT\nXENON FLASH", 0xFF3A3C42, 0xFF141518, 0xFFF1F2F4, 0xFFE0661A),
            IOS = phone("IPHONE", "iOS KLASIK\nCAMERA", 0xFFE4E5E9, 0xFFA9ADB5, 0xFF24262B, 0xFF2F6FD8),
            ANDROID = phone("ANDROID", "SMARTPHONE\nCAMERA", 0xFF2D333B, 0xFF101318, 0xFFE8EEF2, 0xFF33B5E5),
            LAWAS = phone("HP LAWAS", "CAMERA PHONE\nERA 2000", 0xFFC8CCC4, 0xFF7E847A, 0xFF1E2420, 0xFF3D7A44);

    /** Bodi custom VX pilihan pengguna: 1..4. */
    static final String[] VX_NAMES = {"STANDAR", "PUTIH DURI", "ES KRIM", "TERONG UNGU", "STIKER SKATE"};
    private static final Skin[] VX = {
        new Skin("MORA", "VX CUSTOM\nSPIKE WHITE",
            t("SPIKE", 0xFFFAFAF7, 0xFFD4D5D0, 0xFF16161A, 0xFF3C3D42, 0xFF2B2D31, 0xF2141416, 0xFF44464D), 7, CAMCORDER, false, ""),
        new Skin("MORA", "VX CUSTOM\nICE CREAM",
            t("ICE", 0xFFFFB6D2, 0xFF8FE3E8, 0xFF7A1D55, 0xFF1F5F66, 0xFFFF4F94, 0xF2301826, 0xFFC03A78), 2, CAMCORDER, false, ""),
        new Skin("MORA", "VX CUSTOM\nEGGPLANT",
            t("EGGPLANT", 0xFF5B2A72, 0xFF2A0F3A, 0xFFEBD9FF, 0xFFC9A8E6, 0xFF8BC34A, 0xF21A0A24, 0xFF5C2A78), 2, CAMCORDER, true, ""),
        new Skin("MORA", "MINIDV\nSKATE CREW",
            t("STICKER", 0xFF35373D, 0xFF17181C, 0xFFFFE45C, 0xFFE8E8E8, 0xFFFF5A2D, 0xF2121215, 0xFFB53C1C), 8, CAMCORDER, true, ""),
    };

    static Skin vx(int i) { return VX[i - 1]; }

    static Skin of(String preset) {
        Preset found = Preset.ALL[Preset.index(preset, 0)];
        if (found.shape >= 100) {
            if (found.brand.equals("NOKIA")) return found.shape >= 105 ? ANDROID : SYMBIAN;
            if (found.brand.equals("SONY ERICSSON")) return CYBERSHOT;
            if (found.brand.equals("APPLE")) return IOS;
            return found.brand.equals("SHARP") ? LAWAS : ANDROID;
        }
        if (found.shape >= 9 && found.shape <= 12) {
            boolean dji = found.brand.equalsIgnoreCase("DJI");
            String label = found.shape == 12 ? "MAX 360\n5.6K REFRAME"
                    : found.shape == 11 ? "MAVIC DRONE\nGIMBAL UDARA"
                    : found.shape == 10 ? (found.name.contains("MOBILE") ? "OSMO MOBILE\nGIMBAL HP" : "OSMO POCKET\nGIMBAL 3-AXIS")
                    : dji ? "OSMO ACTION\nROCKSTEADY" : "HERO ACTION\nHYPERSMOOTH";
            return new Skin(dji ? "DJI" : "GoPro", label,
                    t(dji ? "DJI" : "GOPRO", 0xFF2A2D33, 0xFF14161A, 0xFFF4F6F8, dji ? 0xFF7DD3FC : 0xFF93C5FD,
                            dji ? 0xFF0EA5E9 : 0xFF2563EB, 0xF210141A, dji ? 0xFF0369A1 : 0xFF1D4ED8),
                    0, CAMCORDER, true, "");
        }
        if (found.shape >= 0) {
            final String[] like = {"LEICA M6", "CANON AE-1", null, "CANON 814", "DV 98", "INSTAX MINI", null, "CANON XL1", "HASSELBLAD"};
            return like[found.shape] == null ? DIGICAM : of(like[found.shape]);
        }
        String key = "|" + preset + "|";
        for (Skin s : ALL) if (("|" + s.presets + "|").contains(key)) return s;
        // preset tambahan ikut bodi kelompoknya
        String like = null;
        String group = Preset.ALL[Preset.index(preset, 0)].group;
        if (group.equals("FILM STOK")) like = "FILM 200";
        else if (group.equals("ANTIK")) like = "TINTYPE";
        else if (group.equals("LENSA")) like = "LENSBABY";
        else if (group.equals("SAINS")) like = "THERMAL";
        else if (group.equals("CETAK")) like = "RISOGRAPH";
        else if (group.equals("TOY")) like = "HOLGA 120";
        else if (group.equals("VIDEO")) like = "DV 98";
        else if (group.equals("SINEMA")) like = "SUPER 8";
        return like == null ? DIGICAM : of(like);
    }

    static Skin plain() { return DIGICAM; }
}
