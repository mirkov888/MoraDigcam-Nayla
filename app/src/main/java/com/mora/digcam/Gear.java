package com.mora.digcam;

import java.util.ArrayList;
import java.util.Locale;

/** Data alat (capture, kabel, lensa, flash, kartu, baterai, media, audio, support, monitor) dan aturan rig. Tanpa kelas Android. */
final class Gear {
    // ---------------------------------------------------------------- konektor
    static final int RCA = 1, SVIDEO = 2, COMP = 4, FW = 8, BNC = 16, HDMI = 32, LINK = 64, FLOPPY = 128;

    /** Kabel: nama|bit colok di alat/kamera (0 = tidak bisa membawa gambar kamera tape)|noise tambahan. */
    static final String[] CABLES = {"RCA composite (kuning)|1|.05", "S-Video 4 pin|2|0", "Component merah-hijau-biru|4|0",
            "FireWire 4 pin|8|0", "FireWire 6 pin|8|0", "FireWire 800 9 pin|8|0", "BNC coax 75 ohm|16|0", "HDMI|32|0",
            "Mini HDMI|32|0", "Micro HDMI|32|0", "USB-A|0|0", "USB-C|0|0", "USB OTG|0|0", "AV 3,5 mm TRRS|1|.08",
            "DIN video|2|.04", "SCART|1|.06", "RF coaxial antena|1|.3", "Link cable Game Boy|64|0", "Ribbon floppy Mavica|128|0"};

    static final String[] STYLES = {"Braided pelangi", "Coiled spiral oranye", "Transparan tembaga", "Glow biru", "Glow oranye",
            "Pastel pink", "Pastel mint", "Pastel lilac", "Hitam studio", "Kuning EasyCAP", "Merah Ferrari", "Biru elektrik",
            "Hijau neon", "Ungu transparan 2000an", "Kabel kusut", "Rapi velcro"};
    static final int[] STYLE_COLORS = {0xFFFF4F8B, 0xFFFF7A1E, 0xFFC9784A, 0xFF2DB8FF, 0xFFFFA01E, 0xFFF7A8C8, 0xFFA8E6C8,
            0xFFCBB6F0, 0xFF26282C, 0xFFF2C81E, 0xFFD8121C, 0xFF1E62FF, 0xFF5BFF3C, 0xFF9C6BD8, 0xFF5C5F66, 0xFF303236};

    // ---------------------------------------------------------------- alat capture
    static final class Device {
        final String name, note;
        /** 0 USB capture, 1 FireWire, 2 Mini DVR (butuh microSD), 3 khusus. */
        final int type, ports, latency, color;
        final float noise, bleed, sat, warm, soft, drop, hum;

        Device(int type, String name, int ports, int latency, int color, String sig, String note) {
            this.type = type; this.name = name; this.ports = ports; this.latency = latency; this.color = color; this.note = note;
            String[] f = sig.split(" ");
            noise = Float.parseFloat(f[0]); bleed = Float.parseFloat(f[1]); sat = Float.parseFloat(f[2]); warm = Float.parseFloat(f[3]);
            soft = Float.parseFloat(f[4]); drop = Float.parseFloat(f[5]); hum = Float.parseFloat(f[6]);
        }
    }

