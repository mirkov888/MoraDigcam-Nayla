package com.mora.digcam;

import android.graphics.Bitmap;
import android.graphics.SurfaceTexture;
import android.opengl.*;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.Surface;
import java.nio.ByteBuffer;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Thread GL: preview kamera, rekaman video, dan proses foto. */
final class Renderer {
    interface Ready { void ready(SurfaceTexture st); }
    interface Done { void done(Bitmap b); }

    private final HandlerThread thread = new HandlerThread("gl");
    private final Handler h;
    private EGLDisplay dpy; private EGLContext ctx; private EGLConfig cfg;
    private EGLSurface pbuf, win = EGL14.EGL_NO_SURFACE, rec = EGL14.EGL_NO_SURFACE;
    private Gl live, still;
    private int oesTex, stampTex, zooTex;
    private boolean zooShown, zooRecord;
    private SurfaceTexture st;
    private final float[] tm = new float[16];
    private final int[] size = new int[2];
    private int recW, recH;
    private long recPeriod, recStart, recSlot;
    private int recCount;
    private final int[] up = new int[2];
    private int upW, upH;
    private boolean released;

    // diubah dari thread UI
    volatile Preset preset = Preset.ALL[0];
    volatile boolean mirror, flash;
    volatile float aspect = 3f / 4f;
    volatile float glitch;
    // mode rekam analog
    volatile float bend = .5f;
    volatile boolean bw, fish;
    volatile boolean prism, contour;
    volatile int palette;
    volatile float level = 1;
    volatile boolean timecode, stretch, tapeless;
    volatile int rotate;
    /** Resep panel bend; null = pola asli preset. */
    volatile float[] rig;
    /** BEND ADVANCE; null = tidak dipakai, hasil sama seperti panel saja. */
    volatile BendLab lab;
    volatile float labFps;
    /** Alat virtual (capture, lensa, flash, film, support); null = tidak ada. */
    volatile RigFx.Params gear;
    /** Untuk hasil foto (flash hanya menyala sesaat). */
    volatile RigFx.Params stillGear;
    volatile boolean noGear;
    /** Layar lain menutupi kamera: tidak perlu menggambar. */
    volatile boolean covered;
    /** Gyro EIS: crop 0..0.18 dan geser UV dari MainActivity; preview = hasil. */
    volatile float stabCrop, stabX, stabY;
    /** Zoom visual GPU 120Hz: sisa zoom yang belum dikejar HAL, 1 = pas. */
    volatile float gpuZoom = 1f;
    volatile int filterPasses = 1;
    // tes24 adaptif: level 0 penuh .. 3 paling ringan, dari waktu render nyata
    volatile int adaptLevel; volatile float frameMs;
    private float emaMs; private long adaptAt; private Preset adaptPreset;
    private static final int[] PV_CAP = {1080, 900, 720, 540};
    private static final int[] REC_CAP = {720, 600, 480, 360};
    private static final float[] LOFI_K = {1f, .85f, .7f, .55f};
    // tes25 VHS/HP Lawas: era lofi memang resolusi rendah, cap lebih agresif.
    // Hi8 (lofi 18) dikecualikan: tampilan dipertahankan persis seperti tes24.
    private static final int[] PV_LEG = {720, 600, 480, 360};
    private static final int[] REC_LEG = {600, 480, 360, 288};
    private static final float[] LOFI_LEG = {.85f, .7f, .55f, .45f};
    volatile boolean legacy; volatile String legacyLabel = "-";
    // tes26: preset berat non-legacy (bloom/halation/beauty/style disc/kuwahara/
    // bend lab/gear) dapat jalur lite + cap menengah + adaptif lebih cepat.
    // Hi8 (lofi 18) dikecualikan total: cap, lite, ambang sama seperti tes24/25.
    private static final int[] PV_HEAVY = {900, 720, 540, 420};
    private static final int[] REC_HEAVY = {600, 480, 360, 288};
    volatile boolean heavy; volatile String heavyLabel = "-";
    static boolean isHeavy(Preset p) {
        if (p.lofi == 18) return false; // HI8 CAM jangan diubah
        if (p.style != 0) return true;
        if (p.v[9] > .12f || p.e[Preset.HALATION] > .05f || p.e[Preset.BEAUTY] > .05f) return true;
        if (p.e[10] > .3f || p.e[Preset.PIXEL] > .3f || p.e[Preset.FISHEYE] > .3f) return true;
        return p.lofi != 0; // mode rekam analog/bend multi-pass
    }
    static boolean isLegacy(Preset p) {
        if (p.lofi == 18) return false; // HI8 CAM jangan diubah
        if ("HP LAWAS".equals(p.group) || p.tabHint == 4) return true;
        if (p.e[Preset.TAPEFX] > 0 || p.v[Preset.SCAN] >= .3f) return true;
        String n = p.name;
        return n.contains("VHS") || n.contains("TAPE") || n.contains("VIDEO8") || n.contains("BETA")
            || n.contains("UMATIC") || n.contains("HEAD CLOG") || n.contains("DROPOUT")
            || n.contains("STICKY SHED") || n.contains("CREASED") || n.contains("EASYCAP")
            || n.contains("ANALOG HORROR") || n.contains("DIRTY HEAD") || n.contains("CAMRIP");
    }
    private int pvCap() { return (legacy ? PV_LEG : heavy ? PV_HEAVY : PV_CAP)[adaptLevel]; }
    private int recCap() { return (legacy ? REC_LEG : heavy ? REC_HEAVY : REC_CAP)[adaptLevel]; }
    private final float[] scScratch = new float[2], crScratch = new float[2];
    private float[] stabCr(float[] cr) {
        float k = (1f - Math.max(0f, Math.min(.18f, stabCrop))) / Math.max(.5f, Math.min(2f, gpuZoom));
        // geser gyro dibatasi margin crop supaya sample tidak keluar tepi
        // (streak clamp); Hi8 dipertahankan persis, tanpa batas baru
        if (preset.lofi == 18) { live.shiftX = stabX; live.shiftY = stabY; }
        else {
            float mx = Math.max(0f, (1f - cr[0] * k) / 2f - .002f);
            float my = Math.max(0f, (1f - cr[1] * k) / 2f - .002f);
            live.shiftX = Math.max(-mx, Math.min(mx, stabX));
            live.shiftY = Math.max(-my, Math.min(my, stabY));
        }
        scScratch[0] = cr[0] * k; scScratch[1] = cr[1] * k;
        return scScratch;
    }
    volatile long recFrames, recDropped, previewFrames, recSkipped, recDurMs; volatile int effectW, effectH, recFps; private long statAt, statFrames;
    private RigFx rigFx;
    private final int[] gearFb = new int[2], rawFb = new int[2], finalFb = new int[2];
    private int gearW, gearH;
    private final java.util.Random chance = new java.util.Random();

