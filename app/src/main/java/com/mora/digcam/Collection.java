package com.mora.digcam;

/** Koleksi kamera antar merek dan HP lawas. Karakter warnanya tiruan buatan sendiri, bukan profil asli pabrik. */
final class Collection {
    // merek|nama|tahun|tab|bentuk|jenis(0 foto,1 video cinema,2 camcorder)|isi|keterangan|resep|spec opsional
    private static final String[] CAMERAS = {
        "FUJIFILM|FUJI X100V|2020|2|6|0|0|Classic Neg, grain halus|c:1.13 s:.86 cu:.3 g:.09 v:.22 sr:-.03,.02,.02 hl:.05,.02,-.03 f:.03 bl:.12",
        "FUJIFILM|FUJI X-PRO3|2019|0|6|0|0|Classic Chrome dokumenter|c:.93 s:.66 t:-.02 f:.09 cu:.1 v:.34 sr:-.02,0,.01 hl:.01,.01,-.01 g:.06",
        "FUJIFILM|FINEPIX F31FD|2006|0|2|0|0|Super CCD, malam halus|c:1.05 s:1.1 t:.06 b:.05 g:.07 ch:.09 so:.18 bl:.22 fl:.35 sh:.3 ga:1.05",
        "FUJIFILM|FINEPIX S5 PRO|2006|0|1|0|0|Highlight sangat lembut|c:.90 s:.98 cu:.42 ga:.93 b:.03 t:.035 sr:.035,.035,.04 be:.35 so:.08 g:.03",
        "FUJIFILM|GFX 100 II|2023|0|8|0|0|Medium format, depth dangkal|c:1.02 s:.90 cu:.22 g:.01 sh:.7 bl:.04 v:.1 st:20",
        "FUJIFILM|INSTAX MINI 12|2023|0|5|0|10|Foto instan, flash keras|c:.92 s:.82 b:.09 fl:1 f:.12 so:.3 t:.02 g:.08 sr:.02,.03,.06 hl:.04,-.01,.01 st:19",
        "LEICA|LEICA M3|1954|0|0|0|36|Kontras perak 1950an|c:1.14 s:.46 t:.05 g:.17 v:.46 cu:.34 f:.04 sr:.01,.01,.02 du:.2",
        "LEICA|LEICA M9|2009|0|0|0|0|CCD Kodak, merah khas|c:1.14 s:1.14 sh:.85 g:.04 ch:.07 cu:.24 t:.02 i:.04 hl:.04,-.01,-.02 sr:-.01,-.01,.02",
        "LEICA|LEICA Q2|2019|0|2|0|0|28mm, kontras dalam|c:1.24 s:1.0 cu:.45 sh:.6 v:.26 ba:.06 sr:-.02,-.01,0 g:.02",
        "LEICA|LEICA D-LUX 7|2018|0|2|0|0|Compact hangat|c:1.06 s:1.08 t:.055 cu:.2 g:.075 sh:.3 v:.14 hl:.04,.02,-.02",
        "LEICA|LEICA MINILUX|1995|0|2|0|36|Summarit, flash langsung|c:1.18 s:1.04 fl:1 sh:.7 g:.13 v:.38 t:.04 sr:-.01,.03,.02 hl:.05,.01,-.04 ha:.12",
        "LEICA|LEICA SL2-S|2020|0|6|0|0|Sinematik lembut|c:.95 s:.88 cu:.36 ga:.96 b:.02 sr:-.035,.005,.045 hl:.055,.018,-.035 bl:.14 be:.2",
        "CANON|CANON EOS 5D|2005|0|1|0|0|Warna kulit full frame|c:1.04 s:1.04 t:.05 i:.025 cu:.28 g:.07 ch:.04 sr:.012,0,.004 hl:.035,.008,-.02 be:.2",
        "CANON|POWERSHOT G9|2007|0|2|0|0|CCD tajam prosumer|c:1.14 s:1.2 sh:1.3 t:-.025 g:.06 ch:.09 cu:.18 hl:-.01,.01,.02",
        "CANON|POWERSHOT G7 X III|2019|0|2|0|0|Vlog cerah, kulit mulus|c:.99 s:1.18 b:.06 be:.85 t:.02 i:.03 bl:.2 st:20:0,0,0,0,.6",
        "CANON|IXUS 870 IS|2008|0|2|0|0|Digicam pesta 2000an|c:1.17 s:1.24 fl:1 sh:.8 g:.08 ch:.13 t:.03 v:.3 bl:.2 px:1100",
        "CANON|CANON EOS C300|2012|1|7|1|0|Cinema Canon Log|c:.90 s:.80 cu:.18 ga:.95 f:.07 g:.045 sr:-.02,.012,.035 hl:.06,.028,-.035 v:.2 bl:.1",
        "SONY|SONY DSC-F828|2003|0|3|0|0|NightShot hijau, fringe ungu|ni:.82 fr:1.6 sh:.5 g:.12 c:1.1 bl:.3 ab:.002",
        "SONY|SONY RX100 VII|2019|0|2|0|0|1 inci, dingin dan tajam|c:1.11 s:1.02 t:-.065 sh:1.15 g:.012 cu:.25 v:.08 st:20:0,0,0,0,.5",
        "SONY|SONY A7S III|2020|1|6|1|0|Low light bersih S-Cinetone|c:.97 s:.94 b:.11 ga:1.16 cu:.34 g:.008 so:.12 sr:.01,.012,.024 hl:.025,.006,-.012 v:.06",
        "SONY|SONY DCR-TRV900|1998|1|4|2|0|3CCD MiniDV broadcast|c:1.12 s:1.16 sc:.42 sh:.9 ab:.0016 t:-.02 ch:.08 g:.04 px:720",
        "SONY|SONY DSC-TX5|2010|0|2|0|0|Digicam tipis waterproof|c:1.1 s:1.32 b:.05 sh:.6 fl:.6 t:-.035 g:.035 v:.14 bl:.18",
        "NIKON|NIKON F3|1980|0|1|0|36|Film pro, tekan B/W untuk Tri-X|c:1.17 s:1.2 g:.13 cu:.34 v:.28 sh:.5 sr:-.015,0,.015 hl:.035,.008,-.025",
        "NIKON|NIKON D700|2008|0|1|0|0|12MP hangat, noise berkarakter|c:1.08 s:1.02 t:.065 sh:.85 g:.11 ch:.11 cu:.22 px:2000 hl:.025,.012,-.015",
        "NIKON|COOLPIX 950|1999|0|3|0|0|Swivel, warna CCD awal|c:1.1 s:.9 i:-.05 t:-.025 px:640 sh:.9 ch:.14 fr:.6 bl:.15 g:.06",
        "NIKON|NIKON ZF|2023|0|1|0|0|Retro modern, bersih|c:1.09 s:1.06 cu:.3 sh:.55 g:.025 v:.15 t:.008 sr:-.012,-.008,.008",
        "PANASONIC|LUMIX LX100 II|2018|0|2|0|0|Warna Leica-Panasonic|c:1.1 s:1.02 t:.028 i:-.028 cu:.33 sh:.5 v:.22 sr:-.012,.016,.012 g:.035",
        "PANASONIC|LUMIX GH5|2017|1|6|1|0|V-Log sinema|c:.82 s:.70 cu:0 f:.13 g:.03 sr:-.025,.022,.04 hl:.045,.02,-.025 so:.06 bl:.08",
        "PANASONIC|LUMIX G100|2020|0|6|0|0|Vlog cerah, warna pop|c:1.04 s:1.34 b:.07 be:.55 t:.028 bl:.24 st:20:0,0,0,0,.55",
        "OLYMPUS|OLYMPUS OM-1|1972|0|1|0|36|Zuiko kecil, grain film|c:1.08 s:.94 t:.05 i:-.02 g:.16 v:.5 cu:.24 f:.06 sr:.012,.022,0 so:.08",
        "OLYMPUS|OLYMPUS PEN F|2016|0|0|0|0|B&W seni, grain kasar|mo:1 c:1.42 cu:.42 g:.26 v:.42 sh:.55 hl:.02,.012,0",
        "OLYMPUS|OLYMPUS TG-6|2019|0|2|0|0|Underwater, flash ring|st:22:.62,.22,.0,0,0,1.02,.06,0,0,.14,1.06,.02 c:1.09 s:1.18 fl:.75 sh:.5 bl:.2 v:.3",
        "RICOH|RICOH GR III|2019|0|2|0|0|Street 28mm B&W pekat|mo:1 c:1.62 cu:.6 g:.2 v:.56 sh:.9 b:-.025",
        "SIGMA|SIGMA DP2 MERRILL|2012|0|2|0|0|Foveon detail mikro, hijau|c:1.1 s:1.14 sh:1.7 i:-.075 g:.05 ch:.16 cu:.22 sr:.006,.022,-.012",
        "KODAK|KODAK DC210|1998|0|2|0|0|Digicam 1MP, JPEG kasar|px:420 s:.86 c:1.08 b:.02 t:.055 ch:.2 sh:1.0 f:.05 st:28:30,7,.004,.55",
        "GOPRO|GOPRO HERO 4|2014|1|9|1|0|4K30 wide, housing waterproof, warna GoPro awal|c:1.10 s:1.22 b:.02 t:-.015 cu:.30 sh:.72 g:.035 v:.24 ba:.46 fe:.10 sr:-.02,0,.035 hl:.03,.015,-.03 bl:.10|4K30 WIDE HOUSING",
        "GOPRO|GOPRO HERO 5|2016|1|9|1|0|4K30 waterproof tanpa housing, stabilisasi elektronik|c:1.09 s:1.20 b:.025 t:-.01 cu:.28 sh:.78 g:.028 v:.22 ba:.43 fe:.08 sr:-.018,0,.03 hl:.03,.014,-.028 bl:.09|4K30 WATERPROOF",
        "GOPRO|GOPRO HERO 7|2018|1|9|1|0|HyperSmooth pertama, 4K60 wide tajam|c:1.10 s:1.18 b:.02 t:-.012 cu:.30 sh:.88 g:.020 v:.20 ba:.41 fe:.06 sr:-.016,-.002,.028 hl:.028,.012,-.026 bl:.08|HYPERSMOOTH 4K60",
        "GOPRO|GOPRO HERO 9|2020|1|9|1|0|5K, HyperSmooth 3, layar depan, warna GoPro|c:1.08 s:1.16 b:.025 t:-.008 cu:.27 sh:.92 g:.014 v:.18 ba:.39 fe:.05 sr:-.014,-.002,.024 hl:.026,.010,-.024 bl:.07|5K HYPERSMOOTH 3",
        "GOPRO|GOPRO HERO 10|2021|1|9|1|0|5.3K60, HyperSmooth 4, detail dan langit pekat|c:1.09 s:1.17 b:.02 t:-.010 cu:.29 sh:1.0 g:.011 v:.17 ba:.38 fe:.045 sr:-.015,-.002,.026 hl:.027,.011,-.025 bl:.06|5.3K HYPERSMOOTH 4",
        "GOPRO|GOPRO HERO 11|2022|1|9|1|0|5.3K 8:7, HyperSmooth 5, 10-bit warna lebar|c:1.05 s:1.12 b:.03 t:-.006 cu:.24 sh:.96 g:.009 v:.16 ba:.37 fe:.04 sr:-.012,-.001,.022 hl:.024,.009,-.022 bl:.055|8:7 HYPERSMOOTH 5",
        "GOPRO|GOPRO HERO 12|2023|1|9|1|0|HDR video, HyperSmooth 6, GoPro Log lembut|c:1.02 s:1.08 b:.035 t:-.004 cu:.20 ga:1.04 sh:.94 g:.008 v:.15 ba:.36 fe:.035 sr:-.010,0,.020 hl:.022,.008,-.020 bl:.05|HDR HYPERSMOOTH 6",
        "GOPRO|GOPRO HERO 13|2024|1|9|1|0|HB-Series lens mods, HyperSmooth 6, detail 5.3K|c:1.04 s:1.10 b:.03 t:-.005 cu:.22 sh:1.02 g:.007 v:.15 ba:.35 fe:.03 sr:-.011,-.001,.021 hl:.023,.009,-.021 bl:.045|HB LENS HYPERSMOOTH 6",
        "GOPRO|GOPRO MAX 360|2019|1|12|1|0|360 5.6K, reframing fisheye dua lensa, Max HyperSmooth|c:1.07 s:1.18 b:.02 t:-.008 cu:.26 sh:.82 g:.018 v:.28 ba:.30 fe:.34 sr:-.015,0,.026 hl:.026,.010,-.024 bl:.08|360 5.6K MAX",
        "DJI|DJI OSMO ACTION 1|2019|1|9|1|0|RockSteady pertama, 4K60, warna DJI natural|c:1.07 s:1.10 b:.025 t:-.006 cu:.25 sh:.84 g:.018 v:.18 ba:.38 fe:.05 sr:-.012,.002,.020 hl:.024,.009,-.020 bl:.06|ROCKSTEADY 4K60",
        "DJI|DJI OSMO ACTION 3|2022|1|9|1|0|Magnetic mount, RockSteady 3, 4K120 wide|c:1.06 s:1.11 b:.03 t:-.004 cu:.24 sh:.90 g:.012 v:.17 ba:.36 fe:.04 sr:-.011,.002,.019 hl:.023,.008,-.019 bl:.055|MAGNETIC ROCKSTEADY 3",
        "DJI|DJI OSMO ACTION 4|2023|1|9|1|0|Sensor 1/1.3, D-Log M, RockSteady 3, low light bersih|c:.98 s:.98 b:.04 t:-.002 cu:.18 ga:1.05 sh:.92 g:.008 v:.16 ba:.34 fe:.035 sr:-.009,.002,.017 hl:.020,.007,-.017 bl:.05|D-LOG M 1/1.3",
        "DJI|DJI OSMO ACTION 5 PRO|2024|1|9|1|0|Low light pro, D-Log M/HLG, RockSteady, detail malam|c:1.00 s:1.02 b:.045 t:-.001 cu:.19 ga:1.07 sh:.96 g:.006 v:.15 ba:.33 fe:.03 sr:-.008,.002,.016 hl:.019,.006,-.016 bl:.045|D-LOG M HLG PRO",
        "DJI|DJI OSMO POCKET 1|2018|1|10|1|0|Gimbal 3-axis saku, 4K60, warna DJI lembut|c:1.04 s:1.06 b:.03 t:.004 cu:.22 sh:.72 g:.020 v:.12 ba:.16 fe:.015 sr:-.008,.003,.014 hl:.020,.008,-.016 bl:.07|GIMBAL 4K60",
        "DJI|DJI OSMO POCKET 2|2020|1|10|1|0|Gimbal saku 64MP, HDR video, ActiveTrack|c:1.05 s:1.08 b:.032 t:.002 cu:.23 sh:.80 g:.014 v:.11 ba:.14 fe:.012 sr:-.008,.002,.015 hl:.021,.008,-.017 bl:.06|GIMBAL HDR TRACK",
        "DJI|DJI OSMO POCKET 3|2023|1|10|1|0|Sensor 1 inci, D-Log M/HLG, gimbal 3-axis, low light|c:.99 s:1.00 b:.04 t:0 cu:.18 ga:1.05 sh:.88 g:.007 v:.10 ba:.12 fe:.01 sr:-.007,.002,.014 hl:.019,.006,-.015 bl:.05|1 INCI D-LOG M HLG",
        "DJI|DJI OSMO MOBILE|2020|1|10|1|0|Gimbal HP, ActiveTrack, warna ponsel computational|c:1.06 s:1.12 b:.035 t:-.004 cu:.24 sh:.78 g:.010 v:.10 ba:.10 fe:.008 be:.28 bl:.10 sr:-.010,0,.018 hl:.022,.008,-.018|GIMBAL HP TRACK",
        "DJI|DJI MAVIC 3|2021|1|11|1|0|Drone Hasselblad 4/3, D-Log, gimbal udara stabil|c:1.01 s:1.04 b:.025 t:-.002 cu:.20 sh:.90 g:.006 v:.08 ba:.06 sr:-.008,.002,.015 hl:.020,.007,-.016 bl:.04|HASSELBLAD D-LOG",
        "DJI|DJI MAVIC AIR 3|2023|1|11|1|0|Drone dual camera, D-Log M/HLG, gimbal udara|c:1.02 s:1.06 b:.03 t:-.003 cu:.21 sh:.92 g:.007 v:.09 ba:.07 sr:-.009,.002,.016 hl:.021,.007,-.017 bl:.045|DUAL D-LOG M HLG",
    };
    // merek|nama|tahun|megapiksel|bentuk|isi (0 = tanpa batas)|keterangan|resep
    private static final String[] PHONES = {
        "SHARP|SHARP J SH04|2000|0.11 MP|100|20|Kamera HP pertama|px:132 s:1.05 c:.82 f:.09 ch:.24 ab:.006 sh:0 st:28:7,3,.014,.5",
        "NOKIA|NOKIA 7650|2002|0.3 MP|101|40|VGA kehijauan, highlight meledak|px:360 i:-.11 s:.82 c:1.12 ga:1.2 b:.045 v:.58 sh:.5 ch:.14 st:28:24,10,.005,.85",
        "SONY ERICSSON|K800I CYBER-SHOT|2006|3.2 MP|100|60|Xenon keras, noise malam|fl:1 t:.07 i:.035 c:1.22 cu:.3 sh:1.5 g:.13 ch:.17 v:.4 s:1.05",
        "NOKIA|NOKIA N95|2007|5 MP|101|80|Carl Zeiss, fringe ungu|c:1.05 s:.76 f:.07 fr:1.5 ga:1.1 sh:.75 g:.075 v:.25 ab:.0018 t:.012",
        "NOKIA|NOKIA N82|2007|5 MP|100|60|Xenon brutal, latar hitam|fl:1 c:1.48 cu:.55 b:-.085 t:-.065 s:.82 fr:.7 v:.72 sh:.9 g:.11",
        "SONY ERICSSON|C905 CYBER-SHOT|2008|8.1 MP|101|80|Halo sharpening, jenuh|c:1.12 s:1.32 sh:2.2 g:.15 ch:.2 b:.01 px:1500",
        "SAMSUNG|SAMSUNG PIXON12|2009|12 MP|103|70|Jenuh, langit pekat|s:1.55 t:.05 i:-.015 c:1.1 sh:.8 sr:-.02,-.005,.055 hl:.04,.028,-.04 st:28:40,6,.0015,.35",
        "APPLE|IPHONE 4|2010|5 MP|103|0|Bersih, flare ungu|c:1.22 ga:1.11 s:1.04 sh:1.0 cu:.45 sr:-.02,-.02,-.012 st:32:1",
        "APPLE|IPHONE 4S|2011|8 MP|103|0|Hangat lembut, era iOS lama|c:1.02 ga:1.02 s:1.06 t:.06 cu:.18 sr:.022,.016,.012 sh:.5 bl:.16 be:.2 st:32:.45",
        "PANASONIC|LUMIX PHONE P-02D|2011|13.2 MP|103|0|Warna film Jepang|c:1.14 s:.98 cu:.35 g:.09 sr:-.03,.028,.012 hl:.055,-.008,-.02 v:.26 f:.035",
        "NOKIA|NOKIA 808 PUREVIEW|2012|41 MP|105|0|Oversampling, sangat rapat|c:1.3 s:1.04 t:-.045 sh:1.8 g:.008 cu:.3 v:.16",
        "SAMSUNG|GALAXY CAMERA|2012|16 MP|104|0|Layar AMOLED ngejreng|s:1.66 c:1.18 sh:1.9 px:900 bl:.14 st:28:36,8,.002,.45",
        "NOKIA|LUMIA 1020|2013|41 MP|105|0|Kuning hangat, cat air malam|t:.115 i:.012 s:1.07 c:1.04 sh:.6 st:29:.9,1",
        "SONY|XPERIA Z1|2013|20.7 MP|103|0|Detail lumer cat air|t:-.06 s:1.04 c:1.08 so:.22 sh:.55 st:29:1,0",
        "SAMSUNG|GALAXY K ZOOM|2014|20.7 MP|104|0|Zoom optik 10x|s:1.36 c:1.1 sh:1.0 ab:.0032 we:.55 v:.3 st:28:34,9,.002,.6",
        "HTC|HTC ONE M8|2014|4 MP|103|0|UltraPixel, bokeh meleset|px:760 b:.09 ga:1.14 t:.06 so:.18 c:.96 st:30:1",
        "XIAOMI|XIAOMI MI 4|2014|13 MP|103|0|Kulit plastik, pastel MIUI|be:1 so:.24 c:.90 s:.90 b:.07 f:.08 bl:.34 t:.022 i:.055",
        "LG|LG G4|2015|16 MP|103|0|Natural, f/1.8|c:1.05 s:1.01 sh:1.1 v:.2 cu:.18 g:.02 st:28:52,0,0,0",
        "HUAWEI|HUAWEI P9|2016|12 MP|103|0|Dual Leica, tekan B/W untuk mono|c:1.26 s:.96 cu:.5 t:.018 v:.34 sh:.75 sr:-.022,-.008,.012 hl:.03,.008,-.018",
        "GOOGLE|PIXEL 1|2016|12.3 MP|103|0|HDR+ bayangan terangkat|t:-.055 s:1.1 c:1.06 sh:.6 st:31:1",
    };

