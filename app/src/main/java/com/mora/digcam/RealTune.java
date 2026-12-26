package com.mora.digcam;

import java.util.List;
import java.util.Locale;

/**
 * Tuning realistis tes31 untuk semua preset.
 * Parameter lama tidak ditimpa total: nilai digeser ke rentang keluarga alatnya,
 * lalu diberi variasi kecil deterministik per model. Hi8 dan NATURAL tidak disentuh.
 */
final class RealTune {
    private RealTune() {}

    static void apply(List<Preset> all) {
        for (Preset p : all) tune(p);
    }

    private static void tune(Preset p) {
        String n = p.name.toUpperCase(Locale.US);
        if (n.equals("HI8 CAM") || p.lofi == 18) {
            p.realFamily = "Hi8 dipertahankan";
            p.realNote = "visual persis tes30";
            return;
        }
        if (n.equals("NATURAL")) {
            p.realFamily = "Natural";
            p.realNote = "acuan tanpa olahan";
            return;
        }

        String family = family(p, n);
        p.realFamily = family;

        // Target keluarga: kontras, saturasi, grain, vignette, bloom, tajam, lembut, scan.
        float[] t = target(family);
        float k = family.equals("Efek khusus") || family.equals("Sains/sensor")
                || family.equals("Cetak/mesin") || family.equals("Proses antik") ? .22f : .42f;
        mix(p.v, 0, t[0], k);
        if (p.v[14] < .5f) mix(p.v, 1, t[1], k);
        mix(p.v, 6, t[2], k);
        mix(p.v, 7, t[3], k * .75f);
        mix(p.v, 9, t[4], k);
        mix(p.v, 10, t[5], k);
        mix(p.v, 11, t[6], k);
        mix(p.v, 12, t[7], k);

        brand(p, n);
        model(p, n, family);
        era(p, n, family);
        variation(p, n, family);
        clamp(p, n);
        p.realNote = note(p, family);
    }

    private static String family(Preset p, String n) {
        if (p.shape == 12) return "Kamera 360";
        if (p.shape == 11) return "Drone DJI";
        if (p.shape == 10) return "Gimbal DJI";
        if (p.shape == 9) return p.brand.equalsIgnoreCase("DJI") ? "Action cam DJI" : "Action cam GoPro";
        if (p.tabHint == 4) return "HP lawas";
        if (has(n, "CCTV", "DOORBELL", "BODYCAM", "TRAIL CAM", "WEATHER CAM")) return "CCTV";
        if (has(n, "VX1000", "VX2100", "PVX2170", "DVX100", "NV-GS320", "PC330", "TRV9",
                "DCR-TRV900", "MINIDV", "DV 98", "DIGITAL8", "TRV240")) return "MiniDV/Handycam";
        if (has(n, "HANDYCAM SR11", "SX43", "MICROMV", "FLIP MINO", "BLOGGIE", "XACTI", "ZI8"))
            return "Camcorder digital awal";
        if (has(n, "VHS", "VIDEO8", "TRV107", "CCD-TRV21", "BETAMAX", "UMATIC", "BETA 80",
                "PANASONIC M7", "TAPE CAM", "ANALOG HORROR", "DIRTY HEAD", "HEAD CLOG"))
            return "Tape analog";
        if (has(n, "BETACAM", "ENG NEWS", "IKEGAMI", "PLUMBICON", "VIDICON", "SATICON"))
            return "Broadcast analog";
        if (p.brand.length() > 0) return "Kamera merek";
        if (p.group.equals("FILM STOK")) return "Film stok";
        if (p.group.equals("ANTIK")) return "Proses antik";
        if (p.group.equals("LENSA")) return "Lensa/optik";
        if (p.group.equals("SAINS")) return "Sains/sensor";
        if (p.group.equals("CETAK")) return "Cetak/mesin";
        if (p.group.equals("TOY")) return "Toy/digicam awal";
        if (p.group.equals("VIDEO")) return "Video/broadcast";
        if (p.group.equals("SINEMA")) return "Genre sinema";
        if (p.cat == Preset.FILM) return "Kamera film";
        if (p.cat == Preset.TAPE) return "Tape/camcorder";
        if (p.cat == Preset.REKAM) return "Rekam analog/eksperimen";
        if (p.cat == Preset.KHUSUS || p.cat == Preset.FX) return "Efek khusus";
        return "Digicam CCD/CMOS";
    }