    static final Device[] DEVICES = {
        // noise bleed saturasi hangat lembut drop hum
        d(0, "EasyCAP USB generik kuning", RCA | SVIDEO, 180, 0xFFF2C81E, ".22 .8 1.15 .03 .35 .03 .1", "clone murah, warna bocor"),
        d(0, "EzCAP 116", RCA | SVIDEO, 120, 0xFF26282C, ".11 .35 1 0 .2 .01 0", "lebih stabil"),
        d(0, "EzCAP 159", RCA | SVIDEO | HDMI, 100, 0xFF3A3D45, ".07 .2 1 0 .12 0 0", "HDMI + AV"),
        d(0, "EzCAP 284 upscaler", RCA, 260, 0xFF45484F, ".05 .25 1.02 0 .55 0 0", "dihaluskan, latency tinggi"),
        d(0, "UCEC USB Video Capture", RCA | SVIDEO, 130, 0xFF1C1D21, ".13 .4 1.05 0 .22 .01 0", "clone stabil"),
        d(0, "MyGica EzGrabber2", RCA | SVIDEO, 150, 0xFFB03030, ".11 .35 1.08 .09 .2 .04 0", "warna hangat, driver bandel"),
        d(0, "August VGB100", RCA | SVIDEO, 110, 0xFF2A2C30, ".07 .25 1 0 .18 0 0", "noise rendah"),
        d(0, "Diamond VC500", RCA | SVIDEO, 90, 0xFF8A1520, ".05 .18 1 0 .1 0 0", "favorit transfer VHS"),
        d(0, "Elgato Video Capture", RCA | SVIDEO, 60, 0xFF15161A, ".04 .15 1 0 .14 0 0", "rapi, latency rendah"),
        d(0, "StarTech SVID2USB23", RCA | SVIDEO, 80, 0xFF202326, ".05 .15 1 -.08 0 0 0", "S-Video tajam, dingin"),
        d(0, "ION Video2PC", RCA, 140, 0xFFD8D8DC, ".12 .45 1 0 .25 .01 .55", "suara agak hum"),
        d(2, "ClearClick Video to Digital", RCA | SVIDEO, 90, 0xFF303236, ".08 .3 1.05 0 .25 0 0", "DVR layar kecil"),
        d(1, "Canopus ADVC-55", FW | RCA | SVIDEO, 45, 0xFF1E3A78, ".015 .05 1 0 0 0 0", "DV bersih, locked audio"),
        d(1, "Canopus ADVC-110", FW | RCA | SVIDEO, 40, 0xFF24468C, ".008 .03 1 0 0 0 0", "dua arah, sangat bersih"),
        d(1, "Canopus ADVC-300", FW | RCA | SVIDEO, 70, 0xFF2C54A0, ".004 0 1 0 .06 0 0", "TBC + noise reduction"),
        d(1, "Grass Valley ADVC-700", FW | RCA | SVIDEO | COMP | BNC, 35, 0xFF55585F, "0 0 1 0 0 0 0", "rack pro, component"),
        d(1, "DataVideo DAC-100", FW | RCA | SVIDEO, 60, 0xFF70747C, ".03 .12 .82 0 .1 0 0", "warna agak pudar"),
        d(1, "Sony DVMC-DA2", FW | RCA | SVIDEO, 55, 0xFFB8BCC4, ".02 .1 1.05 .11 .08 0 0", "hangat ala Handycam"),
        d(1, "Pinnacle DV500", FW | RCA | SVIDEO, 120, 0xFF5A2A70, ".05 .15 1 0 .1 .07 0", "drop frame sesekali"),
        d(1, "Rantai dongle Apple (TB3-TB2-FW800-6pin-4pin)", FW, 65, 0xFFF4F4F6, "0 0 1 0 0 0 0", "dongle berderet"),
        d(2, "ImmersionRC PowerPlay", RCA, 50, 0xFF101114, ".1 .3 1.18 0 .2 .01 0", "DVR FPV 60fps"),
        d(2, "Eachine ProDVR", RCA, 110, 0xFFE05A10, ".16 .45 1.4 0 .25 .09 0", "frame drop, jenuh"),
        d(2, "HMDVR-S", RCA, 90, 0xFF184028, ".2 .5 1.1 0 .45 .03 0", "hasil kasar"),
        d(2, "FPV DVR generik 5,8 GHz", RCA, 70, 0xFF303030, ".36 .7 1 0 .25 .08 .1", "static multipath"),
        d(2, "DigitNow Mini DVR", RCA | SVIDEO, 100, 0xFF2A2C34, ".1 .3 1.03 0 .25 0 0", "layar lipat"),
        d(2, "Rybozen Video Capture DVR", RCA | HDMI, 100, 0xFF383A42, ".09 .28 1.02 0 .3 0 0", "kompresi sedang"),
        d(2, "ClearClick HD Capture Box", RCA | SVIDEO | HDMI | COMP, 70, 0xFF121316, ".04 .1 1 0 .08 0 0", "hasil bersih"),
        d(2, "Generic Mini DVR AV hitam", RCA | BNC, 130, 0xFF000000, ".24 .55 .95 0 .35 .03 .25", "tanpa merek"),
        d(3, "Adapter Link Game Boy", LINK, 20, 0xFF7A4FB0, "0 0 1 0 0 0 0", "khusus Game Boy Camera"),
        d(3, "Drive floppy 1,44 MB", FLOPPY, 0, 0xFF8A8E96, "0 0 1 0 0 0 0", "khusus Sony Mavica"),
    };