    private float seconds() { return (System.nanoTime() - takeStart) / 1000000L % 600000L / 1000f; }

    /** Gambar non-rekam lewat FBO lalu lapisan alat, ke permukaan yang sedang aktif. */
    private int gearedTex(RigFx.Params g, float[] cr, float seed, Preset p, int w, int h, boolean monitor, int capOverride) {
        int fw = w, fh = h, low = Math.min(w, h);
        // preview saat rekam dihitung lebih kecil (master rekaman tidak berubah):
        // GPU fokus ke encoder, layar tetap mulus
        int cap = capOverride > 0 ? capOverride : monitor && !EGL14.EGL_NO_SURFACE.equals(rec) ? recCap() : pvCap();
        if (low > cap) { fw = w * cap / low / 2 * 2; fh = h * cap / low / 2 * 2; }
        if (fw != gearW || fh != gearH) {
            drop(rawFb, 0);
            target(rawFb, 0, fw, fh);
            gearW = fw; gearH = fh;
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, rawFb[0]);
        float[] sc = stabCr(cr);
        live.draw(oesTex, stampTex, tm, sc[0], sc[1], mirror, true, fw, fh, p, seed, flash);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        if (rigFx == null) rigFx = new RigFx();
        rigFx.edgeFix = p.lofi == 18 ? 0 : 1;
        // baris pertama FBO = atas gambar, jadi dibalik saat ke layar
        if (finalFb[0] == 0 || finalSize[0] != fw || finalSize[1] != fh) {
            drop(finalFb, 0);
            target(finalFb, 0, fw, fh);
            finalSize[0] = fw; finalSize[1] = fh;
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, finalFb[0]);
        rigFx.draw(rawFb[1], g, seconds(), fw, fh, fw * 720 / Math.max(720, Math.max(fw, fh)), fh * 720 / Math.max(720, Math.max(fw, fh)), monitor);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        effectW = fw; effectH = fh; return finalFb[1];
    }
    private void geared(RigFx.Params g, float[] cr, float seed, Preset p, int w, int h, boolean monitor) { post.blit(gearedTex(g, cr, seed, p, w, h, monitor, 0), 0, w, h); }

    private final int[] finalSize = new int[2];

    /** Sekali pakai: gambar kecil frame berikutnya untuk resep. */
    volatile Done thumb;
    private LabFx labFx;
    private final int[] exFb = new int[4], moshFb = new int[4], ring = new int[26];
    private int ringAt, ringCount, moshAt;
    private boolean moshing;
    private final int[] labFb = new int[4], holdFb = new int[2], finFb = new int[2];
    private final float[] labDepth = new float[16];
    private final float[] labValues = new float[BendLab.NT];
    private int fpsFrames;
    private long labTime, fpsTime;
    private boolean labFresh = true;
    private volatile float takeSeed;
    private volatile float[] dna = {.5f, .5f, .5f, .5f};
    private volatile long takeStart = System.nanoTime();
    private volatile float[] knobs = {1, 1, 1, 1, 1, 1, 1};
    private Bend post;
    private int blankTex;
    private final int[] baseFb = new int[2], outFb = new int[4]; // {fb, tex} / {fbA, texA, fbB, texB}
    private int lofiW, lofiH, flipFb;
    private final int[] pvFb = new int[2]; private int pvW, pvH;
    private boolean fresh;