    private static float[] target(String f) {
        // c, s, grain, vignette, bloom, sharp, soft, scan
        if (f.equals("Action cam GoPro")) return a(1.07f, 1.14f, .012f, .17f, .06f, .92f, .015f, 0);
        if (f.equals("Action cam DJI")) return a(1.04f, 1.06f, .010f, .16f, .055f, .90f, .015f, 0);
        if (f.equals("Gimbal DJI")) return a(1.03f, 1.05f, .010f, .11f, .06f, .84f, .02f, 0);
        if (f.equals("Drone DJI")) return a(1.02f, 1.05f, .006f, .085f, .04f, .92f, .01f, 0);
        if (f.equals("Kamera 360")) return a(1.06f, 1.16f, .016f, .26f, .07f, .82f, .02f, 0);
        if (f.equals("HP lawas")) return a(1.08f, 1.02f, .07f, .28f, .16f, .55f, .12f, 0);
        if (f.equals("CCTV")) return a(1.04f, .68f, .11f, .28f, .28f, .18f, .34f, .34f);
        if (f.equals("MiniDV/Handycam")) return a(1.06f, 1.08f, .045f, .13f, .16f, .48f, .10f, .16f);
        if (f.equals("Camcorder digital awal")) return a(1.03f, 1.04f, .05f, .14f, .20f, .34f, .24f, .05f);
        if (f.equals("Tape analog")) return a(.98f, 1.10f, .13f, .24f, .24f, .05f, .46f, .58f);
        if (f.equals("Broadcast analog")) return a(1.06f, 1.02f, .06f, .16f, .30f, .34f, .22f, .22f);
        if (f.equals("Kamera merek")) return a(1.08f, 1.04f, .045f, .20f, .12f, .55f, .06f, 0);
        if (f.equals("Film stok")) return a(1.07f, 1.02f, .10f, .22f, .14f, .18f, .10f, 0);
        if (f.equals("Kamera film")) return a(1.08f, 1.02f, .09f, .28f, .14f, .30f, .10f, 0);
        if (f.equals("Proses antik")) return a(1.04f, .82f, .08f, .30f, .16f, .18f, .20f, 0);
        if (f.equals("Lensa/optik")) return a(1.06f, 1.08f, .05f, .30f, .30f, .30f, .16f, 0);
        if (f.equals("Sains/sensor")) return a(1.14f, 1.02f, .09f, .30f, .34f, .35f, .18f, .08f);
        if (f.equals("Cetak/mesin")) return a(1.12f, .95f, .07f, .12f, .12f, .45f, .08f, .08f);
        if (f.equals("Toy/digicam awal")) return a(1.10f, 1.08f, .10f, .32f, .24f, .45f, .18f, .04f);
        if (f.equals("Video/broadcast")) return a(1.04f, .98f, .09f, .22f, .24f, .28f, .28f, .28f);
        if (f.equals("Genre sinema")) return a(1.12f, 1.02f, .10f, .34f, .20f, .22f, .14f, 0);
        if (f.equals("Tape/camcorder")) return a(1.04f, 1.06f, .08f, .20f, .20f, .30f, .24f, .30f);
        if (f.equals("Rekam analog/eksperimen")) return a(1.08f, 1.12f, .08f, .16f, .20f, .30f, .16f, .20f);
        if (f.equals("Efek khusus")) return a(1.10f, 1.10f, .05f, .18f, .20f, .25f, .12f, .05f);
        return a(1.08f, 1.10f, .065f, .18f, .22f, .52f, .08f, 0);
    }