    private static Device d(int type, String n, int ports, int lat, int color, String sig, String note) {
        return new Device(type, n, ports, lat, color, sig, note);
    }

    // ---------------------------------------------------------------- lensa: nama|jenis efek|param|syarat mount (bit)
    static final String[] LENSES = {"Tanpa lensa|0|0|0", "Fisheye 180|1|.55|0", "Fisheye 360|1|1|0", "Wide 0,6x|2|.78|0", "Tele 2x|2|2|0", "Tele 5x|2|4|0",
            "Macro 1:1|7|1|0", "Anamorphic 1,33x|3|1|0", "Anamorphic 2x|3|2|0", "Prism|4|1|0", "Kaleidoscope|5|1|0", "Split diopter|6|1|0",
            "Tilt-shift|7|0|0", "Lensbaby blur|8|1|0", "Pinhole|9|1|0", "Toy lens plastik|10|1|0", "CCTV C-mount|10|.6|16", "CS-mount|2|1.3|16",
            "Microscope adapter|11|.6|0", "Telescope adapter|11|1|0", "Night vision scope|12|1|0", "IR pass filter|13|1|0", "UV filter|14|1|0",
            "Polarizer CPL|15|1|0", "ND filter|16|1|0", "Black Pro-Mist|17|1|0", "Star filter|18|1|0", "Soft focus|19|1|0", "Underwater dome|20|1|0",
            "GoPro Max Lens Mod|1|.72|0", "GoPro ND filter|16|1|0", "DJI Action ND filter|16|1|0", "DJI Pocket wide lens|2|.82|0"};

    // ---------------------------------------------------------------- flash: nama|jenis|r g b
    static final String[] FLASHES = {"Tanpa flash|0|1 1 1", "Xenon keras|1|1 .98 .94", "LED ring|2|.95 .98 1", "Macro ring flash|3|1 1 1", "Studio strobe|4|1 .97 .92",
            "Slave flash|5|1 .96 .9", "IR illuminator CCTV|6|.6 1 .7", "UV blacklight|7|.45 .2 1", "Gel merah|2|1 .15 .12", "Gel biru|2|.15 .35 1", "Gel hijau|2|.2 1 .3",
            "Gel ungu|2|.7 .2 1", "Gel oranye|2|1 .55 .12", "Video light panel|4|1 .99 .97", "Tungsten warm|2|1 .7 .4", "Neon sign light|8|1 .2 .8", "Laser grid|9|.1 1 .2", "Strobe party (BPM)|10|1 1 1"};

    // ---------------------------------------------------------------- microSD: nama|ukuran GB|tulis MB/s|label|warna|palsu (GB asli)|endurance
    static final String[] CARDS = {"SanDisk Ultra|32,64,128|10|C10 U1 A1|C8102E|0|0", "SanDisk Extreme|128,256|90|U3 V30 A2|B8860B|0|0", "SanDisk Extreme Pro|256,512|140|U3 V30 A2|8B0000|0|0",
            "SanDisk High Endurance|128|40|U3 V30 endurance|444444|0|1", "Samsung EVO Plus|64,128,256|60|U3|E86A17|0|0", "Samsung PRO Plus|256,512|120|U3 V30|1F4E9C|0|0",
            "Samsung PRO Endurance|128|40|V30 endurance|2F2F2F|0|1", "Lexar Professional 1066x|128|70|U3 V30|A01830|0|0", "Lexar Professional 1800x|128,256|180|U3 V60|A01830|0|0",
            "Kingston Canvas Select Plus|64|12|C10 U1|B00020|0|0", "Kingston Canvas Go Plus|128,256|90|U3 V30|202020|0|0", "Kingston Canvas React Plus|128|260|U3 V90|101010|0|0",
            "PNY Elite|64,128|10|C10 U1|6A1B9A|0|0", "PNY Pro Elite|256|60|U3 V30|4A148C|0|0", "Transcend Premium 400x|64|20|C10 U1|C62828|0|0", "Transcend High Endurance|128|30|U1 endurance|37474F|0|1",
            "Kioxia Exceria|32,64|12|C10 U1|1565C0|0|0", "Kioxia Exceria Plus|128|60|U3 V30|B71C1C|0|0", "Toshiba Exceria lama|32|20|U1|455A64|0|0", "Sony SR Series|64|40|U3|111111|0|0",
            "Integral UltimaPro|128|20|C10 U1|00695C|0|0", "Verbatim Pro|64|30|U3|283593|0|0", "ADATA Premier Pro|128|60|U3 V30 A2|AD1457|0|0", "TeamGroup GO Card|256|50|U3 V30|EF6C00|0|0",
            "V-Gen Turbo|32,64|15|C10 U1|2E7D32|0|0", "Robot|32|8|C10|F9A825|0|0", "Generik tanpa merek|8|4|Class 4|9E9E9E|0|0", "Kartu 1TB super murah|1024|8|1TB|000000|32|0"};