    static void add(java.util.List<Preset> all, java.util.Set<String> names) {
        for (String row : CAMERAS) {
            String[] r = row.split("\\|");
            if (!names.add(r[1])) continue;
            int type = Integer.parseInt(r[5]), cap = Integer.parseInt(r[6]);
            int cat = type == 2 ? Preset.TAPE : cap > 0 ? Preset.FILM : Preset.DIGICAM;
            Preset p = Extra.parse(cat, "KAMERA", r[1], r[7], r[8]);
            p.brand = r[0];
            p.year = r[2];
            p.tabHint = Integer.parseInt(r[3]);
            p.shape = Integer.parseInt(r[4]);
            if (r.length > 9) p.spec = r[9];
            if (p.shape == 9) p.group = "ACTION CAM";
            else if (p.shape == 10) p.group = "GIMBAL";
            else if (p.shape == 11) p.group = "DRONE";
            else if (p.shape == 12) p.group = "360";
            p.cap = cap > 0 ? cap : -1;
            all.add(p);
        }
        for (String row : PHONES) {
            String[] r = row.split("\\|");
            if (!names.add(r[1])) continue;
            Preset p = Extra.parse(Preset.DIGICAM, "HP LAWAS", r[1], r[6], r[7]);
            p.brand = r[0];
            p.year = r[2];
            p.spec = r[3];
            p.tabHint = 4;
            p.shape = Integer.parseInt(r[4]);
            int cap = Integer.parseInt(r[5]);
            p.cap = cap > 0 ? cap : -1;
            all.add(p);
        }
    }