    private static void brand(Preset p, String n) {
        String b = p.brand.toUpperCase(Locale.US);
        if (b.equals("FUJIFILM") || has(n, "FUJI", "FINEPIX", "GFX", "INSTAX")) {
            p.v[3] -= .008f; p.v[4] -= .012f; // hijau Fuji kalem
            add(p.e, 2, -.006f); add(p.e, 3, .010f); add(p.e, 6, .006f);
        } else if (b.equals("LEICA") || n.startsWith("LEICA")) {
            p.v[0] += .025f; p.v[10] += .08f; p.v[9] *= .72f;
            add(p.e, 5, .008f); add(p.e, 7, -.006f);
        } else if (b.equals("CANON") || has(n, "CANON", "POWERSHOT", "IXUS")) {
            p.v[3] += .018f; p.v[4] += .008f; // kulit Canon hangat
            add(p.e, 5, .012f); add(p.e, 6, .004f); add(p.e, 7, -.010f);
            p.e[21] = Math.max(p.e[21], .12f);
        } else if (b.equals("SONY") || has(n, "SONY", "VX1000", "VX2100", "HANDYCAM", "TRV", "MAVICA")) {
            p.v[3] -= .014f; p.v[10] += .07f; // Sony lebih dingin dan tegas
            add(p.e, 4, .010f); add(p.e, 7, .006f);
        } else if (b.equals("NIKON") || has(n, "NIKON", "COOLPIX")) {
            p.v[0] += .018f; p.v[10] += .06f; p.v[3] -= .006f;
        } else if (b.equals("PANASONIC") || has(n, "PANASONIC", "LUMIX", "DVX100", "NV-GS320")) {
            p.v[4] -= .010f; p.v[10] += .04f; // hijau Panasonic
            add(p.e, 3, .010f);
        } else if (b.equals("OLYMPUS") || has(n, "OLYMPUS", "MJU")) {
            p.v[1] += .025f; p.v[3] += .008f;
        } else if (b.equals("RICOH") || n.startsWith("RICOH")) {
            p.v[0] += .04f; p.v[7] += .05f; p.v[10] += .08f;
        } else if (b.equals("SIGMA") || n.startsWith("SIGMA")) {
            p.v[10] += .22f; p.v[4] -= .018f; p.e[8] += .025f;
        } else if (b.equals("GOPRO") || n.startsWith("GOPRO")) {
            p.v[3] -= .008f; p.v[1] += .018f; p.v[10] += .05f; // langit/biru GoPro tegas
            add(p.e, 4, .010f); add(p.e, 7, .006f);
        } else if (b.equals("DJI") || n.startsWith("DJI")) {
            p.v[3] -= .003f; p.v[4] -= .004f; p.v[10] += .04f; // DJI natural, hijau kalem
            add(p.e, 3, .006f); add(p.e, 7, .004f);
        } else if (b.equals("KODAK") || n.startsWith("KODAK")) {
            p.v[3] += .022f; p.v[1] += .025f;
            add(p.e, 5, .014f); add(p.e, 6, .006f); add(p.e, 7, -.012f);
        }
    }