    static final String[] DVR_RATES = {"Standar 8 Mbps", "Tinggi 40 Mbps", "Maksimum 100 Mbps"};
    static final float[] DVR_MBS = {1, 5, 12.5f};

    // ---------------------------------------------------------------- baterai: nama|keluarga|mAh|jenis (0 biasa 1 KW 2 kembung 3 V/Gold 4 dummy)
    static final String[] BATTERIES = {"Tanpa baterai|-|0|0", "Sony NP-F550|NPF|2200|0", "Sony NP-F750|NPF|4400|0", "Sony NP-F970 InfoLithium|NPF|6600|0", "Sony NP-FZ100|SONYZ|2280|0",
            "Canon LP-E6|CANON|1800|0", "Canon LP-E6NH|CANON|2130|0", "Canon LP-E17|CANON|1040|0", "Nikon EN-EL15|NIKON|1900|0", "Nikon EN-EL15c|NIKON|2280|0", "Nikon EN-EL3e lama|NIKON|1500|0",
            "Fujifilm NP-W126S|FUJI|1260|0", "Fujifilm NP-W235|FUJI|2200|0", "Panasonic DMW-BLK22|PANA|2200|0", "Panasonic DMW-BLF19|PANA|1860|0", "Leica BP-SCL4|LEICA|1860|0", "Leica BP-SCL6|LEICA|2200|0",
            "Olympus BLH-1|OLY|1720|0", "Olympus BLX-1|OLY|2280|0", "Pentax D-LI90|PENTAX|1860|0", "Ricoh DB-110|RICOH|1350|0", "GoPro Enduro|GOPRO|1720|0", "DJI Osmo battery|DJI|1800|0",
            "Eneloop AA x4|AA|1900|0", "Eneloop AAA x4|AA|750|0", "AA alkaline sekali pakai|AA|1100|0", "Baterai 9V kotak|AA|500|0", "Baterai KW generik|ANY|1500|1", "Baterai kembung|ANY|900|2",
            "V-Mount 98Wh|ANY|13000|3", "V-Mount 150Wh|ANY|20000|3", "Gold Mount|ANY|14000|3", "Dummy USB-C PD + power bank 10000|ANY|10000|4", "Dummy USB-C PD + power bank 20000|ANY|20000|4",
            "GoPro Hero4 battery|GOPRO|1160|0", "GoPro Hero5-7 battery|GOPRO|1220|0", "DJI Osmo Action battery|DJI|1770|0", "DJI Pocket battery handle|DJI|1500|0", "DJI Mavic Intelligent Flight Battery|DJI|5000|0"};

    // ---------------------------------------------------------------- kaset: nama|format|menit|putaran awal|jamur
    static final String[] TAPES = {"Tanpa kaset|-|0|0|0", "Sony MiniDV Premium DVM60|DV|60|0|0", "Sony HDV DVM60HD|DV|60|-1|0", "Panasonic MiniDV AY-DVM63|DV|63|0|0", "JVC MiniDV|DV|60|0|0",
            "Sony Hi8 Metal MP|HI8|90|0|0", "Sony Video8|HI8|90|0|0", "JVC VHS-C TC-30|VHSC|30|0|0", "Panasonic VHS-C|VHSC|30|0|0", "Sony Betacam SP B-30|BETA|30|0|0", "Sony Betacam SP B-90|BETA|90|0|0",
            "Sony Betacam SX|BETA|60|0|0", "U-matic KCS-20|UMATIC|20|0|0", "Digital8|D8|60|0|0", "MicroMV|MICRO|60|0|0", "VHS E-180|VHS|180|0|0", "MiniDV bekas rekam ulang|DV|60|3|0",
            "Hi8 bekas rekam ulang|HI8|90|3|0", "VHS-C bekas rekam ulang|VHSC|30|3|0", "MiniDV rusak dropout|DV|60|7|0", "VHS rusak dropout|VHS|180|7|0", "MiniDV jamur|DV|60|2|1", "VHS jamur|VHS|180|2|1"};

