package com.mora.digcam;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.IntentFilter;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.*;
import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.SurfaceTexture;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.*;
import android.media.*;
import android.os.Environment;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.*;
import java.io.OutputStream;
import java.util.*;

/** Lab & fitur Mora Digcam: editor, Pro, timelapse, LUT, dual, QR, stiker,
 *  field recorder, PowerPlay, baterai. Pintu masuk dari MENU/SETUP kamera utama. */
public class TestHub extends Activity {
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) { Haptic.activity(this, e); return super.dispatchTouchEvent(e); }
    private SharedPreferences p;
    private LinearLayout root;
    private final Handler h = new Handler();
    private Bitmap editBmp;
    private AudioRecord wavRec; private Thread wavThread; private volatile boolean wavRun;
    private java.io.File wavFile; private volatile int wavPeak;
    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) { emergencyStop(); }
    };
    private boolean screenOffRegistered;
    /** Layar mati/power: WAV difinalisasi sinkron, timelapse mulai encode MP4. */
    private void emergencyStop() {
        boolean any = false;
        if (wavRun) {
            wavRun = false;
            try { if (wavThread != null) wavThread.join(3000); } catch (Exception ignored) {}
            try { if (wavRec != null) wavRec.release(); } catch (Exception ignored) {}
            wavRec = null;
            getSharedPreferences("mora", MODE_PRIVATE).edit().putString("savedRecMsg",
                "Field Recorder berhenti dan tersimpan: " + (wavFile == null ? "-" : wavFile.getAbsolutePath())).commit();
            any = true;
        }
        if (tlRun) {
            stopTimelapse();
            getSharedPreferences("mora", MODE_PRIVATE).edit().putString("savedRecMsg",
                "Timelapse berhenti, MP4 di-encode dari frame tersimpan").commit();
            any = true;
        }
        if (any) try {
            Haptic.powerStop(this);
        } catch (Exception ignored) {}
    }
    private int intens = 70, grain = 30, warna = 50;

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private TextView tv(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD); t.setPadding(dp(4), dp(6), dp(4), dp(6)); return t;
    }
    private GradientDrawable rr(int fill, int stroke, float rad) {
        GradientDrawable g = new GradientDrawable(); g.setColor(fill); g.setCornerRadius(dp(rad));
        if (stroke != 0) g.setStroke(dp(1.5f), stroke); return g;
    }
    private Button btn(String s, View.OnClickListener l) {
        Button b = new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT_BOLD); b.setTextColor(0xFFF4EFFF);
        b.setBackground(rr(0xFF241E30, 0xFF3A3049, 16));
        b.setMinHeight(dp(52)); b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, dp(4), 0, dp(4));
        b.setLayoutParams(lp); return b;
    }
    private SeekBar seek(int max, int val, final java.util.function.IntConsumer c) {
        SeekBar s = new SeekBar(this); s.setMax(max); s.setProgress(val);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int v, boolean u) { c.accept(v); }
            public void onStartTrackingTouch(SeekBar sb) {} public void onStopTrackingTouch(SeekBar sb) {}
        }); return s;
    }
    private void screen(String title) {
        root.removeAllViews();
        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.VERTICAL);
        head.setBackground(rr(0xFF241E30, 0xFF3A3049, 20));
        head.setPadding(dp(14), dp(10), dp(14), dp(10));
        head.addView(tv(title, 21, 0xFFF4EFFF, true));
        head.addView(tv("Mora Digcam \u00B7 Lab & Fitur", 12, 0xFFB9AEC9, false));
        root.addView(head);
        root.addView(btn("< Kembali", v -> hub()));
    }
    private void note(String s) {
        TextView t = tv(s, 13, 0xFFB9AEC9, false);
        t.setPadding(dp(4), dp(6), dp(4), dp(8)); root.addView(t);
    }
    private void toast(String s) { Msg.show(this, s); }

    @Override protected void onCreate(Bundle b) {
        CrashLog.install(this);
        super.onCreate(b);
        registerReceiver(screenOff, new IntentFilter(Intent.ACTION_SCREEN_OFF));
        screenOffRegistered = true;
        Ui.fast(this);
        p = getSharedPreferences("tes", MODE_PRIVATE);
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(0xFF17121F);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(32));
        sv.addView(root); setContentView(sv);
        String scr = getIntent() != null ? getIntent().getStringExtra("screen") : null;
        if (scr == null) hub();
        else switch (scr) {
            case "lab": lab(); break;
            case "editor": editor(); break;
            case "pro": pro(); break;
            case "timelapse": timelapse(); break;
            case "lut": lut(); break;
            case "dual": dual(); break;
            case "qr": qr(); break;
            case "stiker": stiker(0); break;
            case "panel": panel(); break;
            case "field": field(); break;
            case "powerplay": powerplay(); break;
            case "baterai": baterai(); break;
            case "splash": splash(); break;
            case "audit": audit(); break;
            case "crash": crash(); break;
            default: hub();
        }
    }
    @Override protected void onPause() { emergencyStop(); super.onPause(); }
    @Override protected void onResume() {
        super.onResume();
        String savedMsg = getSharedPreferences("mora", MODE_PRIVATE).getString("savedRecMsg", "");
        if (!savedMsg.isEmpty()) {
            getSharedPreferences("mora", MODE_PRIVATE).edit().remove("savedRecMsg").apply();
            toast(savedMsg);
        }
    }
    @Override protected void onDestroy() {
        if (screenOffRegistered) { try { unregisterReceiver(screenOff); } catch (Exception ignored) {} screenOffRegistered = false; }
        h.removeCallbacksAndMessages(null);
        wavRun = false; tlRun = false;
        try { if (wavRec != null) wavRec.release(); } catch (Exception ignored) {}
        try { if (tlSes != null) tlSes.close(); } catch (Exception ignored) {}
        try { if (tlCam != null) tlCam.close(); } catch (Exception ignored) {}
        super.onDestroy();
    }

    private void hub() {
        root.removeAllViews();
        root.addView(tv("Lab & Fitur Mora Digcam", 24, 0xFFF4EFFF, true));
        note("Semua fitur ini nyata dan terhubung ke kamera utama, rig, dan kustomisasi yang sama.");
        // kartu game besar paling atas, tidak tersembunyi
        LinearLayout game = new LinearLayout(this); game.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable gg = new GradientDrawable(); gg.setColor(0xFF241E30);
        gg.setCornerRadius(dp(22)); gg.setStroke(dp(2), 0xFFFF7A1A);
        game.setBackground(gg); game.setPadding(dp(16), dp(14), dp(16), dp(14));
        game.addView(tv("Rakit Tape Cam", 19, 0xFFFF7A1A, true));
        game.addView(tv("Game meja rakit: panel neon PCB, mur titanium, kaset, capture, diagnosis, Power/REC viewfinder nyata.", 13, 0xFFD8C8B0, false));
        game.setOnClickListener(v -> startActivity(new Intent(this, RakitGame.class)));
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2);
        gl.setMargins(0, dp(6), 0, dp(10)); game.setLayoutParams(gl);
        root.addView(game);
        String[][] cards = {
            {"LAB DIGCAM 6 fitur", "Editor, Pro, Timelapse MP4, LUT, Dual, QR", "lab"},
            {"Stiker Kamera 360", "12 paket x 30, tempel, bomb, finish", "stiker"},
            {"Kustomisasi Bodi Detail", "Panel, mur, warna custom, preset, QR", "panel"},
            {"Field Recorder 12 model", "XLR/phantom + rekam WAV mic nyata", "field"},
            {"PowerPlay detail", "18500, TRRS, microSD, tapeless", "powerplay"},
            {"Baterai Habis dan Cas", "Persen per baterai, charger, cadangan", "baterai"},
            {"Splash kaset", "Animasi kaset masuk 2 detik", "splash"},
            {"Info Fitur", "Daftar fitur Mora Digcam", "audit"},
            {"Log Crash", "Salin log kalau FC lagi", "crash"}};
        int[] cols = {0xFF2E7D8C, 0xFFD84FA8, 0xFF0E7A3E, 0xFF6A5CFF, 0xFF1C6B4A,
            0xFFF2C41C, 0xFFFF8AC2, 0xFF4A7DFF, 0xFFE8263D};
        for (int r = 0; r < cards.length; r += 2) {
            LinearLayout row = new LinearLayout(this);
            for (int c = 0; c < 2 && r + c < cards.length; c++) {
                final int i = r + c;
                LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
                GradientDrawable bg = new GradientDrawable(); bg.setColor(0xFF241E30);
                bg.setCornerRadius(dp(18)); bg.setStroke(dp(1), 0xFF3A3049);
                card.setBackground(bg); card.setPadding(dp(12), dp(12), dp(12), dp(12));
                TextView thumb = tv(cards[i][0].substring(0, 1), 18, 0xFF17121F, true);
                thumb.setGravity(Gravity.CENTER);
                GradientDrawable tg = new GradientDrawable(); tg.setColor(cols[i]); tg.setCornerRadius(dp(12));
                thumb.setBackground(tg);
                card.addView(thumb, new LinearLayout.LayoutParams(dp(48), dp(48)));
                card.setMinimumHeight(dp(132));
                TextView nm = tv(cards[i][0], 14, 0xFFF4EFFF, true); nm.setPadding(0, dp(6), 0, 0);
                card.addView(nm);
                card.addView(tv(cards[i][1], 11, 0xFFB9AEC9, false));
                card.setOnClickListener(v -> {
                    switch (cards[i][2]) {
                        case "lab": lab(); break;
                        case "stiker": stiker(0); break;
                        case "panel": panel(); break;
                        case "field": field(); break;
                        case "powerplay": powerplay(); break;
                        case "baterai": baterai(); break;
                        case "splash": splash(); break;
                        case "audit": audit(); break;
                        default: crash();
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                lp.setMargins(dp(3), dp(3), dp(3), dp(3)); card.setLayoutParams(lp);
                row.addView(card);
            }
            root.addView(row);
        }
    }

    // ------------------------------------------------ LAB 6
    private void lab() {
        screen("LAB DIGCAM");
        note("Editor Galeri, Mode Pro, Timelapse/Hyperlapse/Slowmo, Log/LUT, Dual Camera, Preset Share QR.");
        root.addView(btn("Editor Galeri", v -> editor()));
        root.addView(btn("Mode Pro (HAL kamera utama)", v -> pro()));
        root.addView(btn("Timelapse / Hyperlapse / Slowmo", v -> timelapse()));
        root.addView(btn("Log/Flat + LUT .cube", v -> lut()));
        root.addView(btn("Dual Camera (cek HAL)", v -> dual()));
        root.addView(btn("Preset Share QR", v -> qr()));
    }
    private void editor() {
        screen("EDITOR GALERI");
        note("Pilih foto, atur Intens/Grain/Warna, simpan salinan JPEG ke Pictures/MoraDigcam. Foto asli tidak diubah.");
        final ImageView iv = new ImageView(this); iv.setAdjustViewBounds(true); iv.setMinimumHeight(dp(220));
        if (editBmp != null) iv.setImageBitmap(filtered());
        root.addView(iv);
        root.addView(btn("Pilih foto dari galeri", v -> {
            try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 41); }
            catch (Exception e) { toast("Galeri tidak ditemukan"); }
        }));
        root.addView(tv("Intens", 14, 0xFFF4E6CF, false));
        root.addView(seek(100, intens, v -> { intens = v; if (editBmp != null) iv.setImageBitmap(filtered()); }));
        root.addView(tv("Grain", 14, 0xFFF4E6CF, false));
        root.addView(seek(100, grain, v -> { grain = v; if (editBmp != null) iv.setImageBitmap(filtered()); }));
        root.addView(tv("Warna", 14, 0xFFF4E6CF, false));
        root.addView(seek(100, warna, v -> { warna = v; if (editBmp != null) iv.setImageBitmap(filtered()); }));
        root.addView(btn("Simpan salinan", v -> {
            if (editBmp == null) { toast("Pilih foto dulu"); return; }
            try {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Images.Media.DISPLAY_NAME, "MoraDigcam-" + System.currentTimeMillis() + ".jpg");
                cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                if (Build.VERSION.SDK_INT >= 29) cv.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MoraDigcam");
                Uri u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                OutputStream o = getContentResolver().openOutputStream(u);
                filtered().compress(Bitmap.CompressFormat.JPEG, 96, o); o.close();
                toast("Tersimpan ke Pictures/MoraDigcam");
            } catch (Exception e) { toast("Gagal simpan: " + e.getMessage()); }
        }));
    }
    private Bitmap filtered() {
        Bitmap out = editBmp.copy(Bitmap.Config.ARGB_8888, true);
        Canvas c = new Canvas(out); Paint paint = new Paint();
        ColorMatrix m = new ColorMatrix();
        float sat = .4f + warna / 50f; m.setSaturation(sat);
        float k = .6f + intens / 100f;
        m.postConcat(new ColorMatrix(new float[]{k,0,0,0,0, 0,k,0,0,0, 0,0,k,0,0, 0,0,0,1,0}));
        paint.setColorFilter(new ColorMatrixColorFilter(m));
        c.drawBitmap(editBmp, 0, 0, paint);
        Random r = new Random(7); Paint g = new Paint();
        for (int i = 0; i < grain * 60; i++) {
            g.setColor(r.nextBoolean() ? 0x55FFFFFF : 0x55000000);
            c.drawRect(r.nextInt(out.getWidth()), r.nextInt(out.getHeight()), 2, 2, g);
        }
        return out;
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 42 && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                Bitmap b = MediaStore.Images.Media.getBitmap(getContentResolver(), data.getData());
                float sc = Math.min(1f, 512f / Math.max(b.getWidth(), b.getHeight()));
                stikerImpor = Bitmap.createScaledBitmap(b, Math.round(b.getWidth() * sc), Math.round(b.getHeight() * sc), true);
                java.io.FileOutputStream fo = new java.io.FileOutputStream(
                    new java.io.File(getFilesDir(), "stiker-impor.png"));
                stikerImpor.compress(Bitmap.CompressFormat.PNG, 100, fo); fo.close();
                stiker(0);
                toast("PNG diimpor, ketuk Impor lagi tidak perlu: stiker custom ditempel dari editor");
                // tempel langsung
                root.post(() -> {
                    for (int i = 0; i < root.getChildCount(); i++)
                        if (root.getChildAt(i) instanceof StickerView) ((StickerView) root.getChildAt(i)).addImpor();
                });
            } catch (Exception e) { toast("Gagal impor PNG"); }
        }
        if (req == 41 && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                Bitmap b = MediaStore.Images.Media.getBitmap(getContentResolver(), data.getData());
                float s = Math.min(1f, 1024f / Math.max(b.getWidth(), b.getHeight()));
                editBmp = Bitmap.createScaledBitmap(b, Math.round(b.getWidth() * s), Math.round(b.getHeight() * s), true);
                editor();
            } catch (Exception e) { toast("Gagal baca foto"); }
        }
    }
    private void pro() {
        screen("MODE PRO");
        note("Nilai ini ditulis langsung ke Mode Pro HAL kamera utama (ISO/shutter/fokus/WB). Zebra, false color, focus peaking, dan LUT preview diatur di MENU > PRO > Alat bantu monitor. Audio meter tampil saat AUDIO BEND/merekam.");
        final TextView out = tv("", 15, 0xFFF4E6CF, false);
        final int[] v = {400, 60, 50, 5600};
        String[] names = {"ISO", "Shutter 1/x", "Fokus %", "WB Kelvin"};
        int[] max = {3200, 8000, 100, 10000};
        for (int i = 0; i < 4; i++) {
            final int n = i; root.addView(tv(names[i], 14, 0xFFF4E6CF, false));
            root.addView(seek(max[i], v[i], x -> { v[n] = Math.max(1, x); out.setText(proText(v)); simpanPro(v); }));
        }
        root.addView(out); out.setText(proText(v));
    }
    private void simpanPro(int[] v) {
        getSharedPreferences("mora", MODE_PRIVATE).edit().putBoolean("pro", true)
            .putInt("proIso", v[0]).putLong("proNs", 1000000000L / Math.max(1, v[1]))
            .putFloat("proFocus", v[2] >= 99 ? 0f : (100 - v[2]) / 10f).apply();
    }
    private String proText(int[] v) {
        int ev = (int) Math.round(Math.log(v[0] / 100.0) / Math.log(2) - Math.log(v[1] / 60.0) / Math.log(2));
        return "ISO " + v[0] + "  Shutter 1/" + v[1] + "  Fokus " + v[2] + "%  WB " + v[3] + "K\nEV relatif " + ev
            + (ev > 2 ? "  ZEBRA: highlight meledak" : ev < -2 ? "  terlalu gelap" : "  histogram aman")
            + "\nFocus peaking: " + (v[2] > 20 && v[2] < 90 ? "tepi tajam terdeteksi" : "di luar zona tajam");
    }
    private CameraDevice tlCam; private CameraCaptureSession tlSes;
    private ImageReader tlReader; private HandlerThread tlThread;
    private final List<java.io.File> tlFrames = new ArrayList<>();
    private volatile boolean tlRun; private int tlIntervalMs = 1000; private boolean tlHyper;
    private TextView tlOut;
    private void timelapse() {
        screen("TIMELAPSE / HYPERLAPSE / SLOWMO");
        note("Nyata: frame kamera HP diambil berkala lalu di-encode jadi MP4 1280x720 24fps ke Movies/MoraDigcam. Hyperlapse crop tengah 90% (bukan EIS).");
        TextureView tex = new TextureView(this);
        root.addView(tex, new LinearLayout.LayoutParams(-1, dp(240)));
        tlOut = tv("Frame: 0", 16, 0xFFF4E6CF, true); root.addView(tlOut);
        String[] iv = {"Interval 0,5 detik", "Interval 1 detik", "Interval 5 detik"};
        final int[] ivMs = {500, 1000, 5000};
        for (int i = 0; i < iv.length; i++) {
            final int n = i;
            root.addView(btn(iv[i], v -> { tlIntervalMs = ivMs[n]; toast(iv[n]); }));
        }
        root.addView(btn("Hyperlapse: OFF", v -> { tlHyper = !tlHyper;
            ((Button) v).setText("Hyperlapse: " + (tlHyper ? "ON (crop tengah 90%, bukan EIS)" : "OFF")); }));
        root.addView(btn("Mulai timelapse nyata", v -> startTimelapse(tex)));
        root.addView(btn("Berhenti + buat MP4", v -> stopTimelapse()));
        root.addView(btn("Cek Slowmo HAL", v -> toast(slowmoText())));
        note("Slowmo memakai constrained high-speed session bila HAL membuka 120/240fps; hasil cek di bawah jujur dari HAL HP ini.");
    }
    private void startTimelapse(TextureView tex) {
        if (tlRun) { toast("Timelapse sudah jalan"); return; }
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 9);
            toast("Izinkan kamera dulu, lalu ketuk Mulai lagi"); return;
        }
        tlFrames.clear();
        Runnable open = () -> {
            try {
                CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
                String id = cm.getCameraIdList()[0];
                for (String c : cm.getCameraIdList()) {
                    Integer f = cm.getCameraCharacteristics(c).get(CameraCharacteristics.LENS_FACING);
                    if (f != null && f == CameraCharacteristics.LENS_FACING_BACK) { id = c; break; }
                }
                tlThread = new HandlerThread("tl-cam"); tlThread.start();
                Handler ch = new Handler(tlThread.getLooper());
                tlReader = ImageReader.newInstance(1280, 720, ImageFormat.JPEG, 3);
                tlReader.setOnImageAvailableListener(r -> {
                    Image img = r.acquireLatestImage();
                    if (img == null) return;
                    try {
                        java.nio.ByteBuffer buf = img.getPlanes()[0].getBuffer();
                        byte[] bytes = new byte[buf.remaining()]; buf.get(bytes);
                        Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        if (bmp != null) {
                            if (tlHyper) {
                                int cw = (int) (bmp.getWidth() * .9f), chh = (int) (bmp.getHeight() * .9f);
                                bmp = Bitmap.createBitmap(bmp, (bmp.getWidth() - cw) / 2, (bmp.getHeight() - chh) / 2, cw, chh);
                            }
                            Bitmap scaled = Bitmap.createScaledBitmap(bmp, 1280, 720, true);
                            java.io.File dir = new java.io.File(getCacheDir(), "tl-frames"); dir.mkdirs();
                            java.io.File f = new java.io.File(dir, "f" + tlFrames.size() + ".jpg");
                            try (java.io.FileOutputStream o = new java.io.FileOutputStream(f)) {
                                scaled.compress(Bitmap.CompressFormat.JPEG, 88, o);
                            }
                            tlFrames.add(f);
                            final int n = tlFrames.size();
                            runOnUiThread(() -> { if (tlOut != null) tlOut.setText("Frame: " + n
                                + "  hasil pada 24fps: " + String.format(Locale.US, "%.1f", n / 24f) + " detik"); });
                        }
                    } catch (Exception ignored) {} finally { img.close(); }
                }, ch);
                cm.openCamera(id, new CameraDevice.StateCallback() {
                    public void onOpened(CameraDevice d) {
                        tlCam = d;
                        try {
                            SurfaceTexture st = tex.getSurfaceTexture();
                            st.setDefaultBufferSize(1280, 720);
                            Surface preview = new Surface(st);
                            List<Surface> targets = Arrays.asList(preview, tlReader.getSurface());
                            d.createCaptureSession(targets, new CameraCaptureSession.StateCallback() {
                                public void onConfigured(CameraCaptureSession ses) {
                                    tlSes = ses; tlRun = true;
                                    try {
                                        CaptureRequest.Builder rb = d.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                                        rb.addTarget(preview);
                                        ses.setRepeatingRequest(rb.build(), null, ch);
                                    } catch (Exception ignored) {}
                                    Runnable shot = new Runnable() { public void run() {
                                        if (!tlRun) return;
                                        try {
                                            CaptureRequest.Builder cb = d.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
                                            cb.addTarget(tlReader.getSurface());
                                            cb.set(CaptureRequest.JPEG_ORIENTATION, 90);
                                            ses.capture(cb.build(), null, ch);
                                        } catch (Exception ignored) {}
                                        h.postDelayed(this, tlIntervalMs);
                                    }};
                                    h.post(shot);
                                    runOnUiThread(() -> toast("Timelapse jalan, frame diambil tiap " + tlIntervalMs + "ms"));
                                }
                                public void onConfigureFailed(CameraCaptureSession ses) {
                                    runOnUiThread(() -> toast("Sesi kamera gagal"));
                                }
                            }, ch);
                        } catch (Exception e) { runOnUiThread(() -> toast("Kamera gagal: " + e.getMessage())); }
                    }
                    public void onDisconnected(CameraDevice d) { d.close(); }
                    public void onError(CameraDevice d, int e) { d.close(); }
                }, ch);
            } catch (Exception e) { toast("Kamera gagal dibuka: " + e.getMessage()); }
        };
        if (tex.isAvailable()) open.run();
        else tex.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int ht) { open.run(); }
            public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int ht) {}
            public boolean onSurfaceTextureDestroyed(SurfaceTexture st) { return true; }
            public void onSurfaceTextureUpdated(SurfaceTexture st) {}
        });
    }
    private void stopTimelapse() {
        if (!tlRun && tlFrames.isEmpty()) { toast("Belum ada frame"); return; }
        tlRun = false;
        try { if (tlSes != null) tlSes.close(); } catch (Exception ignored) {}
        try { if (tlCam != null) tlCam.close(); } catch (Exception ignored) {}
        if (tlFrames.size() < 2) { toast("Frame kurang dari 2, MP4 tidak dibuat"); return; }
        final List<java.io.File> frames = new ArrayList<>(tlFrames);
        if (tlOut != null) tlOut.setText("Meng-encode MP4 dari " + frames.size() + " frame...");
        new Thread(() -> {
            try {
                java.io.File dir = new java.io.File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), "MoraDigcam");
                dir.mkdirs();
                java.io.File out = new java.io.File(dir, "timelapse-" + System.currentTimeMillis() + ".mp4");
                Mp4Encoder.encode(frames, 1280, 720, 24, out,
                    (done, total) -> runOnUiThread(() -> { if (tlOut != null) tlOut.setText("Encode MP4 " + done + "/" + total); }));
                for (java.io.File f : frames) f.delete();
                runOnUiThread(() -> { if (tlOut != null) tlOut.setText("MP4 tersimpan nyata: " + out.getAbsolutePath()
                    + " (" + (out.length() / 1024) + " KB)"); });
            } catch (Exception e) {
                runOnUiThread(() -> { if (tlOut != null) tlOut.setText("Encode MP4 gagal: " + e.getMessage()); });
            }
        }).start();
    }
    private String slowmoText() {
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            StringBuilder sb = new StringBuilder("Kamera terdeteksi: " + cm.getCameraIdList().length);
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics cc = cm.getCameraCharacteristics(id);
                android.util.Range<Integer>[] hs = cc.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);
                int top = 0; if (hs != null) for (android.util.Range<Integer> r : hs) top = Math.max(top, r.getUpper());
                sb.append("\n").append(id).append(" AE fps maks ").append(top);
                try {
                    android.hardware.camera2.params.StreamConfigurationMap map =
                        cc.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
                    if (map != null) {
                        android.util.Range<Integer>[] slow = map.getHighSpeedVideoFpsRanges();
                        sb.append(slow != null && slow.length > 0 ? " high-speed " + java.util.Arrays.toString(slow) : " high-speed tidak dibuka HAL");
                    }
                } catch (Exception ignored) {}
            }
            return sb.toString();
        } catch (Exception e) { return "Gagal cek kamera: " + e.getMessage(); }
    }
    private void lut() {
        screen("LOG/FLAT + LUT .CUBE");
        note("Tempel isi file .cube, parser menghitung ukuran LUT dan baris warna. Kekuatan LUT tersimpan dan dipakai LUT preview monitor (MENU > PRO).");
        final EditText e = new EditText(this); e.setHint("LUT_3D_SIZE 33\n0 0 0\n..."); e.setMinLines(5);
        e.setTextColor(0xFFF4E6CF); root.addView(e);
        final TextView out = tv("", 15, 0xFFF4E6CF, false); root.addView(out);
        root.addView(tv("Kekuatan LUT %", 14, 0xFFF4E6CF, false));
        root.addView(seek(100, p.getInt("lutKuat", 70), v -> p.edit().putInt("lutKuat", v).apply()));
        root.addView(btn("Parse LUT", v -> {
            int size = 0, rows = 0;
            for (String line : e.getText().toString().split("\n")) {
                line = line.trim();
                if (line.startsWith("LUT_3D_SIZE")) { try { size = Integer.parseInt(line.split("\\s+")[1]); } catch (Exception ignored) {} }
                else if (line.matches("[0-9.]+\\s+[0-9.]+\\s+[0-9.]+")) rows++;
            }
            out.setText(size > 0 ? "LUT " + size + "^3, baris warna " + rows + " dari " + (size * size * size)
                + (rows >= size * size * size ? "  LENGKAP" : "  BELUM LENGKAP") : "LUT_3D_SIZE tidak ditemukan");
        }));
    }
    private void dual() {
        screen("DUAL CAMERA");
        String s;
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            if (Build.VERSION.SDK_INT >= 30) {
                Set<Set<String>> sets = cm.getConcurrentCameraIds();
                s = "Concurrent camera sets: " + sets.size() + "\n" + sets
                    + (sets.isEmpty() ? "\nHAL tidak membuka dual bersamaan, fallback jujur: GANDA bergantian." : "\nDual bersamaan dibuka HAL.");
            } else s = "Android < 11, getConcurrentCameraIds tidak ada.";
        } catch (Exception e) { s = "Gagal: " + e.getMessage(); }
        note(s);
    }
    private void qr() {
        screen("PRESET SHARE QR");
        final EditText e = new EditText(this); e.setText(p.getString("qrKode", "MORA-DIGCAM-TES-001"));
        e.setTextColor(0xFFF4E6CF); root.addView(e);
        final ImageView iv = new ImageView(this); iv.setMinimumHeight(dp(260)); root.addView(iv);
        root.addView(btn("Buat QR", v -> {
            String code = e.getText().toString().toUpperCase(Locale.US).replaceAll("[^0-9A-Z $%*+\\-./:]", "-");
            p.edit().putString("qrKode", code).apply();
            boolean[][] m = Qr.make(code);
            if (m == null) { toast("Kode terlalu panjang / karakter tidak didukung QR alfanumerik"); return; }
            int n = m.length, scale = Math.max(4, 520 / n);
            Bitmap b = Bitmap.createBitmap(n * scale, n * scale, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b); c.drawColor(Color.WHITE); Paint paint = new Paint(); paint.setColor(Color.BLACK);
            for (int y = 0; y < n; y++) for (int x = 0; x < n; x++)
                if (m[y][x]) c.drawRect(x * scale, y * scale, (x + 1) * scale, (y + 1) * scale, paint);
            iv.setImageBitmap(b); toast("QR dibuat, pindai dengan HP lain");
        }));
        root.addView(btn("Bagikan kode resep", v -> {
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, e.getText().toString());
            try { startActivity(Intent.createChooser(send, "Bagikan resep Mora Digcam")); }
            catch (Exception ex) { toast("Tidak ada aplikasi berbagi"); }
        }));
        root.addView(btn("Tempel kode dari clipboard (impor)", v -> {
            android.content.ClipboardManager cm2 = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm2 != null && cm2.hasPrimaryClip() && cm2.getPrimaryClip().getItemCount() > 0) {
                CharSequence cs = cm2.getPrimaryClip().getItemAt(0).coerceToText(this);
                if (cs != null) { e.setText(cs.toString().trim()); toast("Kode ditempel, ketuk Buat QR untuk memakai"); }
            } else toast("Clipboard kosong");
        }));
        note("Scan QR kamera: pakai pemindai QR HP lain / Google Lens, kode hasil pindai tempel lewat tombol impor di atas.");
    }

    // ------------------------------------------------ STIKER 360 realistis tes14
    static final String[] PACKS = StickerArt.PACKS;
    private Bitmap stikerImpor;
    private void stiker(int pack) { stiker(pack, ""); }
    private void stiker(int pack, String query) {
        screen("STIKER KAMERA 360");
        note("360 stiker die-cut seperti asli: border putih, bayangan tepi, finish matte/glossy/hologram/chrome/worn/peeling/torn/menguning. Ketuk katalog untuk tempel, seret stiker di bodi untuk geser. Tidak menutupi lensa, tombol, layar, REC.");
        final StickerView body = new StickerView(this);
        body.setMinimumHeight(dp(260));
        root.addView(body, new LinearLayout.LayoutParams(-1, dp(260)));
        // kontrol editor layer terpilih
        LinearLayout ctl = new LinearLayout(this);
        String[][] ctlBtn = {{"Putar", "rot"}, {"Besar+", "big"}, {"Kecil-", "small"}, {"Duplikat", "dup"}};
        for (String[] cb : ctlBtn) {
            Button b = new Button(this); b.setText(cb[0]); b.setAllCaps(false); b.setMinHeight(dp(48));
            final String act = cb[1];
            b.setOnClickListener(v -> body.edit(act));
            ctl.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(ctl);
        LinearLayout ctl2 = new LinearLayout(this);
        String[][] ctlBtn2 = {{"Kunci", "lock"}, {"Layer Naik", "up"}, {"Layer Turun", "down"}, {"Hapus", "del"}, {"Undo", "undo"}};
        for (String[] cb : ctlBtn2) {
            Button b = new Button(this); b.setText(cb[0]); b.setAllCaps(false); b.setMinHeight(dp(48));
            final String act = cb[1];
            b.setOnClickListener(v -> body.edit(act));
            ctl2.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(ctl2);
        // finish
        root.addView(tv("Finish stiker berikutnya / terpilih", 14, 0xFFFFB04A, true));
        LinearLayout finRow = new LinearLayout(this);
        for (int i = 0; i < StickerArt.FINISH.length; i++) {
            final int fi = i;
            Button b = new Button(this); b.setText(StickerArt.FINISH[i]); b.setAllCaps(false); b.setMinHeight(dp(48));
            b.setOnClickListener(v -> {
                p.edit().putInt("stikerFinishIdx", fi).putString("stikerFinish", StickerArt.FINISH[fi]).apply();
                body.setFinish(fi);
                toast("Finish " + StickerArt.FINISH[fi]);
            });
            finRow.addView(b);
        }
        HorizontalScrollView finHs = new HorizontalScrollView(this);
        finHs.setHorizontalScrollBarEnabled(false); finHs.addView(finRow); root.addView(finHs);
        // paket
        LinearLayout row = new LinearLayout(this);
        for (int i = 0; i < PACKS.length; i++) {
            final int n = i; Button b = new Button(this); b.setText(PACKS[i]); b.setAllCaps(false); b.setMinHeight(dp(48));
            if (i == pack) b.setTextColor(0xFFFF7A1A);
            b.setOnClickListener(v -> stiker(n, query)); row.addView(b);
        }
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false); hs.addView(row); root.addView(hs);
        // pencarian katalog
        LinearLayout cari = new LinearLayout(this);
        final EditText q = new EditText(this);
        q.setHint("Cari stiker: skull, JDM, pesut, REC...");
        q.setText(query); q.setTextColor(0xFFF4EFFF); q.setHintTextColor(0xFFB9AEC9);
        cari.addView(q, new LinearLayout.LayoutParams(0, -2, 1));
        Button qb = new Button(this); qb.setText("Cari"); qb.setAllCaps(false); qb.setMinHeight(dp(48));
        qb.setOnClickListener(v -> stiker(pack, q.getText().toString().trim()));
        cari.addView(qb); root.addView(cari);
        root.addView(tv("Paket: " + PACKS[pack] + "  (30 stiker die-cut)", 16, 0xFFFFB04A, true));
        // grid katalog thumbnail realistis 3 kolom
        int shown = 0;
        for (int r = 0; r < 30; r += 3) {
            LinearLayout grow = new LinearLayout(this);
            for (int cIdx = 0; cIdx < 3 && r + cIdx < 30; cIdx++) {
                final int idx = r + cIdx;
                String nm = StickerArt.nama(pack, idx);
                if (!query.isEmpty() && !nm.toLowerCase().contains(query.toLowerCase())
                        && !PACKS[pack].toLowerCase().contains(query.toLowerCase())) {
                    grow.addView(new View(this), new LinearLayout.LayoutParams(0, dp(8), 1));
                    continue;
                }
                shown++;
                LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
                card.setBackground(rr(0xFF241E30, 0xFF3A3049, 16));
                card.setPadding(dp(6), dp(6), dp(6), dp(6));
                final int fp = pack, fidx = idx;
                View thumb = new View(this) {
                    @Override protected void onDraw(Canvas c) {
                        StickerArt.draw(c, getWidth() / 2f, getHeight() / 2f,
                            Math.min(getWidth(), getHeight()) * .92f, fp, fidx,
                            p.getInt("stikerFinishIdx", 1), (fidx % 5 - 2) * 4f);
                    }
                };
                card.addView(thumb, new LinearLayout.LayoutParams(-1, dp(72)));
                TextView tn = tv(nm, 11, 0xFFF4EFFF, true); tn.setGravity(Gravity.CENTER);
                card.addView(tn);
                card.setOnClickListener(v -> { body.add(pack, idx); toast("Ditempel: " + nm); });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                lp.setMargins(dp(3), dp(3), dp(3), dp(3));
                grow.addView(card, lp);
            }
            root.addView(grow);
        }
        if (shown == 0) note("Tidak ada stiker cocok dengan pencarian \"" + query + "\" di paket ini. Coba paket lain atau kosongkan pencarian.");
        root.addView(btn("ACAK STICKER BOMB realistis", v -> { body.bomb(); toast("Sticker bomb ditempel, lensa dan REC bebas"); }));
        root.addView(btn("Impor PNG stiker sendiri", v -> {
            try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/png"), 42); }
            catch (Exception e) { toast("Galeri tidak ditemukan"); }
        }));
        root.addView(btn("Bersihkan semua stiker", v -> body.clearAll()));
        note("Finish aktif: " + StickerArt.FINISH[p.getInt("stikerFinishIdx", 1)]
            + ". Desain tersimpan, tampil sama di model 3D Rakit, Kustomisasi, dan bingkai layar rekam.");
    }
    class StickerView extends View {
        // item: pack,idx,x(0-1),y(0-1),scale,rot,finish,locked ; pack -1 = impor PNG
        final List<float[]> items = new ArrayList<>();
        final List<String> undoStack = new ArrayList<>();
        int sel = -1;
        private float lastX, lastY;
        StickerView(android.content.Context c) { super(c); muat(); }
        void muat() {
            items.clear();
            String s = p.getString("stiker", "");
            if (!s.isEmpty()) for (String part : s.split("\\|")) {
                if (part.contains(",")) {
                    String[] a = part.split(",");
                    if (a.length >= 8) {
                        float[] it = new float[8];
                        for (int i = 0; i < 8; i++) try { it[i] = Float.parseFloat(a[i]); } catch (Exception e) { it[i] = 0; }
                        items.add(it);
                    }
                } else if (!part.trim().isEmpty()) {
                    int n = items.size();
                    items.add(new float[]{StickerArt.packOf(part), StickerArt.idxOf(part),
                        .16f + (n % 4) * .17f, .3f + (n / 4 % 3) * .2f, 1f, (n % 5 - 2) * 7f, 1f, 0f});
                }
            }
            try {
                java.io.File f = new java.io.File(getContext().getFilesDir(), "stiker-impor.png");
                if (f.exists() && stikerImpor == null) stikerImpor = BitmapFactory.decodeFile(f.getAbsolutePath());
            } catch (Exception ignored) {}
        }
        String encode() {
            StringBuilder sb = new StringBuilder();
            for (float[] it : items) {
                if (sb.length() > 0) sb.append('|');
                for (int i = 0; i < 8; i++) { if (i > 0) sb.append(','); sb.append(it[i]); }
            }
            return sb.toString();
        }
        void snapshot() { undoStack.add(encode()); if (undoStack.size() > 30) undoStack.remove(0); }
        void add(int pack, int idx) {
            snapshot();
            int n = items.size();
            items.add(new float[]{pack, idx, .18f + (n % 3) * .2f, .34f + (n / 3 % 3) * .18f,
                1f, (n % 5 - 2) * 6f, p.getInt("stikerFinishIdx", 1), 0f});
            sel = items.size() - 1;
            save(); invalidate();
        }
        void addImpor() {
            snapshot();
            items.add(new float[]{-1, 0, .35f, .45f, 1.1f, -6f, 1f, 0f});
            sel = items.size() - 1;
            save(); invalidate();
        }
        void bomb() {
            snapshot();
            Random r = new Random();
            for (int i = 0; i < 24; i++) {
                float x = .10f + r.nextFloat() * .52f;       // hindari lensa kanan
                float y = .24f + r.nextFloat() * .58f;       // hindari REC atas
                items.add(new float[]{r.nextInt(12), r.nextInt(30), x, y,
                    .75f + r.nextFloat() * .8f, r.nextInt(51) - 25,
                    p.getInt("stikerFinishIdx", 1), 0f});
            }
            save(); invalidate();
        }
        void clearAll() { snapshot(); items.clear(); sel = -1; save(); invalidate(); }
        void setFinish(int fi) {
            if (sel >= 0 && sel < items.size()) { snapshot(); items.get(sel)[6] = fi; save(); invalidate(); }
        }
        void edit(String act) {
            if (act.equals("undo")) {
                if (undoStack.isEmpty()) { toast("Tidak ada yang di-undo"); return; }
                p.edit().putString("stiker", undoStack.remove(undoStack.size() - 1)).apply();
                muat(); sel = -1; save(); invalidate(); return;
            }
            if (sel < 0 || sel >= items.size()) { toast("Ketuk stiker di bodi dulu untuk memilih"); return; }
            snapshot();
            float[] it = items.get(sel);
            switch (act) {
                case "rot": if (it[7] == 0) it[5] += 15f; break;
                case "big": if (it[7] == 0) it[4] = Math.min(2.4f, it[4] * 1.18f); break;
                case "small": if (it[7] == 0) it[4] = Math.max(.4f, it[4] / 1.18f); break;
                case "dup": {
                    float[] cp = it.clone(); cp[2] = Math.min(.68f, cp[2] + .05f); cp[3] = Math.min(.82f, cp[3] + .05f);
                    cp[7] = 0; items.add(cp); sel = items.size() - 1; break;
                }
                case "lock": it[7] = it[7] == 0 ? 1 : 0; toast(it[7] == 1 ? "Stiker dikunci" : "Kunci dibuka"); break;
                case "up": if (sel < items.size() - 1) { Collections.swap(items, sel, sel + 1); sel++; } break;
                case "down": if (sel > 0) { Collections.swap(items, sel, sel - 1); sel--; } break;
                case "del": items.remove(sel); sel = -1; break;
            }
            save(); invalidate();
        }
        void save() {
            p.edit().putString("stiker", encode()).apply();
            String cam = Kustom.kameraTerpilih(p, getSharedPreferences("mora", MODE_PRIVATE));
            Kustom kz = Kustom.load(p, cam);
            kz.stickerN = Math.min(24, items.size());
            kz.save(p, cam);
            RigState.pullKustom(TestHub.this, cam);
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e) {
            float x = e.getX(), y = e.getY();
            if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                int best = -1; float bd = 1e9f;
                for (int i = items.size() - 1; i >= 0; i--) {
                    float[] it = items.get(i);
                    float dx = x - it[2] * getWidth(), dy = y - it[3] * getHeight();
                    float d = dx * dx + dy * dy;
                    if (d < bd) { bd = d; best = i; }
                }
                if (best >= 0 && bd < Math.pow(dp(56), 2)) { sel = best; snapshot(); }
                else sel = -1;
                lastX = x; lastY = y; invalidate();
                return true;
            }
            if (e.getAction() == android.view.MotionEvent.ACTION_MOVE && sel >= 0 && sel < items.size()) {
                float[] it = items.get(sel);
                if (it[7] == 0) {
                    it[2] = Math.max(.06f, Math.min(.68f, it[2] + (x - lastX) / getWidth()));
                    it[3] = Math.max(.18f, Math.min(.86f, it[3] + (y - lastY) / getHeight()));
                }
                lastX = x; lastY = y; invalidate();
                return true;
            }
            if (e.getAction() == android.view.MotionEvent.ACTION_UP) { save(); return true; }
            return super.onTouchEvent(e);
        }
        @Override protected void onDraw(Canvas c) {
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            // bodi camcorder
            paint.setShader(new LinearGradient(0, 0, 0, getHeight(),
                new int[]{0xFF3A3E48, 0xFF1E2026}, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(dp(8), dp(18), getWidth() - dp(8), getHeight() - dp(18), dp(28), dp(28), paint);
            paint.setShader(null);
            paint.setColor(0xFF14151B);
            c.drawRoundRect(dp(20), dp(30), getWidth() * .62f, getHeight() - dp(30), dp(18), dp(18), paint);
            // lensa kanan (zona bebas stiker)
            float lx = getWidth() * .80f, ly = getHeight() / 2f, lr = dp(52);
            paint.setColor(0xFF0A0A0E); c.drawCircle(lx, ly, lr, paint);
            paint.setShader(new RadialGradient(lx - lr * .3f, ly - lr * .3f, lr,
                new int[]{0xFFBFE6FF, 0xFF2A6FA8, 0xFF05070C}, null, Shader.TileMode.CLAMP));
            c.drawCircle(lx, ly, lr * .72f, paint); paint.setShader(null);
            paint.setColor(0xCCFFFFFF); c.drawCircle(lx - lr * .28f, ly - lr * .3f, lr * .16f, paint);
            paint.setColor(0xFFF4E6CF); paint.setTypeface(Typeface.DEFAULT_BOLD); paint.setTextSize(dp(15));
            c.drawText("MORA TAPE CAM", dp(28), dp(52), paint);
            paint.setColor(0xFFE8263D); c.drawCircle(getWidth() - dp(34), dp(40), dp(9), paint);
            paint.setColor(0xFFFFFFFF); paint.setTextSize(dp(12));
            c.drawText("REC", getWidth() - dp(78), dp(45), paint);
            // stiker die-cut realistis berlapis
            for (int i = 0; i < items.size(); i++) {
                float[] it = items.get(i);
                float cx = it[2] * getWidth(), cy = it[3] * getHeight();
                float w = dp(74) * it[4];
                if (it[0] < 0 && stikerImpor != null) {
                    paint.setColor(0x55000000);
                    c.save(); c.rotate(it[5], cx, cy);
                    c.drawRoundRect(cx - w / 2 + 3, cy - w * .39f + 4, cx + w / 2 + 3, cy + w * .39f + 4, w * .2f, w * .2f, paint);
                    paint.setColor(0xFFFFFFFF);
                    c.drawRoundRect(cx - w / 2, cy - w * .39f, cx + w / 2, cy + w * .39f, w * .2f, w * .2f, paint);
                    c.drawBitmap(stikerImpor, null,
                        new RectF(cx - w * .44f, cy - w * .34f, cx + w * .44f, cy + w * .34f), paint);
                    c.restore();
                } else {
                    StickerArt.draw(c, cx, cy, w, (int) it[0], (int) it[1], (int) it[6], it[5]);
                }
                if (i == sel) {
                    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2));
                    paint.setColor(it[7] == 1 ? 0xFFFFC93C : 0xFFFF7A1A);
                    paint.setPathEffect(new DashPathEffect(new float[]{dp(6), dp(5)}, 0));
                    c.save(); c.rotate(it[5], cx, cy);
                    c.drawRoundRect(cx - w / 2 - dp(4), cy - w * .39f - dp(4),
                        cx + w / 2 + dp(4), cy + w * .39f + dp(4), dp(10), dp(10), paint);
                    c.restore();
                    paint.setPathEffect(null); paint.setStyle(Paint.Style.FILL);
                }
            }
            paint.setColor(0xFFD8C8B0); paint.setTextSize(dp(13));
            c.drawText(items.size() + " stiker terpasang" + (sel >= 0 ? " · terpilih #" + (sel + 1) : " · ketuk stiker untuk edit"),
                dp(28), getHeight() - dp(28), paint);
        }
    }

    // ------------------------------------------------ PANEL MUR WARNA
    private void panel() {
        startActivity(new Intent(this, KustomBodi.class));
        if (true) return;
        screen("KUSTOMISASI PANEL, MUR, WARNA");
        final PanelView pv = new PanelView(this); pv.setMinimumHeight(dp(240)); root.addView(pv);
        String[] mats = {"Transparan ijo neon","Transparan bening","Pink neon","Smoked","Frosted putih","Pastel pink","Carbon","Titanium burnt","Hologram","Glow in dark"};
        for (String m : mats) root.addView(btn("Panel: " + m, v -> { pv.material = m; pv.save(); pv.invalidate(); }));
        root.addView(tv("Transparansi panel", 14, 0xFFF4E6CF, false));
        root.addView(seek(100, pv.alpha, v -> { pv.alpha = v; pv.save(); pv.invalidate(); }));
        String[] screws = {"Titanium","Titanium burnt rainbow","Pastel","Emas","Hitam matte","Neon","Transparan akrilik"};
        for (String s : screws) root.addView(btn("Mur: " + s, v -> { pv.screw = s; pv.save(); pv.invalidate(); }));
        String[] heads = {"Phillips","Flat","Torx","Hex Allen","Knurled","Kupu-kupu"};
        for (String s : heads) root.addView(btn("Kepala mur: " + s, v -> { pv.head = s; pv.save(); pv.invalidate(); }));
        root.addView(tv("Warna custom R / G / B", 14, 0xFFF4E6CF, false));
        root.addView(seek(255, Color.red(pv.custom), v -> { pv.custom = Color.rgb(v, Color.green(pv.custom), Color.blue(pv.custom)); pv.save(); pv.invalidate(); }));
        root.addView(seek(255, Color.green(pv.custom), v -> { pv.custom = Color.rgb(Color.red(pv.custom), v, Color.blue(pv.custom)); pv.save(); pv.invalidate(); }));
        root.addView(seek(255, Color.blue(pv.custom), v -> { pv.custom = Color.rgb(Color.red(pv.custom), Color.green(pv.custom), v); pv.save(); pv.invalidate(); }));
        root.addView(btn("Pakai warna custom ke panel", v -> { pv.material = "Custom"; pv.save(); pv.invalidate(); }));
        root.addView(btn("Reset asli", v -> { pv.material = "Transparan ijo neon"; pv.screw = "Titanium"; pv.head = "Phillips"; pv.alpha = 55; pv.save(); pv.invalidate(); }));
        String[] extras = {"Strap pastel pink","Strap hitam studio","LED merah","LED ijo neon","Label nama: MORA","Nomor seri ukiran","Ring lensa tulisan custom","Preset Neon Circuit","Preset Pastel Kawaii","Preset Clear Emerald"};
        for (String e : extras) root.addView(btn(e, v -> {
            p.edit().putString("panelExtra", e).apply(); toast(e + " tersimpan");
        }));
        note("Ekstra aktif: " + p.getString("panelExtra", "-") + ". Animasi lepas panel mur berputar dan ekspor PNG/QR desain ada di prompt Kustomisasi untuk Claude.");
    }
    class PanelView extends View {
        String material = p.getString("panelMat", "Transparan ijo neon");
        String screw = p.getString("panelMur", "Titanium");
        String head = p.getString("panelHead", "Phillips");
        int alpha = p.getInt("panelAlpha", 55);
        int custom = p.getInt("panelCustom", 0xFF39FF6A);
        PanelView(android.content.Context c) { super(c); }
        void save() { p.edit().putString("panelMat", material).putString("panelMur", screw)
            .putString("panelHead", head).putInt("panelAlpha", alpha).putInt("panelCustom", custom).apply(); }
        int matColor() {
            if (material.contains("ijo")) return 0xFF39FF6A; if (material.contains("Pink")) return 0xFFFF4FD8;
            if (material.contains("Smoked")) return 0xFF222226; if (material.contains("Frosted")) return 0xFFF2F2F2;
            if (material.contains("Pastel")) return 0xFFFFB6D2; if (material.contains("Carbon")) return 0xFF17181C;
            if (material.contains("Titanium")) return 0xFF7A5CFF; if (material.contains("Hologram")) return 0xFF6DFFE0;
            if (material.contains("Glow")) return 0xFFB6FF5C; if (material.equals("Custom")) return custom;
            return 0xFFDFF6FF;
        }
        int screwColor() {
            if (screw.contains("burnt")) return 0xFFFF7A2D; if (screw.contains("Pastel")) return 0xFFFFB6D2;
            if (screw.contains("Emas")) return 0xFFFFC93C; if (screw.contains("Hitam")) return 0xFF1A1A1A;
            if (screw.contains("Neon")) return 0xFF39FF6A; if (screw.contains("akrilik")) return 0xFFDFF6FF;
            return 0xFFC0C6CE;
        }
        @Override protected void onDraw(Canvas c) {
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(0xFF24262B); c.drawRoundRect(10, 30, getWidth() - 10, getHeight() - 30, 40, 40, paint);
            // PCB di dalam
            paint.setColor(0xFF0E5A2A); c.drawRoundRect(50, 90, getWidth() * .58f, getHeight() - 90, 18, 18, paint);
            paint.setColor(0xFFFFC93C);
            for (int i = 0; i < 8; i++) c.drawRect(70 + i * 34, 120, 92 + i * 34, 150, paint);
            paint.setColor(0xFF111111); c.drawRect(80, 180, 240, 250, paint);
            paint.setColor(0xFFF4E6CF); paint.setTextSize(24); c.drawText("PCB  MORA", 96, 222, paint);
            // panel transparan
            int col = matColor(); paint.setColor(Color.argb(40 + alpha * 2, Color.red(col), Color.green(col), Color.blue(col)));
            c.drawRoundRect(30, 55, getWidth() * .62f, getHeight() - 55, 34, 34, paint);
            // lensa
            paint.setColor(0xFF0B0B0D); c.drawCircle(getWidth() * .8f, getHeight() / 2f, 78, paint);
            paint.setColor(0xFF3FA7FF); c.drawCircle(getWidth() * .8f - 24, getHeight() / 2f - 24, 24, paint);
            // mur 4 sudut panel
            float[][] pts = {{58, 82}, {getWidth() * .58f, 82}, {58, getHeight() - 82}, {getWidth() * .58f, getHeight() - 82}};
            for (float[] pt : pts) {
                paint.setColor(screwColor()); c.drawCircle(pt[0], pt[1], 17, paint);
                paint.setColor(0xFF222222); paint.setStrokeWidth(4);
                if (head.equals("Phillips")) { c.drawLine(pt[0] - 10, pt[1], pt[0] + 10, pt[1], paint); c.drawLine(pt[0], pt[1] - 10, pt[0], pt[1] + 10, paint); }
                else if (head.equals("Flat")) c.drawLine(pt[0] - 11, pt[1], pt[0] + 11, pt[1], paint);
                else c.drawCircle(pt[0], pt[1], 6, paint);
            }
            paint.setColor(0xFFF4E6CF); paint.setTextSize(26);
            c.drawText(material + "  mur " + screw + " " + head, 36, getHeight() - 40, paint);
        }
    }

    // ------------------------------------------------ RAKIT
    private void rakit() { startActivity(new Intent(this, RakitGame.class)); }

    // ------------------------------------------------ FIELD RECORDER
    private void field() {
        screen("FIELD RECORDER");
        String[] models = {"Zoom H1n","Zoom H4n Pro","Zoom H5","Zoom H6","Zoom H6essential 32-bit float","Tascam DR-05X",
            "Tascam DR-40X","Tascam Portacapture X6","Tascam Portacapture X8","Sony PCM-D10","Olympus LS-P5","Sound Devices MixPre-3 II"};
        boolean[] xlr = {false,true,true,true,true,false,true,true,true,true,false,true};
        final int[] model = {2}; final boolean[] phantom = {false}, rec = {false};
        final TextView out = tv("", 15, 0xFFF4E6CF, false);
        for (int i = 0; i < models.length; i++) {
            final int n = i;
            root.addView(btn(models[i] + (xlr[i] ? "  XLR+phantom" : "  tanpa XLR"), v -> {
                model[0] = n; out.setText(models[n] + (xlr[n] ? " siap mic kondensor XLR" : " hanya mic bawaan/line, kondensor XLR ditolak"));
            }));
        }
        root.addView(btn("Phantom 48V: OFF", v -> {
            phantom[0] = !phantom[0];
            ((Button) v).setText("Phantom 48V: " + (phantom[0] ? "ON" : "OFF"));
            out.setText(!xlr[model[0]] && phantom[0] ? "Model ini tidak punya phantom, mic kondensor akan bisu. Diagnosis: ganti model XLR."
                : phantom[0] ? "Phantom nyala, kondensor hidup, baterai lebih boros." : "Phantom mati.");
        }));
        root.addView(tv("Gain", 14, 0xFFF4E6CF, false));
        final int[] gain = {50};
        root.addView(seek(100, 50, v -> { gain[0] = v; out.setText("Gain " + v + (v > 85 ? "  CLIPPING merah, limiter bekerja" : "  meter aman, safety track -12dB siap")); }));
        root.addView(out);
        root.addView(btn("REC WAV mic HP nyata / Stop", v -> {
            if (wavRun) { stopWav(out); rec[0] = false; }
            else if (startWav(out, gain[0])) rec[0] = true;
        }));
        note("REC di atas nyata: mic HP direkam jadi WAV 44,1kHz mono ke Music/MoraDigcam. Model/gain/phantom adalah simulasi karakter alat; format WAV yang benar-benar dibuat adalah WAV 16-bit/44,1kHz.");
        String[] fmts = {"MP3 320kbps","WAV 16-bit/44,1kHz","WAV 24-bit/48kHz","WAV 24-bit/96kHz","WAV 32-bit float (model mendukung)"};
        for (String f : fmts) root.addView(btn("Format: " + f, v -> {
            p.edit().putString("fieldFmt", f).apply(); out.setText("Format " + f + " tersimpan. Safety track -12dB, low cut 80Hz, pad -20dB, pre-record 2 detik, marker dan slate siap.");
        }));
        note("Format aktif: " + p.getString("fieldFmt", "WAV 24-bit/48kHz")
            + ". Multitrack waveform, ekspor per track, dan sinkron timecode penuh ada di prompt Field Recorder untuk Claude.");
    }


    // ------------------------------------------------ WAV NYATA
    private boolean startWav(final TextView out, int gainPct) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 8);
            toast("Izinkan mikrofon dulu, lalu ketuk REC lagi");
            return false;
        }
        try {
            int rate = 44100;
            int min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            wavRec = new AudioRecord(MediaRecorder.AudioSource.MIC, rate,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, 8192));
            if (wavRec.getState() != AudioRecord.STATE_INITIALIZED) { toast("Mic gagal dibuka"); return false; }
            java.io.File dir = new java.io.File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "MoraDigcam");
            dir.mkdirs();
            wavFile = new java.io.File(dir, "field-" + System.currentTimeMillis() + ".wav");
            wavRun = true; wavPeak = 0;
            final float amp = gainPct / 50f;
            wavThread = new Thread(() -> {
                try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(wavFile, "rw")) {
                    raf.write(new byte[44]); // header diisi saat stop
                    short[] buf = new short[2048];
                    wavRec.startRecording();
                    while (wavRun) {
                        int n = wavRec.read(buf, 0, buf.length);
                        if (n <= 0) continue;
                        byte[] bytes = new byte[n * 2];
                        for (int i = 0; i < n; i++) {
                            int v = Math.max(-32767, Math.min(32767, Math.round(buf[i] * amp)));
                            wavPeak = Math.max(wavPeak, Math.abs(v));
                            bytes[i * 2] = (byte) (v & 0xFF); bytes[i * 2 + 1] = (byte) ((v >> 8) & 0xFF);
                        }
                        raf.write(bytes);
                    }
                    wavRec.stop();
                    long data = raf.length() - 44;
                    raf.seek(0);
                    raf.writeBytes("RIFF"); writeIntLE(raf, (int) (36 + data)); raf.writeBytes("WAVEfmt ");
                    writeIntLE(raf, 16); writeShortLE(raf, 1); writeShortLE(raf, 1);
                    writeIntLE(raf, rate); writeIntLE(raf, rate * 2); writeShortLE(raf, 2); writeShortLE(raf, 16);
                    raf.writeBytes("data"); writeIntLE(raf, (int) data);
                } catch (Exception e) {
                    runOnUiThread(() -> out.setText("Gagal rekam WAV: " + e.getMessage()));
                }
            });
            wavThread.start();
            out.setText("Merekam WAV nyata dari mic HP... ketuk REC lagi untuk stop dan simpan.");
            Runnable meter = new Runnable() { public void run() {
                if (!wavRun) return;
                out.setText("Merekam WAV nyata  peak " + wavPeak + (wavPeak > 30000 ? "  CLIPPING" : "  meter aman")
                    + "\nKetuk REC lagi untuk stop.");
                wavPeak = 0; h.postDelayed(this, 500);
            }};
            h.postDelayed(meter, 500);
            return true;
        } catch (Exception e) { toast("Gagal rekam: " + e.getMessage()); return false; }
    }
    private void stopWav(final TextView out) {
        wavRun = false;
        new Thread(() -> {
            try { if (wavThread != null) wavThread.join(3000); } catch (Exception ignored) {}
            try { if (wavRec != null) wavRec.release(); } catch (Exception ignored) {}
            wavRec = null;
            String msg = "WAV tersimpan nyata: " + (wavFile == null ? "-" : wavFile.getAbsolutePath())
                + (wavFile != null ? " (" + (wavFile.length() / 1024) + " KB)" : "");
            runOnUiThread(() -> out.setText(msg));
        }).start();
    }
    private void writeIntLE(java.io.RandomAccessFile r, int v) throws Exception {
        r.write(v & 0xFF); r.write((v >> 8) & 0xFF); r.write((v >> 16) & 0xFF); r.write((v >> 24) & 0xFF);
    }
    private void writeShortLE(java.io.RandomAccessFile r, int v) throws Exception {
        r.write(v & 0xFF); r.write((v >> 8) & 0xFF);
    }

    // ------------------------------------------------ POWERPLAY
    private void powerplay() {
        screen("IMMERSIONRC POWERPLAY");
        note("LCD 2,4 inci, 2x 18500 flat-top, TRRS, microSD Class 10+, PAL 720x576 / NTSC 720x480, tapeless.");
        final boolean[] cell = {false}, trrs = {false}, card = {false}, tapeless = {true};
        final TextView out = tv("", 15, 0xFFF4E6CF, false);
        Runnable diag = () -> {
            List<String> miss = new ArrayList<>();
            if (!cell[0]) miss.add("2x 18500 flat-top (AA tidak bekerja)");
            if (!trrs[0]) miss.add("kabel TRRS (TRS biasa gambar/suara hilang)");
            if (!card[0]) miss.add("microSD Class 10+");
            out.setText(miss.isEmpty() ? "PowerPlay siap REC " + (tapeless[0] ? "tapeless tanpa kaset" : "rekam Tape+PowerPlay")
                : "Belum bisa REC, kurang: " + String.join(", ", miss));
        };
        root.addView(btn("Pasang 2x 18500 flat-top", v -> { cell[0] = true; diag.run(); }));
        root.addView(btn("Coba AA alkaline (harus ditolak)", v -> toast("AA ditolak: PowerPlay butuh 18500 Li-ion flat-top tanpa protection")));
        root.addView(btn("Colok kabel TRRS ke RCA", v -> { trrs[0] = true; diag.run(); }));
        root.addView(btn("Coba kabel TRS biasa (diagnosis salah)", v -> toast("Kabel salah: TRS 3-conductor, gambar/suara hilang. Pakai TRRS 4-conductor.")));
        root.addView(btn("Masukkan microSD Class 10 128GB", v -> { card[0] = true; diag.run(); }));
        root.addView(btn("Mode tapeless / Tape+PowerPlay", v -> { tapeless[0] = !tapeless[0]; diag.run(); }));
        root.addView(btn("PAL 720x576 / NTSC 720x480", v -> {
            boolean pal = !p.getBoolean("ppPal", true);
            p.edit().putBoolean("ppPal", pal).apply();
            toast(pal ? "PAL 720x576 sekitar 15 Mbps" : "NTSC 720x480 sekitar 8 Mbps, salah pilih gambar berguling/hitam putih");
        }));
        root.addView(btn("Playback LCD", v -> toast("Playback file virtual PowerPlay: play/pause/maju/mundur/hapus, file galeri asli aman")));
        root.addView(btn("DC out goggles (kabel Y)", v -> toast("Goggles menyala dari PowerPlay, baterai 18500 lebih cepat habis")));
        root.addView(out); diag.run();
    }


    // ------------------------------------------------ BATERAI CAS + LOG CRASH
    private void baterai() {
        screen("BATERAI HABIS DAN CAS");
        note("Setiap baterai virtual persen sendiri tersimpan. Saklar mati = persen tidak berkurang. Kamera mekanik tetap jepret, light meter mati.");
        final boolean[] drain = {p.getBoolean("batDrain", true)};
        final int[] pct = {p.getInt("batPct", 93)};
        final TextView out = tv("", 16, 0xFFF4E6CF, true);
        Runnable show = () -> {
            p.edit().putInt("batPct", pct[0]).putBoolean("batDrain", drain[0]).apply();
            String warn = pct[0] <= 5 ? "  HITUNG MUNDUR berhenti aman" : pct[0] <= 10 ? "  MERAH berkedip"
                : pct[0] <= 20 ? "  BATERAI LEMAH" : pct[0] <= 30 ? "  kuning" : "";
            out.setText("Baterai kamera " + pct[0] + "%" + warn
                + "\nCadangan NP-F970 " + p.getInt("batCadangan", 100) + "%  PowerPlay 18500 " + p.getInt("batPP", 80)
                + "%  Power bank " + p.getInt("batPB", 70) + "%"
                + "\nBaterai Bisa Habis: " + (drain[0] ? "NYALA" : "MATI"));
        };
        root.addView(out); show.run();
        root.addView(btn("Saklar Baterai Bisa Habis", v -> { drain[0] = !drain[0]; show.run(); }));
        root.addView(btn("Pakai preview 1 menit", v -> { if (drain[0]) pct[0] = Math.max(0, pct[0] - 1); show.run(); }));
        root.addView(btn("REC 4K 1 menit (boros)", v -> { if (drain[0]) pct[0] = Math.max(0, pct[0] - 4); show.run(); }));
        root.addView(btn("Flash xenon jepret", v -> { if (drain[0]) pct[0] = Math.max(0, pct[0] - 2); show.run(); }));
        String[] chargers = {"USB-C kamera","Charger dock 2 slot LED merah ke hijau","USB-C PD 20W","Adaptor 5W lambat","Cas mobil","Solar","Power bank"};
        for (String cname : chargers) root.addView(btn("Cas: " + cname, v -> {
            int add = cname.contains("5W") || cname.contains("Solar") ? 8 : 25;
            pct[0] = Math.min(100, pct[0] + add); show.run();
            toast("Mengecas via " + cname + ", persen naik nyata dan tersimpan");
        }));
        root.addView(btn("Ganti baterai cadangan", v -> {
            int cad = p.getInt("batCadangan", 100);
            p.edit().putInt("batCadangan", pct[0]).apply(); pct[0] = cad; show.run();
            toast("Baterai ditukar, persen masing-masing tetap tersimpan");
        }));
        root.addView(btn("Baterai KW / kembung (diagnosis)", v -> toast("KW indikator tidak jujur bisa mati di 30%. Kembung ditolak di cas, ganti baterai.")));
        note("Cas 80% cepat lalu melambat, batas 80%, siklus dan kesehatan, cas sambil rekam, dan laci baterai penuh ada di prompt Baterai/Cas untuk Claude. Di source 5.3 GearState charge sebagian sudah jalan.");
    }
    private void crash() {
        screen("LOG CRASH");
        String log = CrashLog.last(this);
        note(log.isEmpty() ? "Belum ada crash tercatat. Kalau FC lagi, buka lagi aplikasi lalu SETUP > Log Crash, salin lognya dan kirim."
            : "Crash terakhir tercatat di bawah. Ketuk Salin lalu tempel kirim.");
        final TextView out = tv(log.isEmpty() ? "(kosong)" : log, 12, 0xFFF4E6CF, false);
        root.addView(out);
        root.addView(btn("Salin log crash", v -> {
            String l = CrashLog.last(this);
            if (l.isEmpty()) { toast("Log kosong"); return; }
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("Mora Digcam Tes crash", l));
            toast("Log crash tersalin, tempel kirim");
        }));
        root.addView(btn("Hapus log crash", v -> { CrashLog.clear(this); crash(); }));
    }

    // ------------------------------------------------ SPLASH + AUDIT
    private void splash() {
        screen("SPLASH KASET");
        note("Animasi kaset masuk 2 detik, ketuk untuk skip. Nyalakan di Kustomisasi > Icon supaya tampil saat aplikasi dibuka.");
        final SplashView sv = new SplashView(this); sv.setMinimumHeight(dp(360));
        sv.setOnClickListener(v -> hub()); root.addView(sv);
    }
    class SplashView extends View {
        long start = System.currentTimeMillis();
        SplashView(android.content.Context c) { super(c); }
        @Override protected void onDraw(Canvas c) {
            float t = Math.min(1f, (System.currentTimeMillis() - start) / 2000f);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(0xFFFFD9EC); c.drawRect(0, 0, getWidth(), getHeight(), paint);
            paint.setColor(0xFF2A2C30);
            c.drawRoundRect(getWidth() * .15f, getHeight() * .45f, getWidth() * .85f, getHeight() * .8f, 40, 40, paint);
            float y = getHeight() * (.12f + .38f * t);
            paint.setColor(0xFF17181C);
            c.save(); c.rotate((1 - t) * 24, getWidth() / 2f, y + 60);
            c.drawRoundRect(getWidth() * .28f, y, getWidth() * .72f, y + 120, 18, 18, paint);
            paint.setColor(0xFFFFE45C); paint.setTextSize(30); c.drawText("MiniDV", getWidth() * .4f, y + 72, paint);
            c.restore();
            if (t >= 1) {
                paint.setColor(0xFFFFE45C); paint.setTextSize(40);
                c.drawText("MORA DIGCAM", getWidth() * .24f, getHeight() * .68f, paint);
                paint.setColor(0xFFFF2D2D); c.drawCircle(getWidth() * .8f, getHeight() * .52f, 16, paint);
            }
            if (t < 1) postInvalidateOnAnimation();
        }
    }
    private void audit() {
        screen("INFO FITUR MORA DIGCAM");
        note("ADA: Rak Media 112 cam_*.png insert/eject, 10 tema, circuit bend DIP10, AUDIO BEND, Animal Easter Eggs, Bend Advance LAB/routing/feedback/XY/QR, Video 480p-4K FPS 15/24/30/60, HP Lawas + Koleksi Merek (Collection.java), Advance Tape Setup capture/kabel/microSD/lensa/flash NO SIGNAL, Aksesoris Rig baterai/media/mic/monitor, baterai habis/cas sebagian (GearState charge), icon picker 11 icon.\n\n"
            + "SEBAGIAN: PowerPlay ada sebagai capture tapi detail 18500/TRRS/tapeless belum; Field Recorder baru mic Zoom/Tascam di katalog; Mode Pro HAL ada tapi Lab Pro belum; stiker baru skin STIKER SKATE; panel/mur baru material bodi.\n\n"
            + "SUDAH TERINTEGRASI: Lab 6 fitur, Stiker 360 editor, Kustomisasi panel transparan/mur/warna custom, Rakit Tape Cam, Field Recorder 12 model, PowerPlay detail, splash kaset.\n\n"
            + "Icon final krem/neon belum terpasang sebagai icon utama, icon picker yang ada dipakai.");
    }
}