    private static void model(Preset p, String n, String family) {
        // Film stok terkenal: bedakan ISO, slide, B&W, tungsten, halation.
        if (has(n, "PORTRA")) { p.v[0] = mixv(p.v[0], .97f, .55f); p.v[1] = mixv(p.v[1], .94f, .5f); p.e[21] = Math.max(p.e[21], .28f); }
        if (has(n, "EKTAR")) { p.v[1] = mixv(p.v[1], 1.24f, .5f); p.v[6] = mixv(p.v[6], .035f, .6f); }
        if (has(n, "VELVIA")) { p.v[0] = mixv(p.v[0], 1.20f, .5f); p.v[1] = mixv(p.v[1], 1.38f, .5f); p.v[6] = mixv(p.v[6], .025f, .6f); }
        if (has(n, "PROVIA")) { p.v[3] -= .018f; p.v[1] = mixv(p.v[1], 1.10f, .45f); }
        if (has(n, "CINESTILL 800T", "NEON 800")) { p.v[3] -= .035f; p.e[15] = Math.max(p.e[15], .82f); p.v[6] = Math.max(p.v[6], .13f); }
        if (has(n, "GOLD 200", "ULTRAMAX", "COLORPLUS")) { p.v[3] += .025f; p.v[1] = mixv(p.v[1], 1.10f, .45f); }
        if (has(n, "TRI-X")) { p.v[14] = 1; p.v[0] = mixv(p.v[0], 1.26f, .5f); p.v[6] = mixv(p.v[6], .18f, .55f); }
        if (has(n, "HP5")) { p.v[14] = 1; p.v[0] = mixv(p.v[0], 1.10f, .5f); p.v[6] = mixv(p.v[6], .14f, .55f); }
        if (has(n, "T-MAX", "ACROS")) { p.v[14] = 1; p.v[6] = mixv(p.v[6], .04f, .65f); p.v[10] = Math.max(p.v[10], .45f); }
        if (has(n, "DELTA 3200", "3200")) { p.v[6] = Math.max(p.v[6], .28f); p.v[5] = Math.max(p.v[5], .04f); }
        if (has(n, "KODACHROME")) { p.v[1] = mixv(p.v[1], 1.12f, .45f); p.v[6] = mixv(p.v[6], .06f, .5f); p.v[3] += .012f; }

        // Handycam / camcorder: MiniDV bersih, Video8/VHS chroma bocor, SR11 AVCHD lembut.
        if (has(n, "VX1000")) { p.v[1] = mixv(p.v[1], 1.14f, .45f); p.v[10] = Math.max(p.v[10], .42f); p.e[10] = Math.max(p.e[10], .18f); }
        if (has(n, "VX2100", "PVX2170")) { p.v[2] += .018f; p.v[6] = mixv(p.v[6], .03f, .6f); p.v[10] = Math.max(p.v[10], .46f); }
        if (has(n, "DVX100")) { p.v[1] = mixv(p.v[1], .96f, .5f); p.v[0] = mixv(p.v[0], 1.10f, .45f); p.e[0] = Math.max(p.e[0], .34f); }
        if (has(n, "DCR-TRV900", "TRV9")) { p.v[10] = Math.max(p.v[10], .55f); p.v[12] = mixv(p.v[12], .22f, .5f); p.e[8] = mixv(p.e[8], .06f, .5f); }
        if (has(n, "HANDYCAM SR11")) { p.v[1] = mixv(p.v[1], .86f, .5f); p.v[11] = mixv(p.v[11], .38f, .5f); p.v[12] = 0; p.e[14] = 0; }
        if (has(n, "SX43")) { p.e[10] = Math.max(p.e[10], .48f); p.v[9] = Math.max(p.v[9], .30f); }
        if (has(n, "VIDEO8", "TRV107", "CCD-TRV21")) {
            p.v[11] = Math.max(p.v[11], .42f); p.v[12] = Math.max(p.v[12], .42f);
            p.e[14] = Math.max(p.e[14], .62f); p.e[8] = Math.max(p.e[8], .10f);
        }
        if (has(n, "VHS")) {
            p.v[11] = Math.max(p.v[11], .48f); p.v[12] = Math.max(p.v[12], .58f);
            p.e[14] = Math.max(p.e[14], .78f); p.e[8] = Math.max(p.e[8], .12f);
            p.v[8] = Math.max(p.v[8], .006f);
        }
        if (has(n, "BETACAM SP", "DIGI BETACAM")) {
            p.v[11] = mixv(p.v[11], .12f, .55f); p.v[12] = mixv(p.v[12], .14f, .55f);
            p.e[14] = mixv(p.e[14], .22f, .55f); p.v[10] = Math.max(p.v[10], .42f);
        }
        if (has(n, "DV 98", "MICROMV", "NV-GS320", "PC330")) {
            p.v[12] = mixv(p.v[12], .18f, .5f); p.e[14] = mixv(p.e[14], .28f, .5f);
            p.e[8] = mixv(p.e[8], .06f, .5f); p.v[10] = Math.max(p.v[10], .40f);
        }

        // CCTV nyata: warna pudar, hitam terangkat, noise, interlace, IR mono.
        if (family.equals("CCTV")) {
            p.v[5] = Math.max(p.v[5], .045f); p.e[8] = Math.max(p.e[8], .07f);
            if (has(n, "FISHEYE", "PIGEON", "TUBE")) p.v[1] = mixv(p.v[1], .62f, .5f);
            if (has(n, "TRAIL", "NIGHT")) { p.v[14] = Math.max(p.v[14], .65f); p.e[12] = Math.max(p.e[12], .65f); }
        }

        // Kamera merek terkenal.
        if (has(n, "X100V")) { p.v[1] = mixv(p.v[1], .90f, .45f); p.v[6] = Math.max(p.v[6], .075f); }
        if (has(n, "X-PRO3")) { p.v[1] = mixv(p.v[1], .70f, .5f); p.v[5] = Math.max(p.v[5], .08f); }
        if (has(n, "FINEPIX F31")) { p.v[2] += .025f; p.e[8] = mixv(p.e[8], .07f, .5f); }
        if (has(n, "S5 PRO")) { p.v[0] = mixv(p.v[0], .92f, .55f); p.e[0] = Math.max(p.e[0], .38f); }
        if (has(n, "LEICA M9")) { p.v[4] += .018f; add(p.e, 5, .018f); p.v[10] = Math.max(p.v[10], .72f); }
        if (has(n, "LEICA Q2", "RICOH GR")) { p.v[7] = Math.max(p.v[7], .30f); p.e[11] = Math.max(p.e[11], .05f); }
        if (has(n, "EOS 5D")) { p.e[21] = Math.max(p.e[21], .22f); p.v[6] = mixv(p.v[6], .06f, .5f); }
        if (has(n, "G7 X", "G100", "MI 4")) p.e[21] = Math.max(p.e[21], .62f);
        if (has(n, "RX100", "A7S", "ZF", "GFX")) { p.v[6] = mixv(p.v[6], .018f, .65f); p.v[10] = Math.max(p.v[10], .62f); }
        if (has(n, "D700")) { p.v[3] += .02f; p.e[8] = Math.max(p.e[8], .09f); }
        if (has(n, "COOLPIX 950", "DC210", "QUICKTAKE", "QV10")) {
            if (p.e[16] == 0) p.e[16] = 640;
            p.e[8] = Math.max(p.e[8], .14f); p.v[10] = Math.max(p.v[10], .62f);
        }
        if (has(n, "PEN F", "GR III")) { p.v[14] = 1; p.v[0] = Math.max(p.v[0], 1.36f); }

        // Action/gimbal/drone: generasi lama lebih kasar, model log/HLG lebih lembut.
        if (has(n, "HERO 4", "HERO 5")) { p.v[6] = Math.max(p.v[6], .026f); p.v[1] = mixv(p.v[1], 1.20f, .45f); }
        if (has(n, "HERO 11", "HERO 12", "HERO 13")) { p.v[6] = mixv(p.v[6], .008f, .6f); p.v[10] = Math.max(p.v[10], .94f); }
        if (has(n, "ACTION 4", "ACTION 5", "POCKET 3", "MAVIC")) {
            p.v[0] = mixv(p.v[0], 1.00f, .5f); p.v[1] = mixv(p.v[1], 1.02f, .5f);
            p.v[5] = Math.max(p.v[5], .035f); // D-Log M/HLG: bayangan terangkat
        }
        if (has(n, "MAX 360")) { p.e[17] = Math.max(p.e[17], .32f); p.v[7] = Math.max(p.v[7], .26f); }
    }