    // ---------------------------------------------------------------- film: nama|saturasi kontras hangat tint grain halasi bw ungu
    static final String[] FILMS = {"Tanpa film|1 1 0 0 0 0 0 0", "Kodak Portra 160|.9 .92 .07 .01 .04 0 0 0", "Kodak Portra 400|.94 .95 .09 .02 .08 0 0 0", "Kodak Portra 800|.98 1 .1 .02 .16 .1 0 0",
            "Kodak Gold 200|1.14 1.04 .17 0 .09 .05 0 0", "Kodak Ultramax 400|1.18 1.08 .11 0 .13 0 0 0", "Kodak Ektar 100|1.42 1.18 .03 -.02 .02 0 0 0", "Kodak Tri-X 400|0 1.3 0 0 .2 0 1 0",
            "Ilford HP5 Plus|0 1.08 0 0 .15 0 1 0", "Ilford Delta 3200|0 1.12 0 0 .36 0 1 0", "Fujifilm 200|1.08 1.02 -.04 -.04 .08 0 0 0", "Fujifilm 400|1.1 1.06 -.05 -.05 .12 0 0 0",
            "Superia X-Tra 400|1.2 1.1 -.07 -.07 .13 0 0 0", "CineStill 800T|1.05 1.02 -.2 .02 .14 1 0 0", "CineStill 50D|1.08 1.03 .02 0 .02 .6 0 0", "Lomography CN 400|1.35 1.2 .05 0 .15 .1 0 0",
            "Lomography Purple|1.2 1.1 0 0 .13 0 0 1", "Film expired 2005|.68 .8 .14 .12 .26 .15 0 0", "Film expired 2015|.84 .9 .05 .07 .17 .05 0 0", "Cross process|1.45 1.4 .04 -.16 .12 0 0 0", "Hitam putih expired|0 .82 .08 0 .3 0 1 0"};
    static final String[] SCANS = {"Scan lab bersih", "Scan rumahan", "Scan HP (glare)"};

    // ---------------------------------------------------------------- audio: nama|highpass lowpass gain dropout noise
    static final String[] MICS = {"Mic bawaan HP/kamera|0 1 1 0 0", "Rode VideoMic shotgun|.05 .85 1.45 0 0", "Rode VideoMicro|.04 .8 1.25 0 0", "Deity D3 Pro|.04 .9 1.4 0 0", "Sennheiser MKE 400|.07 .85 1.35 0 0",
            "Lavalier kabel|.09 .55 1.9 0 0", "DJI Mic wireless|.07 .6 1.8 .012 0", "Rode Wireless GO|.06 .65 1.75 .015 0", "Zoom H1n (recorder)|0 1 1.2 0 -1", "Zoom H5|0 1 1.3 0 -1", "Tascam DR-40X|.01 1 1.25 0 -1",
            "Mic XLR (butuh adapter)|.03 .9 1.5 0 0", "GoPro Media Mod mic|.06 .82 1.35 0 0", "DJI Mic Mini wireless|.07 .62 1.8 .01 0",
            "Mic action + wind muff|.08 .88 1.05 0 0"};

    // ---------------------------------------------------------------- support: nama|goyang|geser|putar|kecepatan
    static final String[] SUPPORTS = {"Handheld (apa adanya)|0|0|0", "Tripod Manfrotto|0|0|0", "Tripod fluid head|0|.006|0", "Gorillapod|.0012|0|0", "Monopod|.0025|0|0", "Slider 60 cm|0|.05|0",
            "Gimbal DJI RS 3 Mini|.0006|.008|0", "Gimbal DJI Osmo Mobile|.0008|.006|0", "Shoulder rig|.004|0|.008", "Cage SmallRig|.0022|0|0", "Top handle|.003|0|.004", "Chest mount|.007|0|.006",
            "Helmet mount|.009|0|.016", "Suction cup mobil|.0035|0|.002", "Drone shot (simulasi)|.0007|.035|.005",
            "GoPro Chesty chest mount|.007|0|.006", "GoPro Helmet Front mount|.009|0|.016", "GoPro Suction Cup|.0035|0|.002",
            "GoPro 3-Way grip|.003|0|.004", "DJI Action Magnetic Mount|.0025|0|.002", "DJI Pocket Mini Tripod|0|0|0", "GoPro Shorty grip|.003|0|.004"};