    Renderer(final Ready cb) {
        thread.setPriority(Thread.MAX_PRIORITY); thread.start();
        h = new Handler(thread.getLooper());
        h.post(new Runnable() { public void run() {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_DISPLAY);
            init();
            st = new SurfaceTexture(oesTex);
            st.setOnFrameAvailableListener(new SurfaceTexture.OnFrameAvailableListener() {
                public void onFrameAvailable(SurfaceTexture s) { frame(); }
            }, h);
            cb.ready(st);
        }});
    }

    private void init() {
        dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
        int[] ver = new int[2];
        EGL14.eglInitialize(dpy, ver, 0, ver, 1);
        int[] attr = {EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT | EGL14.EGL_PBUFFER_BIT,
                0x3142 /* EGL_RECORDABLE_ANDROID */, 1, EGL14.EGL_NONE};
        EGLConfig[] c = new EGLConfig[1];
        int[] n = new int[1];
        EGL14.eglChooseConfig(dpy, attr, 0, c, 0, 1, n, 0);
        cfg = c[0];
        ctx = EGL14.eglCreateContext(dpy, cfg, EGL14.EGL_NO_CONTEXT, new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE}, 0);
        pbuf = EGL14.eglCreatePbufferSurface(dpy, cfg, new int[]{EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE}, 0);
        current(pbuf);
        live = new Gl(true);
        still = new Gl(false);
        oesTex = Gl.texture(Gl.OES);
        zooTex = Gl.texture(GLES20.GL_TEXTURE_2D);
        stampTex = Gl.texture(GLES20.GL_TEXTURE_2D);
        upload(stampTex, Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888));
        post = new Bend();
        blankTex = Gl.texture(GLES20.GL_TEXTURE_2D);
        upload(blankTex, Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888));
    }

    /** Nomor seed yang sama selalu memberi pola gangguan yang sama. */
    void setSeed(int n) {
        java.util.Random r = new java.util.Random(n * 7919L + 17);
        r.nextFloat();
        takeSeed = r.nextFloat() * 90;
        dna = new float[]{r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat()};
    }

    /** Waktu pola diulang dari nol saat rekaman mulai. */
    void newTake() { takeStart = System.nanoTime(); }

    void setKnobs(float[] k) { knobs = k.clone(); }

    /** Varian dalam satu preset memakai cabang shader sendiri. */
    private int kind(Preset p) {
        if (p.lofi != 0 && rig != null) return 25;
        return p.lofi == 9 && prism ? 19 : p.lofi == 3 && contour ? 20 : p.lofi;
    }

    /** Masukkan hasil matriks: knob panel digerakkan langsung, sisanya ke lapisan lab. */
    private void modulate(BendLab l, Preset p, BendLab.Block[] chain) {
        float[] x = rig;
        boolean panel = x != null && p.lofi != 0;
        for (int t = 0; t < BendLab.NT; t++) labValues[t] = 0;
        for (int t = 0; t < 3; t++) {
            if (!l.connected(t)) continue;
            if (panel) {
                int flag = t == 0 ? 0 : t == 1 ? 2 : 5, value = t == 0 ? 1 : t == 1 ? 3 : 6;
                float v = l.value(t, post.fxp[flag] > 0 ? post.fxp[value] : 0);
                post.fxp[flag] = v > 0 ? 1 : 0;
                post.fxp[value] = v;
            } else if (t < 2) labValues[t] = l.value(t, 0);
        }
        labValues[8] = l.value(8, l.base[8]); labValues[10] = l.value(10, l.base[10]); labValues[11] = l.value(11, l.base[11]);
        for (int t = BendLab.MOSH; t < BendLab.NT; t++) labValues[t] = l.value(t, l.base[t]);
        if (l.hit > 0) labValues[BendLab.MOSH] = 1;
        for (int n = 0; n < chain.length && n < labDepth.length; n++) {
            BendLab.Block b = chain[n];
            // LELEH: kalau knob panel dipakai, matriks menggerakkan knob itu, bukan blok
            labDepth[n] = b.type == 3 && panel ? b.depth : l.value(BendLab.BLOCK_TARGET[b.type], b.depth);
        }
    }

    /** Siapkan parameter preset serbaguna, termasuk varian dan volume suara. */
    private void params(Preset p, int vw, int vh) {
        System.arraycopy(p.fx, 0, post.fxp, 0, 16);
        if (stretch && "EASYCAP CHAIN".equals(p.name)) post.fxp[12] = 1;
        if (tapeless && "FISHEYE CAM".equals(p.name)) { post.fxp[0] = .65f; post.fxp[6] = .9f; post.fxp[7] = 1; }
        post.level = "AUDIO BEND".equals(p.name) ? level : 1;
        post.timecode = timecode && "NV-GS320".equals(p.name);
        float[] x = rig;
        if (x != null && p.lofi != 0) {
            System.arraycopy(x, 0, post.fxp, 0, 16);
            post.knobs[4] = x[16];
            post.knobs[5] = x[17];
            post.timecode = false;
        }
        post.vw = vw;
        post.vh = vh;
        post.edgeFix = p.lofi == 18 ? 0 : 1; // Hi8 visual jangan diubah
    }

    /** Ukuran hasil mode rekam (kelas 480p). */
    static int[] lofiSize(Preset p, float aspect) {
        float a = p.outAspect() == 0 ? aspect : p.outAspect();
        if (a > 1.5f) return new int[]{848, 480};
        if (a > 1.2f) return new int[]{640, 480};
        int h = Math.round(480 / a / 16f) * 16;
        return new int[]{480, h};
    }

    private static void target(int[] fbTex, int at, int w, int h) {
        int t = Gl.texture(GLES20.GL_TEXTURE_2D);
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null);
        int[] fb = new int[1];
        GLES20.glGenFramebuffers(1, fb, 0);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fb[0]);
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, t, 0);
        fbTex[at] = fb[0];
        fbTex[at + 1] = t;
    }

    private static void drop(int[] fbTex, int at) {
        if (fbTex[at] != 0) GLES20.glDeleteFramebuffers(1, fbTex, at);
        if (fbTex[at + 1] != 0) GLES20.glDeleteTextures(1, fbTex, at + 1);
        fbTex[at] = fbTex[at + 1] = 0;
    }

    /** Sesudah rantai routing: pixel sort, datamosh, telat kanal, geometri. */
    private int extras(BendLab l, int tex, float time) {
        float[] v = labValues;
        float[] g = {v[BendLab.CRT], v[BendLab.BARREL], v[BendLab.WAVEV], v[BendLab.WAVEH]};
        float[] m = {v[BendLab.ROLL], 0, l.sortLimit, l.sortDir};
        float[] md = {l.bloom, l.melt, 0, 0};
        int w = lofiW, h = lofiH, i = 0;
        if (v[BendLab.SORT] > 0) {
            if (exFb[0] == 0) { target(exFb, 0, w, h); target(exFb, 2, w, h); }
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, exFb[i * 2]);
            labFx.extra(7, v[BendLab.SORT], g, m, l.sortDark ? 1 : 0, time, tex, tex, tex, tex, tex, w, h, w, h);
            tex = exFb[i * 2 + 1]; i = 1 - i;
        }
        if (v[BendLab.MOSH] > 0) {
            if (moshFb[0] == 0) { target(moshFb, 0, w, h); target(moshFb, 2, w, h); moshing = false; }
            int to = moshAt * 2;
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, moshFb[to]);
            if (!moshing) labFx.stamp(tex, blankTex, w, h);
            else labFx.extra(8, v[BendLab.MOSH], g, md, 0, time, tex, moshFb[2 - to + 1], holdFb[1], tex, tex, w, h, w, h);
            moshing = true;
            moshAt = 1 - moshAt;
            tex = moshFb[to + 1];
        } else moshing = false;
        int dr = l.delayR, dg = l.delayG, db = l.delayB;
        if (dr + dg + db > 0) {
            if (ring[0] == 0) { for (int k = 0; k < 13; k++) target(ring, k * 2, w, h); ringCount = 0; }
            ringAt = (ringAt + 1) % 13;
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, ring[ringAt * 2]);
            labFx.stamp(tex, blankTex, w, h);
            ringCount = Math.min(13, ringCount + 1);
            if (exFb[0] == 0) { target(exFb, 0, w, h); target(exFb, 2, w, h); }
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, exFb[i * 2]);
            labFx.extra(10, 0, g, m, 0, time, tex, tex, past(dr), past(dg), past(db), w, h, w, h);
            tex = exFb[i * 2 + 1]; i = 1 - i;
        }
        if (g[0] + g[1] + g[2] + g[3] + v[BendLab.ROLL] > 0) {
            if (exFb[0] == 0) { target(exFb, 0, w, h); target(exFb, 2, w, h); }
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, exFb[i * 2]);
            labFx.extra(9, 0, g, m, 0, time, tex, tex, tex, tex, tex, w, h, w, h);
            tex = exFb[i * 2 + 1];
        }
        return tex;
    }

    private int past(int back) { return ring[((ringAt - Math.min(back, ringCount - 1) + 13) % 13) * 2 + 1]; }

    /** Satu frame mode rekam: olah sekali di 480p, lalu gambar yang sama ke layar dan video. */
    private void lofiFrame(Preset p, float seed) {
        int[] s = lofiSize(p, aspect);
        float lk = (legacy ? LOFI_LEG : heavy ? LOFI_LEG : LOFI_K)[adaptLevel]; // tes26 bend berat skala era lofi, Hi8 heavy=false tetap LOFI_K
        if (lk < 1f) { s[0] = Math.max(240, Math.round(s[0] * lk / 2) * 2); s[1] = Math.max(240, Math.round(s[1] * lk / 2) * 2); }
        if (s[0] != lofiW || s[1] != lofiH) {
            lofiW = s[0]; lofiH = s[1];
            drop(baseFb, 0); drop(outFb, 0); drop(outFb, 2);
            target(baseFb, 0, lofiW, lofiH);
            target(outFb, 0, lofiW, lofiH);
            target(outFb, 2, lofiW, lofiH);
            fresh = true;
            drop(labFb, 0); drop(labFb, 2); drop(holdFb, 0); drop(finFb, 0);
            drop(gearFb, 0); drop(exFb, 0); drop(exFb, 2); drop(moshFb, 0); drop(moshFb, 2);
            for (int i = 0; i < 13; i++) drop(ring, i * 2);
            ringCount = 0; moshing = false;
            labFresh = true;
        }
        BendLab l = lab;
        boolean modded = l != null && p.lofi != 0 && l.active();
        if (modded && finFb[0] == 0) {
            target(labFb, 0, lofiW, lofiH);
            target(labFb, 2, lofiW, lofiH);
            target(holdFb, 0, lofiW, lofiH);
            target(finFb, 0, lofiW, lofiH);
            labFresh = true;
        }
        long nano = System.nanoTime();
        if (l != null) l.step((nano - labTime) / 1e9f);
        labTime = nano;
        fpsFrames++;
        if (nano - fpsTime > 1000000000L) {
            labFps = fpsFrames * 1e9f / (nano - fpsTime);
            fpsTime = nano;
            fpsFrames = 0;
        }
        int r = p.outAspect() == 0 ? 0 : rotate;
        float a = (float) lofiW / lofiH;
        float[] cr = cropInto(r == 0 ? a : 1f / a);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, baseFb[0]);
        live.rot = r;
        live.zooTex = zooShown && (zooRecord || EGL14.EGL_NO_SURFACE.equals(rec)) ? zooTex : 0;
        float[] sc = stabCr(cr);
        live.draw(oesTex, blankTex, tm, sc[0], sc[1], mirror, true, lofiW, lofiH, p, seed, flash);
        live.rot = 0;
        live.zooTex = 0;
        int cur = flipFb * 2, last = 2 - cur;
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, outFb[cur]);
        System.arraycopy(knobs, 0, post.knobs, 0, 7);
        post.pal = palette;
        params(p, lofiW, lofiH);
        BendLab.Block[] chain = modded ? l.chain : null;
        if (modded) modulate(l, p, chain);
        RigFx.Params g = gear;
        post.draw(baseFb[1], fresh ? baseFb[1] : outFb[last + 1], modded || g != null ? blankTex : stampTex, kind(p), bend, bw, fish,
                takeSeed, (System.nanoTime() - takeStart) / 1000000L % 600000L / 1000f, lofiW, lofiH, dna);
        fresh = false;
        flipFb = 1 - flipFb;
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        int out = outFb[cur + 1];
        if (modded) {
            if (labFx == null) labFx = new LabFx();
            float time = (nano - takeStart) / 1000000L % 600000L / 1000f;
            if (labFresh || l.clearBuffer) {
                l.clearBuffer = false;
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, holdFb[0]);
                labFx.stamp(out, blankTex, lofiW, lofiH);
            }
            int done = labFx.run(out, holdFb[1], labFb, chain, labValues, labDepth, l, time, lofiW, lofiH, lofiW, lofiH);
            done = extras(l, done, time);
            if (!l.freeze) {
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, holdFb[0]);
                labFx.stamp(done, blankTex, lofiW, lofiH);
            }
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, finFb[0]);
            labFx.stamp(done, g != null ? blankTex : stampTex, lofiW, lofiH);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
            labFresh = false;
            out = finFb[1];
        } else labFresh = true;
        // lapisan alat di atas semuanya; layar mendapat alat bantu monitor, video tidak
        int screenTex = out;
        if (g != null) {
            if (gearFb[0] == 0) { target(gearFb, 0, lofiW, lofiH); target(finalFb, 0, lofiW, lofiH); finalSize[0] = lofiW; finalSize[1] = lofiH; }
            if (finalSize[0] != lofiW || finalSize[1] != lofiH) { drop(finalFb, 0); target(finalFb, 0, lofiW, lofiH); finalSize[0] = lofiW; finalSize[1] = lofiH; }
            if (rigFx == null) rigFx = new RigFx();
            rigFx.edgeFix = p.lofi == 18 ? 0 : 1;
            if (labFx == null) labFx = new LabFx();
            int raw = out;
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, finalFb[0]);
            rigFx.draw(raw, g, seconds(), lofiW, lofiH, lofiW, lofiH, false);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, gearFb[0]);
            labFx.stamp(finalFb[1], stampTex, lofiW, lofiH);
            out = screenTex = gearFb[1];
            if (g.assist[0] + g.assist[1] + g.assist[2] + g.assist[3] > 0) {
                if (rawFb[0] == 0 || gearW != lofiW || gearH != lofiH) { drop(rawFb, 0); target(rawFb, 0, lofiW, lofiH); gearW = lofiW; gearH = lofiH; }
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, finalFb[0]);
                rigFx.draw(raw, g, seconds(), lofiW, lofiH, lofiW, lofiH, true);
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, rawFb[0]);
                labFx.stamp(finalFb[1], stampTex, lofiW, lofiH);
                screenTex = rawFb[1];
            }
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        }
        Done shot = thumb;
        if (shot != null) {
            thumb = null;
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, modded ? finFb[0] : outFb[cur]);
            ByteBuffer buf = ByteBuffer.allocateDirect(lofiW * lofiH * 4);
            GLES20.glReadPixels(0, 0, lofiW, lofiH, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
            Bitmap full = Bitmap.createBitmap(lofiW, lofiH, Bitmap.Config.ARGB_8888);
            full.copyPixelsFromBuffer(buf);
            shot.done(Bitmap.createScaledBitmap(full, 200, 200 * lofiH / lofiW, true));
        }
        if (!EGL14.EGL_NO_SURFACE.equals(win)) {
            current(win);
            EGL14.eglQuerySurface(dpy, win, EGL14.EGL_WIDTH, size, 0);
            EGL14.eglQuerySurface(dpy, win, EGL14.EGL_HEIGHT, size, 1);
            post.blit(screenTex, r, size[0], size[1]);
            EGL14.eglSwapBuffers(dpy, win);
        }
        long at = EGL14.EGL_NO_SURFACE.equals(rec) ? -1 : stamp();
        if (at >= 0) {
            current(rec);
            post.blit(out, 0, recW, recH);
            EGLExt.eglPresentationTimeANDROID(dpy, rec, at);
            EGL14.eglSwapBuffers(dpy, rec);
        }
    }

    private void current(EGLSurface s) { EGL14.eglMakeCurrent(dpy, s, s, ctx); }

    private static void upload(int tex, Bitmap b) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex);
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, b, 0);
    }

    void setStamp(final Bitmap b) {
        h.post(new Runnable() { public void run() { if (!released) upload(stampTex, b); } });
    }

    /** Lapisan hewan untuk frame berikutnya (null = tidak ada); bitmap didaur ulang di sini. */
    void setZoo(final Bitmap b, final boolean record) {
        h.post(new Runnable() { public void run() {
            if (released) return;
            zooRecord = record;
            zooShown = b != null;
            if (b != null) { upload(zooTex, b); b.recycle(); }
        }});
    }

    private void attach(Surface s) {
        if (released) return;
        current(pbuf);
        if (!EGL14.EGL_NO_SURFACE.equals(win)) EGL14.eglDestroySurface(dpy, win);
        win = EGL14.EGL_NO_SURFACE;
        if (s != null && s.isValid()) {
            try {
                EGLSurface w = EGL14.eglCreateWindowSurface(dpy, cfg, s, new int[]{EGL14.EGL_NONE}, 0);
                if (w != null) win = w;
            } catch (IllegalArgumentException e) { android.util.Log.e("digcam", "surface", e); }
        }
    }

    void setWindow(final Surface s) {
        h.post(new Runnable() { public void run() { attach(s); } });
    }

    /** Lepas layar dan tunggu sampai thread GL benar-benar selesai memakainya. */
    void detach() {
        final CountDownLatch latch = new CountDownLatch(1);
        if (h.post(new Runnable() { public void run() { attach(null); latch.countDown(); } })) {
            try { latch.await(1, TimeUnit.SECONDS); } catch (InterruptedException ignored) {}
        }
    }

    /** Stempel waktu di kisi 1/fps; -1 = frame ini dilewati supaya fps file tepat. */
    private long stamp() {
        long now = System.nanoTime();
        if (recStart == 0) { recStart = now; recSlot = 0; return now; }
        recDurMs = (now - recStart) / 1000000L;
        long slot = (now - recStart + recPeriod / 2) / recPeriod;
        if (slot <= recSlot) { recDropped++; return -1; }
        if (slot > recSlot + 1) recDropped += slot - recSlot - 1;
        recSlot = slot;
        return recStart + slot * recPeriod;
    }

    void startRecord(final Surface s, final int w, final int ht, final int fps) {
        h.post(new Runnable() { public void run() {
            recW = w; recH = ht;
            recPeriod = 1000000000L / fps;
            recStart = 0; recFrames = 0; recDropped = 0; previewFrames = 0; recSkipped = 0; recDurMs = 0; recCount = 0; recFps = fps; statAt = 0; statFrames = 0;
            try {
                EGLSurface r = EGL14.eglCreateWindowSurface(dpy, cfg, s, new int[]{EGL14.EGL_NONE}, 0);
                if (r != null) rec = r;
            } catch (IllegalArgumentException e) { android.util.Log.e("digcam", "rec", e); }
        }});
    }

    void stopRecord(final Runnable after) {
        h.post(new Runnable() { public void run() {
            current(pbuf);
            if (!EGL14.EGL_NO_SURFACE.equals(rec)) EGL14.eglDestroySurface(dpy, rec);
            rec = EGL14.EGL_NO_SURFACE;
            drop(up, 0);
            upW = upH = 0;
            after.run();
        }});
    }

    /** Lepas surface encoder dan tunggu thread GL selesai (untuk layar mati/power). */
    void stopRecordSync() {
        final CountDownLatch latch = new CountDownLatch(1);
        if (h.post(new Runnable() { public void run() {
            try {
                current(pbuf);
                if (!EGL14.EGL_NO_SURFACE.equals(rec)) EGL14.eglDestroySurface(dpy, rec);
                rec = EGL14.EGL_NO_SURFACE;
                drop(up, 0);
                upW = upH = 0;
            } finally { latch.countDown(); }
        }})) {
            try { latch.await(2, TimeUnit.SECONDS); } catch (InterruptedException ignored) {}
        }
    }

    /** Skala crop tengah dari gambar sensor 3:4 ke rasio yang dipilih. */
    static float[] crop(float a) {
        float src = 3f / 4f;
        return a > src ? new float[]{1f, src / a} : new float[]{a / src, 1f};
    }
    private float[] cropInto(float a) {
        float src = 3f / 4f;
        if (a > src) { crScratch[0] = 1f; crScratch[1] = src / a; }
        else { crScratch[0] = a / src; crScratch[1] = 1f; }
        return crScratch;
    }

    private void frame() {
        long t0 = System.nanoTime();
        try { frameInner(); } finally {
            float ms = (System.nanoTime() - t0) / 1000000f;
            if (!covered && ms < 200) {
                emaMs = emaMs == 0 ? ms : emaMs * .85f + ms * .15f;
                frameMs = emaMs;
                long now = System.nanoTime();
                boolean fast = legacy || heavy;
                float upMs = fast ? 12f : 15f, downMs = fast ? 8f : 9f;
                long upWait = fast ? 800000000L : 1200000000L, downWait = fast ? 6000000000L : 8000000000L;
                if (emaMs > upMs && adaptLevel < 3 && now - adaptAt > upWait) { adaptLevel++; adaptAt = now; emaMs = 0; }
                else if (emaMs > 0 && emaMs < downMs && adaptLevel > 0 && now - adaptAt > downWait) { adaptLevel--; adaptAt = now; emaMs = 0; }
            }
        }
    }
    private void frameInner() {
        if (released) return;
        current(pbuf);
        st.updateTexImage();
        st.getTransformMatrix(tm);
        Preset now = preset;
        if (now != adaptPreset) { adaptPreset = now; legacy = isLegacy(now); heavy = isHeavy(now);
            legacyLabel = now.lofi == 18 ? "Hi8 dipertahankan" : legacy ? ("HP LAWAS".equals(now.group) || now.tabHint == 4 ? "HP Lawas" : "VHS/analog") : "-";
            heavyLabel = now.lofi == 18 ? "Hi8 dipertahankan" : heavy ? "preset berat lite" : "preset ringan penuh";
            adaptLevel = legacy || heavy ? 1 : Math.min(adaptLevel, 1); emaMs = 0; adaptAt = System.nanoTime(); }
        // Bend Lab/gear aktif menambah pass: lite preview/rekam saja, foto tetap penuh.
        live.lite = legacy || heavy || (lab != null && lab.active()) || gear != null ? 1 : 0;
        if (now.lofi == 18) live.lite = 0; // Hi8 persis tes24/25
        live.edgeFix = now.lofi == 18 ? 0 : 1;
        if (rigFx != null) rigFx.edgeFix = live.edgeFix;
        if (covered) return;
        RigFx.Params g = gear;
        // frame drop dari alat murahan: layar menahan gambar lama
        if (g != null && g.drop > 0 && chance.nextFloat() < g.drop) return;
        filterPasses = 1 + (g != null ? 1 : 0) + (lab != null && lab.active() ? 2 : 0);
        if (now.lofi != 0) {
            live.glitch = glitch;
            lofiFrame(now, (float) (((System.nanoTime() - takeStart) / 60000000L + (long) takeSeed) % 97));
            return;
        }
        float[] cr = cropInto(aspect);
        float seed = (System.nanoTime() / 60000000L) % 97;
        live.glitch = glitch;
        boolean recording = !EGL14.EGL_NO_SURFACE.equals(rec);
        if (recording) {
            // Satu frame filter dipakai preview + encoder. Dulu filter+rig dihitung
            // dua kali (900p preview dan 1440p rekam) sehingga 4K patah-patah.
            long at = stamp();
            // Frame yang pasti drop tidak dirender sama sekali. Tes18 merender
            // filter penuh lalu membuangnya: 248 drop ikut membebani GPU.
            if (at < 0) { recSkipped++; return; }
            int low = Math.min(recW, recH);
            int cap = legacy || heavy ? recCap() : low > 720 ? REC_CAP[adaptLevel] : adaptLevel > 0 ? REC_CAP[adaptLevel] : 0; // tes26 cap berat/VHS/HP agresif
            int ew = recW, eh = recH;
            if (cap > 0 && low > cap) { ew = recW * cap / low / 2 * 2; eh = recH * cap / low / 2 * 2; }
            int tex;
            live.zooTex = zooShown && zooRecord ? zooTex : 0;
            if (g != null) tex = gearedTex(g, cr, seed, preset, ew, eh, false, cap > 0 ? cap : 1440);
            else {
                if (ew != pvW || eh != pvH) { drop(pvFb, 0); target(pvFb, 0, ew, eh); pvW = ew; pvH = eh; }
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, pvFb[0]);
                float[] sc = stabCr(cr);
                live.draw(oesTex, stampTex, tm, sc[0], sc[1], mirror, true, ew, eh, preset, seed, flash);
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
                effectW = ew; effectH = eh; tex = pvFb[1];
            }
            // Encoder dulu; preview encoder besar sepertiga frame supaya swap
            // layar 120Hz tidak menahan thread GL dari encoder.
            current(rec);
            post.blit(tex, 0, recW, recH);
            EGLExt.eglPresentationTimeANDROID(dpy, rec, at);
            EGL14.eglSwapBuffers(dpy, rec);
            recFrames++;
            if (!EGL14.EGL_NO_SURFACE.equals(win) && (low <= 1080 || recCount++ % 3 == 0)) {
                current(win);
                EGL14.eglQuerySurface(dpy, win, EGL14.EGL_WIDTH, size, 0);
                EGL14.eglQuerySurface(dpy, win, EGL14.EGL_HEIGHT, size, 1);
                post.blit(tex, 0, size[0], size[1]);
                EGL14.eglSwapBuffers(dpy, win);
                previewFrames++;
            }
            return;
        }
        if (!EGL14.EGL_NO_SURFACE.equals(win)) {
            current(win);
            EGL14.eglQuerySurface(dpy, win, EGL14.EGL_WIDTH, size, 0);
            EGL14.eglQuerySurface(dpy, win, EGL14.EGL_HEIGHT, size, 1);
            live.zooTex = zooShown ? zooTex : 0;
            if (g != null) geared(g, cr, seed, preset, size[0], size[1], true);
            else {
                // tes24: filter preview di FBO cap adaptif lalu upscale, dulu
                // shader berat jalan di resolusi layar penuh tiap frame
                int cap = pvCap(), low = Math.min(size[0], size[1]);
                int ew = size[0], eh = size[1];
                if (low > cap) { ew = size[0] * cap / low / 2 * 2; eh = size[1] * cap / low / 2 * 2; }
                if (ew != pvW || eh != pvH) { drop(pvFb, 0); target(pvFb, 0, ew, eh); pvW = ew; pvH = eh; }
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, pvFb[0]);
                float[] sc = stabCr(cr);
                live.draw(oesTex, stampTex, tm, sc[0], sc[1], mirror, true, ew, eh, preset, seed, flash);
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
                current(win);
                effectW = ew; effectH = eh;
                post.blit(pvFb[1], 0, size[0], size[1]);
            }
            EGL14.eglSwapBuffers(dpy, win);
            previewFrames++;
        }
    }

    /** Filter sebuah bitmap (sudah tegak & sudah di-crop) memakai shader yang sama. */
    boolean process(final Bitmap in, final Bitmap stamp, final Bitmap zoo, final Preset p, final boolean fl, final Done cb) {
        return h.post(new Runnable() { public void run() {
            Bitmap res = null;
            try {
                if (!released) {
                    int z = 0;
                    if (zoo != null) { z = Gl.texture(GLES20.GL_TEXTURE_2D); upload(z, zoo); }
                    still.zooTex = z;
                    try { res = render(in, stamp, p, fl); }
                    finally {
                        still.zooTex = 0;
                        if (z != 0) GLES20.glDeleteTextures(1, new int[]{z}, 0);
                    }
                }
            } catch (OutOfMemoryError e) {
                android.util.Log.e("digcam", "process", e);
            } catch (RuntimeException e) {
                android.util.Log.e("digcam", "process", e);
            }
            cb.done(res);
        }});
    }

    private Bitmap render(Bitmap in, Bitmap stamp, Preset p, boolean fl) {
        current(pbuf);
        still.edgeFix = p.lofi == 18 ? 0 : 1;
        if (rigFx != null) rigFx.edgeFix = still.edgeFix;
        int w = in.getWidth(), ht = in.getHeight();
        // mode rekam: foto diolah di resolusi asli, polanya tetap mengikuti ukuran preview
        int[] virt = null;
        if (p.lofi != 0) {
            virt = lofiSize(p, (float) w / ht);
            float k = Math.min(1f, 2592f / Math.max(w, ht));
            w = Math.max(virt[0], Math.round(w * k));
            ht = Math.max(virt[1], Math.round(ht * k));
        }
        int src = Gl.texture(GLES20.GL_TEXTURE_2D);
        upload(src, in);
        int st2 = Gl.texture(GLES20.GL_TEXTURE_2D);
        upload(st2, stamp != null ? stamp : Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888));
        int out = Gl.texture(GLES20.GL_TEXTURE_2D);
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, ht, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null);
        int[] fb = new int[1];
        GLES20.glGenFramebuffers(1, fb, 0);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fb[0]);
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, out, 0);
        float seed = p.lofi != 0 ? takeSeed : (System.nanoTime() / 1000000L) % 97;
        int[] extra = new int[2];
        if (p.lofi == 0) still.draw(src, st2, null, 1, 1, false, true, w, ht, p, seed, fl);
        else {
            target(extra, 0, w, ht);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, extra[0]);
            still.draw(src, blankTex, null, 1, 1, false, true, w, ht, p, seed, fl);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fb[0]);
            System.arraycopy(knobs, 0, post.knobs, 0, 7);
            post.pal = palette;
            params(p, virt[0], virt[1]);
            BendLab l = lab;
            if (l == null || !l.active()) post.draw(extra[1], extra[1], st2, kind(p), bend, bw, fish, takeSeed, 3 + takeSeed * .1f, w, ht, dna);
            else {
                // foto: nilai modulasi saat ini, dihitung ulang di resolusi penuh
                BendLab.Block[] chain = l.chain;
                modulate(l, p, chain);
                int[] mid = new int[2], lay = new int[4];
                target(mid, 0, w, ht);
                target(lay, 0, w, ht);
                target(lay, 2, w, ht);
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, mid[0]);
                post.draw(extra[1], extra[1], blankTex, kind(p), bend, bw, fish, takeSeed, 3 + takeSeed * .1f, w, ht, dna);
                if (labFx == null) labFx = new LabFx();
                int done = labFx.run(mid[1], labFresh ? mid[1] : holdFb[1], lay, chain, labValues, labDepth, l,
                        3 + takeSeed * .1f, w, ht, virt[0], virt[1]);
                float[] g = {labValues[BendLab.CRT], labValues[BendLab.BARREL], labValues[BendLab.WAVEV], labValues[BendLab.WAVEH]};
                float[] m = {labValues[BendLab.ROLL], 0, l.sortLimit, l.sortDir};
                int[] more = new int[4];
                target(more, 0, w, ht);
                target(more, 2, w, ht);
                if (labValues[BendLab.SORT] > 0) {
                    GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, more[0]);
                    labFx.extra(7, labValues[BendLab.SORT], g, m, l.sortDark ? 1 : 0, 3, done, done, done, done, done, w, ht, virt[0], virt[1]);
                    done = more[1];
                }
                // datamosh dan telat kanal butuh frame lama: ambil dari preview
                if (labValues[BendLab.MOSH] > 0 && moshing) done = moshFb[(1 - moshAt) * 2 + 1];
                if (g[0] + g[1] + g[2] + g[3] + labValues[BendLab.ROLL] > 0) {
                    GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, more[2]);
                    labFx.extra(9, 0, g, m, 0, 3, done, done, done, done, done, w, ht, virt[0], virt[1]);
                    done = more[3];
                }
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fb[0]);
                labFx.stamp(done, st2, w, ht);
                drop(more, 0);
                drop(more, 2);
                drop(mid, 0);
                drop(lay, 0);
                drop(lay, 2);
            }
        }
        RigFx.Params g = noGear ? null : stillGear;
        int[] geared = new int[2];
        if (g != null) {
            if (rigFx == null) rigFx = new RigFx();
            rigFx.edgeFix = still.edgeFix;
            target(geared, 0, w, ht);
            int vw = virt != null ? virt[0] : w * 720 / Math.max(w, ht), vh = virt != null ? virt[1] : ht * 720 / Math.max(w, ht);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, geared[0]);
            rigFx.draw(out, g, 3 + takeSeed * .1f, w, ht, vw, vh, false);
        }
        ByteBuffer buf = ByteBuffer.allocateDirect(w * ht * 4);
        GLES20.glReadPixels(0, 0, w, ht, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        GLES20.glDeleteFramebuffers(1, fb, 0);
        GLES20.glDeleteTextures(3, new int[]{src, st2, out}, 0);
        drop(geared, 0);
        drop(extra, 0);
        Bitmap res = Bitmap.createBitmap(w, ht, Bitmap.Config.ARGB_8888);
        res.copyPixelsFromBuffer(buf);
        return res;
    }

    void release() {
        h.post(new Runnable() { public void run() {
            released = true;
            st.setOnFrameAvailableListener(null);
            st.release();
            EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
            if (!EGL14.EGL_NO_SURFACE.equals(win)) EGL14.eglDestroySurface(dpy, win);
            EGL14.eglDestroySurface(dpy, pbuf);
            EGL14.eglDestroyContext(dpy, ctx);
            EGL14.eglReleaseThread();
        }});
        thread.quitSafely();
    }
}