    private static void era(Preset p, String n, String family) {
        int year = year(p.year);
        if (family.equals("HP lawas")) {
            if (year > 0 && year <= 2003) {
                if (p.e[16] == 0 || p.e[16] > 360) p.e[16] = 320;
                p.e[8] = Math.max(p.e[8], .18f); p.v[10] = mixv(p.v[10], .30f, .5f);
                p.v[7] = Math.max(p.v[7], .38f);
            } else if (year > 0 && year <= 2007) {
                if (p.e[16] == 0) p.e[16] = 720;
                p.e[8] = Math.max(p.e[8], .11f); p.v[10] = Math.max(p.v[10], .55f);
            } else if (year > 0 && year <= 2011) {
                p.e[8] = Math.max(p.e[8], .07f); p.v[10] = Math.max(p.v[10], .68f);
            } else if (year >= 2012) {
                p.v[6] = mixv(p.v[6], .025f, .55f); p.v[10] = Math.max(p.v[10], .72f);
                p.v[5] = Math.max(p.v[5], .025f); // HDR/computational lifted shadows
            }
            if (has(n, "K800I", "N82", "PIXON12")) p.e[12] = Math.max(p.e[12], .82f);
            if (has(n, "808 PUREVIEW", "LUMIA 1020")) p.v[10] = Math.max(p.v[10], .82f);
            if (has(n, "XPERIA Z1", "LUMIA 1020")) p.v[11] = Math.max(p.v[11], .20f);
            if (has(n, "PIXEL 1")) { p.v[5] = Math.max(p.v[5], .055f); p.v[3] -= .018f; }
            if (has(n, "IPHONE 4")) { p.v[0] = Math.max(p.v[0], 1.16f); p.e[9] = Math.max(p.e[9], .35f); }
            return;
        }
        if (year > 0 && year < 1970 && (family.contains("film") || family.contains("Film"))) {
            p.v[6] += .025f; p.v[7] += .05f; p.v[8] = Math.max(p.v[8], .0012f);
        } else if (year >= 2018 && family.equals("Kamera merek")) {
            p.v[6] = mixv(p.v[6], .022f, .5f); p.v[10] = Math.max(p.v[10], .58f);
        }
        if (family.equals("Film stok")) {
            int iso = iso(n);
            if (iso > 0 && iso <= 100) p.v[6] = mixv(p.v[6], .04f, .6f);
            else if (iso >= 400 && iso < 800) p.v[6] = Math.max(p.v[6], .11f);
            else if (iso >= 800) p.v[6] = Math.max(p.v[6], .17f);
        }
    }