    static final String[] MONITORS = {"Tanpa monitor", "Atomos Ninja V + SSD T7 1TB", "Atomos Ninja V + SSD T7 2TB", "Feelworld 6 inci", "SmallHD monitor", "EVF eksternal", "Loupe viewfinder"};
    static final String[] ASSISTS = {"False color", "Zebra", "Focus peaking", "LUT preview", "Tally light"};

    static String name(String row) { return row.substring(0, row.indexOf('|')); }

    static String[] names(String[] rows) {
        String[] n = new String[rows.length];
        for (int i = 0; i < n.length; i++) n[i] = name(rows[i]);
        return n;
    }

    static String[] field(String[] rows, int i) { return rows[Math.max(0, Math.min(rows.length - 1, i))].split("\\|"); }

    // ---------------------------------------------------------------- rig
    /** Pilihan pengguna untuk satu kamera. */
    static final class Rig {
        static final int DEV = 0, VCABLE = 1, AUDIO = 2, PHONE = 3, STYLE = 4, LONG = 5, LENS1 = 6, AMT1 = 7, LENS2 = 8, AMT2 = 9, FLASH = 10, POWER = 11, TEMP = 12,
                BPM = 13, WARN = 14, CARD = 15, CARDGB = 16, RATE = 17, BATT = 18, PLATE = 19, TAPE = 20, FILM = 21, FRAMES = 22, PUSH = 23, SCAN = 24,
                MIC = 25, MUFF = 26, XLR = 27, SUPPORT = 28, MONITOR = 29, ASSIST = 30, SYNC = 31, INTENS = 32, FLIP = 33, N = 34;
        final int[] v = new int[N];

        Rig() {
            v[DEV] = -1; v[VCABLE] = -1; v[AUDIO] = 0; v[AMT1] = 100; v[AMT2] = 100; v[POWER] = 70; v[TEMP] = 0; v[BPM] = 120; v[WARN] = 1;
            v[CARD] = -1; v[FRAMES] = 36; v[INTENS] = 100;
        }

        String save() {
            StringBuilder b = new StringBuilder();
            for (int x : v) b.append(x).append(',');
            return b.toString();
        }

        static Rig load(String s) {
            Rig r = new Rig();
            String[] f = s.split(",");
            try { for (int i = 0; i < N && i < f.length; i++) r.v[i] = Integer.parseInt(f[i]); }
            catch (NumberFormatException e) { return new Rig(); }
            return r;
        }
    }

    // ---------------------------------------------------------------- kamera
    static final int FREE = 0, DV = 1, ANALOG = 2, BETACAM = 3, CCTV = 4, TUBECAM = 5, GAMEBOY = 6, MAVICA = 7;
    static final String[] CLASS_NEEDS = {"", "FireWire DV atau EasyCAP + kabel RCA/S-Video", "EasyCAP atau Mini DVR + kabel RCA/S-Video", "kabel component/BNC + capture pro",
            "kabel BNC coax + DVR", "kabel BNC + sync generator", "link cable + adapter Game Boy", "drive floppy + ribbon"};
    /** Colokan yang dimiliki kamera per kelas. */
    static final int[] CAMERA_PORTS = {0, FW | RCA | SVIDEO, RCA | SVIDEO, COMP | BNC, BNC, BNC, LINK, FLOPPY};

    /** tape = preset berbentuk kaset di rak. */
    static int classOf(String n, boolean tape, boolean phone, boolean tapeless) {
        String u = n.toUpperCase(Locale.US);
        if (phone) return FREE;
        if (u.contains("GAME BOY CAMERA") || u.startsWith("GAME BOY")) return GAMEBOY;
        if (u.contains("MAVICA")) return MAVICA;
        if (u.startsWith("CCTV")) return CCTV;
        if (u.contains("IKEGAMI")) return TUBECAM;
        if (u.contains("BETA")) return u.contains("DIGI") ? DV : BETACAM;
        if (!tape || tapeless) return FREE;
        if (u.contains("HI8") || u.contains("VHS") || u.startsWith("CCD-TRV") || u.contains("TRV107") || u.startsWith("PANASONIC M") || u.contains("VIDEO8")) return ANALOG;
        return DV;
    }

