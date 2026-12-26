package com.mora.digcam;

/** Kamera virtual Mora. Semua nilai warna buatan sendiri. */
final class Preset {
    static final int DIGICAM = 0, FILM = 1, TAPE = 2, KHUSUS = 3, REKAM = 4, FX = 5;
    static final String[] CATS = {"DIGI", "FILM", "VIDEO", "KHUSUS", "CCTV", "EFEK"};

    // urutan v: contrast,sat,bright,temp,tint,fade, grain,vignette,aberration,bloom,sharp,soft, scan,leak,mono
    static final int SCAN = 12;
    // urutan e: 0 curve,1 gain, 2-4 shadow, 5-7 highlight, 8 chroma,9 fringe,10 smear,11 barrel,12 flashfx,
    //           13 night,14 tape, 15 halation,16 pixel,17 fisheye,18 dust,19 weave,20 poster,21 beauty
    static final int NIGHT = 13, TAPEFX = 14, HALATION = 15, PIXEL = 16, FISHEYE = 17, DUST = 18, WEAVE = 19, POSTER = 20, BEAUTY = 21;

    final int cat;
    final String name, info;
    final float[] v, e;
    /** Mode rekam analog (0 = bukan): 1 CCTV, 2 fisheye, 3 circuit bent, 4 sync loss, 5 SR11, 6 night vision, 7 SX43,
     *  8 VX1000, 9 TRV tapeless, 10-14 circuit 1-5, 15 datamosh, 16 CCTV tube,
     *  17 A400, 18 Hi8 TRV78E; 19 PRISM dan 20 Solarised Contour adalah varian dari 9 dan 3. */
    int lofi;
    /** Kelompok di Rak Media. */
    String group = "KLASIK";
    /** Koleksi merek dan HP lawas: merek, tahun, megapiksel, bentuk benda (-1 = bukan), tab rak, isi penuh. */
    String brand = "", year = "", spec = "";
    /** Tuning realistis tes31 untuk diagnostik. */
    String realFamily = "", realNote = "";
    int shape = -1, tabHint = -1, cap = -1;

    private Preset lo(int kind) { lofi = kind; return this; }

    /** Efek khusus di shader utama (0 = tidak ada) dan kekuatannya. */
    int style;
    /** Parameter shader serbaguna (kind 21-24) dan gaya OSD; osdStyle -1 = otomatis. */
    float[] fx = new float[16];
    int osdStyle = -1;

    private Preset fx(int osd, float[] x) { osdStyle = osd; fx = x; return this; }
    float amt = 1;

    static Preset make(int cat, String group, String name, String info, float[] v, float[] e) {
        Preset n = new Preset(cat, name, info, v, e);
        n.group = group;
        return n;
    }

    private Preset st(int s) { style = s; return this; }

    /** Bentuk hasil mode rekam; 0 = ikut rasio pilihan. */
    float outAspect() { return lofi == 0 || lofi == 6 || lofi == 17 ? 0 : lofi == 7 ? 16f / 9f : 4f / 3f; }

    private Preset(int cat, String name, String info, float[] v, float[] e) {
        this.cat = cat;
        this.name = name;
        this.info = info;
        this.v = v;
        this.e = e;
    }

    private static Preset p(int cat, String name, String info, float[] v, float[] base, float... extra) {
        float[] e = new float[22];
        System.arraycopy(base, 0, e, 0, base.length);
        for (int i = 0; i + 1 < extra.length; i += 2) e[(int) extra[i]] = extra[i + 1];
        return new Preset(cat, name, info, v, e);
    }

    private static float[] f(float... x) { return x; }