    private static void variation(Preset p, String n, String family) {
        int h = n.hashCode();
        float a = ((h & 255) / 255f - .5f);
        float b = (((h >> 8) & 255) / 255f - .5f);
        float c = (((h >> 16) & 255) / 255f - .5f);
        float scale = family.equals("Efek khusus") || family.equals("Sains/sensor") ? .45f : 1f;
        p.v[0] += a * .018f * scale;
        if (p.v[14] < .5f) p.v[1] += b * .022f * scale;
        p.v[3] += c * .010f * scale;
        p.v[4] += a * .008f * scale;
        p.v[6] += Math.abs(b) * .012f * scale;
        p.v[7] += Math.abs(c) * .025f * scale;
    }

    private static void clamp(Preset p, String n) {
        float maxContrast = has(n, "MICROFILM", "FILM NOIR", "GR III", "PEN F") ? 1.72f : 1.48f;
        p.v[0] = clamp(p.v[0], .80f, maxContrast);
        p.v[1] = clamp(p.v[1], 0, 1.58f);
        p.v[2] = clamp(p.v[2], -.09f, .10f);
        p.v[3] = clamp(p.v[3], -.14f, .16f);
        p.v[4] = clamp(p.v[4], -.14f, .16f);
        p.v[5] = clamp(p.v[5], 0, .20f);
        p.v[6] = clamp(p.v[6], 0, has(n, "DELTA 3200") ? .36f : .32f);
        p.v[7] = clamp(p.v[7], 0, .82f);
        p.v[8] = clamp(p.v[8], 0, .014f);
        p.v[9] = clamp(p.v[9], 0, .92f);
        p.v[10] = clamp(p.v[10], 0, 1.75f);
        p.v[11] = clamp(p.v[11], 0, .62f);
        p.v[12] = clamp(p.v[12], 0, 1);
        p.v[13] = clamp(p.v[13], 0, 1);
        p.v[14] = clamp(p.v[14], 0, 1);
        p.e[0] = clamp(p.e[0], 0, .65f);
        p.e[1] = clamp(p.e[1], .88f, 1.20f);
        for (int i = 2; i <= 7; i++) p.e[i] = clamp(p.e[i], -.07f, .09f);
        p.e[8] = clamp(p.e[8], 0, .42f);
        p.e[9] = clamp(p.e[9], 0, 1.7f);
        p.e[10] = clamp(p.e[10], 0, 1);
        p.e[11] = clamp(p.e[11], -.15f, .65f);
        for (int i = 12; i < p.e.length; i++) {
            if (i == 16) continue; // pixel count
            p.e[i] = clamp(p.e[i], 0, 1);
        }
    }