    /** Format kaset yang diterima; null = kamera tanpa kaset. */
    static String tapeFormat(String n, int cls) {
        String u = n.toUpperCase(Locale.US);
        if (cls == BETACAM) return "BETA";
        if (cls != DV && cls != ANALOG) return null;
        if (u.contains("VHS-C")) return "VHSC";
        if (u.contains("HI8") || u.startsWith("CCD-TRV") || u.contains("TRV107") || u.contains("VIDEO8")) return "HI8";
        if (u.contains("VHS") || u.startsWith("PANASONIC M")) return "VHS";
        if (u.contains("D8") || u.contains("TRV240")) return "D8";
        return "DV";
    }

    static String family(String n, String brand) {
        String u = (brand + " " + n).toUpperCase(Locale.US);
        String[][] m = {{"SONY", "SONY"}, {"VX", "SONY"}, {"TRV", "SONY"}, {"HANDYCAM", "SONY"}, {"MAVICA", "SONY"}, {"CANON", "CANON"}, {"NIKON", "NIKON"}, {"COOLPIX", "NIKON"},
                {"FUJI", "FUJI"}, {"PANASONIC", "PANA"}, {"LUMIX", "PANA"}, {"DVX", "PANA"}, {"LEICA", "LEICA"}, {"OLYMPUS", "OLY"}, {"PENTAX", "PENTAX"}, {"RICOH", "RICOH"}, {"GOPRO", "GOPRO"}, {"DJI", "DJI"}};
        for (String[] k : m) if (u.contains(k[0])) return k[1];
        return "GENERIC";
    }

    /** Kamera film mekanik: tetap bisa jepret tanpa baterai. */
    static boolean mechanical(String n) {
        String u = n.toUpperCase(Locale.US);
        String[] m = {"LEICA M", "K1000", "FM2", "FM10", "ROLLEI", "HASSELBLAD 500", "HOLGA", "DIANA", "LOMO", "ZENIT", "PEN F", "OM-1", "NIKON F2", "NIKON F3", "PINHOLE"};
        for (String k : m) if (u.contains(k)) return true;
        return false;
    }

    /** Alasan baterai tidak bisa dipasang, atau null kalau cocok. */
    static String batteryBlock(int batt, String family, boolean video, boolean plate) {
        if (batt == 0) return null;
        String[] f = field(BATTERIES, batt);
        String fam = f[1];
        if (f[3].equals("3") && !plate) return "V-Mount/Gold Mount butuh V-plate atau cage. Aktifkan PLATE dulu.";
        if (fam.equals("ANY")) return null;
        if (family.equals("GENERIC")) return fam.equals("AA") || fam.equals("NPF") && video ? null : f[0] + " tidak masuk kamera ini. Pakai AA, KW, V-Mount atau dummy.";
        if (family.equals("SONY")) return fam.equals("NPF") && video || fam.equals("SONYZ") && !video ? null : f[0] + " tidak cocok: " + (video ? "camcorder Sony memakai NP-F" : "Sony foto memakai NP-FZ100");
        return fam.equals(family) ? null : f[0] + " tidak masuk bodi " + family + ".";
    }

    /** Menit hidup baterai pada beban preview. */
    static float life(int batt) { return batt == 0 ? 0 : Float.parseFloat(field(BATTERIES, batt)[2]) / 22f; }

    static int kindOfBattery(int batt) { return Integer.parseInt(field(BATTERIES, batt)[3]); }

    // ---------------------------------------------------------------- rantai sinyal
    static final class Chain {
        boolean ok;
        int percent = 100;
        String audio = "Stereo", why = "";
        int latency;
        final ArrayList<String> checks = new ArrayList<String>();
    }

    private static boolean add(Chain c, boolean ok, String good, String bad) {
        c.checks.add((ok ? "\u2713 " : "\u2717 ") + (ok ? good : bad));
        if (!ok && c.why.length() == 0) c.why = bad;
        return ok;
    }