    private static final Preset[] BASE = {
        // ---------------- digicam
        p(DIGICAM, "CCD 2004", "Kamera saku: tajam, dingin",
            f(1.08f,1.10f,.03f,-.025f,.00f,.045f, .06f,.10f,.0008f,.18f,.55f,0, 0,0,0),
            f(.28f,1.04f, .00f,.01f,.02f, .03f,.01f,-.01f, .05f,.22f,.22f,.030f)),
        p(DIGICAM, "CCD WARM", "Hangat ala liburan",
            f(1.07f,1.10f,.02f,.065f,.01f,.04f, .07f,.20f,.001f,.28f,.35f,0, 0,0,0),
            f(.22f,1.02f, .02f,.00f,-.01f, .04f,.02f,-.025f, .06f,.30f,.22f,.030f)),
        p(DIGICAM, "PINK Y2K", "Pastel, glow merah muda",
            f(.97f,1.05f,.03f,.02f,.11f,.06f, .05f,.12f,.0006f,.22f,.10f,.14f, 0,0,0),
            f(.15f,1.02f, .09f,-.01f,.05f, .08f,-.03f,.02f, .03f,.06f,.04f,.012f), BEAUTY, .35f),
        p(DIGICAM, "NIGHT FLASH", "Kontras pesta malam",
            f(1.20f,1.06f,-.01f,-.02f,.00f,.00f, .09f,.42f,.0015f,.35f,.45f,0, 0,0,0),
            f(.25f,.96f, .00f,.00f,.03f, .02f,.02f,.00f, .09f,.45f,.30f,.030f,1f)),
        p(DIGICAM, "CYBER 07", "Digicam 2007, warna nyala",
            f(1.10f,1.20f,.01f,-.015f,.02f,.01f, .05f,.14f,.0012f,.20f,.75f,0, 0,0,0),
            f(.25f,1.03f, -.01f,.01f,.03f, .03f,.01f,-.02f, .04f,.35f,.30f,.022f)),
        p(DIGICAM, "HP 2003", "Kamera HP lawas VGA",
            f(1.10f,.90f,.02f,.01f,-.03f,.06f, .12f,.20f,.002f,.25f,.60f,0, 0,0,0),
            f(.20f,1.03f, .01f,.02f,.00f, -.01f,.02f,-.02f, .12f,.30f,.35f,.015f), PIXEL, 480),
        p(DIGICAM, "SUMMER", "Kulit mulus, cahaya musim panas",
            f(1.00f,1.08f,.05f,.055f,.02f,.07f, .06f,.12f,.0006f,.38f,.10f,.10f, 0,.22f,0),
            f(.14f,1.03f, .02f,.01f,.03f, .05f,.02f,-.04f, .03f,.04f,.00f,.010f), BEAUTY, .75f),
        // ---------------- roll film
        p(FILM, "FILM 200", "Analog lembut",
            f(1.05f,.96f,.01f,.06f,-.02f,.07f, .11f,.28f,.0008f,.18f,0,.15f, 0,.10f,0),
            f(.30f,1.02f, .00f,.03f,.02f, .05f,.02f,-.03f, .04f,0,0,.010f)),
        p(FILM, "GOLD 200", "Kuning keemasan",
            f(1.08f,1.10f,.02f,.085f,-.01f,.05f, .10f,.24f,.0008f,.20f,.10f,.08f, 0,0,0),
            f(.28f,1.02f, .02f,.02f,-.01f, .06f,.03f,-.05f, .05f,0,0,.008f), HALATION, .15f),
        p(FILM, "HIJAU 400", "Bayangan kehijauan",
            f(1.08f,1.04f,.01f,-.01f,-.06f,.05f, .13f,.26f,.001f,.18f,.10f,.08f, 0,0,0),
            f(.30f,1.02f, -.02f,.045f,.01f, .03f,.02f,-.02f, .06f,0,0,.008f)),
        p(FILM, "FILM 800", "Grain tebal",
            f(1.12f,.92f,.00f,-.02f,-.03f,.06f, .20f,.34f,.001f,.20f,0,.10f, 0,0,0),
            f(.35f,1.02f, -.01f,.03f,.03f, .03f,.01f,-.02f, .10f,0,0,.010f)),
        p(FILM, "NEON 800", "Lampu kota berhalo merah",
            f(1.10f,1.08f,.00f,-.08f,.02f,.05f, .16f,.30f,.0012f,.35f,0,.10f, 0,0,0),
            f(.25f,1.03f, -.01f,.02f,.06f, .02f,.00f,.00f, .08f,0,0,.008f), HALATION, .9f),
        p(FILM, "DISPOSABLE", "Sekali pakai, light leak",
            f(1.14f,1.10f,.02f,.085f,.02f,.05f, .14f,.48f,.003f,.30f,0,.20f, 0,.70f,0),
            f(.35f,1.04f, .03f,.01f,-.02f, .06f,.02f,-.04f, .07f,.18f,0,.060f,.55f), DUST, .25f),
        p(FILM, "1998 CAM", "Cetakan foto album 1998",
            f(1.08f,1.06f,.02f,.07f,.03f,.09f, .13f,.34f,.002f,.28f,0,.22f, 0,.35f,0),
            f(.28f,1.02f, .05f,.02f,.02f, .05f,.02f,-.04f, .07f,.10f,0,.030f,.25f), DUST, .5f),
        p(FILM, "INSTANT", "Pudar, hitam terangkat",
            f(.92f,.90f,.05f,.04f,-.01f,.13f, .08f,.25f,.001f,.25f,0,.35f, 0,.15f,0),
            f(.10f,1.03f, .00f,.03f,.05f, .04f,.02f,-.02f, .03f,0,0,.010f)),
        p(FILM, "YAN", "Lembut, pucat, tenang",
            f(.94f,.86f,.05f,-.015f,-.015f,.10f, .09f,.14f,.0006f,.32f,0,.28f, 0,.08f,0),
            f(.12f,1.03f, .00f,.02f,.03f, .03f,.02f,-.01f, .03f,0,0,.008f), BEAUTY, .35f),
        p(FILM, "LOMO", "Warna pekat, sudut gelap",
            f(1.18f,1.28f,-.01f,.02f,.00f,.01f, .11f,.70f,.003f,.18f,.20f,.05f, 0,0,0),
            f(.45f,1.05f, -.02f,.02f,.06f, .07f,.02f,-.06f, .05f,0,0,.025f)),
        p(FILM, "MONO", "Hitam putih pekat",
            f(1.24f,1,0,0,0,.02f, .13f,.35f,0,.15f,.25f,0, 0,0,1),
            f(.50f,1.03f, 0,0,0, 0,0,0, 0,0,.10f,.010f)),
        p(FILM, "SEPIA 1920", "Foto lama kecokelatan",
            f(1.10f,1,.01f,.11f,0,.10f, .16f,.55f,0,.20f,0,.18f, 0,0,1),
            f(.30f,1.02f, .13f,.04f,-.06f, .10f,.05f,-.08f, 0,0,0,.015f), DUST, .8f, WEAVE, .35f),
        // ---------------- tape
        p(TAPE, "DV 98", "Handycam miniDV",
            f(1.04f,1.06f,.01f,-.04f,-.03f,.05f, .09f,.20f,.004f,.20f,.30f,.30f, .35f,0,0),
            f(.25f,1.08f, -.02f,.01f,.05f, .00f,.01f,.01f, .10f,.50f,.55f,.040f)),
        p(TAPE, "VHS", "Kaset jadul",
            f(.96f,1.20f,.02f,.00f,.04f,.08f, .16f,.25f,.009f,.30f,0,.55f, .75f,0,0),
            f(.10f,1.04f, .04f,-.01f,.05f, .02f,.00f,.00f, .14f,.60f,.30f,.020f)),
        p(TAPE, "TAPE CAM", "Camcorder VHS 80-an",
            f(.98f,1.25f,.02f,.03f,.02f,.07f, .12f,.22f,.005f,.25f,.10f,.45f, .40f,0,0),
            f(.10f,1.02f, .03f,.00f,.03f, .09f,.01f,-.02f, .04f,.25f,.15f,.015f), TAPEFX, 1),
        p(TAPE, "HI8 CAM", "Handycam CCD-TRV78E, malam ungu",
            f(1.02f,1.05f,0,0,0,0, 0,.14f,.0012f,.12f,0,.15f, 0,0,0),
            f(.10f,1.03f)).lo(18),
        p(TAPE, "BETA 80", "Pita Beta, warna pudar hangat",
            f(.95f,.92f,.04f,.07f,.03f,.11f, .14f,.30f,.006f,.30f,0,.50f, .55f,0,0),
            f(.08f,1.02f, .05f,.02f,.03f, .04f,.02f,-.03f, .12f,.40f,.40f,.025f), TAPEFX, .75f),
        p(TAPE, "SUPER 8", "Film 8mm, bergetar dan berdebu",
            f(1.08f,1.08f,.02f,.11f,.01f,.08f, .20f,.55f,.002f,.35f,0,.35f, 0,.30f,0),
            f(.25f,1.03f, .05f,.01f,-.04f, .06f,.03f,-.06f, .08f,0,0,.020f), DUST, 1, WEAVE, 1, HALATION, .25f),
        // ---------------- khusus
        p(KHUSUS, "NIGHT VISION", "Malam hijau infra",
            f(1.12f,1,.02f,0,0,0, .16f,.20f,.0015f,.65f,.05f,.42f, .20f,0,0),
            f(0,1.05f, 0,0,0, 0,0,0, 0,0,.20f,.035f), NIGHT, 1).lo(6),
        p(KHUSUS, "FISHEYE", "Lensa cembung ala skate",
            f(1.10f,1.14f,.02f,0,0,.03f, .07f,.20f,.004f,.20f,.35f,0, 0,0,0),
            f(.25f,1.03f, 0,.01f,.02f, .03f,.01f,-.02f, .05f,.20f,.15f,0), FISHEYE, 1),
        p(KHUSUS, "PIXEL", "Kamera saku 8-bit hijau",
            f(1.20f,1,.02f,0,0,0, 0,0,0,0,0,0, 0,0,0),
            f(.20f,1.05f), PIXEL, 128, POSTER, 1),
        // ---------------- rasa digicam lama yang natural
        p(DIGICAM, "RETRO NATURAL", "Warna asli, rasa digicam lama",
            f(1.02f,.97f,.015f,.028f,.005f,.065f, .075f,.18f,.0007f,.20f,.15f,.12f, 0,.06f,0),
            f(.20f,1.02f, .012f,.016f,.020f, .030f,.012f,-.020f, .035f,.05f,.08f,.012f), HALATION, .12f),
        // ---------------- mode rekam analog
        p(REKAM, "CCTV CLEAN", "CCTV 480p, hitam terangkat",
            f(1.02f,.80f,.02f,-.01f,-.02f,.04f, .08f,.20f,.001f,.25f,.10f,.35f, 0,0,0),
            f(.10f,1.08f, .00f,.01f,.02f, .00f,.01f,.00f, .05f,.10f), HALATION, .2f).lo(1),
        p(REKAM, "CCTV FISHEYE", "Fisheye hitam putih berkabut",
            f(1.08f,1,.02f,0,0,.06f, .10f,.10f,.001f,.45f,0,.35f, 0,0,0),
            f(.10f,1.08f), HALATION, .2f).lo(2),
        p(REKAM, "CIRCUIT BENT", "Warna palsu, sinyal rusak",
            f(1.15f,1.5f,0,0,0,0, .08f,.10f,.006f,.20f,.30f,.15f, 0,0,0),
            f(.15f,1.05f)).lo(3),
        p(REKAM, "SYNC MELT", "Gambar meleleh, sinyal hilang",
            f(1.10f,1.25f,.02f,0,0,.03f, .10f,.10f,.006f,.45f,0,.25f, 0,0,0),
            f(.10f,1.12f)).lo(4),
        p(TAPE, "HANDYCAM SR11", "Tapeless lawas, lembut dan pudar",
            f(.93f,.80f,.025f,.012f,0,.07f, .07f,.12f,.002f,.22f,0,.45f, 0,0,0),
            f(.08f,1.08f, .02f,.015f,.02f, .02f,.01f,-.015f, .08f,.12f)).lo(5),
        p(TAPE, "SX43 CCD", "Lampu memanjang, gerak kabur",
            f(1.02f,1.05f,.01f,.025f,.01f,.04f, .09f,.18f,.002f,.35f,0,.40f, 0,0,0),
            f(.14f,1.01f, .00f,.01f,.02f, .02f,.01f,-.01f, .02f,.05f)).lo(7),
        p(TAPE, "VX1000", "MiniDV 3CCD, video skate 90-an",
            f(1.05f,1.12f,0,.012f,0,.01f, .05f,.14f,.0010f,.18f,.55f,0, 0,0,0),
            f(.22f,1.03f, -.01f,.00f,.01f, .02f,.01f,-.01f, .03f,.12f)).lo(8),
        p(REKAM, "TRV TAPELESS", "Thermal rusak, warp, RGB pisah",
            f(1.10f,1.30f,0,0,0,0, .07f,.10f,.003f,.20f,.30f,.10f, 0,0,0),
            f(.12f,1.04f)).lo(9),
        p(REKAM, "CIRCUIT 1", "Sinkron hancur, gambar miring dan bergulir",
            f(1.10f,1.30f,0,0,0,0, .07f,.10f,.003f,.20f,.30f,.10f, 0,0,0),
            f(.12f,1.04f)).lo(10),
        p(REKAM, "CIRCUIT 2", "Negatif dan solarisasi bergaris",
            f(1.10f,1.30f,0,0,0,0, .07f,.10f,.003f,.20f,.30f,.10f, 0,0,0),
            f(.12f,1.04f)).lo(11),
        p(REKAM, "CIRCUIT 3", "Blok data acak, warna pecah",
            f(1.10f,1.30f,0,0,0,0, .07f,.10f,.003f,.20f,.30f,.10f, 0,0,0),
            f(.12f,1.04f)).lo(12),
        p(REKAM, "CIRCUIT 4", "Feedback berekor dan berputar",
            f(1.10f,1.30f,0,0,0,0, .07f,.10f,.003f,.20f,.30f,.10f, 0,0,0),
            f(.12f,1.04f)).lo(13),
        p(REKAM, "CIRCUIT 5", "Baris macet dan warna tertarik",
            f(1.10f,1.30f,0,0,0,0, .07f,.10f,.003f,.20f,.30f,.10f, 0,0,0),
            f(.12f,1.04f)).lo(14),
        p(FILM, "LEICA M6", "Grain halus, kontras lembut",
            f(1.04f,1f,0f,0.015f,0f,0.04f,0.055f,0.18f,0f,0f,0.3f,0.04f,0f,0f,0f),
            f(0.22f,1.02f,0.01f,0.012f,0.015f,0.02f,0.012f,-0.01f)),
        p(FILM, "CONTAX T2", "Flash tajam, warna hangat",
            f(1.14f,1.1f,0f,0.06f,0.005f,0.01f,0.06f,0.28f,0f,0f,0.6f,0f,0f,0f,0f),
            f(0.25f,1.02f,0f,0f,0f,0.04f,0.02f,-0.03f), 12, 0.6f, 15, 0.15f),
        p(FILM, "MJU II", "Flash keras, vignette 90-an",
            f(1.22f,1.08f,0f,0.01f,0.01f,0.01f,0.08f,0.55f,0f,0f,0.4f,0.03f,0f,0f,0f),
            f(0.3f,1.05f,-0.01f,0.01f,0.03f,0f,0f,0f), 12, 1f),
        p(FILM, "YASHICA T4", "Warna pop, lensa tajam",
            f(1.14f,1.32f,0f,0.02f,0.01f,0f,0.055f,0.3f,0f,0f,0.55f,0f,0f,0f,0f),
            f(0.3f,1.02f,0f,0f,0f,0f,0f,0f), 12, 0.3f),
        p(FILM, "CANON AE-1", "35mm klasik",
            f(1.08f,1.05f,0f,0.045f,-0.01f,0.05f,0.11f,0.24f,0f,0f,0.22f,0.08f,0f,0f,0f),
            f(0.25f,1.02f,0f,0.02f,0.015f,0.04f,0.02f,-0.025f)),
        p(FILM, "NIKON FM2", "Tajam, kontras tegas",
            f(1.24f,1.06f,0f,-0.015f,0f,0f,0.08f,0.22f,0f,0f,0.75f,0f,0f,0f,0f),
            f(0.38f,1.02f,0f,0f,0f,0f,0f,0f)),
        p(FILM, "PENTAX K1000", "Lembut dan pudar",
            f(0.93f,0.88f,0f,0.025f,0f,0.12f,0.1f,0.24f,0f,0f,0.05f,0.3f,0f,0f,0f),
            f(0.1f,1.02f,0.02f,0.025f,0.03f,0f,0f,0f)),
        p(FILM, "HASSELBLAD", "Medium format, latar lembut",
            f(1.08f,1.02f,0f,0.01f,0f,0.025f,0.025f,0.14f,0f,0f,0.55f,0f,0f,0f,0f),
            f(0.26f,1.02f,0f,0f,0f,0f,0f,0f)).st(1),
        p(FILM, "ROLLEIFLEX", "TLR, vintage lembut",
            f(1f,0.9f,0f,0.035f,0.01f,0.09f,0.09f,0.3f,0f,0.2f,0.15f,0.18f,0f,0f,0f),
            f(0.18f,1.02f,0f,0f,0f,0.04f,0.025f,-0.02f)).st(1),
        p(FILM, "MAMIYA RB67", "Medium format sinematik",
            f(1.12f,0.96f,0f,0f,0f,0.03f,0.035f,0.26f,0f,0f,0.45f,0f,0f,0f,0f),
            f(0.34f,1.02f,-0.02f,0.015f,0.035f,0.05f,0.02f,-0.035f)).st(1),
        p(FILM, "HOLGA 120", "Tepi buram, light leak",
            f(1.14f,1.12f,0f,0.03f,0f,0.04f,0.12f,0.55f,0.003f,0f,0.1f,0.1f,0f,0.6f,0f),
            f(0.3f,1.02f,0f,0f,0f,0f,0f,0f)).st(20),
        p(FILM, "DIANA F+", "Dreamy, vignette berat",
            f(0.98f,1.18f,0f,0.01f,0.04f,0.08f,0.11f,0.72f,0f,0.35f,0f,0.4f,0f,0f,0f),
            f(0.2f,1.02f,0.02f,0f,0.05f,0f,0f,0f)).st(20),
        p(FILM, "QUICKSNAP", "Sekali pakai, hijau Fuji",
            f(1.12f,1.14f,0f,-0.02f,-0.065f,0.04f,0.13f,0.36f,0f,0f,0.25f,0.08f,0f,0f,0f),
            f(0.3f,1.02f,-0.02f,0.04f,0.02f,0f,0f,0f), 12, 0.45f),
        p(FILM, "SX-70", "Instant lembut kecokelatan susu",
            f(0.9f,0.88f,0f,0.075f,0.01f,0.16f,0.07f,0.28f,0f,0f,0f,0.45f,0f,0f,0f),
            f(0.08f,1.02f,0.05f,0.03f,0.01f,0.04f,0.02f,-0.04f)).st(19),
        p(FILM, "POLAROID 600", "Flash, bingkai putih",
            f(1.1f,0.98f,0f,-0.015f,0.015f,0.09f,0.08f,0.38f,0f,0f,0.1f,0.2f,0f,0f,0f),
            f(0.2f,1.02f,0f,0.02f,0.06f,0f,0f,0f), 12, 0.8f).st(19),
        p(FILM, "INSTAX MINI", "Pastel, flash lembut",
            f(0.94f,1.06f,0.04f,-0.01f,0.025f,0.11f,0.05f,0.18f,0f,0.2f,0.1f,0.18f,0f,0f,0f),
            f(0.1f,1.02f,0f,0f,0f,0f,0f,0f), 12, 0.35f).st(19),
        p(FILM, "PINHOLE", "Lubang jarum, buram dan gelap",
            f(1.1f,0.92f,0f,0.04f,0f,0.06f,0.14f,0.85f,0f,0f,0f,0f,0f,0f,0f),
            f(0.2f,1.02f,0f,0f,0f,0f,0f,0f)).st(2),
        p(FILM, "DAGUERREO", "Pelat perak antik",
            f(1.2f,1f,0f,0f,0f,0.04f,0.09f,0.25f,0f,0f,0.3f,0f,0f,0f,1f),
            f(0.3f,1.02f,0f,0f,0f,0f,0f,0f), 18, 0.5f).st(7),
        p(FILM, "TINTYPE", "Perak cokelat, tepi gelap",
            f(1.22f,1f,0f,0f,0f,0.03f,0.12f,0.3f,0f,0f,0.2f,0.1f,0f,0f,1f),
            f(0.3f,1.02f,0f,0f,0f,0f,0f,0f), 18, 0.8f).st(8),
        p(TAPE, "BOLEX H16", "16mm, grain dan bingkai goyang",
            f(1.1f,1.06f,0f,0.04f,0f,0.05f,0.15f,0.35f,0f,0f,0.15f,0.12f,0f,0f,0f),
            f(0.28f,1.02f,0f,0f,0f,0f,0f,0f), 19, 0.6f, 18, 0.45f),
        p(TAPE, "ARRIFLEX SR", "16mm sinematik",
            f(1.14f,0.94f,0f,0f,0f,0.02f,0.08f,0.28f,0f,0f,0.35f,0f,0f,0f,0f),
            f(0.36f,1.02f,-0.02f,0.02f,0.04f,0.06f,0.02f,-0.04f), 19, 0.2f, 15, 0.2f),
        p(TAPE, "BEAULIEU 4008", "Super 8, kedip dan grain kasar",
            f(1.14f,1.12f,0f,0.05f,0f,0.06f,0.28f,0.5f,0f,0f,0f,0.28f,0f,0f,0f),
            f(0.25f,1.02f,0f,0f,0f,0f,0f,0f), 19, 1f, 18, 0.9f),
        p(TAPE, "CANON 814", "Super 8 hangat lembut",
            f(1f,1.1f,0f,0.1f,0.015f,0.08f,0.17f,0.4f,0f,0.3f,0f,0.38f,0f,0f,0f),
            f(0.2f,1.02f,0f,0f,0f,0.05f,0.02f,-0.05f), 19, 0.7f, 18, 0.35f),
        p(TAPE, "KODAK SUPER8", "Halo merah di cahaya terang",
            f(1.08f,1.18f,0f,0.07f,0.01f,0.06f,0.2f,0.42f,0f,0.4f,0f,0.25f,0f,0f,0f),
            f(0.25f,1.02f,0f,0f,0f,0f,0f,0f), 19, 0.8f, 18, 0.5f, 15, 1f),
        p(TAPE, "KRASNOGORSK K3", "16mm kontras keras",
            f(1.34f,1f,0f,-0.025f,-0.015f,0f,0.2f,0.45f,0f,0f,0.3f,0.05f,0f,0f,0f),
            f(0.5f,1.02f,0f,0f,0f,0f,0f,0f), 19, 0.8f, 18, 0.55f),
        p(TAPE, "VX2100", "3CCD, bersih di cahaya redup",
            f(1.06f,1.12f,0.035f,0f,0f,0f,0.025f,0.1f,0f,0f,0.45f,0f,0f,0f,0f),
            f(0.18f,1.1f,0f,0f,0f,0f,0f,0f)),
        p(TAPE, "CANON XL1", "MiniDV broadcast",
            f(1.1f,1.18f,0f,0.025f,0f,0.02f,0.06f,0.1f,0.0015f,0f,0.7f,0f,0.2f,0f,0f),
            f(0.2f,1.02f,0f,0f,0f,0f,0f,0f)),
        p(TAPE, "DVX100", "24p sinematik",
            f(1.1f,0.94f,0f,0.01f,0f,0.04f,0.05f,0.22f,0f,0f,0.2f,0.12f,0f,0f,0f),
            f(0.38f,1.02f,-0.01f,0.01f,0.03f,0.04f,0.015f,-0.03f), 15, 0.12f),
        p(TAPE, "JVC VHS-C", "Garis tracking bergerak",
            f(0.96f,1.15f,0f,0f,0.025f,0.09f,0.17f,0.22f,0.009f,0f,0f,0.5f,1f,0f,0f),
            f(0f,1.02f,0f,0f,0f,0f,0f,0f), 14, 1f, 8, 0.1f),
        p(TAPE, "PANASONIC M7", "VHS pudar",
            f(0.9f,0.72f,0f,0.02f,0.01f,0.17f,0.15f,0.26f,0.006f,0f,0f,0.55f,0.45f,0f,0f),
            f(0f,1.02f,0.02f,0.02f,0.04f,0f,0f,0f), 14, 0.85f, 8, 0.07f),
        p(TAPE, "BETACAM SP", "Broadcast analog bersih",
            f(1.07f,1.1f,0f,-0.005f,0f,0.035f,0.05f,0.1f,0.002f,0.15f,0.5f,0.06f,0.12f,0f,0f),
            f(0.18f,1.02f,0f,0f,0f,0f,0f,0f), 14, 0.18f),
        p(TAPE, "IKEGAMI TUBE", "Lampu meninggalkan garis vertikal",
            f(1.04f,1.1f,0f,0.01f,0.015f,0.07f,0.09f,0.22f,0.004f,0.7f,0.1f,0.35f,0.25f,0f,0f),
            f(0f,1.02f,0f,0f,0f,0f,0f,0f), 10, 1f, 15, 0.3f, 14, 0.25f),
        p(REKAM, "CCTV TUBE", "Bloom dan bayangan terbakar",
            f(1.06f,0.55f,0f,-0.01f,-0.02f,0.05f,0.1f,0.35f,0f,0.6f,0f,0.25f,0f,0f,0f),
            f(0f,1.02f,0f,0f,0f,0f,0f,0f), 11, 0.08f).lo(16),
        p(TAPE, "PXL2000", "Piksel kasar hitam putih",
            f(1.3f,1f,0f,0f,0f,0.04f,0.08f,0.3f,0f,0f,0.2f,0f,0.3f,0f,1f),
            f(0f,1.02f,0f,0f,0f,0f,0f,0f), 16, 160f).st(17),
        p(TAPE, "MAVICA", "JPEG disket, kotak-kotak",
            f(1.1f,1.16f,0f,-0.01f,0f,0.02f,0.04f,0.12f,0.002f,0f,0.8f,0f,0f,0f,0f),
            f(0.15f,1.02f,0f,0f,0f,0f,0f,0f)).st(16),
        p(FX, "THERMAL", "Kamera panas warna palsu",
            f(1.1f,1f,0f,0f,0f,0f,0.03f,0.1f,0f,0f,0f,0.25f,0f,0f,0f),
            f(0f,1.02f,0f,0f,0f,0f,0f,0f)).st(3),
        p(FX, "CROSS PROCESS", "Lomography, warna silang",
            f(1.14f,1.2f,0f,0f,0f,0.01f,0.09f,0.35f,0f,0f,0.25f,0f,0f,0f,0f),
            f(0.2f,1.02f,0f,0f,0f,0f,0f,0f)).st(4),
        p(FX, "AEROCHROME", "Infrared, daun jadi merah",
            f(1.1f,1.14f,0f,0f,0f,0.01f,0.09f,0.25f,0f,0f,0.3f,0f,0f,0f,0f),
            f(0.2f,1.02f,0f,0f,0f,0f,0f,0f)).st(5),
        p(FX, "CYANOTYPE", "Cetak biru",
            f(1.14f,1f,0f,0f,0f,0.02f,0.1f,0.28f,0f,0f,0.2f,0.05f,0f,0f,0f),
            f(0f,1.02f,0f,0f,0f,0f,0f,0f)).st(6),
        p(FX, "RISOGRAPH", "Halftone dua tinta",
            f(1.18f,1.1f,0f,0f,0f,0f,0.05f,0.05f,0f,0f,0.3f,0f,0f,0f,0f),
            f(0f,1.02f,0f,0f,0f,0f,0f,0f)).st(9),
        p(FX, "DATAMOSH", "Gambar lengket dan terseret",
            f(1.08f,1.15f,0f,0f,0f,0f,0.05f,0.1f,0f,0f,0.2f,0f,0f,0f,0f),
            f(0f,1.02f,0f,0f,0f,0f,0f,0f)).lo(15),
        p(FX, "PIXEL SORT", "Piksel terang meleleh ke bawah",
            f(1.12f,1.15f,0f,0f,0f,0f,0.03f,0.12f,0f,0f,0.2f,0f,0f,0f,0f),
            f(0f,1.02f,0f,0f,0f,0f,0f,0f)).st(10),
        p(FX, "ASCII CAMERA", "Gambar dari huruf dan simbol",
            f(1.2f,1.1f,0f,0f,0f,0f,0f,0.05f,0f,0f,0f,0f,0f,0f,0f),
            f(0f,1.02f,0f,0f,0f,0f,0f,0f)).st(11),
        p(FX, "KALEIDOSCOPE", "Prisma enam sisi",
            f(1.08f,1.18f,0f,0f,0f,0f,0.03f,0.15f,0.002f,0f,0.3f,0f,0f,0f,0f),
            f(0f,1.02f,0f,0f,0f,0f,0f,0f)).st(12),
        p(FX, "LENSBABY", "Fokus miring berputar",
            f(1.08f,1.1f,0f,0.02f,0f,0.02f,0.04f,0.3f,0f,0.25f,0.3f,0f,0f,0f,0f),
            f(0f,1.02f,0f,0f,0f,0f,0f,0f)).st(13),
        p(FX, "ANAMORPHIC", "Flare biru dan layar lebar",
            f(1.12f,0.98f,0f,-0.01f,0f,0.02f,0.05f,0.24f,0f,0f,0.25f,0f,0f,0f,0f),
            f(0.3f,1.02f,-0.02f,0.02f,0.05f,0.04f,0.02f,-0.02f)).st(14),
        p(FX, "SPLIT DIOPTER", "Dua bidang fokus",
            f(1.08f,1.04f,0f,0f,0f,0.02f,0.04f,0.18f,0f,0f,0.35f,0f,0f,0f,0f),
            f(0f,1.02f,0f,0f,0f,0f,0f,0f)).st(15),
        p(REKAM, "CIRCUIT A400", "Siluet hitam, neon, garis CCD",
            f(1.08f,1.10f,0,0,0,0, 0,.05f,0,0,.20f,0, 0,0,0),
            f(0,1.02f)).lo(17),
        p(REKAM, "AUDIO BEND", "Glitch mengikuti suara",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(2, f(0.15f,1.2f,0f,0.4f,0.2f,0.3f,0.4f,0.1f,1f,1f,1f,1f,0f,0f,0f,0f)),
        p(REKAM, "CCTV PIGEON", "CCTV tersembunyi, ada merpati mainan",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(4, f(0.75f,0.6f,-0.3f,0.7f,0.3f,0.3f,0.2f,1f,0f,0f,0f,0f,0f,0.15f,1f,0f)),
        p(REKAM, "TOY BENT", "Kamera mainan murah yang dibengkokkan",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(0, f(0.55f,1.45f,0.3f,0.6f,0f,0.35f,0.4f,0.6f,0.7f,0.7f,0.7f,0.15f,0f,0f,0f,0f)),
        p(REKAM, "PISTOL RIG", "Rig genggam, circuit bent, LED merah",
            f(1.15f,1.5f,0,0,0,0, .08f,.10f,.006f,.20f,.30f,.15f, 0,0,0),
            f(.15f,1.05f)).lo(3),
        p(REKAM, "SMX-F300 BENT", "Samsung flash cam di-rewire",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(2, f(0.35f,1.3f,-0.2f,0.5f,0.5f,0.2f,0.7f,0.5f,0.9f,0.4f,0.5f,0.6f,0f,0f,0f,0f)),
        p(REKAM, "COOLPIX 3100 BENT", "Nikon 3MP yang dibengkokkan",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(0, f(0.2f,1.3f,0.1f,0.45f,0f,0.5f,0.3f,0.2f,1f,0.1f,1f,0.3f,0f,0f,0f,0f)),
        p(TAPE, "PVX2170", "3CCD DVCAM 60i, warna skate",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(2, f(0.08f,1.35f,0.1f,0.15f,1f,0.15f,0.1f,0.1f,0f,0f,0f,0f,0f,0f,0f,0f)),
        p(TAPE, "HVX202 ZOMBIE TV", "Direkam ulang dari tabung CRT",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(22).fx(2, f(0.3f,1.15f,0f,0.3f,0.2f,0.8f,0.3f,0f,0f,0f,0f,0f,0f,0f,0f,0f)),
        p(TAPE, "EASYCAP CHAIN", "Composite RCA ke USB capture",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(13, f(0.7f,1.15f,0.1f,0.45f,0.6f,0.2f,1f,0.8f,0f,0f,0f,0f,0f,0f,0f,0f)),
        p(TAPE, "TRV9", "MiniDV 3CCD ringkas, warna tegas",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(7, f(0.12f,1.2f,0.05f,0.2f,0.4f,0.15f,0.15f,0.1f,0f,0f,0f,0f,0f,0f,0f,0f)),
        p(TAPE, "TRV107", "Handycam 8mm rumahan",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(7, f(0.5f,1.05f,0.2f,0.5f,0.4f,0.3f,0.5f,0.2f,0f,0f,0f,0f,0f,0f,0f,0f)),
        p(TAPE, "TRV240E D8", "Digital8, CCD lembut",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(7, f(0.45f,1f,0f,0.3f,0.3f,0.25f,0.25f,0.4f,0f,0f,0f,0f,0f,0f,0f,0f)),
        p(TAPE, "CCD-TRV21E", "Video8 PAL, hangat pudar",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(7, f(0.65f,0.85f,0.45f,0.6f,0.5f,0.35f,0.6f,0.1f,0f,0f,0f,0f,0f,0f,0f,0f)),
        p(TAPE, "PC330", "MiniDV mungil 3MP",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(7, f(0.1f,1.1f,-0.15f,0.2f,0.25f,0.2f,0.1f,0.15f,0f,0f,0f,0f,0f,0f,0f,0f)),
        p(TAPE, "FISHEYE CAM", "Barrel oval, sudut gelap",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(1, f(0.2f,1.12f,0.05f,0.2f,0.3f,0.2f,0.15f,0.1f,0f,0f,0f,0f,0f,1f,0f,0f)),
        p(TAPE, "NV-GS320", "MiniDV bersih, OSD manual, timecode",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(6, f(0.06f,1.08f,0f,0.12f,0.25f,0.1f,0.08f,0.05f,0f,0f,0f,0f,0f,0f,0f,0f)),
        p(TAPE, "CCD SMEAR", "Lampu menembus frame dengan garis",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(23).fx(1, f(0.2f,1.05f,0f,0.25f,0f,0.8f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f)),
        p(TAPE, "CAMCORDER LCD", "Merekam layar flip-out",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(24).fx(2, f(0.25f,1.05f,0f,0.3f,0f,0.3f,0.2f,0f,0f,0f,0f,0f,0f,0f,0f,0f)),
        p(TAPE, "DIRTY HEAD", "Head tape kotor, warna bocor",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(2, f(0.45f,1.55f,0.1f,0.45f,0.4f,0.2f,2.2f,0.1f,0f,0f,0f,0.25f,0f,0f,0f,0f)),
        p(TAPE, "ANALOG HORROR", "VHS log, SIGNAL LOST",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(9, f(0.6f,0.45f,-0.15f,0.8f,0.6f,0.3f,0.7f,0.2f,0f,0f,0f,0.45f,0f,0f,0f,1f)),
        p(TAPE, "MINIDV TC BREAK", "Label tulisan tangan, time code putus",
            f(1.04f,1.02f,0,0,0,0, 0,.08f,.001f,.10f,.05f,.06f, 0,0,0),
            f(.12f,1.02f)).lo(21).fx(8, f(0.15f,1.1f,0f,0.25f,0.4f,0.15f,0.15f,0.25f,0f,0f,0f,0f,0f,0f,0f,0.15f)),
    };

    private static Preset natural() {
        Preset n = p(DIGICAM, "NATURAL", "Tanpa olahan warna",
            f(1,1,0,0,0,0, 0,0,0,0,0,0, 0,0,0),
            f(0,1));
        n.realFamily = "Natural";
        n.realNote = "acuan tanpa olahan";
        return n;
    }

    /** Preset lama, lalu tambahan, lalu NATURAL (acuan untuk kekuatan filter) paling akhir. */
    static final Preset[] ALL = Extra.merge(BASE, natural());

    static int index(String name, int fallback) {
        for (int i = 0; i < ALL.length; i++) if (ALL[i].name.equals(name)) return i;
        return fallback;
    }

    /**
     * Preset siap pakai: k = kekuatan filter, beauty = halus kulit dari menu (0..1),
     * dust = 0 ikut kamera, 1 selalu ada, 2 tanpa debu.
     */
    Preset look(float k, float beauty, int dust) {
        Preset n = ALL[ALL.length - 1];
        float[] nv = new float[v.length], ne = new float[e.length];
        for (int i = 0; i < v.length; i++) nv[i] = n.v[i] + (v[i] - n.v[i]) * k;
        for (int i = 0; i < e.length; i++) ne[i] = n.e[i] + (e[i] - n.e[i]) * k;
        ne[PIXEL] = e[PIXEL]; // jumlah kotak piksel tidak ikut dilemahkan
        ne[BEAUTY] = Math.max(ne[BEAUTY], beauty);
        if (dust == 1) ne[DUST] = Math.max(ne[DUST], .7f);
        else if (dust == 2) ne[DUST] = 0;
        Preset out = new Preset(cat, name, info, nv, ne);
        out.lofi = lofi;
        out.group = group;
        out.brand = brand;
        out.year = year;
        out.spec = spec;
        out.shape = shape;
        out.tabHint = tabHint;
        out.cap = cap;
        out.style = style;
        out.fx = fx;
        out.osdStyle = osdStyle;
        out.realFamily = realFamily;
        out.realNote = realNote;
        out.amt = Math.max(0, Math.min(1, k));
        return out;
    }
}
