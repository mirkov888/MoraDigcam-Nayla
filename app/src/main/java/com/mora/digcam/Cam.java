package com.mora.digcam;

import android.content.Context;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.*;
import android.hardware.camera2.params.Face;
import android.hardware.camera2.params.MeteringRectangle;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Range;
import android.util.Rational;
import android.util.Size;
import android.view.Surface;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Pembungkus Camera2. Semua callback jalan di handler UI. */
final class Cam {
    interface Shot { void jpeg(byte[] data); }
    interface Focus { void done(boolean ok); }

    static final int MAIN = 0, WIDE = 1, MACRO = 2, TELE = 3, SELFIE = 4, OTHER = 5;
    static final String[] KINDS = {"UTAMA", "ULTRA WIDE", "MAKRO / 2MP", "TELE", "SELFIE", "TIDAK DIPAKAI"};
    static final String[] WB = {"AUTO", "CERAH", "MENDUNG", "LAMPU", "NEON"};
    private static final int[] WB_MODE = {1, 5, 6, 2, 3};

    /** Satu lensa yang ditemukan di HP. */
    static final class Lens {
        String id;
        int kind, width, height, facing;
        float focal, aperture, fov;
        boolean mono, hidden;
        float biggest; // MP terbesar yang dibuka HAL
        int hiW, hiH, hiSrc; // JPEG terbesar; sumber 1=map biasa 2=high-res 3=max-res
        int pixW, pixH, actW, actH; // pixel array vs active array sensor
        boolean logical;
        String physical = "";

        float megapixels() { return width * height / 1e6f; }

        String describe() {
            return String.format(Locale.US, "ID %s%s · %s · %.1fMP · FOV %.0f° · f/%.1f%s · %s",
                    id, hidden ? " (tersembunyi)" : "",
                    facing == CameraCharacteristics.LENS_FACING_FRONT ? "depan" : "belakang",
                    megapixels(), fov, aperture, mono ? " · mono" : "", KINDS[kind]);
        }
    }

    boolean front, torch, faceDetect = true, steady30, recordFast;
    /** Mode foto resolusi penuh diminta (mis. 108MP); reader diperbesar saat kamera dibuka. */
    boolean hiRes, hiFailed;
    int jpegOrientation; // tag EXIF master, diisi sebelum jepret
    Runnable onHiFail;
    /** Stabilisasi: 0 mati, 1 standar, 2 kuat, 3 gimbal. */
    int stabMode = 1, stabStrength = 50;
    /** fps rekaman yang diminta saat mode video, dan sisi panjang stream yang dibutuhkan (0 = biasa). */
    int fps = 30, wantLong;
    /** Lensa belakang tambahan yang dipilih; null = lensa utama. */
    Lens lens;
    int ev;          // dalam stop, -2..2
    int wb;          // indeks WB
    float zoom = 1f;
    // mode PRO; 0 / -1 berarti otomatis
    boolean pro;
    int proIso;
    long proNs;
    float proFocus = -1; // dioptri, 0 = tak hingga
    private int meterIso = 200;
    private long meterNs = 16_666_667L;
    int sensor = 90;
    // info pencahayaan untuk layar LCD
    int iso;
    long exposureNs;
    float aperture;
    Runnable onInfo, onFaces, onFail;
    /** Wajah dalam posisi gambar sensor yang terlihat: x0,y0,x1,y1 (0..1). */
    float[][] faces = new float[0][];

    final List<Lens> lenses = new ArrayList<Lens>();

    private final CameraManager mgr;
    private final Handler ui;
    private CameraDevice dev;
    private CameraCaptureSession session;
    private ImageReader reader;
    private Surface preview;
    private CameraCharacteristics ch;
    private Shot shot;
    private int generation;
    private boolean tapMode;
    private MeteringRectangle[] region;
    private Focus focusCb;
    private long lastInfo, lastFace;

    private final Runnable focusTimeout = new Runnable() { public void run() { deliver(false); } };
    private final Runnable endTap = new Runnable() { public void run() { unlockFocus(); } };