    static final String[] BRANDS = {"Fujifilm", "Leica", "Canon", "Sony", "Nikon", "Panasonic", "Olympus", "Pentax", "Ricoh", "Sigma", "Kodak", "GoPro", "DJI", "Lainnya"};

    private static final String[][] KNOWN = {
        {"FUJI", "FUJI", "FINEPIX", "GFX", "INSTAX", "QUICKSNAP"},
        {"LEICA", "LEICA"},
        {"CANON", "CANON", "POWERSHOT", "IXUS"},
        {"SONY", "SONY", "VX1000", "VX2100", "HANDYCAM SR11", "SX43", "TRV", "CCD-TRV", "PC330", "MAVICA"},
        {"NIKON", "NIKON", "COOLPIX"},
        {"PANASONIC", "PANASONIC", "LUMIX", "NV-GS320", "DVX100", "PVX2170", "HVX202"},
        {"OLYMPUS", "OLYMPUS", "MJU"},
        {"PENTAX", "PENTAX"},
        {"RICOH", "RICOH"},
        {"SIGMA", "SIGMA"},
        {"KODAK", "KODAK"},
        {"GOPRO", "GOPRO"},
        {"DJI", "DJI"},
    };
    private static final String[] OTHERS = {"CONTAX", "YASHICA", "HASSELBLAD", "ROLLEIFLEX", "MAMIYA", "HOLGA", "DIANA", "POLAROID", "SX-70", "BOLEX", "ARRIFLEX", "BEAULIEU", "KRASNOGORSK", "JVC", "IKEGAMI", "CASIO", "SANYO", "MINOX"};

    /** Merek kamera sebuah preset (huruf besar); kosong kalau bukan kamera bermerek. */
    static String brandOf(Preset p) {
        if (p.tabHint == 4) return "";
        if (p.brand.length() > 0) return p.brand;
        for (String[] k : KNOWN)
            for (int i = 1; i < k.length; i++) if (p.name.startsWith(k[i])) return k[0];
        for (String o : OTHERS) if (p.name.startsWith(o)) return "LAINNYA";
        return "";
    }
}