    private static String note(Preset p, String family) {
        if (family.equals("HP lawas")) return "resolusi/chroma/sharpening era HP";
        if (family.equals("MiniDV/Handycam")) return "MiniDV bersih, CCD smear ringan";
        if (family.equals("Tape analog")) return "chroma bleed, scanline, soft tape";
        if (family.equals("CCTV")) return "pudar, noise, interlace";
        if (family.equals("Film stok")) return "grain ISO, kurva film, halation selektif";
        if (family.equals("Action cam GoPro")) return "wide fisheye, warna GoPro, HyperSmooth";
        if (family.equals("Action cam DJI")) return "wide fisheye, RockSteady, D-Log M/HLG";
        if (family.equals("Gimbal DJI")) return "gimbal 3-axis, D-Log M/HLG Pocket 3";
        if (family.equals("Drone DJI")) return "gimbal udara, D-Log/D-Log M/HLG";
        if (family.equals("Kamera 360")) return "fisheye 360, Max HyperSmooth";
        if (family.equals("Kamera merek")) return "karakter merek/model";
        if (family.equals("Kamera film")) return "grain dan lensa film";
        return "rentang realistis keluarga alat";
    }

    private static float[] a(float... x) { return x; }
    private static boolean has(String n, String... keys) {
        for (String k : keys) if (n.contains(k)) return true;
        return false;
    }
    private static void mix(float[] x, int i, float target, float k) { x[i] = mixv(x[i], target, k); }
    private static float mixv(float x, float target, float k) { return x + (target - x) * k; }
    private static void add(float[] x, int i, float d) { x[i] += d; }
    private static float clamp(float x, float lo, float hi) { return Math.max(lo, Math.min(hi, x)); }
    private static int year(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; }
    }
    private static int iso(String n) {
        int best = 0;
        for (String part : n.split("[^0-9]+")) {
            if (part.length() == 0) continue;
            try {
                int x = Integer.parseInt(part);
                if (x == 50 || x == 64 || x == 100 || x == 160 || x == 200 || x == 400 || x == 800 || x == 3200)
                    best = Math.max(best, x);
            } catch (Exception ignored) {}
        }
        return best;
    }
}