    private final CameraCaptureSession.CaptureCallback results = new CameraCaptureSession.CaptureCallback() {
        @Override public void onCaptureCompleted(CameraCaptureSession s, CaptureRequest r, TotalCaptureResult t) {
            if (s != session) return;
            Integer af = t.get(CaptureResult.CONTROL_AF_STATE);
            if (focusCb != null && af != null) {
                if (af == CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED) deliver(true);
                else if (af == CaptureResult.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED) deliver(false);
            }
            long now = SystemClock.elapsedRealtime();
            if (faceDetect && !recordFast && now - lastFace >= 120) {
                lastFace = now;
                readFaces(t.get(CaptureResult.STATISTICS_FACES));
            }
            if (now - lastInfo < 500) return;
            lastInfo = now;
            Integer i = t.get(CaptureResult.SENSOR_SENSITIVITY);
            Long e = t.get(CaptureResult.SENSOR_EXPOSURE_TIME);
            Float a = t.get(CaptureResult.LENS_APERTURE);
            // pengukuran otomatis terakhir, dipakai kalau hanya ISO atau hanya shutter yang manual
            if (!manualExposure() && i != null && e != null) {
                meterIso = i;
                meterNs = e;
            }
            iso = i == null ? 0 : i;
            exposureNs = e == null ? 0 : e;
            aperture = a == null ? 0 : a;
            if (onInfo != null) onInfo.run();
        }
    };

    Cam(Context c, Handler ui) {
        mgr = (CameraManager) c.getSystemService(Context.CAMERA_SERVICE);
        this.ui = ui;
        scan();
    }

    // ------------------------------------------------------------------ daftar lensa