    static Chain chain(Rig r, int cls) {
        Chain c = new Chain();
        if (cls == FREE) { c.ok = true; return c; }
        int dev = r.v[Rig.DEV], cable = r.v[Rig.VCABLE];
        if (!add(c, dev >= 0, dev >= 0 ? "Alat: " + DEVICES[dev].name : "", "Belum ada alat capture")) { c.percent = 0; c.audio = "Bisu"; return c; }
        Device d = DEVICES[dev];
        int bit = cable < 0 ? 0 : Integer.parseInt(field(CABLES, cable)[1]);
        boolean cam = bit != 0 && (CAMERA_PORTS[cls] & bit) != 0;
        boolean in = bit != 0 && (d.ports & bit) != 0;
        add(c, cam, "Kamera \u2192 " + (cable >= 0 ? name(CABLES[cable]) : ""), cable < 0 ? "Kabel video belum dipasang" : name(CABLES[cable]) + " tidak ada colokannya di kamera ini");
        if (cam) add(c, in, name(CABLES[cable]) + " \u2192 " + d.name, d.name + " tidak punya input " + name(CABLES[cable]));
        boolean dvr = d.type == 2, special = d.type == 3;
        if (dvr) c.checks.add("\u2713 DVR merekam ke microSD");
        else if (!special) {
            boolean phone = d.type == 1 ? r.v[Rig.PHONE] >= 2 : r.v[Rig.PHONE] == 1 || r.v[Rig.PHONE] == 2;
            add(c, phone, "Sambungan ke HP", d.type == 1 ? "FireWire ke HP butuh rantai dongle" : "Kabel ke HP belum dipasang (USB-C atau OTG)");
        }
        boolean sync = cls != TUBECAM || r.v[Rig.SYNC] == 1;
        if (cls == TUBECAM) add(c, sync, "Sync generator", "Kamera tube butuh sync generator");
        boolean pro = cls != BETACAM || d.type == 1 && (d.ports & (COMP | BNC)) != 0;
        if (cls == BETACAM) add(c, pro, "Capture pro", "Betacam butuh capture pro (component/BNC)");
        c.ok = cam && in && sync && pro && c.why.length() == 0;
        if (!c.ok) { c.percent = 0; c.audio = "Bisu"; return c; }
        boolean digital = bit == FW;
        float noise = digital ? 0 : d.noise + Float.parseFloat(field(CABLES, cable)[2]) + (r.v[Rig.LONG] == 1 ? .12f : 0);
        c.percent = Math.max(20, Math.round(100 - noise * 120 - d.drop * 100));
        c.latency = d.latency + (r.v[Rig.PHONE] == 3 ? 40 : 0);
        // audio: FireWire membawa suara sendiri; analog butuh RCA merah/putih
        if (special || cls == CCTV) c.audio = "Bisu";
        else if (digital || bit == HDMI) c.audio = "Stereo";
        else c.audio = r.v[Rig.AUDIO] == 0 ? "Bisu" : r.v[Rig.AUDIO] == 1 ? "Mono" : r.v[Rig.AUDIO] == 3 ? "Stereo tertukar" : "Stereo";
        if (cls == ANALOG && c.audio.startsWith("Stereo") && r.v[Rig.AUDIO] == 1) c.audio = "Mono";
        return c;
    }

    /** Pasang rangkaian yang benar untuk kelas kamera. Lensa dan aksesori lain tidak diubah. */
    static void recommend(Rig r, int cls) {
        int[] dev = {-1, 13, 7, 15, 27, 27, 28, 29}, cable = {-1, 3, 1, 2, 6, 6, 17, 18};
        r.v[Rig.DEV] = dev[cls];
        r.v[Rig.VCABLE] = cable[cls];
        r.v[Rig.AUDIO] = 2;
        r.v[Rig.PHONE] = cls == DV || cls == BETACAM ? 2 : 1;
        r.v[Rig.LONG] = 0;
        r.v[Rig.SYNC] = cls == TUBECAM ? 1 : 0;
    }

    static boolean needsCard(Rig r) { return r.v[Rig.DEV] >= 0 && DEVICES[r.v[Rig.DEV]].type == 2; }

    static String lensBlock(int lens, int cls) {
        int need = Integer.parseInt(field(LENSES, lens)[3]);
        return need == 16 && cls != CCTV && cls != TUBECAM ? name(LENSES[lens]) + " hanya pas di mount CCTV (C/CS)." : null;
    }
}