    /** Cari semua kamera, termasuk ID yang tidak didaftarkan ROM. */
    private void scan() {
        ArrayList<String> ids = new ArrayList<String>();
        try { ids.addAll(Arrays.asList(mgr.getCameraIdList())); }
        catch (Exception e) { android.util.Log.e("digcam", "list", e); }
        int listed = ids.size();
        for (int i = 0; i < 24; i++) if (!ids.contains(String.valueOf(i))) ids.add(String.valueOf(i));
        for (int i = 0; i < ids.size(); i++) {
            try {
                CameraCharacteristics c = mgr.getCameraCharacteristics(ids.get(i));
                Lens l = new Lens();
                l.id = ids.get(i);
                l.hidden = i >= listed;
                Integer f = c.get(CameraCharacteristics.LENS_FACING);
                l.facing = f == null ? -1 : f;
                float[] fl = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
                float[] ap = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES);
                android.util.SizeF ps = c.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE);
                StreamConfigurationMap map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
                if (map == null || map.getOutputSizes(ImageFormat.JPEG) == null) continue; // sensor kedalaman
                Size jp = pick(map.getOutputSizes(ImageFormat.JPEG), 4100);
                largest(c, map, l);
                Size pa = c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE);
                if (pa != null) { l.pixW = pa.getWidth(); l.pixH = pa.getHeight(); }
                Rect aa = c.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
                if (aa != null) { l.actW = aa.width(); l.actH = aa.height(); }
                int[] caps = c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
                if (caps != null) for (int cap : caps) if (cap == 11) l.logical = true; // LOGICAL_MULTI_CAMERA
                try {
                    java.util.Set<String> ph = c.getPhysicalCameraIds();
                    if (ph != null && !ph.isEmpty()) l.physical = ph.toString();
                } catch (Exception ignored) {}
                l.width = jp.getWidth();
                l.height = jp.getHeight();
                l.focal = fl != null && fl.length > 0 ? fl[0] : 0;
                l.aperture = ap != null && ap.length > 0 ? ap[0] : 0;
                if (ps != null && l.focal > 0)
                    l.fov = (float) Math.toDegrees(2 * Math.atan(Math.hypot(ps.getWidth(), ps.getHeight()) / 2 / l.focal));
                Integer cfa = c.get(CameraCharacteristics.SENSOR_INFO_COLOR_FILTER_ARRANGEMENT);
                l.mono = cfa != null && cfa >= 4;
                lenses.add(l);
            } catch (Exception ignored) {
                // ID tidak ada
            }
        }
        classify();
    }

    /** Cari mode resolusi penuh (mis. 108MP) di semua daftar yang disediakan Android.
     *  Map biasa lebih diutamakan karena bisa satu sesi dengan preview;
     *  high-res/max-res hanya dipakai bila map biasa tidak membuka resolusi penuh. */
    private static void largest(CameraCharacteristics c, StreamConfigurationMap map, Lens l) {
        Size[] maps = new Size[3];
        maps[0] = best(map.getOutputSizes(ImageFormat.JPEG));
        maps[1] = best(map.getHighResolutionOutputSizes(ImageFormat.JPEG));
        try {
            @SuppressWarnings("unchecked")
            CameraCharacteristics.Key<StreamConfigurationMap> k = (CameraCharacteristics.Key<StreamConfigurationMap>)
                    CameraCharacteristics.class.getField("SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION").get(null);
            StreamConfigurationMap max = c.get(k);
            if (max != null) maps[2] = best(max.getOutputSizes(ImageFormat.JPEG));
        } catch (Exception ignored) {}
        int pick = 0;
        for (int i = 1; i < 3; i++)
            if (maps[i] != null && (maps[pick] == null || area(maps[i]) > area(maps[pick]))) pick = i;
        if (maps[0] != null && area(maps[0]) >= 90_000_000L) pick = 0; // 108MP di map biasa: paling aman
        Size b = maps[pick];
        if (b != null) { l.hiW = b.getWidth(); l.hiH = b.getHeight(); l.hiSrc = pick + 1; l.biggest = area(b) / 1e6f; }
    }

    private static long area(Size s) { return (long) s.getWidth() * s.getHeight(); }

    private static Size best(Size[] all) {
        Size b = null;
        if (all != null) for (Size s : all) if (b == null || area(s) > area(b)) b = s;
        return b;
    }

    /** 108MP asli hanya bila HAL benar membuka stream JPEG >= 90MP di lensa utama. */
    boolean hiAvailable() {
        Lens m = find(MAIN);
        return m != null && (long) m.hiW * m.hiH >= 90_000_000L;
    }

    String hiShort() {
        Lens m = find(MAIN);
        if (m == null) return "lensa utama tidak ditemukan";
        if (hiAvailable()) return String.format(Locale.US, "108MP asli %dx%d (%.0fMP, %s)",
                m.hiW, m.hiH, m.biggest, m.hiSrc == 1 ? "map biasa" : m.hiSrc == 2 ? "high-res" : "max-res");
        return String.format(Locale.US, "108MP tidak dibuka HAL, JPEG terbesar %.1fMP %dx%d (binning)",
                m.biggest, m.hiW, m.hiH);
    }

    /** Diagnostik sensor/stream lensa utama, bisa disalin untuk dicek. */
    String diag() {
        Lens m = find(MAIN);
        if (m == null) return "\nSensor: lensa utama tidak ditemukan";
        StringBuilder b = new StringBuilder();
        b.append(String.format(Locale.US, "\nSensor utama ID %s: pixel array %dx%d (%.1fMP), active array %dx%d",
                m.id, m.pixW, m.pixH, m.pixW * (float) m.pixH / 1e6f, m.actW, m.actH));
        b.append("\nLogical multi-camera: ").append(m.logical ? "ya" : "tidak")
                .append(", physical ID: ").append(m.physical.length() > 0 ? m.physical : "-");
        try {
            CameraCharacteristics c = mgr.getCameraCharacteristics(m.id);
            StreamConfigurationMap map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            b.append("\nJPEG map biasa terbesar: ").append(sizeText(best(map.getOutputSizes(ImageFormat.JPEG))));
            b.append("\nJPEG high-res terbesar: ").append(sizeText(best(map.getHighResolutionOutputSizes(ImageFormat.JPEG))));
            try {
                @SuppressWarnings("unchecked")
                CameraCharacteristics.Key<StreamConfigurationMap> k = (CameraCharacteristics.Key<StreamConfigurationMap>)
                        CameraCharacteristics.class.getField("SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION").get(null);
                StreamConfigurationMap max = c.get(k);
                b.append("\nJPEG max-res terbesar: ").append(max == null ? "tidak ada" : sizeText(best(max.getOutputSizes(ImageFormat.JPEG))));
            } catch (Exception e) { b.append("\nJPEG max-res: tidak dibuka ROM"); }
            b.append("\nYUV terbesar: ").append(sizeText(best(map.getOutputSizes(ImageFormat.YUV_420_888))));
            b.append("\nRAW terbesar: ").append(sizeText(best(map.getOutputSizes(ImageFormat.RAW_SENSOR))));
        } catch (Exception e) { b.append("\nStream: gagal dibaca"); }
        b.append("\nFoto resolusi penuh: ").append(hiShort());
        if (!hiAvailable())
            b.append("\nArtinya sensor 108MP jalan binning untuk aplikasi; mode UPSCALE bukan 108MP asli.");
        return b.toString();
    }

    private static String sizeText(Size s) {
        return s == null ? "tidak ada" : String.format(Locale.US, "%dx%d (%.1fMP)", s.getWidth(), s.getHeight(), area(s) / 1e6f);
    }

    private void classify() {
        Lens main = null, selfie = null;
        for (Lens l : lenses) {
            if (l.facing == CameraCharacteristics.LENS_FACING_BACK && main == null) main = l;
            if (l.facing == CameraCharacteristics.LENS_FACING_FRONT && selfie == null) selfie = l;
        }
        for (Lens l : lenses) {
            l.kind = OTHER;
            if (l == main) l.kind = MAIN;
            else if (l == selfie) l.kind = SELFIE;
            else if (l.facing == CameraCharacteristics.LENS_FACING_BACK && main != null && !l.mono) {
                if (l.megapixels() >= 4 && l.fov > main.fov + 12) l.kind = WIDE;
                else if (l.megapixels() < 3.5f) l.kind = MACRO;
                else if (l.fov > 0 && l.fov < main.fov - 12) l.kind = TELE;
            }
        }
        // buang ID ganda untuk sensor yang sama
        for (int i = 0; i < lenses.size(); i++)
            for (int j = 0; j < i; j++) {
                Lens a = lenses.get(i), b = lenses.get(j);
                if (a.kind != OTHER && a.kind == b.kind && Math.abs(a.fov - b.fov) < 3 && a.width == b.width) a.kind = OTHER;
            }
    }

    Lens find(int kind) {
        for (Lens l : lenses) if (l.kind == kind) return l;
        return null;
    }

    /** Buang lensa yang ternyata tidak bisa dibuka. */
    void reject(Lens l) { l.kind = OTHER; }

    /** Zoom terkecil; di bawah 1 berarti HP menyediakan ultra wide lewat rasio zoom. */
    float minZoom() {
        if (ch == null || !ratioZoom()) return 1f;
        try {
            @SuppressWarnings("unchecked")
            CameraCharacteristics.Key<Range<Float>> k = (CameraCharacteristics.Key<Range<Float>>)
                    CameraCharacteristics.class.getField("CONTROL_ZOOM_RATIO_RANGE").get(null);
            Range<Float> r = ch.get(k);
            return r == null ? 1f : Math.min(1f, r.getLower());
        } catch (Exception e) { return 1f; }
    }

    /** 2 = HAL punya rentang persis, 1 = bisa disaring dari 30, 0 = tidak bisa. */
    int fpsSupport(int want) {
        if (ch == null) return want <= 30 ? 1 : 0;
        Range<Integer>[] all = ch.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);
        if (all != null) for (Range<Integer> f : all) if (f.getLower() == want && f.getUpper() == want) return 2;
        return want < 30 ? 1 : want == 30 ? 2 : 0;
    }

    /** Stream 4:3 terkecil yang cukup untuk sisi panjang ini dan sanggup fps-nya; kalau tidak ada, yang terbesar. */
    int[] source(int longSide, int rate) {
        if (ch == null) return null;
        StreamConfigurationMap map = ch.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        Size enough = null, biggest = null;
        for (Size s : map.getOutputSizes(SurfaceTexture.class)) {
            if (s.getWidth() * 3 != s.getHeight() * 4 || s.getWidth() > 4200) continue;
            long ns = map.getOutputMinFrameDuration(SurfaceTexture.class, s);
            if (ns > 1000000000L / Math.min(rate, 60) + 1000000L && ns > 0) continue;
            if (biggest == null || s.getWidth() > biggest.getWidth()) biggest = s;
            if (s.getWidth() >= longSide && (enough == null || s.getWidth() < enough.getWidth())) enough = s;
        }
        Size got = enough != null ? enough : biggest;
        return got == null ? null : new int[]{got.getWidth(), got.getHeight()};
    }

    float maxZoom() {
        if (ch == null) return 4f;
        return Math.min(8f, ch.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM));
    }

    /** Perkiraan cahaya kurang, dipakai flash AUTO. */
    boolean isDark() { return iso * (exposureNs / 1e9) > 6; }

    private static Size pick(Size[] all, int maxW) {
        Size best = null;
        for (Size s : all)
            if (s.getWidth() * 3 == s.getHeight() * 4 && s.getWidth() <= maxW && (best == null || s.getWidth() > best.getWidth()))
                best = s;
        if (best == null)
            for (Size s : all)
                if (s.getWidth() <= maxW && (best == null || s.getWidth() * s.getHeight() > best.getWidth() * best.getHeight()))
                    best = s;
        return best != null ? best : all[0];
    }

    void open(final SurfaceTexture st) {
        final int gen = ++generation;
        try {
            Lens use = front ? find(SELFIE) : lens != null ? lens : find(MAIN);
            if (use == null) return;
            ch = mgr.getCameraCharacteristics(use.id);
            sensor = ch.get(CameraCharacteristics.SENSOR_ORIENTATION);
            StreamConfigurationMap map = ch.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            Size pv = pick(map.getOutputSizes(SurfaceTexture.class), 1600);
            Size jp = pick(map.getOutputSizes(ImageFormat.JPEG), 4100);
            // mode 108MP: preview tetap kecil/smooth, hanya reader JPEG yang diperbesar
            final boolean hi = hiRes && !hiFailed && use.kind == MAIN && (long) use.hiW * use.hiH >= 90_000_000L;
            if (hi) jp = new Size(use.hiW, use.hiH);
            if (wantLong > 0) {
                int[] big = source(wantLong, fps);
                if (big != null) pv = new Size(big[0], big[1]);
            }
            st.setDefaultBufferSize(pv.getWidth(), pv.getHeight());
            preview = new Surface(st);
            reader = ImageReader.newInstance(jp.getWidth(), jp.getHeight(), ImageFormat.JPEG, 2);
            reader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
                public void onImageAvailable(ImageReader r) {
                    Image im = r.acquireLatestImage();
                    if (im == null) return;
                    ByteBuffer b = im.getPlanes()[0].getBuffer();
                    byte[] d = new byte[b.remaining()];
                    b.get(d);
                    im.close();
                    if (shot != null) { Shot s = shot; shot = null; s.jpeg(d); }
                }
            }, ui);
            mgr.openCamera(use.id, new CameraDevice.StateCallback() {
                public void onOpened(CameraDevice d) {
                    if (gen != generation) { d.close(); return; }
                    dev = d;
                    try {
                        d.createCaptureSession(Arrays.asList(preview, reader.getSurface()), new CameraCaptureSession.StateCallback() {
                            public void onConfigured(CameraCaptureSession s) { if (gen == generation) { session = s; update(); } }
                            public void onConfigureFailed(CameraCaptureSession s) {
                                if (gen != generation) return;
                                if (hi) { hiFailed = true; if (onHiFail != null) onHiFail.run(); else failed(); }
                                else failed();
                            }
                        }, ui);
                    } catch (Exception e) {
                        android.util.Log.e("digcam", "session", e);
                        failed();
                    }
                }
                public void onDisconnected(CameraDevice d) { d.close(); }
                public void onError(CameraDevice d, int err) {
                    d.close();
                    if (gen == generation) failed();
                }
            }, ui);
        } catch (Exception e) {
            android.util.Log.e("digcam", "open", e);
            ui.post(new Runnable() { public void run() { if (gen == generation) failed(); } });
        }
    }

    private void failed() {
        if (onFail != null) onFail.run();
    }

    // ------------------------------------------------------------------ pengaturan

    @SuppressWarnings("unchecked")
    private static CaptureRequest.Key<Float> findRatioKey() {
        try { return (CaptureRequest.Key<Float>) CaptureRequest.class.getField("CONTROL_ZOOM_RATIO").get(null); }
        catch (Exception e) { return null; }
    }
    private final CaptureRequest.Key<Float> ratioKey = findRatioKey();

    private boolean ratioZoom() { return ratioKey != null && android.os.Build.VERSION.SDK_INT >= 30; }

    private boolean has(CameraCharacteristics.Key<int[]> key, int value) {
        int[] m = ch == null ? null : ch.get(key);
        if (m != null) for (int x : m) if (x == value) return true;
        return false;
    }

    private boolean hasAf() { return has(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES, CameraMetadata.CONTROL_AF_MODE_AUTO); }

    /** EIS HAL dibuka ROM? CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES berisi 1. */
    boolean halEis() { return has(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES, 1); }
    /** OIS lensa dibuka ROM? LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION berisi 1. */
    boolean halOis() { return has(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION, 1); }
    String stabHal() {
        if (ch == null) return "HAL belum terbuka";
        return "EIS HAL " + (halEis() ? "ada" : "tidak dibuka") + ", OIS " + (halOis() ? "ada" : "tidak dibuka");
    }

    // ------------------------------------------------------------------ mode PRO

    Range<Integer> isoRange() { return ch == null ? null : ch.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE); }

    Range<Long> timeRange() { return ch == null ? null : ch.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE); }

    /** ISO dan shutter manual dibuka oleh ROM? */
    boolean canExpose() {
        return isoRange() != null && timeRange() != null && has(CameraCharacteristics.CONTROL_AE_AVAILABLE_MODES, 0);
    }

    /** Jarak fokus terdekat dalam dioptri; 0 = fokus manual tidak tersedia. */
    float nearest() {
        Float f = ch == null ? null : ch.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
        return f == null || !has(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES, 0) ? 0 : f;
    }

    private boolean manualExposure() { return pro && (proIso > 0 || proNs > 0) && canExpose(); }

    private boolean manualFocus() { return pro && proFocus >= 0 && nearest() > 0; }

    private void applyPro(CaptureRequest.Builder b, boolean still) {
        if (manualFocus()) {
            b.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF);
            b.set(CaptureRequest.LENS_FOCUS_DISTANCE, Math.min(proFocus, nearest()));
        }
        if (!manualExposure()) return;
        double light = (double) meterIso * meterNs;
        int i = proIso > 0 ? proIso : (int) (light / proNs);
        long t = proNs > 0 ? proNs : (long) (light / proIso);
        // preview dibatasi 1/15 detik supaya tidak patah-patah, terang dikejar lewat ISO
        if (!still && t > 66_000_000L) {
            i = (int) Math.min(Integer.MAX_VALUE, (double) i * t / 66_000_000L);
            t = 66_000_000L;
        }
        i = Math.max(isoRange().getLower(), Math.min(isoRange().getUpper(), i));
        t = Math.max(timeRange().getLower(), Math.min(timeRange().getUpper(), t));
        b.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF);
        b.set(CaptureRequest.SENSOR_SENSITIVITY, i);
        b.set(CaptureRequest.SENSOR_EXPOSURE_TIME, t);
        b.set(CaptureRequest.SENSOR_FRAME_DURATION, Math.max(t, 33_333_333L));
    }

    private void apply(CaptureRequest.Builder b) { apply(b, false); }

    private void apply(CaptureRequest.Builder b, boolean still) {
        if (hasAf())
            b.set(CaptureRequest.CONTROL_AF_MODE, tapMode ? CaptureRequest.CONTROL_AF_MODE_AUTO : CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
        Range<Integer> range = ch.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE);
        Rational step = ch.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP);
        if (range != null && step != null && step.floatValue() > 0) {
            int c = Math.round(ev / step.floatValue());
            b.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, Math.max(range.getLower(), Math.min(range.getUpper(), c)));
        }
        if (has(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES, WB_MODE[wb]))
            b.set(CaptureRequest.CONTROL_AWB_MODE, WB_MODE[wb]);
        b.set(CaptureRequest.FLASH_MODE, torch ? CaptureRequest.FLASH_MODE_TORCH : CaptureRequest.FLASH_MODE_OFF);
        // stabilisasi HAL nyata bila dibuka ROM; gyro EIS GPU jalan di Renderer
        if (halEis()) b.set(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE, stabMode > 0 ? 1 : 0);
        if (halOis()) b.set(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE, stabMode > 0 ? 1 : 0);
        b.set(CaptureRequest.STATISTICS_FACE_DETECT_MODE,
                faceDetect && !recordFast && has(CameraCharacteristics.STATISTICS_INFO_AVAILABLE_FACE_DETECT_MODES, 1) ? 1 : 0);
        if (region != null) {
            Integer af = ch.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF);
            Integer ae = ch.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE);
            if (af != null && af > 0) b.set(CaptureRequest.CONTROL_AF_REGIONS, region);
            if (ae != null && ae > 0) b.set(CaptureRequest.CONTROL_AE_REGIONS, region);
        }
        if (steady30) {
            Range<Integer>[] all = ch.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);
            if (all != null) for (Range<Integer> f : all)
                if (f.getLower() == 30 && f.getUpper() == 30) b.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, f);
            // fps pilihan dipakai langsung kalau HAL menyediakannya persis
            if (all != null && fps != 30) for (Range<Integer> f : all)
                if (f.getLower() == fps && f.getUpper() == fps) b.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, f);
        }
        applyPro(b, still);
        // Android 11+: zoom ratio (halus, tanpa pembulatan piksel)
        if (ratioZoom()) {
            b.set(ratioKey, zoom);
            return;
        }
        Rect c = crop();
        b.set(CaptureRequest.SCALER_CROP_REGION, c);
    }

    private Rect crop() {
        Rect a = ch.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
        int w = (int) (a.width() / zoom), h = (int) (a.height() / zoom);
        int x = (a.width() - w) / 2, y = (a.height() - h) / 2;
        return new Rect(x, y, x + w, y + h);
    }

    private void readFaces(Face[] found) {
        float[][] out = new float[0][];
        if (found != null && found.length > 0 && ch != null) {
            Rect a = ch.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
            Rect v = ratioZoom() ? new Rect(0, 0, a.width(), a.height()) : crop();
            out = new float[Math.min(found.length, 5)][];
            for (int i = 0; i < out.length; i++) {
                Rect r = found[i].getBounds();
                out[i] = new float[]{(r.left - v.left) / (float) v.width(), (r.top - v.top) / (float) v.height(),
                        (r.right - v.left) / (float) v.width(), (r.bottom - v.top) / (float) v.height()};
            }
        }
        boolean changed = out.length > 0 || faces.length > 0;
        faces = out;
        if (changed && onFaces != null) onFaces.run();
    }

    void update() {
        if (session == null || dev == null) return;
        try {
            CaptureRequest.Builder b = dev.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            b.addTarget(preview);
            apply(b);
            session.setRepeatingRequest(b.build(), results, ui);
        } catch (Exception e) { android.util.Log.e("digcam", "preview", e); }
    }

    private void trigger(int t) {
        if (session == null || dev == null) return;
        try {
            CaptureRequest.Builder b = dev.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            b.addTarget(preview);
            apply(b);
            b.set(CaptureRequest.CONTROL_AF_TRIGGER, t);
            session.capture(b.build(), results, ui);
        } catch (Exception e) { android.util.Log.e("digcam", "trigger", e); }
    }

    private void deliver(boolean ok) {
        Focus f = focusCb;
        focusCb = null;
        ui.removeCallbacks(focusTimeout);
        if (f != null) f.done(ok);
    }

    /** Setengah tekan shutter: kunci fokus. */
    void lockFocus(Focus cb) {
        ui.removeCallbacks(endTap);
        ui.removeCallbacks(focusTimeout);
        focusCb = null;
        if (session == null || !hasAf() || manualFocus()) { cb.done(session != null); return; }
        focusCb = cb;
        trigger(CameraMetadata.CONTROL_AF_TRIGGER_START);
        ui.postDelayed(focusTimeout, 1200);
    }

    /** Tap fokus. x,y = posisi pada gambar sensor (0..1). */
    void focusAt(float x, float y, Focus cb) {
        if (session == null) return;
        ui.removeCallbacks(endTap);
        ui.removeCallbacks(focusTimeout);
        focusCb = null;
        Rect a = ch.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
        int ox = 0, oy = 0, aw = a.width(), ah = a.height();
        if (!ratioZoom()) {
            Rect c = crop();
            ox = c.left; oy = c.top; aw = c.width(); ah = c.height();
        }
        int s = Math.max(1, aw / 8);
        int rx = ox + Math.max(0, Math.min(aw - s, (int) (x * aw) - s / 2));
        int ry = oy + Math.max(0, Math.min(ah - s, (int) (y * ah) - s / 2));
        region = new MeteringRectangle[]{new MeteringRectangle(rx, ry, s, s, 999)};
        if (hasAf() && !manualFocus()) {
            trigger(CameraMetadata.CONTROL_AF_TRIGGER_CANCEL);
            tapMode = true;
            update();
            focusCb = cb;
            trigger(CameraMetadata.CONTROL_AF_TRIGGER_START);
            ui.postDelayed(focusTimeout, 1500);
        } else {
            update();
            cb.done(true);
        }
        ui.postDelayed(endTap, 4000);
    }

    void unlockFocus() {
        ui.removeCallbacks(endTap);
        ui.removeCallbacks(focusTimeout);
        focusCb = null;
        boolean changed = region != null || tapMode;
        tapMode = false;
        region = null;
        if (session == null || ch == null) return;
        trigger(CameraMetadata.CONTROL_AF_TRIGGER_CANCEL);
        if (changed) update();
    }

    boolean take(Shot s) {
        if (session == null || dev == null) return false;
        try {
            CaptureRequest.Builder b = dev.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            b.addTarget(reader.getSurface());
            apply(b, true);
            // kualitas olah sensor tertinggi untuk foto
            if (has(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES, 2))
                b.set(CaptureRequest.NOISE_REDUCTION_MODE, 2);
            if (has(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES, 2)) b.set(CaptureRequest.EDGE_MODE, 2);
            b.set(CaptureRequest.JPEG_QUALITY, (byte) 97);
            b.set(CaptureRequest.JPEG_ORIENTATION, jpegOrientation);
            shot = s;
            session.capture(b.build(), null, ui);
            return true;
        } catch (Exception e) {
            android.util.Log.e("digcam", "take", e);
            return false;
        }
    }

    void close() {
        generation++;
        shot = null;
        focusCb = null;
        ui.removeCallbacks(endTap);
        ui.removeCallbacks(focusTimeout);
        tapMode = false;
        region = null;
        iso = 0;
        exposureNs = 0;
        faces = new float[0][];
        if (session != null) session.close();
        if (dev != null) dev.close();
        if (reader != null) reader.close();
        if (preview != null) preview.release();
        session = null; dev = null; reader = null; preview = null;
    }
}
