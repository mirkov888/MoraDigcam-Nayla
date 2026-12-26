package com.mora.digcam;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.BroadcastReceiver;
import android.content.ClipboardManager;
import android.content.ContentUris;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.SurfaceTexture;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.media.MediaActionSound;
import android.media.MediaMetadataRetriever;
import android.media.MediaRecorder;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.text.InputFilter;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Mora Digcam — dibuat oleh Mora. */
public class MainActivity extends Activity implements SensorEventListener {
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) { Haptic.activity(this, e); return super.dispatchTouchEvent(e); }
    private static final float[] RATIOS = {3f / 4f, 1f, 9f / 16f};
    private static final String[] RNAMES = {"3:4", "1:1", "9:16"};
    private static final String[] MODES = {"FOTO", "VIDEO", "GANDA", "HALF", "BOOTH"};
    private static final int PHOTO = 0, VIDEO = 1, DOUBLE = 2, HALF = 3, BOOTH = 4;
    private static final String[] CAPTIONS = {"Mora", "NAMA KAMERA", "JUDUL", "KOSONG"};
    private static final String[] SIZES = {"1M", "3M", "5M", "8M", "12M", "108M"};
    // sisi hasil filter; master 108MP disimpan apa adanya tanpa decode
    private static final int[] SIDES = {1280, 2048, 2592, 3264, 4000, 4096};
    private static final float[] STRENGTHS = {1f, .75f, .5f};
    private static final String[] BEAUTIES = {"OFF", "HALUS", "SANGAT HALUS"};
    private static final float[] BEAUTY = {0f, .5f, 1f};
    private static final String[] DUSTS = {"AUTO", "ON", "OFF"};
    private static final int[] ROLLS = {0, 12, 24, 36};
    private static final String[] FLASHES = {"OFF", "AUTO", "ON", "SENTER"};
    private static final String[] TABS = {"FOTO", "KAMERA", "PRO", "SETUP"};
    private static final int[] ISOS = {0, 100, 200, 400, 800, 1600, 3200, 6400};
    private static final long[] TIMES = {0, 250_000L, 500_000L, 1_000_000L, 2_000_000L, 4_000_000L, 8_000_000L, 16_666_667L,
            33_333_333L, 66_666_667L, 125_000_000L, 250_000_000L, 500_000_000L, 1_000_000_000L, 2_000_000_000L, 4_000_000_000L};
    private static final float[] FOCUS = {-1, 0, .33f, 1, 2, 3.33f, 5, 10};
    private static final String[] FOCUS_NAMES = {"AUTO", "TAK HINGGA", "3 m", "1 m", "50 cm", "30 cm", "20 cm", "10 cm"};
    /** Satu antrean latar untuk olah dan simpan foto, supaya layar tidak macet. */
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    /** Satu pilihan lensa di layar. */
    private static final class Chip {
        final String label;
        final Cam.Lens lens;
        final float zoom;
        Chip(String label, Cam.Lens lens, float zoom) { this.label = label; this.lens = lens; this.zoom = zoom; }
    }

    /** Satu foto/video milik aplikasi ini. */
    private static final class Media {
        final Uri uri;
        final boolean video;
        final long date;
        Media(Uri uri, boolean video, long date) { this.uri = uri; this.video = video; this.date = date; }
    }

    private final Handler ui = new Handler(Looper.getMainLooper());
    /** Khusus tunda milik layar ini (timer, flash, booth), aman dibatalkan saat keluar. */
    private final Handler later = new Handler(Looper.getMainLooper());
    private final MediaActionSound sounds = new MediaActionSound();
    private ToneGenerator tone;
    private Renderer gl;
    private Cam cam;
    private SurfaceTexture st;
    private OrientationEventListener orient;
    private SensorManager sensors;

    private LinearLayout root;
    private FrameLayout stage, screen;
    private SurfaceView view;
    private Lcd lcd;
    private ImageView review;
    private View led, white;
    private Rack rack;
    // media
    private boolean inserted, askInsert, capacityOn = true;
    private MediaView mediaView;
    private TextView bendKey, ejectKey;
    private ThemePick themePick;
    // panel circuit bend
    private BendPanel bendPanel;
    private BendState bend = new BendState();
    private LinearLayout modeRow, controls, shutterRow;
    private FrameLayout bottom;
    private boolean panelOpen;
    private int inten;
    private boolean skinOn;
    private Skin skin = Skin.plain();
    private SeekBar bendBar;
    private TextView varKey;
    private boolean prism, contour;
    private int palette;
    private int vxBody, sense;
    private boolean micOn, stretch, tapeless, cleanCopy;
    private Meter meter;
    // meter frame 120fps: ring buffer delta Choreographer, tanpa alokasi per frame
    private final float[] frameMs = new float[240];
    private int frameN, frameHead; private long lastFrameNs;
    private final Choreographer.FrameCallback frameCb = new Choreographer.FrameCallback() {
        public void doFrame(long ns) {
            if (!resumed) { lastFrameNs = 0; return; }
            if (lastFrameNs != 0) {
                frameMs[frameHead] = (ns - lastFrameNs) / 1e6f;
                frameHead = (frameHead + 1) % frameMs.length;
                if (frameN < frameMs.length) frameN++;
            }
            lastFrameNs = ns;
            Choreographer.getInstance().postFrameCallback(this);
        }
    };
    private String frameStat() {
        if (frameN < 10) return "mengukur...";
        float[] s = new float[frameN];
        System.arraycopy(frameMs, 0, s, 0, frameN);
        java.util.Arrays.sort(s);
        float p50 = s[frameN / 2], p95 = s[Math.min(frameN - 1, (int) (frameN * .95f))];
        int ok = 0; for (float v : s) if (v <= 8.4f) ok++;
        return String.format(Locale.US, "p50 %.1fms p95 %.1fms <=8,3ms %d%%", p50, p95, ok * 100 / frameN);
    }
    private float loud;
    private static final String[] COMPONENTS = {"Warna", "Grain", "Soft", "Vignette", "Glitch"};
    private final int[] part = new int[5];
    private static final String[] PALETTES = {"ACID PINK", "UNGU NEON", "PINK PUCAT", "BIRU STREAK"};
    private Ui.Pad pad;
    private Ui.Shutter shutter;
    private TextView brand, model;
    private KustomFrame kustomFrame;
    private final TextView[] modeKeys = new TextView[MODES.length];
    private final int[] art = new int[Preset.ALL.length];

    private int presetIdx, ratio, mode, frameType, timer, sizeIdx, captionIdx, flashMode, strengthIdx, bodyIdx;
    private int beautyIdx, dustIdx, rollIdx, videoRes, lcdMode;
    private int videoFps = 2, videoRate = 1;
    private int device, playIdx = -1, playToken, focusToken, menuKind, menuTab;
    private boolean date, mirrorSelfie, soundOn, volumeZoom, faces;
    private boolean busy, resumed, pressing, focusReady, wantShoot, boothOn;
    private int boothId, shotToken;
    private long capDate, batteryAt, lastLevel;
    private String title = "";
    private float glitch;
    private boolean touching;
    // panel mode rekam
    private int bendValue, modeBefore = -1;
    private boolean bw, fish, recOsd, hiss, autoWide;
    private LinearLayout panel;
    private final TextView[] toggles = new TextView[4];
    private Hiss noise;
    private GearState gear;
    private View gearPanel;
    private LinearLayout gearNav;
    private LinearLayout gearCover;
    private TextView gearText, gearChip;
    private int seedNo;
    private boolean seedLock, burstOn;
    private LinearLayout seedRow;
    private TextView seedKey, lockKey, knobKey, bendLabel;
    private static final String[] KNOBS = {"Warna palsu", "Pisah RGB", "Warping", "Noise", "Posterize", "Chroma bleed", "Tearing"};
    private final int[] knob = new int[7];
    // jepret beruntun
    private static final int BURST_MAX = 15;
    private final ArrayList<byte[]> burst = new ArrayList<byte[]>();
    private boolean bursting;
    private int burstRot, burstNo, burstTotal;
    private boolean burstMirror;
    private float burstAspect;
    private volatile Bitmap first;
    private final ArrayList<Bitmap> booth = new ArrayList<Bitmap>();
    private final ArrayList<Uri> rollShots = new ArrayList<Uri>();
    private final ArrayList<Media> roll = new ArrayList<Media>();
    private Uri videoUri, pendingEdit;
    private MediaRecorder recorder; private int savedAssist = -1;
    private String lastCodec = "-"; private int lastW, lastH, lastBps, lastFps;
    private int encStep = 1, lastReqW, lastReqH, lastStep;
    private float lastDur;
    private ParcelFileDescriptor videoFd;
    // Android tidak memberi tombol power ke aplikasi; yang bekerja adalah
    // broadcast layar mati + onPause, keduanya memfinalisasi rekaman sinkron.
    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
            if (recorder != null) stopVideo(true);
        }
    };
    private boolean screenOffRegistered;

    // ------------------------------------------------------------------ siklus hidup

    @Override
    public void onCreate(Bundle b) {
        CrashLog.install(this);
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        for (int i = 0; i < art.length; i++) art[i] = getResources().getIdentifier("cam_" + i, "drawable", getPackageName());
        cam = new Cam(this, ui);
        cam.onInfo = new Runnable() { public void run() { exposure(); } };
        cam.onFaces = new Runnable() { public void run() { showFaces(); } };
        cam.onFail = new Runnable() { public void run() { lensFailed(); } };
        cam.onHiFail = new Runnable() { public void run() {
            sizeIdx = 4; cam.hiRes = false; reopen(); info();
            message("Sesi 108MP ditolak HAL, balik 12M");
        }};
        restore();
        gear = new GearState(this);
        gear.use(Preset.ALL[presetIdx]);
        loadZoo();
        try { tone = new ToneGenerator(AudioManager.STREAM_SYSTEM, 70); }
        catch (RuntimeException e) { tone = null; }
        sensors = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        orient = new OrientationEventListener(this) {
            public void onOrientationChanged(int d) {
                if (d < 0) return;
                device = ((d + 45) / 90 * 90) % 360;
                // arah dikunci selama merekam
                if (gl != null && recorder == null && turn() != heldTurn && lofi()) refresh();
            }
        };
        build();
        registerReceiver(screenOff, new IntentFilter(Intent.ACTION_SCREEN_OFF));
        screenOffRegistered = true;
        if (b == null && getSharedPreferences("tes", MODE_PRIVATE).getBoolean("splashOn", false))
            showSplash();
        if (b == null && askInsert) inserted = false;
        showLock();
        lcd.bootUntil = SystemClock.elapsedRealtime() + 1200;
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}, 1);
    }

    private void restore() {
        SharedPreferences p = getSharedPreferences("mora", MODE_PRIVATE);
        presetIdx = Preset.index(p.getString("presetName", "CCD 2004"), 0);
        ratio = p.getInt("ratio", 0) % RATIOS.length;
        mode = p.getInt("mode", 0) % MODES.length;
        frameType = p.getInt("frame2", 0) % Photo.FRAMES.length;
        timer = p.getInt("timer", 0);
        sizeIdx = p.getInt("size3", 3) % SIZES.length;
        cam.hiRes = sizeIdx == 5;
        captionIdx = p.getInt("caption2", 0) % CAPTIONS.length;
        flashMode = p.getInt("flash", 0) % FLASHES.length;
        strengthIdx = p.getInt("strength", 0) % STRENGTHS.length;
        bodyIdx = p.getInt("body", 0) % Theme.ALL.length;
        Theme.use(bodyIdx);
        beautyIdx = p.getInt("beauty", 0) % BEAUTIES.length;
        dustIdx = p.getInt("dust", 0) % DUSTS.length;
        rollIdx = p.getInt("roll", 0) % ROLLS.length;
        // versi lama: 0 = 720p, 1 = 1080p
        videoRes = p.getInt("vres", p.getInt("videoRes", 0) % 2 + 1) % 4;
        videoFps = p.getInt("vfps", 2) % 4;
        videoRate = p.getInt("vrate", 1) % 3;
        encStep = Math.max(0, Math.min(2, p.getInt("encStep", 1)));
        lcdMode = p.getInt("lcd", 0) % 2;
        date = p.getBoolean("date", true);
        mirrorSelfie = p.getBoolean("mirror", true);
        soundOn = p.getBoolean("sound", true);
        volumeZoom = p.getBoolean("volzoom", false);
        faces = p.getBoolean("faces", true);
        capDate = p.getLong("capDate", 0);
        title = p.getString("title", "");
        for (String s : p.getString("rollShots", "").split("\\|")) if (s.length() > 0) rollShots.add(Uri.parse(s));
        cam.faceDetect = faces;
        bendValue = p.getInt("bend", 50);
        recOsd = p.getBoolean("recOsd", true);
        hiss = p.getBoolean("hiss", false);
        cam.pro = p.getBoolean("pro", false);
        cam.proIso = p.getInt("proIso", 0);
        cam.proNs = p.getLong("proNs", 0);
        cam.proFocus = p.getFloat("proFocus", -1);
        cam.stabMode = Math.max(0, Math.min(3, p.getInt("stabMode", 1)));
        cam.stabStrength = Math.max(0, Math.min(100, p.getInt("stabStrength", 50)));
        // sekali saja setelah pembaruan: pakai warna retro natural
        if (!p.getBoolean("v31", false)) {
            presetIdx = Preset.index("RETRO NATURAL", presetIdx);
            p.edit().putBoolean("v31", true).apply();
        }
        burstOn = p.getBoolean("burst", true);
        vxBody = p.getInt("vx", 0) % Skin.VX_NAMES.length;
        sense = p.getInt("sense", 50);
        micOn = p.getBoolean("mic", true);
        stretch = p.getBoolean("stretch", false);
        tapeless = p.getBoolean("tapeless", false);
        cleanCopy = p.getBoolean("clean", false);
        inserted = p.getBoolean("inserted", false);
        askInsert = p.getBoolean("askInsert", false);
        capacityOn = p.getBoolean("capacity", true);
        for (int i = 0; i < part.length; i++) part[i] = p.getInt("part" + i, 50);
        skinOn = p.getBoolean("skin", true);
        prism = p.getBoolean("prism", false);
        contour = p.getBoolean("contour", false);
        palette = p.getInt("palette", 0) % PALETTES.length;
        inten = p.getInt("inten2", 70);
        seedLock = p.getBoolean("seedLock", false);
        seedNo = p.getInt("seed", (int) (Math.random() * 10000));
        for (int i = 0; i < knob.length; i++) knob[i] = p.getInt("knob" + i, 50);
        Preset now = Preset.ALL[presetIdx];
        bw = p.getBoolean("bw", now.lofi == 2);
        fish = p.getBoolean("fish", now.lofi == 2);
    }

    private void save() {
        StringBuilder shots = new StringBuilder();
        for (Uri u : rollShots) shots.append(u).append('|');
        SharedPreferences.Editor k = getSharedPreferences("mora", MODE_PRIVATE).edit()
                .putBoolean("burst", burstOn).putBoolean("skin", skinOn).putBoolean("prism", prism).putBoolean("contour", contour).putInt("palette", palette).putInt("inten2", inten).putInt("vx", vxBody).putInt("sense", sense).putBoolean("mic", micOn)
                .putBoolean("stretch", stretch).putBoolean("tapeless", tapeless).putBoolean("clean", cleanCopy).putBoolean("inserted", inserted).putBoolean("askInsert", askInsert).putBoolean("capacity", capacityOn).putBoolean("seedLock", seedLock).putInt("seed", seedNo);
        for (int i = 0; i < knob.length; i++) k.putInt("knob" + i, knob[i]);
        for (int i = 0; i < part.length; i++) k.putInt("part" + i, part[i]);
        k.apply();
        getSharedPreferences("mora", MODE_PRIVATE).edit()
                .putString("presetName", Preset.ALL[presetIdx].name).putInt("ratio", ratio).putInt("mode", mode)
                .putInt("frame2", frameType).putInt("timer", timer).putInt("size3", sizeIdx).putInt("caption2", captionIdx)
                .putInt("flash", flashMode).putInt("strength", strengthIdx).putInt("body", bodyIdx)
                .putInt("beauty", beautyIdx).putInt("dust", dustIdx).putInt("roll", rollIdx)
                .putInt("vres", videoRes).putInt("vfps", videoFps).putInt("vrate", videoRate).putInt("encStep", encStep).putInt("lcd", lcdMode).putBoolean("date", date)
                .putBoolean("mirror", mirrorSelfie).putBoolean("sound", soundOn).putBoolean("volzoom", volumeZoom)
                .putBoolean("faces", faces).putLong("capDate", capDate).putString("title", title)
                .putString("rollShots", shots.toString()).putInt("bend", bendValue).putBoolean("recOsd", recOsd)
                .putBoolean("hiss", hiss).putBoolean("pro", cam.pro).putInt("proIso", cam.proIso)
                .putLong("proNs", cam.proNs).putFloat("proFocus", cam.proFocus).putInt("stabMode", cam.stabMode).putInt("stabStrength", cam.stabStrength).putBoolean("bw", bw).putBoolean("fish", fish).apply();
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        fast();
        lastFrameNs = 0;
        Choreographer.getInstance().removeFrameCallback(frameCb);
        Choreographer.getInstance().postFrameCallback(frameCb);
        if (gl != null) gl.covered = gearPanel != null;
        ui.removeCallbacks(gearTick);
        ui.post(gearTick);
        zoo.reset();
        ui.postDelayed(zooTick, 600);
        orient.enable();
        // sensor hanya saat layar rekam terlihat (unregister di onPause),
        // batching laporan supaya CPU tidak bangun tiap sampel: hemat baterai
        sensors.unregisterListener(this);
        Sensor acc = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (acc != null) sensors.registerListener(this, acc, SensorManager.SENSOR_DELAY_UI, 200_000);
        Sensor gyro = sensors.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        // gyro EIS butuh sampel rapat; mode mati kembali hemat baterai
        if (gyro != null) sensors.registerListener(this, gyro,
                cam.stabMode > 0 ? SensorManager.SENSOR_DELAY_GAME : SensorManager.SENSOR_DELAY_UI,
                cam.stabMode > 0 ? 20_000 : 100_000);
        load();
        SharedPreferences mp = getSharedPreferences("mora", MODE_PRIVATE);
        bodyIdx = mp.getInt("body", bodyIdx) % Theme.ALL.length;
        Theme.use(bodyIdx);
        skinOn = mp.getBoolean("skin", skinOn);
        vxBody = mp.getInt("vx", vxBody) % Skin.VX_NAMES.length;
        syncTorch();
        info();
        applyKustomRekam();
        start();
        String savedMsg = getSharedPreferences("mora", MODE_PRIVATE).getString("savedRecMsg", "");
        if (!savedMsg.isEmpty()) {
            getSharedPreferences("mora", MODE_PRIVATE).edit().remove("savedRecMsg").apply();
            message(savedMsg);
            toast(savedMsg);
        }
        int og = getIntent() != null ? getIntent().getIntExtra("openGear", -1) : -1;
        if (og >= 0) {
            getIntent().removeExtra("openGear");
            ui.postDelayed(new Runnable() { public void run() { openGear(og); } }, 250);
        }
    }

    /** Hasil Rakit/Kustomisasi/Pilih Kamera berlaku di layar rekam ini. */
    private void applyKustomRekam() {
        SharedPreferences mora = getSharedPreferences("mora", MODE_PRIVATE);
        String nama = mora.getString("presetName", Preset.ALL[presetIdx].name);
        int idx = Preset.index(nama, presetIdx);
        if (idx != presetIdx && recorder == null) {
            inserted = mora.getBoolean("inserted", inserted);
            select(idx);
        } else if (mora.getBoolean("dariKustom", false)) {
            inserted = true;
            if (inten < 60 || inten > 75) inten = 70;
            refresh();
        }
        mora.edit().putBoolean("dariKustom", false).apply();
        Kustom kz = Kustom.load(getSharedPreferences("tes", MODE_PRIVATE),
            Preset.ALL[presetIdx].name);
        if (kustomFrame != null) {
            kustomFrame.kz = kz;
            kustomFrame.kamera = Preset.ALL[presetIdx].name;
            kustomFrame.invalidate();
        }
        if (kz.on) {
            brand.setText(kz.label);
            model.setText(Preset.ALL[presetIdx].name + "\n" + MediaKind.format(Preset.ALL[presetIdx]));
            led.setBackground(Ui.grad(dp(5), kz.ledCol, kz.ledCol));
        }
    }

    private void start() {
        if (gl != null || checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return;
        final Renderer[] mine = new Renderer[1];
        mine[0] = new Renderer(new Renderer.Ready() {
            public void ready(final SurfaceTexture s) {
                ui.post(new Runnable() { public void run() {
                    if (!resumed || gl != mine[0]) return;
                    st = s;
                    cam.open(s);
                    if (pendingEdit != null) { Uri u = pendingEdit; pendingEdit = null; edit(u); }
                }});
            }
        });
        gl = mine[0];
        Surface s = view.getHolder().getSurface();
        if (s != null && s.isValid()) gl.setWindow(s);
        refresh();
    }

    @Override
    protected void onPause() {
        resumed = false;
        Choreographer.getInstance().removeFrameCallback(frameCb);
        ui.removeCallbacks(gearTick);
        ui.removeCallbacks(zooTick);
        zooDrawn = false;
        closeZoo();
        orient.disable();
        ui.removeCallbacks(audioTick);
        stopMeter();
        sensors.unregisterListener(this);
        if (recorder != null) stopVideo(true);
        shutterCancel();
        cancelBooth();
        save();
        later.removeCallbacksAndMessages(null);
        if (bursting) busy = false;
        bursting = false;
        burst.clear();
        for (Runnable r : new Runnable[]{stampTick, clearFocus, clearMessage, endReview, glitchStep}) ui.removeCallbacks(r);
        stopZoom();
        touching = false;
        glitch = 0;
        busy = false;
        lcd.count = "";
        lcd.message = "";
        lcd.focus = 0;
        lcd.faces = new float[0][];
        endFlash();
        cam.torch = false;
        closeRack();
        closeThemes();
        ui.removeCallbacks(tapeTick);
        closeOverlay();
        cam.close();
        if (gl != null) {
            final Renderer old = gl;
            gl = null;
            st = null;
            old.detach();
            // dilepas setelah antrean foto selesai diproses
            IO.execute(new Runnable() { public void run() { old.release(); } });
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (screenOffRegistered) { try { unregisterReceiver(screenOff); } catch (Exception ignored) {} screenOffRegistered = false; }
        if (tone != null) tone.release();
        sounds.release();
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int c, String[] p, int[] g) {
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) { if (resumed) start(); }
        else toast("Izin kamera diperlukan");
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        boolean volume = code == KeyEvent.KEYCODE_VOLUME_DOWN || code == KeyEvent.KEYCODE_VOLUME_UP;
        if (volume && volumeZoom) {
            if (e.getRepeatCount() == 0) zoomHold(code == KeyEvent.KEYCODE_VOLUME_UP ? 1 : -1, true);
            return true;
        }
        if (volume || code == KeyEvent.KEYCODE_CAMERA) {
            if (e.getRepeatCount() == 0) { Haptic.strong(this); shutterDown(); }
            return true;
        }
        return super.onKeyDown(code, e);
    }

    @Override
    public boolean onKeyUp(int code, KeyEvent e) {
        boolean volume = code == KeyEvent.KEYCODE_VOLUME_DOWN || code == KeyEvent.KEYCODE_VOLUME_UP;
        if (volume && volumeZoom) { zoomHold(0, false); return true; }
        if (volume || code == KeyEvent.KEYCODE_CAMERA) { shutterUp(); return true; }
        return super.onKeyUp(code, e);
    }

    @Override
    public void onBackPressed() {
        if (boothOn) { cancelBooth(); message("Booth dibatalkan"); }
        else if (zooMenu != null) closeZoo();
        else if (themePick != null) closeThemes();
        else if (rack != null) closeRack();
        else if (gearPanel instanceof SetupScreen && ((SetupScreen) gearPanel).art.sheet >= 0) ((SetupScreen) gearPanel).art.sheet = -1;
        else if (gearPanel != null) closeGear();
        else if (advanceOpen) showAdvance(false);
        else if (panelOpen) showPanel(false);
        else if (lcd.items != null) back();
        else if (playIdx >= 0) closeOverlay();
        else super.onBackPressed();
    }

    // ------------------------------------------------------------------ sensor: waterpass dan guncangan

    @Override
    public void onSensorChanged(SensorEvent e) {
        float x = e.values[0], y = e.values[1], z = e.values[2];
        if (e.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            spin = Math.max(spin * .9f, (Math.abs(x) + Math.abs(y) + Math.abs(z)) / 5);
            lab.tilt = Math.min(1, lean + spin);
            gyroEis(x, y, e.timestamp);
            return;
        }
        lean = Math.min(1, Math.abs(x) / 7);
        spin *= .92f;
        lab.tilt = Math.min(1, lean + spin);
        if (recorder != null && Math.abs(Math.sqrt(x * x + y * y + z * z) - 9.8) > 7) kick(.9f);
        long now = SystemClock.elapsedRealtime();
        if (lcd.display != 1 || now - lastLevel < 100) return;
        lastLevel = now;
        float before = lcd.level;
        if (Math.abs(z) > 8.5f) lcd.level = 999; // HP rebah, tidak ada cakrawala
        else {
            float a = (float) Math.toDegrees(Math.atan2(x, y));
            a -= Math.round(a / 90) * 90;
            lcd.level = lcd.level > 900 ? a : lcd.level * .6f + a * .4f;
        }
        // redraw LCD hanya bila waterpass benar-benar bergerak
        if (Math.abs(lcd.level - before) > .25f || (before > 900) != (lcd.level > 900)) lcd.invalidate();
    }

    private float lean, spin;
    // gyro EIS: integrasi laju sudut, target halus, geser crop melawan guncangan
    private long gyroAt; private float gyroX, gyroY, stabOffX, stabOffY;
    static final String[] STAB = {"MATI", "STANDAR", "KUAT", "GIMBAL"};
    /** Faktor support rig: tripod/gimbal virtual mengurangi crop yang dibutuhkan. */
    /** Faktor stabilisasi bawaan preset action/gimbal/drone; pilihan MATI user tetap menang. */
    private float presetStabFactor() {
        Preset p = Preset.ALL[presetIdx];
        String n = p.name;
        if (p.shape == 10 || p.shape == 11) return .48f;
        if (p.shape == 12) return .62f;
        if (p.shape != 9) return 1f;
        if (n.contains("HERO 4") || n.contains("HERO 5")) return .95f;
        if (n.contains("HERO 7") || n.contains("ACTION 1")) return .82f;
        if (n.contains("HERO 9") || n.contains("HERO 10") || n.contains("ACTION 3")) return .68f;
        return .58f; // HyperSmooth 5/6 dan RockSteady generasi baru
    }
    private float supportFactor() {
        float preset = presetStabFactor();
        if (gear == null) return preset;
        gear.use(Preset.ALL[presetIdx]);
        int s = gear.rig.v[Gear.Rig.SUPPORT];
        if (s <= 0) return preset;
        String n = Gear.name(Gear.SUPPORTS[Math.min(s, Gear.SUPPORTS.length - 1)]);
        float support = 1f;
        if (n.contains("Tripod")) support = .25f;
        else if (n.contains("Gimbal") || n.contains("Drone") || n.contains("Magnetic")) support = .5f;
        else if (n.contains("Slider") || n.contains("Monopod") || n.contains("Gorillapod")) support = .7f;
        else if (n.contains("Chest") || n.contains("Helmet") || n.contains("Suction")) support = 1.1f;
        return Math.max(.22f, Math.min(1.1f, preset * support));
    }
    private float stabCrop() {
        if (cam.stabMode == 0) return 0f;
        float base = cam.stabMode == 1 ? .04f : cam.stabMode == 2 ? .09f : .14f;
        return Math.min(.18f, base * (.4f + cam.stabStrength / 100f * 1.2f) * supportFactor());
    }
    private void gyroEis(float gx, float gy, long ts) {
        if (gl == null) return;
        float crop = stabCrop();
        gl.stabCrop = crop;
        if (crop <= 0) { gl.stabX = gl.stabY = 0; gyroAt = ts; return; }
        float dt = gyroAt == 0 ? .02f : Math.max(.001f, Math.min(.1f, (ts - gyroAt) / 1e9f));
        gyroAt = ts;
        // sudut guncangan; bocor pelan ke tengah supaya pan disengaja tetap diikuti
        float leak = cam.stabMode == 3 ? .995f : .98f;
        gyroX = gyroX * leak + gy * dt;
        gyroY = gyroY * leak + gx * dt;
        float k = .10f * (.4f + cam.stabStrength / 100f);
        float lim = crop * .45f;
        float tx = Math.max(-lim, Math.min(lim, -gyroX * k));
        float ty = Math.max(-lim, Math.min(lim, gyroY * k));
        Preset sp = Preset.ALL[presetIdx];
        float smooth = sp.shape == 10 || sp.shape == 11 ? .14f
                : sp.shape == 9 || sp.shape == 12 ? .22f
                : cam.stabMode == 3 ? .18f : .35f;
        stabOffX += (tx - stabOffX) * smooth;
        stabOffY += (ty - stabOffY) * smooth;
        gl.stabX = cam.front ? -stabOffX : stabOffX;
        gl.stabY = stabOffY;
    }

    @Override public void onAccuracyChanged(Sensor s, int a) {}

    // ------------------------------------------------------------------ tampilan

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, float size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private TextView key(String s, final Runnable r) {
        TextView t = text(s, 12, Draw.INK);
        t.setBackground(new Ui.Key(this));
        t.setShadowLayer(1, 0, 1.5f, 0xA0FFFFFF);
        t.setPadding(0, 0, 0, dp(2));
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if (!busy) r.run();
        }});
        return t;
    }

    private LinearLayout.LayoutParams box(int w, int h, float weight, int m) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h, weight);
        p.setMargins(m, m, m, m);
        return p;
    }

    private void build() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);

        // bagian atas: merek, lampu, jendela flash
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(14), dp(3), dp(14), 0);
        brand = text("MORA", 22, Draw.INK);
        brand.setLetterSpacing(.18f);
        top.addView(brand, box(-2, -2, 0, 0));
        model = text("DIGCAM  DC-3\n12 MEGA PIXELS", 9, Draw.INK);
        model.setGravity(Gravity.LEFT);
        top.addView(model, box(0, -2, 1, dp(8)));
        led = new View(this);
        top.addView(led, box(dp(10), dp(10), 0, dp(6)));
        View window = new View(this);
        window.setBackground(Ui.grad(dp(5), 0xFFFFFFFF, 0xFFD9D4B8));
        top.addView(window, box(dp(46), dp(21), 0, dp(3)));
        TextView rakitKey = text("RAKIT", 12, 0xFF1A0E04);
        rakitKey.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        GradientDrawable rakitBg = new GradientDrawable();
        rakitBg.setColor(0xFFFF7A1A); rakitBg.setCornerRadius(dp(16));
        rakitKey.setBackground(rakitBg);
        rakitKey.setPadding(dp(12), dp(7), dp(12), dp(7));
        rakitKey.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            startActivity(new Intent(MainActivity.this, RakitGame.class));
        }});
        top.addView(rakitKey, box(-2, -2, 0, dp(8)));
        TextView kustomKey = text("KUSTOM", 12, 0xFFFF7A1A);
        kustomKey.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        GradientDrawable kustomBg = new GradientDrawable();
        kustomBg.setColor(0xFF1E1828); kustomBg.setCornerRadius(dp(16));
        kustomBg.setStroke(dp(1.5f), 0xFFFF7A1A);
        kustomKey.setBackground(kustomBg);
        kustomKey.setPadding(dp(10), dp(7), dp(10), dp(7));
        kustomKey.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            startActivity(new Intent(MainActivity.this, KustomBodi.class));
        }});
        top.addView(kustomKey, box(-2, -2, 0, dp(4)));
        root.addView(top);
        topBar = top;

        // layar LCD dalam bingkai krom dan kaca hitam
        FrameLayout bezel = new FrameLayout(this);
        bezel.setBackground(new Ui.Bezel(this));
        bezel.setPadding(dp(8), dp(8), dp(8), dp(9));
        screen = new FrameLayout(this);
        view = new SurfaceView(this);
        screen.addView(view, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        view.getHolder().addCallback(new SurfaceHolder.Callback() {
            public void surfaceCreated(SurfaceHolder h) {}
            public void surfaceChanged(SurfaceHolder h, int f, int w, int ht) {
                if (Build.VERSION.SDK_INT >= 30) try {
                    h.getSurface().setFrameRate(120f, android.view.Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE);
                } catch (Exception ignored) {}
                if (gl != null) gl.setWindow(h.getSurface());
            }
            public void surfaceDestroyed(SurfaceHolder h) { if (gl != null) gl.setWindow(null); }
        });
        review = new ImageView(this);
        review.setBackgroundColor(Color.BLACK);
        review.setVisibility(View.GONE);
        screen.addView(review, new FrameLayout.LayoutParams(-1, -1));
        lcd = new Lcd(this);
        screen.addView(lcd, new FrameLayout.LayoutParams(-1, -1));
        kustomFrame = new KustomFrame(this);
        // di BAWAH LCD: bingkai kustomisasi tidak boleh menutupi menu/opsi LCD
        screen.addView(kustomFrame, screen.indexOfChild(lcd), new FrameLayout.LayoutParams(-1, -1));
        bezel.addView(screen, new FrameLayout.LayoutParams(-1, -1));
        root.addView(bezel, box(-1, 0, 1, dp(6)));
        touch();

        buildPanel();

        LinearLayout md = new LinearLayout(this);
        md.setPadding(dp(8), dp(2), dp(8), 0);
        for (int i = 0; i < MODES.length; i++) {
            final int n = i;
            modeKeys[i] = key(MODES[i], new Runnable() { public void run() {
                if (recorder != null) return;
                shutterCancel();
                cancelBooth();
                if (inserted && !fits(n)) { mismatch(n); return; }
                mode = n;
                first = null;
                closeOverlay();
                refresh();
                if (n == BOOTH) message("4 foto otomatis jadi satu strip");
                else if (n == DOUBLE) message("2 jepretan ditumpuk");
                else if (n == HALF) message("2 jepretan berdampingan");
            }});
            modeKeys[i].setTextSize(11);
            md.addView(modeKeys[i], box(0, dp(30), 1, dp(2)));
        }
        root.addView(md);
        modeRow = md;

        // kontrol belakang
        LinearLayout ctl = new LinearLayout(this);
        ctl.setGravity(Gravity.CENTER);
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(key("▶  PLAY", new Runnable() { public void run() { play(); } }), box(dp(84), dp(39), 0, dp(4)));
        left.addView(key("MENU", new Runnable() { public void run() {
            if (lcd.items != null) back();
            else if (playIdx >= 0) playMenu();
            else openMenu();
        }}), box(dp(84), dp(39), 0, dp(4)));
        left.addView(key("⟲  SELFIE", new Runnable() { public void run() { flip(); } }), box(dp(84), dp(39), 0, dp(4)));
        ctl.addView(left, box(-2, -2, 0, 0));
        pad = new Ui.Pad(this, new Ui.PadListener() { public void pad(int k) { onPad(k); } });
        int widthDp = Math.round(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density);
        int ps = Math.max(132, Math.min(160, widthDp - 204));
        ctl.addView(pad, box(dp(ps), dp(ps), 0, dp(3)));
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.addView(new Ui.Rocker(this, new Ui.ZoomListener() {
            public void zoom(int dir, boolean down) { zoomHold(dir, down); }
        }), box(dp(84), dp(88), 0, dp(4)));
        right.addView(key("KAMERA", new Runnable() { public void run() { openRack(); } }), box(dp(84), dp(39), 0, dp(4)));
        ctl.addView(right, box(-2, -2, 0, 0));
        root.addView(ctl, box(-1, -2, 0, 0));
        controls = ctl;

        shutter = new Ui.Shutter(this);
        shutter.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    v.setPressed(true);
                    shutterDown();
                } else if (a == MotionEvent.ACTION_UP) {
                    v.setPressed(false);
                    // geser jari jauh dari tombol = batal
                    int m = dp(40);
                    if (e.getX() > -m && e.getX() < v.getWidth() + m && e.getY() > -m && e.getY() < v.getHeight() + m) shutterUp();
                    else shutterCancel();
                } else if (a == MotionEvent.ACTION_CANCEL) {
                    v.setPressed(false);
                    shutterCancel();
                }
                return true;
            }
        });
        LinearLayout sh = new LinearLayout(this);
        sh.setGravity(Gravity.CENTER);
        sh.setPadding(0, 0, 0, dp(3));
        bendKey = text("\u2295\nBEND", 13, Color.WHITE);
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColors(new int[]{0xFF5A5E66, 0xFF202226});
        ring.setStroke(dp(4), 0xFFFF7A1A);
        bendKey.setBackground(ring);
        bendKey.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if (!busy && inserted) showPanel(true);
        }});
        LinearLayout leftSlot = new LinearLayout(this);
        leftSlot.setGravity(Gravity.CENTER);
        leftSlot.addView(bendKey, box(dp(64), dp(64), 0, 0));
        sh.addView(leftSlot, box(0, dp(80), 1, 0));
        sh.addView(shutter, box(dp(80), dp(80), 0, 0));
        ejectKey = key("\u23CF EJECT", new Runnable() { public void run() {
            if (recorder != null) return;
            if (inserted) eject(); else openRack();
        }});
        LinearLayout rightSlot = new LinearLayout(this);
        rightSlot.setGravity(Gravity.CENTER);
        rightSlot.addView(ejectKey, box(dp(84), dp(44), 0, 0));
        sh.addView(rightSlot, box(0, dp(80), 1, 0));
        root.addView(sh);
        shutterRow = sh;
        bendPanel = new BendPanel(this, bendHost);
        bendPanel.setVisibility(View.GONE);
        advance = new BendAdvance(this, advanceHost);
        advance.header.setVisibility(View.GONE);
        advance.body.setVisibility(View.GONE);
        root.addView(advance.header, 0);
        root.addView(advance.body, new LinearLayout.LayoutParams(-1, getResources().getDisplayMetrics().heightPixels * 52 / 100));
        root.addView(bendPanel, new LinearLayout.LayoutParams(-1,
                Math.min(dp(432), getResources().getDisplayMetrics().heightPixels * 53 / 100)));
        mediaView = new MediaView(this);
        mediaView.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openRack(); } });
        // di bawah LCD supaya menu dan putar ulang tetap terbaca
        screen.addView(mediaView, screen.indexOfChild(lcd), new FrameLayout.LayoutParams(-1, -1));
        buildGear();

        white = new View(this);
        white.setBackgroundColor(Color.WHITE);
        white.setVisibility(View.GONE);
        white.setElevation(dp(30));
        stage = new FrameLayout(this);
        stage.addView(root, new FrameLayout.LayoutParams(-1, -1));
        stage.addView(white, new FrameLayout.LayoutParams(-1, -1));
        setContentView(stage);
        skin = skinNow();
        wear();
        applyBody();
        repaint(root);
        refresh();
    }

    /** Baris kontrol mode rekam: slider Bend dan tombol B/W, fisheye, OSD, desis. */
    private void buildPanel() {
        panel = new LinearLayout(this);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding(dp(8), dp(2), dp(8), 0);
        TextView label = text("BEND", 11, Color.WHITE);
        bendLabel = label;
        label.setShadowLayer(2, 0, 1, 0xFF000000);
        panel.addView(label);
        SeekBar bar = new SeekBar(this);
        bendBar = bar;
        bar.setMax(100);
        bar.setProgress(bendValue);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (lofi()) {
                    bendValue = v;
                    if (gl != null) gl.bend = bent();
                } else {
                    inten = v;
                    if (gl != null) gl.preset = look();
                }
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        panel.addView(bar, new LinearLayout.LayoutParams(0, dp(30), 1));
        String[] names = {"B/W", "FISH", "OSD", "DESIS"};
        for (int i = 0; i < 4; i++) {
            final int n = i;
            toggles[i] = text(names[i], 10, Draw.INK);
            toggles[i].setBackground(new Ui.Key(this));
            toggles[i].setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (busy || (n == 3 && (recorder != null || !lofi()))) return;
                if (n == 0) bw = !bw;
                else if (n == 1) fish = !fish;
                else if (n == 2) { if (lofi()) recOsd = !recOsd; else date = !date; }
                else hiss = !hiss;
                refresh();
            }});
            panel.addView(toggles[i], box(dp(46), dp(28), 0, dp(2)));
        }
        root.addView(panel);

        seedRow = new LinearLayout(this);
        seedRow.setPadding(dp(8), 0, dp(8), 0);
        seedKey = smallKey(new Runnable() { public void run() { typeSeed(); } });
        TextView dice = smallKey(new Runnable() { public void run() {
            if (recorder != null) return;
            useSeed((int) (Math.random() * 10000));
        }});
        dice.setText("\u2684 ACAK");
        lockKey = smallKey(new Runnable() { public void run() { seedLock = !seedLock; refresh(); } });
        knobKey = smallKey(new Runnable() { public void run() {
            if (Preset.ALL[presetIdx].name.equals("AUDIO BEND")) senseDialog(); else knobDialog();
        } });
        knobKey.setText("\u2699 SETEL");
        varKey = smallKey(new Runnable() { public void run() {
            if (recorder != null) return;
            int kind = Preset.ALL[presetIdx].lofi;
            String now = Preset.ALL[presetIdx].name;
            if (now.equals("AUDIO BEND")) { micOn = !micOn; message(micOn ? "Mikrofon menggerakkan glitch" : "Audio reaktif mati"); }
            else if (now.equals("EASYCAP CHAIN")) { stretch = !stretch; message(stretch ? "Gambar digepengkan 16:9" : "Aspek 4:3 asli"); }
            else if (now.equals("FISHEYE CAM")) { tapeless = !tapeless; message(tapeless ? "Lewat composite tapeless" : "Kaset asli, lebih natural"); }
            else if (kind == 3) { contour = !contour; message(contour ? "Varian Solarised Contour" : "Circuit Bent biasa"); }
            else if (kind == 9) { prism = !prism; message(prism ? "Mode PRISM" : "TRV Tapeless biasa"); }
            else { palette = (palette + 1) % PALETTES.length; message("Palet " + PALETTES[palette]); }
            refresh();
        }});
        for (TextView t : new TextView[]{seedKey, dice, lockKey, knobKey, varKey}) seedRow.addView(t, box(0, dp(28), 1, dp(2)));
        root.addView(seedRow);
    }

    private TextView smallKey(final Runnable r) {
        TextView t = text("", 11, Draw.INK);
        t.setBackground(new Ui.Key(this));
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if (!busy) r.run();
        }});
        return t;
    }

    private void useSeed(int n) {
        seedNo = n;
        if (gl != null) {
            gl.setSeed(n);
            gl.newTake();
        }
        refresh();
        message("Seed " + String.format(Locale.US, "%04d", n));
    }

    private void typeSeed() {
        if (recorder != null) return;
        final EditText e = new EditText(this);
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        e.setText(String.valueOf(seedNo));
        e.selectAll();
        Haptic.dialog(new AlertDialog.Builder(this).setTitle("Ketik nomor seed (0-9999)").setView(e)
                .setPositiveButton("Pakai & kunci", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String t = e.getText().toString().trim();
                        if (t.length() == 0) return;
                        seedLock = true;
                        try { useSeed(Integer.parseInt(t)); }
                        catch (NumberFormatException x) { message("Seed harus angka"); }
                    }
                }).setNegativeButton("Batal", null).show());
    }

    private void sendKnobs() {
        if (gl == null) return;
        float[] k = new float[knob.length];
        for (int i = 0; i < k.length; i++) k[i] = knob[i] / 50f;
        gl.setKnobs(k);
    }

    private boolean extra() {
        String n = Preset.ALL[presetIdx].name;
        return n.equals("AUDIO BEND") || n.equals("EASYCAP CHAIN") || n.equals("FISHEYE CAM");
    }

    /** Preset yang polanya ditentukan nomor seed. */
    private boolean seeded() {
        Preset p = Preset.ALL[presetIdx];
        int k = p.lofi;
        return k == 3 || k == 4 || k >= 9 && k <= 15 || k == 17 || k == 21 && (p.fx[8] > 0 || p.fx[11] > 0);
    }

    /** Kekuatan bend setelah komponen Glitch. */
    private float bent() { return Math.min(1, bendValue / 100f * part[4] / 50f); }

    private void senseDialog() {
        SeekBar b = new SeekBar(this);
        b.setMax(100);
        b.setProgress(sense);
        b.setPadding(dp(24), dp(20), dp(24), dp(8));
        b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) { sense = v; }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        Haptic.dialog(new AlertDialog.Builder(this).setTitle("Sensitivitas suara").setView(b).setPositiveButton("Selesai", null).show());
    }

    private void partDialog() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(8), dp(16), dp(4));
        for (int i = 0; i < part.length; i++) {
            final int n = i;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView name = text(COMPONENTS[i], 12, Color.WHITE);
            name.setGravity(Gravity.LEFT);
            row.addView(name, new LinearLayout.LayoutParams(dp(80), -2));
            SeekBar b = new SeekBar(this);
            b.setMax(100);
            b.setProgress(part[i]);
            b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar s, int v, boolean user) {
                    part[n] = v;
                    if (gl != null) { gl.preset = look(); gl.bend = bent(); }
                }
                public void onStartTrackingTouch(SeekBar s) {}
                public void onStopTrackingTouch(SeekBar s) {}
            });
            row.addView(b, new LinearLayout.LayoutParams(0, dp(34), 1));
            col.addView(row);
        }
        AlertDialog d = Haptic.dialog(new AlertDialog.Builder(this).setTitle("Kekuatan komponen (tengah = asli)").setView(col)
                .setPositiveButton("Selesai", null).create());
        d.show();
        d.getWindow().setGravity(Gravity.BOTTOM);
        d.getWindow().setDimAmount(0);
    }

    /** Volume suara untuk AUDIO BEND, 20 kali per detik. */
    private final Runnable audioTick = new Runnable() { public void run() {
        ui.removeCallbacks(this);
        boolean audioBend = Preset.ALL[presetIdx].name.equals("AUDIO BEND");
        boolean want = resumed && gl != null && micOn && (audioBend || labNeedsAudio())
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        if (!want) {
            stopMeter();
            lab.audio = 0;
            if (gl != null) gl.level = 1;
            return;
        }
        float peak = 0;
        if (recorder != null) {
            if (noise != null) peak = noise.peak;
            else try { peak = recorder.getMaxAmplitude() / 32767f; } catch (RuntimeException ignored) {}
        } else {
            if (meter == null) {
                meter = new Meter();
                if (!meter.start()) { meter = null; return; }
            }
            peak = meter.peak;
        }
        float to = (float) Math.min(1.2, Math.sqrt(peak) * (.4 + sense / 40f));
        loud = to > loud ? to : loud * .82f + to * .18f;
        gl.level = audioBend ? .08f + loud : 1;
        lab.audio = Math.min(1, loud);
        ui.postDelayed(this, 50);
    }};

    private void stopMeter() {
        if (meter != null) meter.stop();
        meter = null;
    }

    /** Tujuh slider efek; 50 = setelan asli. Muncul di bawah supaya gambar tetap terlihat. */
    private void knobDialog() {
        final LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(8), dp(16), dp(4));
        final SeekBar[] bars = new SeekBar[knob.length];
        for (int i = 0; i < knob.length; i++) {
            final int n = i;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView name = text(KNOBS[i], 12, Color.WHITE);
            name.setGravity(Gravity.LEFT);
            row.addView(name, new LinearLayout.LayoutParams(dp(92), -2));
            bars[i] = new SeekBar(this);
            bars[i].setMax(100);
            bars[i].setProgress(knob[i]);
            bars[i].setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar s, int v, boolean user) { knob[n] = v; sendKnobs(); }
                public void onStartTrackingTouch(SeekBar s) {}
                public void onStopTrackingTouch(SeekBar s) {}
            });
            row.addView(bars[i], new LinearLayout.LayoutParams(0, dp(30), 1));
            col.addView(row);
        }
        AlertDialog d = Haptic.dialog(new AlertDialog.Builder(this).setTitle("Setelan circuit").setView(col)
                .setPositiveButton("Selesai", null).setNeutralButton("Reset", null).create());
        d.show();
        d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            for (SeekBar b : bars) b.setProgress(50);
        }});
        d.getWindow().setGravity(Gravity.BOTTOM);
        d.getWindow().setDimAmount(0);
    }

    /** Sesuaikan fps dan ukuran stream kamera dengan pilihan video. */
    private void syncVideo() {
        if (recorder != null) return;
        int fps = cam.steady30 ? VideoSpec.FPS[videoFps] : 30;
        // Sumber kamera cukup untuk filter 900p (sisi panjang 1200). Tes18 meminta
        // stream 3840x2880 untuk file 2160x2880, membebani HAL+GPU tanpa detail
        // tambahan karena filter memang diolah lebih kecil lalu diperbesar.
        int want = mode == VIDEO && !lofi() && videoRes >= 2 ? 1200 : 0;
        boolean stream = want != cam.wantLong;
        boolean rate = fps != cam.fps;
        cam.wantLong = want;
        cam.fps = fps;
        if (gl == null || st == null) return;
        if (stream) reopen();
        else if (rate) cam.update();
    }

    private VideoSpec.Camera videoCam() {
        return new VideoSpec.Camera() {
            public int[] source(int longSide, int fps) { return cam.source(longSide, fps); }
            public int fps(int fps) { return cam.fpsSupport(fps); }
        };
    }

    private void videoDialog() {
        if (recorder != null) return;
        VideoSpec.dialog(this, RATIOS[ratio], lofi(), videoCam(), new int[]{videoRes, videoFps, videoRate}, new VideoSpec.Picked() {
            public void picked(int res, int fps, int rate) {
                videoRes = res;
                videoFps = fps;
                videoRate = rate;
                save();
                refresh();
                info();
            }
        });
    }

    /** Menit rekam yang masih muat. */
    private long minutesLeft() {
        long free = new android.os.StatFs(android.os.Environment.getExternalStorageDirectory().getPath()).getAvailableBytes();
        int bps = lofi() ? 2_200_000 : VideoSpec.bitrate(videoRes, videoFps, videoRate);
        return Math.max(0, free - 200_000_000L) * 8 / bps / 60;
    }

    /** Status panas HP (Android 10+): 0 dingin ... 3 berat. */
    private int heat() {
        try {
            Object pm = getSystemService(Context.POWER_SERVICE);
            return (Integer) pm.getClass().getMethod("getCurrentThermalStatus").invoke(pm);
        } catch (Exception e) { return 0; }
    }

    private boolean lofi() { return Preset.ALL[presetIdx].lofi != 0; }

    /** Bentuk tampilan di LCD; mode rekam bisa mendatar (letterbox). */
    private float shape() {
        Preset p = Preset.ALL[presetIdx];
        float a = p.outAspect();
        if (a == 0) return RATIOS[ratio];
        return turn() == 0 ? a : 1 / a;
    }

    /** HP dipegang miring: gambar mode rekam ikut diputar supaya tegak. */
    private int turn() { return device == 90 ? 1 : device == 270 ? 2 : 0; }

    private int heldTurn = -1;

    private void applyBody() {
        int[] c = Theme.now.body;
        root.setBackground(new Ui.Body(this, new int[]{c[0], c[1], c[2], c[3]}, Theme.now.material > 0 ? 100 + Theme.now.material : skin.texture));
        brand.setTextColor(c[4]);
        model.setTextColor(c[5]);
        getWindow().setStatusBarColor(c[0]);
        getWindow().setNavigationBarColor(c[3]);
        // ikon status bar gelap untuk bodi terang
        boolean dark = ((c[0] >> 16 & 255) * 3 + (c[0] >> 8 & 255) * 6 + (c[0] & 255)) / 10 < 160;
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : 0x2000 | 0x10);
    }

    private void setLed(boolean on) {
        led.setBackground(Ui.grad(dp(5), on ? 0xFFFFB13D : 0xFF6B6E74, on ? 0xFFE06000 : 0xFF45474C));
    }

    private void fitView() {
        int w = screen.getWidth(), h = screen.getHeight();
        if (w == 0 || h == 0) return;
        float a = lofi() ? shape() : RATIOS[ratio];
        int vw = w, vh = Math.round(w / a);
        if (vh > h) { vh = h; vw = Math.round(h * a); }
        // tajam = 900 px, hemat = 720 px
        int buffer = lcdMode == 0 ? 900 : 720;
        view.getHolder().setFixedSize(buffer, Math.round(buffer / a));
        view.setLayoutParams(new FrameLayout.LayoutParams(vw, vh, Gravity.CENTER));
        boolean full = lcd.items != null || playIdx >= 0;
        lcd.setLayoutParams(new FrameLayout.LayoutParams(full ? -1 : vw, full ? -1 : vh, Gravity.CENTER));
    }

    private Preset look() {
        Preset base = Preset.ALL[presetIdx];
        float k = STRENGTHS[strengthIdx];
        if (base.lofi == 0) k *= inten / 100f;
        Preset out = base.look(k, BEAUTY[beautyIdx], dustIdx);
        float color = part[0] / 50f, grain = part[1] / 50f, blur = part[2] / 50f, shade = part[3] / 50f;
        out.v[1] = 1 + (out.v[1] - 1) * color;
        out.v[3] *= color;
        out.v[4] *= color;
        out.v[6] *= grain;
        out.e[8] *= grain;
        out.v[11] = Math.min(1, out.v[11] * blur);
        out.v[9] *= blur;
        out.v[7] = Math.min(1, out.v[7] * shade);
        // tombol B/W dan FISH juga berlaku untuk kamera foto
        if (base.lofi == 0 && bw) out.v[14] = 1;
        if (base.lofi == 0 && fish) out.e[Preset.FISHEYE] = 1;
        return out;
    }

    /** Ganti bodi, tombol, dan label mengikuti alat yang dipilih. */
    private void applySkin() {
        Skin next = skinNow();
        if (next == skin) return;
        skin = next;
        wear();
        applyBody();
        repaint(root);
    }

    private Skin skinNow() {
        String n = Preset.ALL[presetIdx].name;
        if (vxBody > 0 && (n.equals("VX1000") || n.equals("VX2100") || n.equals("PVX2170"))) return Skin.vx(vxBody);
        return skinOn ? Skin.of(n) : Skin.plain();
    }

    private void wear() {
        boolean mat = Theme.ALL[bodyIdx].material > 0;
        // tema material pilihan pengguna menutupi warna bodi bawaan alat
        Theme.apply(mat || skin.theme == null ? Theme.ALL[bodyIdx] : skin.theme);
        boolean darkKeys = mat ? Theme.ALL[bodyIdx].darkKeys : skin.darkKeys;
        Draw.INK = darkKeys ? 0xFFF1F2F4 : 0xFF2B2D31;
        Draw.FACE = darkKeys ? new int[]{0xFF656973, 0xFF454852, 0xFF2C2E36} : new int[]{0xFFFFFFFF, 0xFFD4D7DC, 0xFFA3A7AF};
        brand.setText(skin.brand);
        model.setText(skin.label);
        lcd.skin = skin.osd;
    }

    private void repaint(View v) {
        v.invalidate();
        if (v.getBackground() != null) v.getBackground().invalidateSelf();
        if (v instanceof TextView && v.getBackground() instanceof Ui.Key) ((TextView) v).setTextColor(Draw.INK);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) repaint(g.getChildAt(i));
        }
    }

    /** Gaya tulisan: 0 tanggal oranye, 1 jam camcorder, 2 VHS, 3 night vision. */
    private int osd() {
        Preset p = Preset.ALL[presetIdx];
        Photo.cap = p.shape >= 0 ? new String[]{p.name, p.year, p.spec, String.valueOf(p.shape)} : null;
        if (p.shape >= 9 && p.shape <= 12) return 15;
        if (p.shape >= 0) return 14;
        if (p.lofi == 18) return 5;
        if (p.osdStyle >= 0) return p.osdStyle;
        if (p.lofi == 9 && prism || p.lofi == 3 && contour) return 2;
        if (p.cat == Preset.REKAM) return 4;
        if (p.lofi == 5 || p.lofi == 7 || p.lofi == 8) return 1;
        return p.e[Preset.NIGHT] > 0 ? 3 : p.e[Preset.TAPEFX] > 0 ? 2 : p.v[Preset.SCAN] > .2f ? 1 : 0;
    }

    private Date stampDate() {
        Calendar now = Calendar.getInstance();
        if (capDate == 0) return now.getTime();
        // tanggal pilihan, jamnya tetap jam sekarang
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(capDate);
        c.set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY));
        c.set(Calendar.MINUTE, now.get(Calendar.MINUTE));
        return c.getTime();
    }

    private String caption(Preset p) {
        return captionIdx == 0 ? "mora" : captionIdx == 1 ? p.name.toLowerCase(Locale.US) : captionIdx == 2 ? title : "";
    }

    private void info() {
        long now = SystemClock.elapsedRealtime();
        if (now - batteryAt > 15000) {
            batteryAt = now;
            Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i != null) lcd.battery = i.getIntExtra("level", 100) * 100 / Math.max(1, i.getIntExtra("scale", 100));
        }
        lcd.scene = Preset.ALL[presetIdx].name;
        lcd.mode = MODES[mode] + (cam.pro ? "  PRO" : "") + (boothOn ? "  " + booth.size() + "/4" : "");
        float out = Preset.ALL[presetIdx].outAspect();
        lcd.size = lofi() ? "480p " + VideoSpec.FPS[videoFps] + "fps " + (out == 0 ? RNAMES[ratio] : out > 1.5f ? "16:9" : "4:3")
                : mode == VIDEO ? VideoSpec.label(videoRes, videoFps) + " \u00B7 " + minutesLeft() + " mnt" : sizeLabel() + " " + RNAMES[ratio];
        lcd.flashMode = flashMode;
        lcd.timer = timer;
        lcd.ev = cam.ev;
        lcd.wb = cam.wb == 0 ? "" : Cam.WB[cam.wb];
        lcd.zoom = cam.zoom;
        lcd.minZoom = cam.minZoom();
        lcd.maxZoom = cam.maxZoom();
        lcd.shots = roll.size();
        if (lcd.prism) {
            android.os.StatFs fs = new android.os.StatFs(android.os.Environment.getExternalStorageDirectory().getPath());
            lcd.storage = String.format(Locale.US, "%.1f GB", fs.getAvailableBytes() / 1e9);
        }
        lcd.roll = ROLLS[rollIdx] == 0 ? "" : "ROLL " + rollShots.size() + "/" + ROLLS[rollIdx];
        lcd.second = first != null;
        lcd.rec = recorder != null;
        lcd.glitchable = recorder != null;
        lcd.faceOn = faces;
        List<Chip> chips = chips();
        String[] labels = new String[chips.size()];
        for (int i = 0; i < labels.length; i++) labels[i] = chips.get(i).label;
        lcd.chips = labels;
        lcd.chip = chip(chips);
        lcd.invalidate();
    }

    /** Kecepatan rana, bukaan, dan ISO asli dari sensor. */
    private void exposure() {
        if (cam.exposureNs <= 0) lcd.exposure = "";
        else {
            double s = cam.exposureNs / 1e9;
            String t = s >= .4 ? String.format(Locale.US, "%.1f\"", s) : "1/" + Math.round(1 / s);
            lcd.exposure = t + "  F" + String.format(Locale.US, "%.1f", cam.aperture) + "  ISO " + cam.iso;
        }
        // rentang zoom baru diketahui setelah kamera terbuka
        if (lcd.chips.length != chips().size()) info();
        lcd.invalidate();
    }

    private void refresh() {
        applySkin();
        loadBend();
        boolean analog = lofi();
        boolean[] on = {bw, fish, analog ? recOsd : date, analog && hiss};
        toggles[3].setAlpha(analog ? 1f : .4f);
        int bar = analog ? bendValue : inten;
        if (bendBar.getProgress() != bar) bendBar.setProgress(bar);
        for (int i = 0; i < 4; i++) {
            Ui.Key k = (Ui.Key) toggles[i].getBackground();
            k.lit = on[i];
            k.invalidateSelf();
            toggles[i].setTextColor(on[i] ? Color.WHITE : Draw.INK);
        }
        cam.steady30 = lofi() || mode == VIDEO;
        syncVideo();
        int kind = Preset.ALL[presetIdx].lofi;
        bendLabel.setText(kind == 0 || kind == 8 || kind == 15 || kind == 16 || kind == 18 ? "INTENS" : "BEND");
        seedRow.setVisibility(!panelOpen && (seeded() || extra()) ? View.VISIBLE : View.GONE);
        String now = Preset.ALL[presetIdx].name;
        boolean audioBend = now.equals("AUDIO BEND");
        knobKey.setVisibility(kind >= 9 && kind <= 14 && !(kind == 9 && prism) || audioBend ? View.VISIBLE : View.GONE);
        knobKey.setText(audioBend ? "\u2699 SENSI" : "\u2699 SETEL");
        for (View v : new View[]{seedKey, lockKey, (View) seedRow.getChildAt(1)}) v.setVisibility(seeded() ? View.VISIBLE : View.GONE);
        varKey.setVisibility(kind == 3 || kind == 9 || kind == 17 || extra() ? View.VISIBLE : View.GONE);
        varKey.setText(kind == 3 ? (contour ? "CONTOUR" : "NORMAL") : kind == 9 ? (prism ? "PRISM" : "NORMAL") : PALETTES[palette]);
        if (audioBend) varKey.setText(micOn ? "MIC ON" : "MIC OFF");
        else if (now.equals("EASYCAP CHAIN")) varKey.setText(stretch ? "GEPENG" : "4:3");
        else if (now.equals("FISHEYE CAM")) varKey.setText(tapeless ? "TAPELESS" : "KASET");
        lcd.prism = kind == 9 && prism;
        gearApply();
        syncKustomOverlay();
        seedKey.setText("SEED " + String.format(Locale.US, "%04d", seedNo));
        lockKey.setText(seedLock ? "TERKUNCI" : "KUNCI");
        Ui.Key lock = (Ui.Key) lockKey.getBackground();
        lock.lit = seedLock;
        lock.invalidateSelf();
        lockKey.setTextColor(seedLock ? Color.WHITE : Draw.INK);
        for (int i = 0; i < MODES.length; i++) {
            Ui.Key k = (Ui.Key) modeKeys[i].getBackground();
            k.lit = i == mode;
            k.invalidateSelf();
            modeKeys[i].setTextColor(i == mode ? Color.WHITE : Draw.INK);
            modeKeys[i].setShadowLayer(1, 0, 1.5f, i == mode || Draw.INK == 0xFFF1F2F4 ? 0x80000000 : 0xA0FFFFFF);
        }
        shutter.mode(recorder != null ? 2 : mode == VIDEO ? 1 : 0);
        pad.state(flashMode, timer, cam.ev);
        setLed(flashMode > 0);
        if (gl != null) {
            gl.preset = look();
            gl.aspect = RATIOS[ratio];
            if (recorder == null) {
                heldTurn = turn();
                gl.rotate = heldTurn;
            }
            gl.bend = bent();
            gl.stretch = stretch;
            gl.tapeless = tapeless;
            gl.timecode = recOsd;
            gl.setSeed(seedNo);
            sendKnobs();
            gl.bw = bw;
            gl.prism = prism;
            gl.contour = contour;
            gl.palette = palette;
            gl.fish = fish;
            gl.flash = flashMode == 2;
        }
        boolean bendable = BendState.bendable(now);
        bendKey.setVisibility(bendable && inserted ? View.VISIBLE : View.INVISIBLE);
        ejectKey.setText(inserted ? "\u23CF EJECT" : "RAK MEDIA");
        shutter.setAlpha(inserted ? 1f : .4f);
        if (advanceOpen && (!bendable || !inserted)) showAdvance(false);
        if (panelOpen && (!bendable || !inserted)) showPanel(false);
        bendPanel.material = Theme.ALL[bodyIdx].material > 0 ? Theme.ALL[bodyIdx].material : 1;
        bendPanel.recording = recorder != null;
        advance.refresh();
        bendPanel.invalidate();
        sendBend();
        mediaInfo();
        stampTick.run();
        audioTick.run();
        fitView();
        cam.update();
        info();
    }

    // ------------------------------------------------------------------ animal easter eggs

    private final Zoo zoo = new Zoo();
    private ZooMenu zooMenu;
    private boolean zooDrawn;

    /** Bentuk bingkai hasil (lebar/tinggi), sama dengan cap OSD. */
    private float frameAspect() {
        float a = Preset.ALL[presetIdx].outAspect();
        return a == 0 ? RATIOS[ratio] : a;
    }

    private boolean nightLook() {
        Preset p = Preset.ALL[presetIdx];
        return p.name.contains("NIGHT") || p.e[Preset.NIGHT] > 0 || flashMode == 2;
    }

    private final Runnable zooTick = new Runnable() { public void run() {
        ui.removeCallbacks(this);
        if (!resumed) return;
        long now = SystemClock.elapsedRealtime();
        int before = zoo.animal;
        boolean show = gl != null && inserted && playIdx < 0 && lcd.items == null && rack == null && zooMenu == null
                && zoo.step(now, Preset.ALL[presetIdx].name, java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY));
        if (show) {
            if (zoo.animal != before && zoo.sound && (zoo.animal == Zoo.DOG || zoo.animal == Zoo.FROG)) ZooSound.play(MainActivity.this, zoo.animal, ui);
            Bitmap b = zoo.frame(now, frameAspect(), nightLook());
            gl.setZoo(b.copy(Bitmap.Config.ARGB_8888, false), zoo.record);
            zooDrawn = true;
            if (recorder != null && zoo.record) caught(zoo.animal);
        } else if (zooDrawn && gl != null) {
            gl.setZoo(null, false);
            zooDrawn = false;
        }
        ui.postDelayed(this, show ? 40 : 400);
    }};

    private String seen(int i) { return getSharedPreferences("zoo", MODE_PRIVATE).getString("seen" + i, ""); }

    private void caught(int i) {
        if (seen(i).length() > 0) return;
        getSharedPreferences("zoo", MODE_PRIVATE).edit().putString("seen" + i, new SimpleDateFormat("d/M/yy", Locale.US).format(new Date())).apply();
        int got = 0;
        for (int k = 0; k < Zoo.COUNT; k++) if (seen(k).length() > 0) got++;
        message(got == Zoo.COUNT ? "\u2605 Penjaga Rak Hewan!" : Zoo.NAMES[i] + " masuk koleksi " + got + "/" + Zoo.COUNT);
    }

    /** Ketukan di layar (0..1); true bila mengenai hewan. */
    private boolean pokeZoo(float u, float v) {
        if (!zoo.on || zoo.animal < 0 || gl == null) return false;
        // saat rekam miring, bingkai hasil diputar terhadap layar
        int r = Preset.ALL[presetIdx].outAspect() == 0 || !lofi() ? 0 : turn();
        float fu = r == 1 ? 1 - v : r == 2 ? v : u, fv = r == 1 ? u : r == 2 ? 1 - u : v;
        int hit = zoo.poke(fu, fv, SystemClock.elapsedRealtime(), frameAspect());
        if (hit < 0) return false;
        if (zoo.sound) ZooSound.play(this, hit, ui);
        caught(hit);
        return true;
    }

    private void loadZoo() {
        SharedPreferences p = getSharedPreferences("zoo", MODE_PRIVATE);
        zoo.on = p.getBoolean("on", true);
        zoo.sound = p.getBoolean("sound", false);
        zoo.record = p.getBoolean("record", true);
        zoo.freq = p.getInt("freq", 0) % Zoo.FREQ.length;
        zoo.size = p.getInt("size", 1) % Zoo.SIZE.length;
        zoo.enabled = p.getInt("enabled", (1 << Zoo.COUNT) - 1);
    }

    private void saveZoo() {
        getSharedPreferences("zoo", MODE_PRIVATE).edit().putBoolean("on", zoo.on).putBoolean("sound", zoo.sound)
                .putBoolean("record", zoo.record).putInt("freq", zoo.freq).putInt("size", zoo.size).putInt("enabled", zoo.enabled).apply();
    }

    private void openZoo() {
        if (busy || recorder != null || zooMenu != null) return;
        shutterCancel();
        closeOverlay();
        closeThemes();
        closeRack();
        zooMenu = new ZooMenu(this, zoo, new ZooMenu.Host() {
            public void changed() { saveZoo(); }
            public void call() {
                closeZoo();
                if (!zoo.on) message("Saklar utama masih OFF");
                else if (!inserted) message("Masukkan media dulu");
                else if (zoo.call(SystemClock.elapsedRealtime()) < 0) message("Semua hewan dimatikan");
                ui.post(zooTick);
            }
            public void close() { closeZoo(); }
            public String seen(int i) { return MainActivity.this.seen(i); }
        });
        stage.addView(zooMenu, new FrameLayout.LayoutParams(-1, -1));
    }

    private void closeZoo() {
        if (zooMenu != null) {
            stage.removeView(zooMenu);
            zooMenu = null;
        }
    }

    /** Cap tanggal di preview dan video; jam camcorder diperbarui tiap detik. */
    private final Runnable stampTick = new Runnable() { public void run() {
        ui.removeCallbacks(this);
        if (gl == null) return;
        long rec = recorder != null ? SystemClock.elapsedRealtime() - lcd.recStart : -1;
        boolean show = lofi() ? recOsd : date;
        // foto DIP bersih dari cap dan OSD
        if (mode != VIDEO && recorder == null && dipStill()) show = false;
        float a = Preset.ALL[presetIdx].outAspect();
        if (show) hud();
        gl.setStamp(show ? Photo.stamp(a == 0 ? RATIOS[ratio] : a, osd(), rec, stampDate(), title) : Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888));
        if (show && osd() > 0) ui.postDelayed(this, 1000);
    }};

    /** Data asli untuk OSD: pencahayaan sensor, baterai, nama model. */
    private void hud() {
        String exp = "AUTO";
        if (cam.exposureNs > 0) {
            double sec = cam.exposureNs / 1e9;
            exp = "1/" + Math.max(1, Math.round(1 / sec)) + " F" + String.format(Locale.US, "%.1f", cam.aperture)
                    + " " + Math.max(0, Math.round(20 * Math.log10(Math.max(1, cam.iso) / 100.0))) + "dB";
        }
        Photo.hud = new String[]{exp, lcd.battery + "%", Preset.ALL[presetIdx].name};
    }

    /** Label ukuran foto; 108M hanya tampil bila HAL benar membuka, selain itu UPSCALE. */
    private String sizeLabel() {
        if (sizeIdx != 5) return SIZES[sizeIdx];
        return cam.hiAvailable() ? "108M" : "UPSCALE*";
    }

    private String sizeDetail() {
        if (sizeIdx != 5) return SIZES[sizeIdx];
        return cam.hiAvailable() ? "108M ASLI " + cam.hiShort().split(" ")[2]
                : "UPSCALE* bukan 108MP asli";
    }

    private void message(String s) {
        lcd.message = s;
        lcd.invalidate();
        ui.removeCallbacks(clearMessage);
        ui.postDelayed(clearMessage, 1800);
    }

    private final Runnable clearMessage = new Runnable() { public void run() { lcd.message = ""; lcd.invalidate(); } };

    private void toast(String s) { Msg.show(this, s); }

    private void play(int sound) { if (soundOn) sounds.play(sound); }

    // ------------------------------------------------------------------ kamera, lensa, filter

    private void select(int i) {
        if (recorder != null || busy) return;
        shutterCancel();
        closeOverlay();
        Preset before = Preset.ALL[presetIdx], next = Preset.ALL[i];
        presetIdx = i;
        if (before != next) {
            bw = fish = next.lofi == 2;
            inten = 70;
            bendValue = 70;
            if (next.lofi == 18 || next.osdStyle >= 0) recOsd = true;
            if (next.lofi != 0) {
                if (!seedLock) seedNo = (int) (Math.random() * 10000);
                if (gl != null) gl.newTake();
            }
            // mode rekam langsung ke VIDEO, kembali ke mode semula saat keluar
            if (next.lofi != 0 && next.lofi != 6 && next.lofi != 17) {
                if (modeBefore < 0) modeBefore = mode;
                mode = VIDEO;
                cancelBooth();
                first = null;
            } else if (modeBefore >= 0) {
                mode = modeBefore;
                modeBefore = -1;
            }
        }
        refresh();
        // CCTV fisheye memakai ultra wide kalau HP membukanya
        List<Chip> chips = chips();
        if (next.lofi == 2 && !chips.isEmpty() && chips.get(0).label.startsWith("0.")) {
            useChip(chips.get(0));
            autoWide = true;
        } else if (autoWide && next.lofi != 2) {
            autoWide = false;
            for (Chip c : chips) if (c.label.equals("1x")) useChip(c);
        }
        getSharedPreferences("tes", MODE_PRIVATE).edit()
                .putString("rakitPreset", Preset.ALL[i].name).apply();
        getSharedPreferences("mora", MODE_PRIVATE).edit()
                .putString("presetName", Preset.ALL[i].name).apply();
        message(Preset.ALL[i].info);
    }

    // ------------------------------------------------------------------ alat virtual

    /** Minta layar berjalan di refresh rate tertinggi (120 Hz di HP yang punya). */
    private void fast() {
        android.view.Display display = getWindowManager().getDefaultDisplay();
        android.view.Display.Mode now = display.getMode(), best = now;
        for (android.view.Display.Mode m : display.getSupportedModes())
            if (m.getPhysicalWidth() == now.getPhysicalWidth() && m.getPhysicalHeight() == now.getPhysicalHeight() && m.getRefreshRate() > best.getRefreshRate()) best = m;
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.preferredDisplayModeId = best.getModeId();
        lp.preferredRefreshRate = best.getRefreshRate();
        getWindow().setAttributes(lp);
        if (view != null && Build.VERSION.SDK_INT >= 30) {
            try { view.getHolder().getSurface().setFrameRate(best.getRefreshRate(),
                android.view.Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE); } catch (Exception ignored) {}
        }
    }

    private void buildGear() {
        gearCover = new LinearLayout(this);
        gearCover.setOrientation(LinearLayout.VERTICAL);
        gearCover.setGravity(Gravity.CENTER);
        gearCover.setPadding(dp(20), dp(20), dp(20), dp(20));
        gearText = text("", 14, Color.WHITE);
        gearText.setGravity(Gravity.CENTER);
        gearText.setShadowLayer(4, 0, 2, 0xFF000000);
        gearCover.addView(gearText);
        String[] names = {"PASANG SETUP REKOMENDASI", "ATUR SENDIRI"};
        for (int i = 0; i < 2; i++) {
            final int n = i;
            TextView b = text(names[i], 12, Draw.INK);
            b.setGravity(Gravity.CENTER);
            b.setBackground(new Ui.Key(this));
            b.setPadding(dp(16), dp(10), dp(16), dp(10));
            b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (n == 0) {
                    gear.recommend();
                    mechanic();
                    gearApply();
                } else openGear(gear.noSignal() ? GearPanel.CAPTURE : GearPanel.BATT);
            }});
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.topMargin = dp(12);
            gearCover.addView(b, lp);
        }
        gearCover.setVisibility(View.GONE);
        screen.addView(gearCover, screen.indexOfChild(lcd) + 1, new FrameLayout.LayoutParams(-1, -1));
        gearChip = text("", 10, Color.WHITE);
        gearChip.setPadding(dp(8), dp(4), dp(8), dp(4));
        gearChip.setBackgroundColor(0xAA000000);
        gearChip.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            openGear(gear.cls != Gear.FREE ? GearPanel.CAPTURE : GearPanel.BATT);
        }});
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        lp.topMargin = dp(30);
        screen.addView(gearChip, lp);
    }

    /** Kirim keadaan alat ke renderer dan layar. */
    private void gearApply() {
        if (gear == null || gearCover == null) return;
        gear.use(Preset.ALL[presetIdx]);
        boolean hidden = !inserted || lcd.items != null || playIdx >= 0;
        if (gl != null) {
            gl.gear = gear.params(false, mode == VIDEO);
            gl.stillGear = gear.params(true, mode == VIDEO);
        }
        String text = hidden ? null : gear.blackout();
        if (text == null && !hidden) text = gear.signalText();
        // tulis UI hanya saat berubah: gearApply jalan tiap detik,
        // setText/setVisibility tanpa perubahan memicu layout sia-sia saat rekam
        int coverVis = text == null ? View.GONE : View.VISIBLE;
        if (gearCover.getVisibility() != coverVis) {
            gearCover.setBackgroundColor(text != null ? Color.BLACK : Color.TRANSPARENT);
            gearCover.setVisibility(coverVis);
        }
        if (text != null && !text.equals(gearText.getText().toString())) gearText.setText(text);
        boolean relevant = gear.cls != Gear.FREE || gear.needGear() && (gear.powered() || gear.filmCam);
        int chipVis = hidden || text != null || !relevant && gear.status().length() == 0 ? View.GONE : View.VISIBLE;
        if (gearChip.getVisibility() != chipVis) gearChip.setVisibility(chipVis);
        String s = gear.status();
        String chip = s.length() == 0 ? "\u2699 RIG" : "\u2699 " + s;
        if (!chip.equals(gearChip.getText().toString())) gearChip.setText(chip);
    }

    private final Runnable gearTick = new Runnable() { public void run() {
        if (!resumed) return;
        gear.use(Preset.ALL[presetIdx]);
        if (inserted) {
            boolean recording = recorder != null;
            String warn = gear.drain(1, (recording ? 1.6f : 1f) + (recording && gear.rig.v[Gear.Rig.FLASH] > 0 ? .3f : 0));
            if (warn != null) { message(warn); toast(warn); }
            if (recording) gearRecording((int) ((SystemClock.elapsedRealtime() - lcd.recStart) / 1000));
        }
        gearApply();
        ui.postDelayed(this, 1000);
    }};

    /** Selama merekam: kaset berjalan, kartu terisi, baterai turun; berhenti aman sebelum habis. */
    private void gearRecording(int seconds) {
        String stop = null;
        if (gear.needGear()) {
            if (gear.format != null && gear.rig.v[Gear.Rig.TAPE] > 0) {
                gear.tapeTick();
                if (gear.tapeSeconds() >= gear.tapeTotal()) stop = "Kaset habis, rekaman disimpan";
            }
            int b = gear.rig.v[Gear.Rig.BATT];
            if (gear.powered() && !gear.mechanical && b > 0 && Gear.kindOfBattery(b) != 4
                    && gear.charge(b) <= (Gear.kindOfBattery(b) == 1 ? 31 : 1.5f)) stop = "Baterai habis, rekaman disimpan";
        }
        if (gear.cls != Gear.FREE && gear.needSetup() && Gear.needsCard(gear.rig) && gear.rig.v[Gear.Rig.CARD] >= 0) {
            if (seconds * gear.needSpeed() >= gear.freeMB()) stop = "microSD penuh, rekaman disimpan";
            else if (gear.cardSpeed() < gear.needSpeed()) {
                if (seconds == 3) toast("microSD lambat: frame jatuh");
                if (seconds >= 20) stop = "microSD terlalu lambat, rekaman dihentikan aman";
            }
        }
        if (stop != null) { stopVideo(); message(stop); toast(stop); }
    }

    private void openGear(int tab) {
        // Advance Tape Setup + Aksesoris Rig dilebur ke Rakit Tape Cam.
        // Pintu lama membuka tab Part Rakit + daftar opsi terkait, satu RigState.
        if (busy || recorder != null) return;
        shutterCancel();
        closeOverlay();
        closeRack();
        gear.use(Preset.ALL[presetIdx]);
        int part;
        switch (tab) {
            case GearPanel.CAPTURE: part = 4; break;
            case GearPanel.CABLE: part = 5; break;
            case GearPanel.CARD: part = 9; break;
            case GearPanel.LENS: part = 6; break;
            case GearPanel.FLASH: part = 12; break;
            case GearPanel.BATT: part = 3; break;
            case GearPanel.MEDIA: part = 2; break;
            case GearPanel.AUDIO: part = 7; break;
            case GearPanel.SUPPORT: part = 13; break;
            default: part = 4;
        }
        Intent i = new Intent(this, RakitGame.class);
        i.putExtra("rakitPart", part);
        startActivity(i);
        message("Advance + Aksesoris sekarang satu di Rakit Tape Cam");
    }

    private void closeGear() {
        if (gearPanel == null) return;
        stage.removeView(gearPanel);
        if (gearNav != null) { stage.removeView(gearNav); gearNav = null; }
        gearPanel = null;
        if (gl != null) gl.covered = false;
        refresh();
    }

    private void openRack() {
        openRack(MediaKind.tab(Preset.ALL[presetIdx]));
    }

    private void openRack(int tab) {
        if (busy || recorder != null || rack != null) return;
        shutterCancel();
        closeOverlay();
        closeThemes();
        rack = new Rack(this, presetIdx, inserted, tab, new Rack.Pick() {
            public void insert(int i) { closeRack(); insertMedia(i); }
            public void close() { closeRack(); }
            public int left(int i) { return MainActivity.this.left(i); }
            public void refill(int i) { MainActivity.this.refill(i); }
            public void zoo() { openZoo(); }
            public void rakit() { closeRack(); startActivity(new Intent(MainActivity.this, RakitGame.class)); }
        });
        stage.addView(rack, new FrameLayout.LayoutParams(-1, -1));
    }

    private void insertMedia(int i) {
        showPanel(false);
        ((android.view.inputmethod.InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(stage.getWindowToken(), 0);
        inserted = true;
        busy = false;
        select(i);
        // mode ikut media yang dipasang
        Preset p = Preset.ALL[i];
        if (mode == VIDEO && !MediaKind.video(p)) mode = PHOTO;
        else if (mode != VIDEO && !MediaKind.photo(p)) mode = VIDEO;
        refresh();
        mediaView.preset = i;
        mediaView.play(false, new Runnable() { public void run() {
            mechanic();
            message(Preset.ALL[presetIdx].info);
        }});
        save();
    }

    private void eject() {
        if (busy || recorder != null || mediaView.moving()) return;
        shutterCancel();
        cancelBooth();
        closeOverlay();
        showPanel(false);
        mediaView.preset = presetIdx;
        mechanic();
        mediaView.play(true, new Runnable() { public void run() {
            inserted = false;
            first = null;
            showLock();
            refresh();
            save();
        }});
    }

    private void showLock() {
        mediaView.preset = presetIdx;
        if (inserted) mediaView.setVisibility(View.GONE);
        else mediaView.lock();
        refresh();
    }

    /** Klik mekanik pendek dan getar. */
    private void mechanic() {
        if (!soundOn) return;
        try {
            final int rate = 22050, n = rate / 12;
            short[] pcm = new short[n];
            java.util.Random r = new java.util.Random(3);
            for (int i = 0; i < n; i++) {
                double env = Math.exp(-i / (rate * .004)) + (i > rate / 25 ? .7 * Math.exp(-(i - rate / 25) / (rate * .006)) : 0);
                pcm[i] = (short) (env * (r.nextInt(20000) - 10000));
            }
            final android.media.AudioTrack t = new android.media.AudioTrack(AudioManager.STREAM_SYSTEM, rate,
                    android.media.AudioFormat.CHANNEL_OUT_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT,
                    n * 2, android.media.AudioTrack.MODE_STATIC);
            t.write(pcm, 0, n);
            t.play();
            ui.postDelayed(new Runnable() { public void run() { t.release(); } }, 400);
        } catch (RuntimeException ignored) {}
    }

    // ------------------------------------------------------------------ kapasitas

    private int left(int i) {
        int cap = MediaKind.capacity(Preset.ALL[i]);
        if (cap < 0 || !capacityOn) return -1;
        return getSharedPreferences("mora", MODE_PRIVATE).getInt("cap_" + Preset.ALL[i].name, cap);
    }

    private void refill(int i) {
        getSharedPreferences("mora", MODE_PRIVATE).edit().remove("cap_" + Preset.ALL[i].name).apply();
        mediaInfo();
    }

    private void consume(int i, int n) {
        int now = left(i);
        if (now < 0) return;
        getSharedPreferences("mora", MODE_PRIVATE).edit().putInt("cap_" + Preset.ALL[i].name, Math.max(0, now - n)).apply();
        mediaInfo();
        if (now > 0 && now - n <= 0) ui.postDelayed(new Runnable() { public void run() { if (resumed && !busy) emptyDialog(); } }, 1200);
    }

    private void mediaInfo() {
        Preset p = Preset.ALL[presetIdx];
        int n = left(presetIdx);
        lcd.locked = !inserted;
        lcd.media = !inserted || n < 0 ? "" : MediaKind.left(p, n);
        lcd.bendTag = inserted && rigOn() ? "BEND AKTIF  DIP " + bend.code() : "";
        lcd.invalidate();
    }

    private void emptyDialog() {
        if (isFinishing() || recorder != null) return;
        Haptic.dialog(new AlertDialog.Builder(this).setTitle("Media habis")
                .setMessage("Pasang " + (MediaKind.of(Preset.ALL[presetIdx]) == MediaKind.TAPE ? "tape" : "roll") + " baru?")
                .setPositiveButton("Ganti baru", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { insertNew(); }
                })
                .setNegativeButton("Eject", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { eject(); }
                }).show());
    }

    private void insertNew() {
        refill(presetIdx);
        mediaView.preset = presetIdx;
        mediaView.play(false, new Runnable() { public void run() { mechanic(); refresh(); } });
    }

    private final Runnable tapeTick = new Runnable() { public void run() {
        if (recorder == null) return;
        consume(presetIdx, 1);
        int hot = heat();
        if (hot >= 3) { stopVideo(); message("HP terlalu panas, rekaman disimpan"); return; }
        if (hot == 2) message("HP mulai panas");
        if (left(presetIdx) == 0) stopVideo();
        else ui.postDelayed(this, 1000);
    }};

    private boolean fits(int m) {
        Preset p = Preset.ALL[presetIdx];
        return m == VIDEO ? MediaKind.video(p) : MediaKind.photo(p);
    }

    private void mismatch() { mismatch(mode); }

    private void mismatch(int m) {
        toast("Media tidak cocok untuk mode " + MODES[m]);
        openRack(m == VIDEO ? 1 : 0);
    }

    // ------------------------------------------------------------------ panel circuit bend

    private String bendName = "";

    private void loadBend() {
        String n = Preset.ALL[presetIdx].name;
        if (n.equals(bendName)) return;
        bendName = n;
        bend = BendState.load(getSharedPreferences("mora", MODE_PRIVATE).getString("bp_" + n, ""));
        bendPanel.sync(bend);
        lab = BendLab.load(getSharedPreferences("mora", MODE_PRIVATE).getString("bl_" + n, ""));
        advance.stop();
        ui.removeCallbacks(noteHistory);
        history.start(snapshot());
        abBefore = abAfter = null;
        if (advanceOpen) advance.open(lab);
        else advance.state = lab;
    }

    private boolean rigOn() { return bend.engaged && BendState.bendable(Preset.ALL[presetIdx].name); }

    private boolean dipStill() { return rigOn() && bend.dip != 0; }

    private void sendBend() {
        if (gl != null) {
            gl.rig = rigOn() ? bend.params() : null;
            gl.lab = labOn() ? lab : null;
        }
        bendPanel.labActive = labOn();
    }

    private void bendChanged() {
        getSharedPreferences("mora", MODE_PRIVATE).edit().putString("bp_" + bendName, bend.save()).apply();
        sendBend();
        mediaInfo();
        if (recorder == null) stampTick.run();
        bendPanel.invalidate();
        noteLater();
    }

    private void showPanel(boolean open) {
        if (open == panelOpen) return;
        panelOpen = open;
        int normal = open ? View.GONE : View.VISIBLE;
        panel.setVisibility(normal);
        modeRow.setVisibility(normal);
        controls.setVisibility(normal);
        shutterRow.setVisibility(normal);
        seedRow.setVisibility(open || !(seeded() || extra()) ? View.GONE : View.VISIBLE);
        bendPanel.setVisibility(open ? View.VISIBLE : View.GONE);
        bendPanel.sync(bend);
        ui.post(new Runnable() { public void run() { fitView(); } });
    }

    // ------------------------------------------------------------------ bend advance

    private BendAdvance advance;
    private BendLab lab = new BendLab();
    private boolean advanceOpen;
    private View topBar;

    /** Lab hanya bekerja pada preset yang punya panel bend. */
    private boolean labOn() { return BendState.bendable(Preset.ALL[presetIdx].name) && lab.active(); }

    private boolean labNeedsAudio() {
        return BendState.bendable(Preset.ALL[presetIdx].name) && (lab.uses(BendLab.AUDIO) || lab.uses(BendLab.ENV));
    }

    private void labChanged() {
        getSharedPreferences("mora", MODE_PRIVATE).edit().putString("bl_" + bendName, lab.save()).apply();
        if (gl != null) gl.lab = labOn() ? lab : null;
        bendPanel.labActive = labOn();
        bendPanel.invalidate();
        advance.refresh();
        audioTick.run();
        noteLater();
    }

    // ------------------------------------------------------------------ riwayat, mutasi, resep

    private final Morph.History history = new Morph.History();
    private String abBefore, abAfter;
    private boolean abShowsBefore;

    private String snapshot() { return bend.save() + "\n" + lab.save(); }

    private final Runnable noteHistory = new Runnable() { public void run() { history.note(snapshot()); } };

    /** Catat setelah kontrol berhenti digerakkan. */
    private void noteLater() {
        ui.removeCallbacks(noteHistory);
        ui.postDelayed(noteHistory, 500);
    }

    private void flushHistory() {
        ui.removeCallbacks(noteHistory);
        noteHistory.run();
    }

    private void restore(String snap) {
        String[] p = snap.split("\n");
        bend = BendState.load(p[0]);
        lab = BendLab.load(p[1]);
        advance.state = lab;
        bendPanel.sync(bend);
        bendChanged();
        labChanged();
    }

    private void jump(boolean back) {
        flushHistory();
        String s = back ? history.undo() : history.redo();
        if (s == null) { message(back ? "Tidak ada yang bisa di-undo" : "Tidak ada yang bisa di-redo"); return; }
        restore(s);
        ui.removeCallbacks(noteHistory);
        message(back ? "Undo" : "Redo");
    }

    private String recipeCode() { return RecipeCode.encode(bend, lab, seedNo, Preset.ALL[presetIdx].name); }

    private void useRecipe(RecipeCode r) {
        flushHistory();
        seedNo = r.seed;
        if (gl != null) gl.setSeed(seedNo);
        restore(r.bend.save() + "\n" + r.lab.save());
        String here = Preset.ALL[presetIdx].name;
        if (r.preset == RecipeCode.tag(here)) { message("Resep terpasang"); return; }
        String from = null;
        for (Preset p : Preset.ALL) if (RecipeCode.tag(p.name) == r.preset) { from = p.name; break; }
        toast("Resep terpasang. Dibuat di preset " + (from == null ? "lain" : from) + "; pilih preset itu agar hasilnya persis.");
    }

    private Bitmap qrImage(String code) {
        boolean[][] q = Qr.make(code);
        if (q == null) return null;
        int n = q.length, s = 6, size = (n + 8) * s;
        int[] px = new int[size * size];
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            int cx = x / s - 4, cy = y / s - 4;
            px[y * size + x] = cx >= 0 && cy >= 0 && cx < n && cy < n && q[cy][cx] ? Color.BLACK : Color.WHITE;
        }
        return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888);
    }

    private void saveQr(Bitmap b) {
        android.content.ContentValues v = new android.content.ContentValues();
        v.put("_display_name", "MoraResep_" + System.currentTimeMillis() + ".png");
        v.put("mime_type", "image/png");
        v.put("relative_path", "Pictures/MoraDigcam");
        try {
            Uri u = getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            java.io.OutputStream o = getContentResolver().openOutputStream(u);
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            message("QR disimpan ke galeri");
        } catch (Exception e) {
            toast("QR gagal disimpan");
        }
    }

    private void showCodeDialog() {
        final String code = recipeCode();
        final Bitmap qr = qrImage(code);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(8), dp(20), 0);
        if (qr != null) {
            ImageView iv = new ImageView(this);
            iv.setImageBitmap(qr);
            iv.setAdjustViewBounds(true);
            col.addView(iv, new LinearLayout.LayoutParams(-1, dp(240)));
        }
        TextView t = new TextView(this);
        t.setText(code);
        t.setTextIsSelectable(true);
        t.setTextSize(13);
        t.setTypeface(Typeface.MONOSPACE);
        col.addView(t);
        ScrollView sc = new ScrollView(this);
        sc.addView(col);
        Haptic.dialog(new AlertDialog.Builder(this).setTitle("Resep DNA").setView(sc)
                .setPositiveButton("Salin kode", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                                .setPrimaryClip(android.content.ClipData.newPlainText("resep", code));
                        message("Kode disalin");
                    }
                })
                .setNeutralButton("Simpan QR", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { if (qr != null) saveQr(qr); }
                })
                .setNegativeButton("Tutup", null).show());
    }

    private void typeCodeDialog() {
        final EditText e = new EditText(this);
        e.setHint("MD... (ketik atau tempel)");
        android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
            CharSequence clip = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
            if (clip != null && RecipeCode.decode(clip.toString()) != null) e.setText(clip);
        }
        Haptic.dialog(new AlertDialog.Builder(this).setTitle("Masukkan kode resep").setView(e)
                .setPositiveButton("Pakai", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        RecipeCode r = RecipeCode.decode(e.getText().toString());
                        if (r == null) toast("Kode salah atau tidak lengkap");
                        else useRecipe(r);
                    }
                }).setNegativeButton("Batal", null).show());
    }

    private java.util.ArrayList<String> recipeRows() {
        java.util.ArrayList<String> rows = new java.util.ArrayList<String>();
        for (String s : getSharedPreferences("mora", MODE_PRIVATE).getString("resep", "").split("\n"))
            if (s.split("\t").length == 3) rows.add(s);
        return rows;
    }

    private void putRecipeRows(java.util.ArrayList<String> rows) {
        StringBuilder b = new StringBuilder();
        for (String s : rows) b.append(s).append('\n');
        getSharedPreferences("mora", MODE_PRIVATE).edit().putString("resep", b.toString()).apply();
    }

    private void keepRecipe() {
        if (gl == null) return;
        final String code = recipeCode();
        String[] a = {"Asam", "Neon", "Retak", "Hantu", "Lumer", "Kilat", "Karat", "Kabut", "Bara", "Arus"};
        String[] b = {"Jalanan", "Tabung", "Pita", "Sirkuit", "Senja", "Sinyal", "Kaset", "Lensa", "Orbit", "Gema"};
        int h = code.hashCode() & 0x7FFFFFFF;
        final String name = a[h % 10] + " " + b[h / 10 % 10] + " " + (h / 100 % 100);
        final String file = "resep_" + System.currentTimeMillis() + ".png";
        java.util.ArrayList<String> rows = recipeRows();
        rows.add(0, name + "\t" + code + "\t" + file);
        while (rows.size() > 30) new java.io.File(getFilesDir(), rows.remove(rows.size() - 1).split("\t")[2]).delete();
        putRecipeRows(rows);
        gl.thumb = new Renderer.Done() {
            public void done(Bitmap small) {
                try {
                    java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(getFilesDir(), file));
                    small.compress(Bitmap.CompressFormat.PNG, 100, o);
                    o.close();
                } catch (java.io.IOException ignored) {}
            }
        };
        message("Resep disimpan: " + name);
    }

    private void recipeList() {
        final java.util.ArrayList<String> rows = recipeRows();
        if (rows.isEmpty()) { toast("Belum ada resep tersimpan"); return; }
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        ScrollView sc = new ScrollView(this);
        sc.addView(col);
        final AlertDialog list = Haptic.dialog(new AlertDialog.Builder(this).setTitle("Resep tersimpan").setView(sc)
                .setNegativeButton("Tutup", null).create());
        for (final String row : rows) {
            final String[] f = row.split("\t");
            LinearLayout line = new LinearLayout(this);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(dp(16), dp(6), dp(16), dp(6));
            ImageView iv = new ImageView(this);
            iv.setImageBitmap(android.graphics.BitmapFactory.decodeFile(new java.io.File(getFilesDir(), f[2]).getPath()));
            line.addView(iv, new LinearLayout.LayoutParams(dp(72), dp(56)));
            TextView t = new TextView(this);
            t.setText(f[0]);
            t.setTextSize(16);
            t.setPadding(dp(12), 0, 0, 0);
            line.addView(t);
            line.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                list.dismiss();
                String[] what = {"Pakai sekarang", "Taruh di sudut A", "Taruh di sudut B", "Taruh di sudut C", "Taruh di sudut D", "Hapus"};
                Haptic.dialog(new AlertDialog.Builder(MainActivity.this).setTitle(f[0]).setItems(what, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        RecipeCode r = RecipeCode.decode(f[1]);
                        if (w == 5) {
                            java.util.ArrayList<String> now = recipeRows();
                            now.remove(row);
                            putRecipeRows(now);
                            new java.io.File(getFilesDir(), f[2]).delete();
                        } else if (r != null && w == 0) useRecipe(r);
                        else if (r != null) {
                            lab.corner[w - 1] = Morph.get(r.bend, r.lab);
                            labChanged();
                            message(f[0] + " di sudut " + "ABCD".charAt(w - 1));
                        }
                    }
                }).show());
            }});
            col.addView(line);
        }
        list.show();
    }

    private void showAdvance(boolean open) {
        if (open == advanceOpen) return;
        advanceOpen = open;
        if (!open) advance.leave();
        advance.material = bendPanel.material;
        topBar.setVisibility(open ? View.GONE : View.VISIBLE);
        advance.header.setVisibility(open ? View.VISIBLE : View.GONE);
        advance.body.setVisibility(open ? View.VISIBLE : View.GONE);
        bendPanel.setVisibility(!open && panelOpen ? View.VISIBLE : View.GONE);
        if (open) advance.open(lab);
        ui.post(new Runnable() { public void run() { fitView(); } });
    }

    private final BendAdvance.Host advanceHost = new BendAdvance.Host() {
        public void labChanged() { MainActivity.this.labChanged(); }
        public void back() { showAdvance(false); }
        public void shutter(boolean down) {
            if (down) shutterDown(); else shutterUp();
        }
        public void mic() {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 2);
                return;
            }
            micOn = !micOn;
            refresh();
        }
        public void sense() { senseDialog(); }
        public boolean micOn() {
            return micOn && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        }
        public boolean recording() { return recorder != null; }
        public float fps() { return gl == null ? 0 : gl.labFps; }
        public void click() { bendHost.click(); }
        public BendState bend() { return MainActivity.this.bend; }
        public void morphed(boolean done) {
            if (done) {
                bendChanged();
                MainActivity.this.advanceHost.labChanged();
            } else {
                sendBend();
                bendPanel.invalidate();
                advance.refresh();
            }
        }
        public void undo() { jump(true); }
        public void redo() { jump(false); }
        public void mutate(float amount) {
            flushHistory();
            abBefore = snapshot();
            Morph.mutate(MainActivity.this.bend, lab, amount, new java.util.Random());
            abAfter = snapshot();
            abShowsBefore = false;
            bendPanel.sync(MainActivity.this.bend);
            bendChanged();
            MainActivity.this.labChanged();
            message("Mutasi " + Math.round(amount * 100) + "%");
        }
        public void ab() {
            if (abBefore == null) { message("Tekan MUTASI dulu"); return; }
            abShowsBefore = !abShowsBefore;
            restore(abShowsBefore ? abBefore : abAfter);
            message(abShowsBefore ? "A: sebelum mutasi" : "B: sesudah mutasi");
        }
        public void saveRecipe() { keepRecipe(); }
        public void showCode() { showCodeDialog(); }
        public void typeCode() { typeCodeDialog(); }
        public void recipes() { recipeList(); }
        public void preset(int n) {
            flushHistory();
            BendLab next = BendLab.preset(n);
            for (int i = 0; i < 4; i++) next.corner[i] = lab.corner[i];
            restore(bend.save() + "\n" + next.save());
            advance.open(lab);
            message("Preset " + BendLab.PRESETS[n]);
        }
        public void performing(boolean on) {
            // preview lebih besar saat perform
            android.view.ViewGroup.LayoutParams lp = advance.body.getLayoutParams();
            lp.height = getResources().getDisplayMetrics().heightPixels * (on ? 40 : 52) / 100;
            advance.body.setLayoutParams(lp);
            ui.post(new Runnable() { public void run() { fitView(); } });
        }
    };

    private final BendPanel.Host bendHost = new BendPanel.Host() {
        public void lab() { showAdvance(true); }
        public void changed() { bendChanged(); }
        public void click() { if (soundOn && tone != null) tone.startTone(ToneGenerator.TONE_PROP_ACK, 25); }
        public void acak() {
            if (!seedLock) seedNo = (int) (Math.random() * 10000);
            if (gl != null) gl.setSeed(seedNo);
            bend.shuffle(seedNo);
            bendPanel.sync(bend);
            bendChanged();
            message("Seed " + String.format(Locale.US, "%04d", seedNo) + "  DIP " + bend.code());
        }
        public void reset() {
            bend.reset();
            bendPanel.sync(bend);
            bendChanged();
            message("Semua OFF, gambar bersih");
        }
        public void asli() {
            bend.engaged = false;
            bendChanged();
            message("Pola asli preset");
        }
        public void lock() {
            bend.locked = !bend.locked;
            bendChanged();
        }
        public void code() { typeDip(); }
        public void simpan() { favorites(); }
        public void tema() { pickTheme(); }
        public void close() { showPanel(false); }
    };

    private void typeDip() {
        final EditText e = new EditText(this);
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(10)});
        e.setText(bend.code());
        e.selectAll();
        Haptic.dialog(new AlertDialog.Builder(this).setTitle("Ketik kode DIP (10 angka 0/1)").setView(e)
                .setPositiveButton("Pakai", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (!bend.setCode(e.getText().toString().trim())) { message("Kode harus 10 angka 0 atau 1"); return; }
                        bend.engaged = true;
                        bendChanged();
                    }
                }).setNegativeButton("Batal", null).show());
    }

    /** Favorit bernama, dipakai bersama semua preset circuit bend. */
    private void favorites() {
        final SharedPreferences fav = getSharedPreferences("bendfav", MODE_PRIVATE);
        final ArrayList<String> names = new ArrayList<String>(fav.getAll().keySet());
        Collections.sort(names);
        final ArrayList<String> rows = new ArrayList<String>();
        rows.add("+ Simpan kombinasi sekarang");
        rows.addAll(names);
        Haptic.dialog(new AlertDialog.Builder(this).setTitle("Favorit bend")
                .setItems(rows.toArray(new CharSequence[0]), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) { nameFavorite(); return; }
                        boolean lock = bend.locked;
                        bend = BendState.load(fav.getString(names.get(which - 1), ""));
                        bend.engaged = true;
                        bend.locked = lock;
                        bendPanel.sync(bend);
                        bendChanged();
                    }
                }).setNegativeButton("Tutup", null).show());
    }

    private void nameFavorite() {
        final EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setText("DIP " + bend.code());
        e.selectAll();
        Haptic.dialog(new AlertDialog.Builder(this).setTitle("Nama favorit").setView(e)
                .setPositiveButton("Simpan", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String n = e.getText().toString().trim();
                        if (n.length() == 0) return;
                        getSharedPreferences("bendfav", MODE_PRIVATE).edit().putString(n, bend.save()).apply();
                        message("Favorit disimpan");
                    }
                }).setNegativeButton("Batal", null).show());
    }

    private void closeThemes() {
        if (themePick != null) {
            stage.removeView(themePick);
            themePick = null;
        }
    }

    private void closeRack() {
        if (rack != null) {
            stage.removeView(rack);
            rack = null;
        }
    }

    private List<Chip> chips() {
        ArrayList<Chip> out = new ArrayList<Chip>();
        if (cam.front) return out;
        Cam.Lens main = cam.find(Cam.MAIN), wide = cam.find(Cam.WIDE), tele = cam.find(Cam.TELE);
        if (wide != null && main != null) {
            double r = Math.tan(Math.toRadians(main.fov / 2)) / Math.tan(Math.toRadians(wide.fov / 2));
            out.add(new Chip(String.format(Locale.US, "%.1fx", r), wide, 1));
        } else if (cam.lens == null && cam.minZoom() < .95f) {
            out.add(new Chip(String.format(Locale.US, "%.1fx", cam.minZoom()), null, cam.minZoom()));
        }
        out.add(new Chip("1x", null, 1));
        out.add(new Chip("2x", null, 2));
        if (tele != null) out.add(new Chip("TELE", tele, 1));
        int small = 0;
        for (Cam.Lens l : cam.lenses)
            if (l.kind == Cam.MACRO && small < 2) out.add(new Chip(small++ == 0 ? "MAKRO" : "2MP", l, 1));
        return out;
    }

    private int chip(List<Chip> chips) {
        for (int i = 0; i < chips.size(); i++) {
            Chip c = chips.get(i);
            if (c.lens != cam.lens) continue;
            if (c.lens != null || Math.abs(cam.zoom - c.zoom) < .05f) return i;
        }
        return -1;
    }

    private void useChip(Chip c) {
        if (recorder != null || busy) return;
        shutterCancel();
        stopZoom();
        boolean reopen = c.lens != cam.lens;
        cam.lens = c.lens;
        if (reopen) { cam.zoom = zoomVisual = zoomGoal = c.zoom; reopen(); }
        else { zoomGoal = limit(c.zoom); zoomVisual = cam.zoom; animateZoom(); }
        lcd.zoomUntil = SystemClock.elapsedRealtime() + 1200;
        info();
        if (c.label.equals("MAKRO")) message("Dekatkan 4 cm dari objek");
    }

    private void reopen() {
        lcd.faces = new float[0][];
        cam.close();
        syncTorch();
        if (gl != null && st != null) cam.open(st);
    }

    private void lensFailed() {
        if (cam.lens != null) {
            cam.reject(cam.lens);
            cam.lens = null;
            cam.zoom = 1;
            reopen();
            info();
            message("Lensa itu tidak bisa dibuka di ROM ini");
        } else message("Kamera tidak bisa dibuka");
    }

    // zoom sangat halus: visual mengejar target tiap frame 120Hz lewat crop GPU,
    // zoom HAL mengejar lebih lambat di belakangnya; hasil akhir sama persis
    private float zoomGoal = 1, zoomVisual = 1;
    private int zoomDir;
    private boolean zoomHeld, zoomRunning;
    private long zoomNanos, zoomSent;
    private int zoomDetentBucket = Integer.MIN_VALUE;

    private float limit(float z) { return Math.max(cam.minZoom(), Math.min(cam.maxZoom(), z)); }

    private void zoom(float f) {
        if (!zoomRunning) { zoomGoal = cam.zoom; zoomVisual = cam.zoom; }
        zoomGoal = limit(zoomGoal * f);
        animateZoom();
    }

    private void zoomHold(int dir, boolean down) {
        if (!down) { zoomHeld = false; return; }
        if (busy) return;
        if (!zoomRunning) { zoomGoal = cam.zoom; zoomVisual = cam.zoom; }
        zoomDir = dir;
        zoomHeld = true;
        zoomGoal = limit(zoomGoal * (float) Math.exp(dir * .08f)); // ketuk = satu langkah kecil
        animateZoom();
    }

    private void animateZoom() {
        if (zoomRunning) return;
        zoomRunning = true;
        zoomNanos = 0;
        Choreographer.getInstance().postFrameCallback(zoomStep);
    }

    private void stopZoom() {
        zoomHeld = zoomRunning = false;
        if (gl != null) gl.gpuZoom = 1f;
        Choreographer.getInstance().removeFrameCallback(zoomStep);
    }
    /** Selesaikan zoom seketika (sebelum jepret, supaya foto = preview). */
    private void finishZoom() {
        if (!zoomRunning) return;
        stopZoom();
        cam.zoom = zoomVisual = zoomGoal;
        cam.update();
    }

    private final Choreographer.FrameCallback zoomStep = new Choreographer.FrameCallback() {
        public void doFrame(long nanos) {
            float dt = zoomNanos == 0 ? 1f / 60 : Math.min(.05f, (nanos - zoomNanos) / 1e9f);
            zoomNanos = nanos;
            if (zoomHeld) zoomGoal = limit(zoomGoal * (float) Math.exp(zoomDir * dt * 1.15f));
            double goal = Math.log(zoomGoal);
            // visual: kejar cepat tiap frame layar (120Hz) lewat crop GPU
            double vis = Math.log(zoomVisual);
            vis += (goal - vis) * (1 - Math.exp(-dt / .055));
            boolean done = !zoomHeld && Math.abs(goal - vis) < .002;
            zoomVisual = done ? zoomGoal : (float) Math.exp(vis);
            // HAL: kejar lebih lambat, dikirim maks ~30x/detik supaya tidak membebani kamera
            double hal = Math.log(cam.zoom);
            hal += (goal - hal) * (1 - Math.exp(-dt / .16));
            cam.zoom = done ? zoomGoal : (float) Math.exp(hal);
            if (done || nanos - zoomSent > 33_000_000L) {
                zoomSent = nanos;
                cam.update();
            }
            int zb = (int) Math.round(Math.log(Math.max(.1f, zoomVisual)) / .12);
            if (zb != zoomDetentBucket) { if (zoomDetentBucket != Integer.MIN_VALUE) Haptic.detent(MainActivity.this); zoomDetentBucket = zb; }
            if (gl != null) gl.gpuZoom = done ? 1f : Math.max(.6f, Math.min(1.8f, zoomVisual / cam.zoom));
            lcd.zoom = zoomVisual;
            lcd.zoomUntil = SystemClock.elapsedRealtime() + 1500;
            lcd.invalidate();
            if (done) {
                zoomRunning = false;
                info();
            } else Choreographer.getInstance().postFrameCallback(this);
        }
    };

    private void flip() {
        if (recorder != null) return;
        shutterCancel();
        cancelBooth();
        closeOverlay();
        stopZoom();
        cam.front = !cam.front;
        cam.zoom = 1;
        cam.lens = null;
        reopen();
        info();
    }

    private void syncTorch() { cam.torch = flashMode == 3 && !cam.front; }

    private void showFaces() {
        if (!faces || lofi() || busy || playIdx >= 0) { lcd.faces = new float[0][]; return; }
        float[] c = Renderer.crop(RATIOS[ratio]);
        float[][] in = cam.faces, out = new float[in.length][];
        for (int i = 0; i < in.length; i++) {
            float[] p = toScreen(in[i][0], in[i][1], c), q = toScreen(in[i][2], in[i][3], c);
            out[i] = new float[]{Math.min(p[0], q[0]), Math.min(p[1], q[1]), Math.max(p[0], q[0]), Math.max(p[1], q[1])};
        }
        lcd.faces = out;
        lcd.invalidate();
    }

    /** Posisi di sensor menjadi posisi di layar (kebalikan dari tap fokus). */
    private float[] toScreen(float x, float y, float[] crop) {
        float a, b;
        int o = cam.sensor;
        if (cam.front) {
            if (o == 270) { b = 1 - x; a = 1 - y; }
            else if (o == 90) { b = x; a = y; }
            else { a = 1 - x; b = y; }
        } else {
            if (o == 90) { b = x; a = 1 - y; }
            else if (o == 270) { b = 1 - x; a = y; }
            else { a = x; b = y; }
        }
        return new float[]{.5f + (a - .5f) / crop[0], .5f + (b - .5f) / crop[1]};
    }

    // ------------------------------------------------------------------ sentuhan layar

    private void touch() {
        final ScaleGestureDetector pinch = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            public boolean onScale(ScaleGestureDetector d) { zoom(d.getScaleFactor()); return true; }
        });
        final GestureDetector tap = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            public boolean onDown(MotionEvent e) { return true; }
            public boolean onSingleTapUp(MotionEvent e) {
                if (lcd.items != null) {
                    int tab = lcd.tabAt(e.getX(), e.getY()), i = lcd.rowAt(e.getY());
                    int page = lcd.pageAt(e.getX(), e.getY());
                    if (tab >= 0) showTab(tab);
                    else if (page != 0) { if (lcd.movePage(page)) Haptic.detent(MainActivity.this); }
                    else if (i >= 0) { lcd.cursor = i; choose(); }
                } else if (playIdx >= 0) view();
                else if (!inserted) openRack();
                else {
                    int c = lcd.chipAt(e.getX(), e.getY());
                    if (c >= 0) useChip(chips().get(c));
                    else if (!pokeZoo(e.getX() / lcd.getWidth(), e.getY() / lcd.getHeight()))
                        tapFocus(e.getX() / lcd.getWidth(), e.getY() / lcd.getHeight());
                }
                return true;
            }
            public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                if (lcd.items != null && lcd.tabs != null && Math.abs(vx) > Math.abs(vy)) {
                    int dir = vx < 0 ? 1 : -1;
                    if (lcd.movePage(dir)) Haptic.detent(MainActivity.this);
                    else showTab((menuTab + dir + TABS.length) % TABS.length);
                } else if (lcd.items == null && Math.abs(vx) > Math.abs(vy)) {
                    if (playIdx >= 0) show(playIdx + (vx < 0 ? 1 : -1));
                    else openRack();
                }
                return true;
            }
        });
        lcd.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                if (v.getWidth() > 0 && lcd.items == null && playIdx < 0) {
                    int act = e.getActionMasked();
                    if (act == MotionEvent.ACTION_DOWN) lab.tap();
                    if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE)
                        lab.touchX = Math.max(0, Math.min(1, e.getX() / v.getWidth()));
                }
                if (recorder != null) {
                    // saat merekam, sentuhan membuat gangguan pita
                    int a = e.getActionMasked();
                    if (a == MotionEvent.ACTION_DOWN && pokeZoo(e.getX() / v.getWidth(), e.getY() / v.getHeight())) return true;
                    touching = a != MotionEvent.ACTION_UP && a != MotionEvent.ACTION_CANCEL;
                    if (touching) kick(1f);
                    return true;
                }
                if (lcd.items == null && playIdx < 0) pinch.onTouchEvent(e);
                if (!pinch.isInProgress()) tap.onTouchEvent(e);
                return true;
            }
        });
        screen.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int a, int b, int c, int d, int e, int f, int g, int h) {
                if (c - a != g - e || d - b != h - f) ui.post(new Runnable() { public void run() { fitView(); } });
            }
        });
    }

    private void kick(float k) {
        glitch = Math.max(glitch, k);
        if (gl != null) gl.glitch = glitch;
        ui.removeCallbacks(glitchStep);
        ui.postDelayed(glitchStep, 40);
    }

    private final Runnable glitchStep = new Runnable() { public void run() {
        glitch = touching && recorder != null ? Math.max(glitch, .9f) : glitch * .8f;
        if (glitch < .03f) glitch = 0;
        if (gl != null) gl.glitch = glitch;
        if (glitch > 0) ui.postDelayed(this, 40);
    }};

    /** Tap untuk fokus: ubah posisi di layar menjadi posisi di sensor. */
    private void tapFocus(float u, float v) {
        if (st == null || busy || pressing) return;
        float[] c = Renderer.crop(lofi() ? shape() : RATIOS[ratio]);
        float a = .5f + (u - .5f) * c[0], b = .5f + (v - .5f) * c[1];
        int o = cam.sensor;
        float x, y;
        if (cam.front) {
            // preview depan tampil seperti cermin
            if (o == 270) { x = 1 - b; y = 1 - a; }
            else if (o == 90) { x = b; y = a; }
            else { x = 1 - a; y = b; }
        } else {
            if (o == 90) { x = b; y = 1 - a; }
            else if (o == 270) { x = 1 - b; y = a; }
            else { x = a; y = b; }
        }
        lcd.tapX = u;
        lcd.tapY = v;
        lcd.tapUntil = SystemClock.elapsedRealtime() + 4000;
        lcd.focus = Lcd.SEARCH;
        lcd.invalidate();
        ui.removeCallbacks(clearFocus);
        ui.postDelayed(clearFocus, 2500);
        final int t = ++focusToken;
        cam.focusAt(x, y, new Cam.Focus() { public void done(boolean ok) {
            if (t != focusToken) return;
            lcd.focus = ok ? Lcd.LOCKED : Lcd.FAILED;
            lcd.invalidate();
            if (ok) play(MediaActionSound.FOCUS_COMPLETE);
            ui.removeCallbacks(clearFocus);
            ui.postDelayed(clearFocus, 900);
        }});
    }

    private final Runnable clearFocus = new Runnable() { public void run() {
        if (pressing || busy || wantShoot) return;
        lcd.focus = 0;
        lcd.invalidate();
    }};

    private void onPad(int k) {
        if (busy) return;
        if (lcd.items != null) {
            if (k == 4) choose();
            else if (k == 0 || k == 2) {
                lcd.cursor = (lcd.cursor + (k == 0 ? -1 : 1) + lcd.items.length) % lcd.items.length;
                lcd.invalidate();
            } else if (lcd.tabs != null) {
                int dir = k == 1 ? 1 : -1;
                if (lcd.movePage(dir)) Haptic.detent(this);
                else showTab((menuTab + dir + TABS.length) % TABS.length);
            }
            else back();
            return;
        }
        if (playIdx >= 0) {
            if (k == 1) show(playIdx + 1);
            else if (k == 3) show(playIdx - 1);
            else if (k == 4) view();
            else if (k == 2) confirmDelete();
            else closeOverlay();
            return;
        }
        if (recorder != null) return;
        if (k == 0) {
            lcd.display = (lcd.display + 1) % 3;
            if (lcd.display == 1) message("Garis bantu + waterpass");
        } else if (k == 1) timer = timer == 0 ? 3 : timer == 3 ? 10 : 0;
        else if (k == 2) {
            cam.ev = cam.ev >= 2 ? -2 : cam.ev + 1;
            cam.update();
            message("EV " + (cam.ev > 0 ? "+" : "") + cam.ev);
        } else if (k == 3) {
            flashMode = (flashMode + 1) % FLASHES.length;
            syncTorch();
            cam.update();
            message("Flash " + FLASHES[flashMode]);
        } else {
            openRack();
            return;
        }
        refresh();
    }

    // ------------------------------------------------------------------ menu

    private static String onOff(boolean b) { return b ? "ON" : "OFF"; }

    private String lensName() {
        if (cam.front) return "DEPAN";
        List<Chip> chips = chips();
        int i = chip(chips);
        return i >= 0 ? chips.get(i).label : String.format(Locale.US, "x%.1f", cam.zoom);
    }

    private static String timeName(long ns) {
        if (ns == 0) return "AUTO";
        double s = ns / 1e9;
        return s >= .4 ? String.format(Locale.US, "%.1f s", s) : "1/" + Math.round(1 / s);
    }

    private int focusIndex() {
        for (int i = 0; i < FOCUS.length; i++) if (Math.abs(FOCUS[i] - cam.proFocus) < .01f) return i;
        return 0;
    }

    /** Nomor baris PRO yang tampil; kontrol yang tidak didukung ROM disembunyikan. */
    private List<Integer> proRows() {
        ArrayList<Integer> r = new ArrayList<Integer>();
        r.add(0);
        if (cam.canExpose()) { r.add(1); r.add(2); }
        if (cam.nearest() > 0) r.add(3);
        r.add(4);
        r.add(5);
        r.add(7); r.add(8); r.add(9); r.add(10);
        r.add(6);
        return r;
    }

    private String[][] proMenu() {
        String[][] all = {
                {"Mode PRO", onOff(cam.pro)},
                {"ISO", cam.proIso == 0 ? "AUTO" : String.valueOf(cam.proIso)},
                {"Shutter speed", timeName(cam.proNs)},
                {"Fokus manual", FOCUS_NAMES[focusIndex()]},
                {"White balance", Cam.WB[cam.wb]},
                {"Exposure (EV)", (cam.ev > 0 ? "+" : "") + cam.ev},
                {"Semua ke AUTO", ""},
                {"False color", assistOn(0)},
                {"Zebra highlight", assistOn(1)},
                {"Focus peaking", assistOn(2)},
                {"LUT preview", assistOn(3)}};
        List<Integer> ids = proRows();
        String[][] out = new String[ids.size()][];
        for (int i = 0; i < out.length; i++) out[i] = all[ids.get(i)];
        return out;
    }

    private String assistOn(int bit) {
        if (gear == null) return "OFF";
        gear.use(Preset.ALL[presetIdx]);
        return (gear.rig.v[Gear.Rig.ASSIST] >> bit & 1) != 0 ? "ON" : "OFF";
    }
    private void choosePro(int id) {
        if (id >= 7 && id <= 10) {
            gear.use(Preset.ALL[presetIdx]);
            gear.rig.v[Gear.Rig.ASSIST] ^= 1 << (id - 7);
            gear.save(); gearApply(); refresh(); return;
        }
        if (id == 0) cam.pro = !cam.pro;
        else if (id == 1) {
            // lewati nilai di luar kemampuan sensor
            int k = 0;
            for (int i = 0; i < ISOS.length; i++) if (ISOS[i] == cam.proIso) k = i;
            do k = (k + 1) % ISOS.length;
            while (ISOS[k] != 0 && !cam.isoRange().contains(ISOS[k]));
            cam.proIso = ISOS[k];
        } else if (id == 2) {
            int k = 0;
            for (int i = 0; i < TIMES.length; i++) if (TIMES[i] == cam.proNs) k = i;
            do k = (k + 1) % TIMES.length;
            while (TIMES[k] != 0 && !cam.timeRange().contains(TIMES[k]));
            cam.proNs = TIMES[k];
        } else if (id == 3) {
            int k = focusIndex();
            do k = (k + 1) % FOCUS.length;
            while (FOCUS[k] > cam.nearest());
            cam.proFocus = FOCUS[k];
        } else if (id == 4) cam.wb = (cam.wb + 1) % Cam.WB.length;
        else if (id == 5) cam.ev = cam.ev >= 2 ? -2 : cam.ev + 1;
        else {
            cam.proIso = 0;
            cam.proNs = 0;
            cam.proFocus = -1;
            cam.wb = 0;
            cam.ev = 0;
        }
        // mengubah nilai otomatis menyalakan mode PRO
        if (id >= 1 && id <= 3) cam.pro = true;
        cam.unlockFocus();
        cam.update();
    }

    private String[][] rows(int tab) {
        if (tab == 2) return proMenu();
        if (tab == 0) return new String[][]{
                {"Ukuran foto", sizeDetail()},
                {"Rasio", RNAMES[ratio]},
                {"Bingkai", Photo.FRAMES[frameType]},
                {"Tulisan polaroid", CAPTIONS[captionIdx]},
                {"Tanggal / OSD", onOff(date)},
                {"Tanggal cap", capDate == 0 ? "HARI INI" : new SimpleDateFormat("dd.MM.yyyy", Locale.US).format(new Date(capDate))},
                {"Judul layar", title.length() == 0 ? "-" : title},
                {"Mode roll film", ROLLS[rollIdx] == 0 ? "OFF" : ROLLS[rollIdx] + " FOTO"},
                {"Jepret beruntun", onOff(burstOn)},
                {"Salinan bersih", onOff(cleanCopy)}};
        if (tab == 1) return new String[][]{
                {"Lensa", lensName()},
                {"White balance", Cam.WB[cam.wb]},
                {"Deteksi wajah", onOff(faces)},
                {"Halus kulit", BEAUTIES[beautyIdx]},
                {"Debu & goresan", DUSTS[dustIdx]},
                {"Kekuatan filter", Math.round(STRENGTHS[strengthIdx] * 100) + "%"},
                {"Selfie cermin", onOff(mirrorSelfie)},
                {"Kualitas video", VideoSpec.label(videoRes, videoFps)},
                {"Stabilisasi video", STAB[cam.stabMode] + " \u00B7 crop " + Math.round(stabCrop() * 100) + "%"},
                {"Kekuatan stabilisasi", cam.stabStrength + "%"},
                {"Kekuatan komponen", "\u25B8"}};
        return new String[][]{
                {"Tema", Theme.ALL[bodyIdx].name},
                {"Layar LCD", lcdMode == 0 ? "TAJAM" : "HEMAT"},
                {"Suara kamera", onOff(soundOn)},
                {"Tombol volume", volumeZoom ? "ZOOM" : "SHUTTER"},
                {"Edit foto dari galeri", ""},
                {"Info kamera HP", ""},
                {"Cuci roll sekarang", rollShots.size() + " FOTO"},
                {"Tentang", "5.3"},
                {"Skin ikut kamera", onOff(skinOn)},
                {"Bodi VX", Skin.VX_NAMES[vxBody]},
                {"Kapasitas media", onOff(capacityOn)},
                {"Selalu minta insert", onOff(askInsert)},
                {"Animal Easter Eggs", "\u25B8"},
                {"Ganti icon aplikasi", Icons.NAMES[Icons.current(this)]},
                {"Advance Tape Setup", "\u25B8"},
                {"Aksesoris Rig", "\u25B8"},
                {"Wajib setup alat", onOff(gear.needSetup())},
                {"Wajib aksesoris", onOff(gear.needGear())},
                {"Lab Digcam", "\u25B8"},
                {"Editor Galeri", "\u25B8"},
                {"Timelapse / Slowmo", "\u25B8"},
                {"Log/Flat + LUT", "\u25B8"},
                {"Dual Camera", "\u25B8"},
                {"Preset Share QR", "\u25B8"},
                {"Stiker Kamera 360", "\u25B8"},
                {"Field Recorder", "\u25B8"},
                {"PowerPlay", "\u25B8"},
                {"Baterai Habis dan Cas", "\u25B8"},
                {"Rakit Tape Cam", "\u25B8"},
                {"Kustomisasi", "\u25B8"},
                {"Performa frame 120fps", frameStat()},
                {"Log Crash", "\u25B8"},
                {"Haptic tombol", Haptic.NAMES[Haptic.level(this)]}};
    }

    /** Bingkai kustomisasi menyusut saat menu/panel/setup terbuka. */
    private void syncKustomOverlay() {
        if (kustomFrame != null)
            kustomFrame.setMenuOpen(lcd.items != null || panelOpen || gearPanel != null || rack != null || zooMenu != null || playIdx >= 0);
    }

    private void openMenu() {
        if (busy || recorder != null) return;
        shutterCancel();
        closeOverlay();
        menuKind = 1;
        lcd.tabs = TABS;
        lcd.tab = menuTab;
        lcd.items = rows(menuTab);
        lcd.cursor = 0;
        fitView();
        syncKustomOverlay();
        lcd.invalidate();
    }

    private void showTab(int t) {
        menuTab = t;
        lcd.tab = t;
        lcd.items = rows(t);
        lcd.cursor = 0;
        lcd.invalidate();
    }

    private void back() {
        if (menuKind != 1 && playIdx >= 0) {
            lcd.items = null;
            show(playIdx);
        } else closeOverlay();
    }

    private void choose() {
        int i = lcd.cursor;
        if (menuKind == 2) { // konfirmasi hapus
            lcd.items = null;
            if (i == 1) delete(); else show(playIdx);
            return;
        }
        if (menuKind == 3) { // menu putar
            lcd.items = null;
            if (i == 0) { show(playIdx); share(); }
            else if (i == 1) confirmDelete();
            else show(playIdx);
            return;
        }
        if (menuTab == 0) {
            if (i == 0) {
                int before = sizeIdx;
                sizeIdx = (sizeIdx + 1) % SIZES.length;
                cam.hiRes = sizeIdx == 5;
                if (cam.hiAvailable() && (before == 5) != (sizeIdx == 5)) reopen();
                if (sizeIdx == 5) message(cam.hiAvailable()
                        ? "108MP asli, master bersih + hasil filter"
                        : "HAL tidak membuka 108MP, ini upscale bukan asli");
            }
            else if (i == 1) { ratio = (ratio + 1) % RATIOS.length; first = null; }
            else if (i == 2) frameType = (frameType + 1) % Photo.FRAMES.length;
            else if (i == 3) captionIdx = (captionIdx + 1) % CAPTIONS.length;
            else if (i == 4) date = !date;
            else if (i == 5) { pickDate(); return; }
            else if (i == 6) { pickTitle(); return; }
            else if (i == 7) rollIdx = (rollIdx + 1) % ROLLS.length;
            else if (i == 8) burstOn = !burstOn;
            else cleanCopy = !cleanCopy;
        } else if (menuTab == 2) {
            choosePro(proRows().get(i));
        } else if (menuTab == 1) {
            if (i == 0) {
                List<Chip> chips = chips();
                if (!chips.isEmpty()) useChip(chips.get((chip(chips) + 1) % chips.size()));
            } else if (i == 1) { cam.wb = (cam.wb + 1) % Cam.WB.length; cam.update(); }
            else if (i == 2) { faces = !faces; cam.faceDetect = faces; lcd.faces = new float[0][]; cam.update(); }
            else if (i == 3) beautyIdx = (beautyIdx + 1) % BEAUTIES.length;
            else if (i == 4) dustIdx = (dustIdx + 1) % DUSTS.length;
            else if (i == 5) strengthIdx = (strengthIdx + 1) % STRENGTHS.length;
            else if (i == 6) mirrorSelfie = !mirrorSelfie;
            else if (i == 7) { closeOverlay(); videoDialog(); return; }
            else if (i == 8) {
                cam.stabMode = (cam.stabMode + 1) % STAB.length;
                cam.update();
                message("Stabilisasi " + STAB[cam.stabMode] + " \u00B7 " + cam.stabHal());
            } else if (i == 9) {
                cam.stabStrength = cam.stabStrength >= 100 ? 0 : cam.stabStrength + 25;
                message("Kekuatan stabilisasi " + cam.stabStrength + "% \u00B7 crop " + Math.round(stabCrop() * 100) + "%");
            }
            else { closeOverlay(); partDialog(); return; }
        } else {
            if (i == 0) { pickTheme(); return; }
            else if (i == 8) { closeOverlay(); bukaKustom(0); return; }
            else if (i == 9) { closeOverlay(); bukaKustom(0); return; }
            else if (i == 10) capacityOn = !capacityOn;
            else if (i == 11) askInsert = !askInsert;
            else if (i == 12) { openZoo(); return; }
            else if (i == 13) { closeOverlay(); bukaKustom(6); return; }
            else if (i == 14) { openGear(GearPanel.CAPTURE); return; }
            else if (i == 15) { openGear(GearPanel.BATT); return; }
            else if (i == 16) gear.flag("wajibTape", !gear.needSetup());
            else if (i == 17) gear.flag("wajibAks", !gear.needGear());
            else if (i == 32) {
                int lv = (Haptic.level(this) + 1) % Haptic.NAMES.length;
                Haptic.setLevel(this, lv);
                message("Haptic tombol " + Haptic.NAMES[lv]);
                Haptic.preview(this);
            }
            else if (i >= 18 && i <= 31) { openFitur(i); return; }
            else if (i == 1) lcdMode = 1 - lcdMode;
            else if (i == 2) soundOn = !soundOn;
            else if (i == 3) volumeZoom = !volumeZoom;
            else if (i == 4) {
                closeOverlay();
                try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 2); }
                catch (Exception e) { message("Aplikasi galeri tidak ditemukan"); }
                return;
            } else if (i == 5) { cameraInfo(); return; }
            else if (i == 6) {
                closeOverlay();
                if (rollShots.isEmpty()) message("Roll masih kosong");
                else developRoll();
                return;
            } else {
                Haptic.dialog(new AlertDialog.Builder(this).setTitle("✦ Mora Digcam ✦")
                        .setMessage("Versi 5.3\n" + Preset.ALL.length + " kamera & roll film\n\n— Dibuat oleh Mora —")
                        .setPositiveButton("OK", null).show());
                return;
            }
        }
        refresh();
        updateMenu();
    }

    private String recDiag() {
        int[] s = VideoSpec.size(videoRes, RATIOS[ratio]);
        float dur = recorder != null ? Math.max(.1f, (SystemClock.elapsedRealtime() - lcd.recStart) / 1000f)
                : lastDur > 0 ? lastDur : gl != null && gl.recDurMs > 0 ? gl.recDurMs / 1000f : 0;
        long enc = gl == null ? 0 : gl.recFrames, drop = gl == null ? 0 : gl.recDropped;
        long total = enc + drop;
        int dropPct = total > 0 ? (int) Math.round(drop * 100f / total) : 0;
        StringBuilder b = new StringBuilder("Diagnostik rekam Mora Digcam tes33");
        b.append("\nPilihan: ").append(VideoSpec.label(videoRes, videoFps)).append(' ')
                .append(lastW > 0 ? lastW : s[0]).append('x').append(lastH > 0 ? lastH : s[1])
                .append(" bitrate ").append((lastBps > 0 ? lastBps : VideoSpec.bitrate(videoRes, videoFps, videoRate)) / 1000000).append(" Mbps");
        if (lastReqW > 0) b.append("\nEncoder nyata: ").append(lastW).append('x').append(lastH)
                .append(" (diminta ").append(lastReqW).append('x').append(lastReqH)
                .append(", langkah adaptif ").append(lastStep).append(')');
        b.append("\nCodec: ").append(lastW > 0 ? lastCodec
                : VideoSpec.useHevc(videoRes, s[0], s[1], VideoSpec.FPS[videoFps]) ? "H.265" : "H.264");
        b.append("\nFilter: satu frame bersama, efek ").append(gl == null ? "-" : gl.effectW + "x" + gl.effectH)
                .append(", sumber kamera efisien, preview sepertiga frame encoder besar");
        b.append("\nDurasi: ").append(String.format(Locale.US, "%.1f", dur)).append(" detik");
        b.append("\nFrame encoder: ").append(enc).append(" drop: ").append(drop)
                .append(" (").append(dropPct).append("%) preview: ").append(gl == null ? 0 : gl.previewFrames)
                .append(" render dilewati: ").append(gl == null ? 0 : gl.recSkipped);
        if (dur > 0) b.append("\nFPS encoder nyata: ").append(String.format(Locale.US, "%.1f", enc / dur));
        b.append("\nStabilisasi: ").append(STAB[cam.stabMode]).append(' ').append(cam.stabStrength)
                .append("% crop ").append(Math.round(stabCrop() * 100)).append("% \u00B7 ").append(cam.stabHal())
                .append(" \u00B7 gyro EIS ").append(cam.stabMode > 0 ? "aktif" : "mati");
        Preset ap = Preset.ALL[presetIdx];
        if (ap.shape >= 9 && ap.shape <= 12) b.append("\nAction/gimbal/drone: ").append(ap.brand).append(' ').append(ap.name)
                .append(" · ").append(ap.spec).append(" · faktor stabilisasi preset ")
                .append(String.format(Locale.US, "%.2f", presetStabFactor()))
                .append(" · OSD action · baterai/microSD/mount di Rakit");
        b.append("\nFoto: ").append(sizeDetail()).append(" \u00B7 ").append(cam.hiShort());
        b.append("\nFilter pass: ").append(gl == null ? 1 : gl.filterPasses)
                .append(" preset ").append(Preset.ALL[presetIdx].name)
                .append(" zoom x").append(String.format(Locale.US, "%.2f", zoomVisual))
                .append(" (HAL x").append(String.format(Locale.US, "%.2f", cam.zoom)).append(')');
        b.append("\nAdaptif filter: level ").append(gl == null ? 0 : gl.adaptLevel).append("/3 frame render ")
                .append(String.format(Locale.US, "%.1f", gl == null ? 0 : gl.frameMs)).append("ms efek ")
                .append(gl == null ? "-" : gl.effectW + "x" + gl.effectH)
                .append(gl != null && gl.adaptLevel > 0 ? " (resolusi efek diturunkan otomatis supaya mulus, foto/master tetap penuh)" : " (penuh)");
        b.append("\nVHS/HP Lawas: preset ").append(Preset.ALL[presetIdx].name)
                .append(" jalur ").append(gl == null ? "-" : gl.legacyLabel)
                .append(" frame render ").append(String.format(Locale.US, "%.1f", gl == null ? 0 : gl.frameMs))
                .append("ms adaptif level ").append(gl == null ? 0 : gl.adaptLevel).append("/3 efek ")
                .append(gl == null ? "-" : gl.effectW + "x" + gl.effectH)
                .append(gl != null && gl.legacy ? " (cap era lofi, foto/master tetap penuh)" : "");
        b.append("\nFilter tes26: ").append(gl == null ? "-" : gl.heavyLabel)
                .append(" lite preview/rekam, foto/master penuh, Hi8 dipertahankan");
        Preset rp = Preset.ALL[presetIdx];
        b.append("\nFilter realistis tes31: ").append(rp.name).append(" · ").append(rp.realFamily)
                .append(" · ").append(rp.realNote)
                .append(" · kontras ").append(String.format(Locale.US, "%.2f", rp.v[0]))
                .append(" saturasi ").append(String.format(Locale.US, "%.2f", rp.v[1]))
                .append(" grain ").append(String.format(Locale.US, "%.2f", rp.v[6]))
                .append(" scan ").append(String.format(Locale.US, "%.2f", rp.v[12]))
                .append(" tape ").append(String.format(Locale.US, "%.2f", rp.e[14]))
                .append(" chroma ").append(String.format(Locale.US, "%.2f", rp.e[8]))
                .append(" pixel ").append(rp.e[16] > 0 ? String.valueOf((int) rp.e[16]) : "penuh")
                .append(" · Intensity ").append(Math.round(STRENGTHS[strengthIdx] * 100)).append("% master bersih");
        b.append("\nHaptic tes31: ").append(Haptic.diagnostic(this));
        b.append("\nThermal status: ").append(heat()).append(" (0 dingin, 3 berat)");
        b.append("\nUI frame: ").append(frameStat());
        if (total >= 30 && dropPct > 10) b.append("\nSaran: drop tinggi, langkah encoder adaptif dinaikkan otomatis untuk rekaman berikutnya; rekam ulang 30 detik");
        else if (total >= 30) b.append("\nSaran: drop rendah, kombinasi ini layak dipakai");
        return b.toString();
    }

    /** Semua fitur Lab langsung dari SETUP, tanpa hub tes. */
    private void openFitur(int i) {
        closeOverlay();
        if (i == 28) { startActivity(new Intent(this, RakitGame.class)); return; }
        if (i == 29) { bukaKustom(0); return; }
        if (i == 30) {
            Haptic.dialog(new AlertDialog.Builder(this).setTitle("Performa frame (target 120fps)")
                .setMessage(frameStat() + "\nFrame terukur: " + frameN
                    + "\nTarget p95 <= 8,3ms. Angka ini dari HP ini, bukan klaim."
                    + "\n\n" + recDiag())
                .setPositiveButton("OK", null)
                .setNeutralButton("Salin diagnostik", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Mora Digcam", recDiag()));
                        message("Diagnostik disalin");
                    }
                })
                .setNegativeButton("Reset ukur", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { frameN = 0; frameHead = 0; }
                }).show());
            return;
        }
        String[] scr = {"lab", "editor", "timelapse", "lut", "dual", "qr", "stiker",
            "field", "powerplay", "baterai", null, null, null, "crash"};
        Intent in = new Intent(this, TestHub.class);
        in.putExtra("screen", scr[i - 18]);
        startActivity(in);
    }

    private void updateMenu() {
        if (lcd.items == null || menuKind != 1) return;
        lcd.items = rows(menuTab);
        lcd.invalidate();
    }

    private void pickDate() {
        final Calendar c = Calendar.getInstance();
        if (capDate != 0) c.setTimeInMillis(capDate);
        Haptic.dialog(new AlertDialog.Builder(this).setTitle("Tanggal cap")
                .setItems(new String[]{"Hari ini", "Pilih tanggal...", "Hari ini, tahun 1998"}, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) setDate(0);
                        else if (which == 2) {
                            Calendar old = Calendar.getInstance();
                            old.set(Calendar.YEAR, 1998);
                            setDate(old.getTimeInMillis());
                        } else Haptic.dialog(new DatePickerDialog(MainActivity.this, new DatePickerDialog.OnDateSetListener() {
                            public void onDateSet(DatePicker v, int y, int m, int d) {
                                Calendar picked = Calendar.getInstance();
                                picked.set(y, m, d);
                                setDate(picked.getTimeInMillis());
                            }
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))).show();
                    }
                }).show());
    }

    private void setDate(long t) {
        capDate = t;
        refresh();
        updateMenu();
    }

    /** Satu pintu KUSTOMISASI: tab 0 Tema, 1 Bodi, 2 Panel, 3 Mur, 4 Stiker, 5 Label, 6 Icon. */
    /** Splash kaset 1,8 detik, ketuk untuk skip; hanya cold start. */
    private void showSplash() {
        final TextView sp = text("\u25A0 KASET MASUK\n\nMORA DIGCAM\n\u25CF REC", 30, 0xFFFFC93C);
        sp.setTypeface(Typeface.DEFAULT_BOLD);
        sp.setGravity(Gravity.CENTER);
        sp.setBackgroundColor(0xFF17121F);
        stage.addView(sp, new FrameLayout.LayoutParams(-1, -1));
        sp.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            stage.removeView(sp);
        }});
        ui.postDelayed(new Runnable() { public void run() {
            if (sp.getParent() != null) stage.removeView(sp);
        }}, 1800);
    }

    private void bukaKustom(int tab) {
        Intent i = new Intent(this, KustomBodi.class);
        i.putExtra("tab", tab);
        startActivity(i);
    }

    private void pickTheme() {
        if (recorder != null) return;
        closeOverlay();
        closeThemes();
        bukaKustom(0);
        if (true) return;
        themePick = new ThemePick(this, bodyIdx, new ThemePick.Pick() {
            public void pick(int i) {
                closeThemes();
                bodyIdx = i;
                wear();
                applyBody();
                repaint(root);
                refresh();
                save();
            }
            public void close() { closeThemes(); }
        });
        stage.addView(themePick, new FrameLayout.LayoutParams(-1, -1));
    }

    private void pickTitle() {
        final EditText e = new EditText(this);
        e.setText(title);
        e.setSingleLine(true);
        e.setHint("misal: LIBURAN BALI");
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(20)});
        Haptic.dialog(new AlertDialog.Builder(this).setTitle("Judul di layar").setView(e)
                .setPositiveButton("Simpan", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        title = e.getText().toString().trim();
                        refresh();
                        updateMenu();
                    }
                }).setNegativeButton("Batal", null).show());
    }

    private void cameraInfo() {
        final StringBuilder s = new StringBuilder(Build.MODEL + " · Android " + Build.VERSION.RELEASE + "\n\n");
        for (Cam.Lens l : cam.lenses) s.append("• ").append(l.describe()).append('\n');
        float biggest = 0;
        for (Cam.Lens l : cam.lenses) biggest = Math.max(biggest, l.biggest);
        s.append(String.format(Locale.US, "\nFoto terbesar yang dibuka HAL: %.1f MP", biggest));
        s.append(cam.diag());
        s.append("\nZoom minimum: x").append(String.format(Locale.US, "%.2f", cam.minZoom()));
        if (cam.find(Cam.WIDE) == null && cam.minZoom() >= .95f)
            s.append("\n\nUltra wide tidak terlihat oleh aplikasi. Kirim screenshot atau salin info ini untuk dicek.");
        Haptic.dialog(new AlertDialog.Builder(this).setTitle("Info kamera HP").setMessage(s)
                .setPositiveButton("OK", null)
                .setNeutralButton("Salin", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        ClipboardManager c = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        c.setPrimaryClip(ClipData.newPlainText("Mora Digcam", s));
                        toast("Info disalin");
                    }
                }).show());
    }

    // ------------------------------------------------------------------ mode putar

    private void closeOverlay() {
        boolean was = lcd.items != null || playIdx >= 0;
        lcd.items = null;
        lcd.tabs = null;
        lcd.playing = false;
        lcd.video = false;
        playIdx = -1;
        playToken++;
        ui.removeCallbacks(endReview);
        review.setVisibility(View.GONE);
        review.setImageDrawable(null);
        if (was) fitView();
        syncKustomOverlay();
        lcd.invalidate();
    }

    /** Daftar foto dan video buatan aplikasi ini (tanpa izin penyimpanan). */
    private void load() {
        roll.clear();
        query(MediaStore.Images.Media.getContentUri("external_primary"), false);
        query(MediaStore.Video.Media.getContentUri("external_primary"), true);
        Collections.sort(roll, new Comparator<Media>() {
            public int compare(Media a, Media b) { return a.date < b.date ? 1 : a.date > b.date ? -1 : 0; }
        });
    }

    private void query(Uri base, boolean video) {
        try {
            Cursor c = getContentResolver().query(base, new String[]{"_id", "date_added"},
                    "relative_path LIKE ?", new String[]{"DCIM/Mora Digcam%"}, "_id DESC");
            while (c.moveToNext()) roll.add(new Media(ContentUris.withAppendedId(base, c.getLong(0)), video, c.getLong(1)));
            c.close();
        } catch (Exception e) { android.util.Log.e("digcam", "roll", e); }
    }

    private void play() {
        if (recorder != null || busy) return;
        if (playIdx >= 0) { closeOverlay(); return; }
        shutterCancel();
        closeOverlay();
        load();
        if (roll.isEmpty()) message("Belum ada foto");
        else show(0);
    }

    private void show(int i) {
        if (roll.isEmpty()) { closeOverlay(); return; }
        playIdx = (i % roll.size() + roll.size()) % roll.size();
        final Media m = roll.get(playIdx);
        lcd.playing = true;
        lcd.video = m.video;
        lcd.playText = (playIdx + 1) + " / " + roll.size();
        lcd.message = "";
        lcd.faces = new float[0][];
        ui.removeCallbacks(endReview);
        review.setVisibility(View.VISIBLE);
        fitView();
        lcd.invalidate();
        final int t = ++playToken;
        IO.execute(new Runnable() { public void run() {
            Bitmap b = null;
            try {
                if (m.video) {
                    MediaMetadataRetriever r = new MediaMetadataRetriever();
                    try {
                        r.setDataSource(MainActivity.this, m.uri);
                        b = r.getFrameAtTime(0);
                    } finally { r.release(); }
                } else b = ImageDecoder.load(getContentResolver(), m.uri, 1440);
            }
            catch (Exception e) { android.util.Log.e("digcam", "play", e); }
            catch (OutOfMemoryError e) { android.util.Log.e("digcam", "play", e); }
            final Bitmap bmp = b;
            ui.post(new Runnable() { public void run() {
                if (t != playToken) return;
                review.setImageBitmap(bmp);
                if (bmp == null) message("Tidak bisa dibuka");
            }});
        }});
    }

    private void playMenu() {
        menuKind = 3;
        lcd.tabs = null;
        lcd.title = roll.get(playIdx).video ? "VIDEO" : "FOTO";
        lcd.items = new String[][]{{"Bagikan"}, {"Hapus"}, {"Batal"}};
        lcd.cursor = 0;
        lcd.invalidate();
    }

    private void confirmDelete() {
        menuKind = 2;
        lcd.tabs = null;
        lcd.title = "HAPUS FILE INI?";
        lcd.items = new String[][]{{"Batal"}, {"Hapus"}};
        lcd.cursor = 0;
        lcd.invalidate();
    }

    private void delete() {
        try {
            Uri u = roll.get(playIdx).uri;
            getContentResolver().delete(u, null, null);
            roll.remove(playIdx);
            rollShots.remove(u);
        } catch (Exception e) {
            android.util.Log.e("digcam", "delete", e);
            show(playIdx);
            message("Tidak bisa dihapus");
            return;
        }
        if (roll.isEmpty()) { closeOverlay(); message("Semua terhapus"); }
        else show(playIdx);
        info();
    }

    private void view() {
        Media m = roll.get(playIdx);
        try {
            startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(m.uri, m.video ? "video/mp4" : "image/jpeg")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
        } catch (Exception e) { message("Aplikasi pemutar tidak ditemukan"); }
    }

    private void share() {
        Media m = roll.get(playIdx);
        try {
            Intent i = new Intent(Intent.ACTION_SEND).setType(m.video ? "video/mp4" : "image/jpeg")
                    .putExtra(Intent.EXTRA_STREAM, m.uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.setClipData(ClipData.newRawUri("", m.uri));
            startActivity(Intent.createChooser(i, "Bagikan"));
        } catch (Exception e) { message("Tidak bisa dibagikan"); }
    }

    // ------------------------------------------------------------------ memotret

    /** Setengah tekan: kunci fokus. */
    private void shutterDown() {
        closeRack();
        pressing = false;
        if (recorder != null) { pressing = true; return; }
        if (!inserted) { openRack(); return; }
        if (mediaView.moving()) return;
        if (!fits(mode)) { mismatch(); return; }
        gear.use(Preset.ALL[presetIdx]);
        String why = gear.block(mode == VIDEO);
        if (why != null) {
            Haptic.error(this);
            message(why);
            toast(why);
            if (mode == VIDEO && gear.blackout() == null && !gear.noSignal() && Gear.needsCard(gear.rig)) openGear(GearPanel.CARD);
            return;
        }
        if (left(presetIdx) == 0) { emptyDialog(); return; }
        if (boothOn && busy) { cancelBooth(); message("Booth dibatalkan"); return; }
        if (gl == null || st == null || busy) return;
        closeOverlay();
        pressing = true;
        if (mode == VIDEO) return;
        focusReady = false;
        wantShoot = false;
        later.removeCallbacks(startBurst);
        if (burstOn && mode == PHOTO) later.postDelayed(startBurst, 500);
        ui.removeCallbacks(clearFocus);
        if (SystemClock.elapsedRealtime() > lcd.tapUntil) lcd.tapX = -1;
        lcd.focus = Lcd.SEARCH;
        lcd.message = "";
        lcd.invalidate();
        final int t = ++focusToken;
        cam.lockFocus(new Cam.Focus() { public void done(boolean ok) {
            if (t != focusToken) return;
            focusReady = true;
            lcd.focus = ok ? Lcd.LOCKED : Lcd.FAILED;
            lcd.invalidate();
            if (ok) play(MediaActionSound.FOCUS_COMPLETE);
            if (wantShoot) shoot();
        }});
    }

    /** Lepas: jepret. */
    private void shutterUp() {
        later.removeCallbacks(startBurst);
        if (bursting) { pressing = false; endBurst(); return; }
        if (!pressing) return;
        pressing = false;
        if (recorder != null) { stopVideo(); return; }
        if (busy || gl == null || st == null) return;
        if (mode == VIDEO || focusReady) shoot();
        else wantShoot = true;
    }

    private void shutterCancel() {
        later.removeCallbacks(startBurst);
        if (bursting) endBurst();
        pressing = false;
        wantShoot = false;
        focusToken++;
        if (lcd.focus != 0 && !busy) {
            lcd.focus = 0;
            cam.unlockFocus();
            lcd.invalidate();
        }
    }

    /** Shutter ditahan: ambil foto terus, diolah setelah dilepas. */
    private final Runnable startBurst = new Runnable() { public void run() {
        if (!pressing || busy || mode != PHOTO || gl == null || st == null) return;
        if (sizeIdx == 5) { message("108MP satu jepret, beruntun mati"); return; }
        bursting = busy = true;
        focusToken++;
        burst.clear();
        burstMirror = cam.front && mirrorSelfie;
        burstRot = (cam.sensor + (cam.front ? 360 - device : device)) % 360;
        float out = Preset.ALL[presetIdx].outAspect();
        burstAspect = out != 0 ? out : device % 180 == 0 ? RATIOS[ratio] : 1f / RATIOS[ratio];
        lcd.focus = 0;
        lcd.faces = new float[0][];
        burstShot();
    }};

    private void burstShot() {
        final int token = ++shotToken;
        final Runnable stuck = new Runnable() { public void run() {
            if (token != shotToken) return;
            shotToken++;
            pressing = false;
            endBurst();
        }};
        later.postDelayed(stuck, 5000);
        boolean ok = cam.take(new Cam.Shot() {
            public void jpeg(byte[] d) {
                consume(presetIdx, 1);
                gear.shot();
                if (left(presetIdx) == 0 || gear.block(false) != null) pressing = false;
                later.removeCallbacks(stuck);
                if (token != shotToken || !bursting) return;
                burst.add(d);
                play(MediaActionSound.SHUTTER_CLICK);
                lcd.message = "Beruntun " + burst.size();
                lcd.invalidate();
                if (pressing && burst.size() < BURST_MAX) burstShot();
                else endBurst();
            }
        });
        if (!ok) { later.removeCallbacks(stuck); endBurst(); }
    }

    private void endBurst() {
        if (!bursting) return;
        bursting = false;
        pressing = false;
        shotToken++;
        cam.unlockFocus();
        burstNo = 0;
        burstTotal = burst.size();
        nextBurst();
    }

    /** Olah hasil beruntun satu per satu supaya memori tidak penuh. */
    private void nextBurst() {
        if (burst.isEmpty() || gl == null) {
            burst.clear();
            busy = false;
            lcd.message = "";
            info();
            if (burstNo > 0) message(burstNo + " foto tersimpan");
            if (ROLLS[rollIdx] > 0 && rollShots.size() >= ROLLS[rollIdx]) developRoll();
            return;
        }
        lcd.message = "Menyimpan " + (burstNo + 1) + "/" + burstTotal;
        lcd.invalidate();
        final byte[] jpeg = burst.remove(0);
        final Renderer r = gl;
        final Job j = job(PHOTO, false);
        j.burst = true;
        final int rot = burstRot, side = SIDES[sizeIdx];
        final boolean mirror = burstMirror;
        final float aspect = burstAspect;
        final boolean clean = cleanCopy;
        IO.execute(new Runnable() { public void run() {
            try {
                if (clean) Photo.saveRaw(MainActivity.this, jpeg); render(r, Photo.decode(jpeg, rot, mirror, aspect, side), j); }
            catch (OutOfMemoryError e) { failLater(e); }
            catch (RuntimeException e) { failLater(e); }
        }});
    }

    private void shoot() {
        finishZoom();
        wantShoot = false;
        busy = true;
        lcd.message = "";
        lcd.faces = new float[0][];
        if (mode == BOOTH) {
            boothOn = true;
            boothId++;
            booth.clear();
            info();
            countdown(Math.max(timer, 3));
        } else countdown(timer);
    }

    private void cancelBooth() {
        if (!boothOn) return;
        boothOn = false;
        boothId++;
        shotToken++;
        booth.clear();
        later.removeCallbacksAndMessages(null);
        endFlash();
        cam.unlockFocus();
        setLed(flashMode > 0);
        busy = false;
        lcd.count = "";
        lcd.focus = 0;
        lcd.message = "";
        endReview.run();
        info();
    }

    private void countdown(final int n) {
        if (n > 0) {
            lcd.count = String.valueOf(n);
            lcd.invalidate();
            if (tone != null && soundOn) tone.startTone(ToneGenerator.TONE_PROP_BEEP, 90);
            setLed(true);
            later.postDelayed(new Runnable() { public void run() { setLed(false); } }, 250);
            later.postDelayed(new Runnable() { public void run() { countdown(n - 1); } }, 1000);
            return;
        }
        lcd.count = "";
        lcd.invalidate();
        setLed(flashMode > 0);
        if (mode == VIDEO) { busy = false; lcd.focus = 0; startVideo(); return; }
        final boolean fired = flashMode == 2 || (flashMode == 1 && cam.isDark());
        Runnable go = new Runnable() { public void run() { capture(fired); } };
        if (fired && cam.front) { screenFlash(true); later.postDelayed(go, 450); }
        else if (fired) { cam.torch = true; cam.update(); later.postDelayed(go, 700); }
        else go.run();
    }

    private void screenFlash(boolean on) {
        white.setVisibility(on ? View.VISIBLE : View.GONE);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = on ? 1f : -1f;
        getWindow().setAttributes(lp);
    }

    private void endFlash() {
        if (cam.torch && flashMode != 3) { cam.torch = false; cam.update(); }
        if (white.getVisibility() == View.VISIBLE) screenFlash(false);
    }

    private void capture(final boolean fired) {
        final boolean front = cam.front;
        final int rot = (cam.sensor + (front ? 360 - device : device)) % 360;
        // saat HP miring, rasio ikut diputar
        float out = Preset.ALL[presetIdx].outAspect();
        final float aspect = out != 0 ? out : device % 180 == 0 ? RATIOS[ratio] : 1f / RATIOS[ratio];
        if (gl != null) gl.noGear = false;
        cam.jpegOrientation = rot;
        final int token = ++shotToken;
        final Runnable timeout = new Runnable() { public void run() { shotToken++; fail("Gagal memotret"); } };
        later.postDelayed(timeout, (sizeIdx == 5 && cam.hiAvailable() ? 30000 : 6000) + (cam.pro ? cam.proNs / 1_000_000L * 3 : 0));
        boolean ok = cam.take(new Cam.Shot() {
            public void jpeg(byte[] d) {
                later.removeCallbacks(timeout);
                if (token != shotToken) return;
                endFlash();
                cam.unlockFocus();
                play(MediaActionSound.SHUTTER_CLICK);
                lcd.focus = 0;
                lcd.tapX = -1;
                lcd.message = "Menyimpan...";
                // layar berkedip hitam seperti rana
                review.setImageDrawable(null);
                review.setVisibility(View.VISIBLE);
                lcd.invalidate();
                consume(presetIdx, 1);
                gear.shot();
                if (gl == null) fail("Gagal memotret");
                else develop(d, rot, front && mirrorSelfie, aspect, fired);
            }
        });
        if (!ok) { later.removeCallbacks(timeout); timeout.run(); }
    }

    /** Semua pengaturan satu jepretan, supaya aman diolah di latar belakang. */
    private static final class Job {
        Preset preset;
        int mode, frame, booth, style;
        boolean stamp, fired, edit, burst, hi, hiReal;
        String caption, title;
        Date date;
        Bitmap zoo;
    }

    private Job job(int m, boolean fired) {
        Job j = new Job();
        j.preset = look();
        j.mode = m;
        j.frame = frameType;
        j.booth = boothId;
        j.style = osd();
        j.stamp = (lofi() ? recOsd : date) && !dipStill();
        j.fired = fired;
        j.hi = sizeIdx == 5 && m == PHOTO;
        j.hiReal = j.hi && cam.hiAvailable();
        j.caption = caption(j.preset);
        j.title = title;
        j.date = stampDate();
        if (zoo.on && zoo.record && zoo.animal >= 0) {
            j.zoo = zoo.frame(SystemClock.elapsedRealtime(), frameAspect(), nightLook()).copy(Bitmap.Config.ARGB_8888, false);
            caught(zoo.animal);
        }
        return j;
    }

    private void develop(final byte[] jpeg, final int rot, final boolean mirror, final float aspect, final boolean fired) {
        final Renderer r = gl;
        final Job j = job(mode, fired);
        final int side = j.mode == BOOTH ? 1600 : SIDES[sizeIdx];
        final boolean clean = cleanCopy || j.hi;
        IO.execute(new Runnable() { public void run() {
            try {
                if (clean) Photo.saveRaw(MainActivity.this, jpeg, j.hiReal ? "_108MP_BERSIH.jpg" : "_BERSIH.jpg");
                Bitmap raw = Photo.decode(jpeg, rot, mirror, aspect, side);
                if (j.mode == DOUBLE) {
                    Bitmap one = first;
                    if (one == null) { first = raw; waitSecond(); return; }
                    first = null;
                    raw = Photo.blend(sameShape(one, raw), raw);
                }
                render(r, raw, j);
            } catch (OutOfMemoryError e) { failLater(e); }
            catch (RuntimeException e) { failLater(e); }
        }});
    }

    private void render(Renderer r, Bitmap raw, final Job j) {
        float shape = j.preset.outAspect();
        if (shape != 0) raw = Photo.fit(raw, shape, Math.max(raw.getWidth(), raw.getHeight()));
        Bitmap stamp = j.stamp ? Photo.stamp((float) raw.getWidth() / raw.getHeight(), j.style, -1, j.date, j.title) : null;
        boolean ok = r.process(raw, stamp, j.zoo, j.preset, j.fired, new Renderer.Done() {
            public void done(final Bitmap out) {
                IO.execute(new Runnable() { public void run() { store(out, j); } });
            }
        });
        if (!ok) failLater(null);
    }

    /** Thread latar: gabung half-frame, beri bingkai, simpan. */
    private void store(Bitmap done, final Job j) {
        try {
            if (done == null) { failLater(null); return; }
            Bitmap out = done;
            if (j.mode == BOOTH) {
                final Bitmap small = Photo.fit(done, 0, 1200);
                ui.post(new Runnable() { public void run() { boothShot(small, j); } });
                return;
            }
            if (j.mode == HALF) {
                Bitmap one = first;
                if (one == null) { first = done; waitSecond(); return; }
                first = null;
                out = Photo.pair(one, sameShape(done, one));
            }
            if (j.burst) {
                final Uri u = Photo.save(this, Photo.frame(out, j.frame, j.caption));
                ui.post(new Runnable() { public void run() {
                    if (u != null) {
                        burstNo++;
                        roll.add(0, new Media(u, false, System.currentTimeMillis() / 1000));
                        if (ROLLS[rollIdx] > 0) rollShots.add(u);
                        save();
                    }
                    nextBurst();
                }});
                return;
            }
            saved(Photo.frame(out, j.frame, j.caption), !j.edit, j);
        } catch (OutOfMemoryError e) { failLater(e); }
        catch (RuntimeException e) { failLater(e); }
    }

    /** Thread latar: simpan lalu tampilkan sebentar di layar. */
    private void saved(Bitmap out, final boolean counts, final Job j) {
        // upscale jujur: hasil filter diperbesar 1,5x, bukan 108MP asli
        if (j != null && j.hi && !j.hiReal) {
            try {
                int side = Math.min(6000, Math.max(out.getWidth(), out.getHeight()) * 3 / 2);
                out = Photo.fit(out, 0, side);
                float k = (float) side / Math.max(out.getWidth(), out.getHeight());
                if (k > 1) out = Bitmap.createScaledBitmap(out,
                        Math.round(out.getWidth() * k), Math.round(out.getHeight() * k), true);
            } catch (OutOfMemoryError e) { /* simpan ukuran asal */ }
        }
        final Uri u = Photo.save(this, out);
        final Bitmap small = Photo.fit(out, 0, 1280);
        ui.post(new Runnable() { public void run() {
            busy = false;
            lcd.message = "";
            if (u != null && counts && !seedLock && Preset.ALL[presetIdx].lofi == 17) useSeed((int) (Math.random() * 10000));
            if (u != null) {
                roll.add(0, new Media(u, false, System.currentTimeMillis() / 1000));
                if (counts && ROLLS[rollIdx] > 0) {
                    rollShots.add(u);
                    save();
                    if (rollShots.size() >= ROLLS[rollIdx]) developRoll();
                }
            }
            if (resumed && playIdx < 0 && lcd.items == null) preview(small, counts ? 1300 : 2600);
            info();
            if (u == null) message("Gagal menyimpan");
            else if (counts && j != null && j.hi) message(j.hiReal
                    ? "Master 108MP bersih + hasil filter tersimpan"
                    : "Upscale tersimpan, bukan 108MP asli");
        }});
    }

    /** Satu jepretan booth selesai; setelah empat, jadikan strip. */
    private void boothShot(Bitmap b, final Job j) {
        if (!boothOn || j.booth != boothId) return;
        booth.add(b);
        lcd.message = "";
        if (booth.size() < 4) {
            preview(b, 1100);
            info();
            message("Foto " + booth.size() + " dari 4, siap-siap...");
            countdown(3);
            return;
        }
        boothOn = false;
        final ArrayList<Bitmap> shots = new ArrayList<Bitmap>(booth);
        booth.clear();
        message("Menyusun strip...");
        IO.execute(new Runnable() { public void run() {
            try { saved(Photo.booth(shots, j.date), true, null); }
            catch (OutOfMemoryError e) { failLater(e); }
            catch (RuntimeException e) { failLater(e); }
        }});
    }

    /** Roll film habis: buat lembar kontak seperti hasil cuci cetak. */
    private void developRoll() {
        final ArrayList<Uri> shots = new ArrayList<Uri>(rollShots);
        rollShots.clear();
        save();
        info();
        busy = true;
        message("Mencuci roll film...");
        final String head = "ROLL " + shots.size() + "  " + Preset.ALL[presetIdx].name;
        final Date when = stampDate();
        IO.execute(new Runnable() { public void run() {
            try {
                ArrayList<Bitmap> thumbs = new ArrayList<Bitmap>();
                for (Uri u : shots) {
                    try { thumbs.add(ImageDecoder.load(getContentResolver(), u, 360)); }
                    catch (Exception e) { android.util.Log.w("digcam", "roll: foto hilang", e); }
                }
                if (thumbs.isEmpty()) { failLater(null); return; }
                saved(Photo.contactSheet(thumbs, head, when), false, null);
            } catch (OutOfMemoryError e) { failLater(e); }
            catch (RuntimeException e) { failLater(e); }
        }});
    }

    /** Crop foto a supaya bentuknya sama dengan b (HP bisa diputar di antara dua jepretan). */
    private static Bitmap sameShape(Bitmap a, Bitmap b) {
        return Photo.fit(a, (float) b.getWidth() / b.getHeight(), Math.max(a.getWidth(), a.getHeight()));
    }

    private void waitSecond() {
        ui.post(new Runnable() { public void run() {
            busy = false;
            lcd.message = "";
            endReview.run();
            info();
        }});
    }

    private void failLater(Throwable e) {
        if (e != null) android.util.Log.e("digcam", "photo", e);
        ui.post(new Runnable() { public void run() { fail("Gagal memproses foto"); } });
    }

    private void fail(String s) {
        burst.clear();
        bursting = false;
        cancelBooth();
        busy = false;
        endFlash();
        cam.unlockFocus();
        lcd.focus = 0;
        endReview.run();
        message(s);
    }

    private final Runnable endReview = new Runnable() { public void run() {
        if (playIdx < 0) {
            review.setVisibility(View.GONE);
            review.setImageDrawable(null);
        }
    }};

    /** Tampilkan hasil sebentar di LCD, seperti kamera saku. */
    private void preview(Bitmap b, int ms) {
        review.setImageBitmap(b);
        review.setVisibility(View.VISIBLE);
        ui.removeCallbacks(endReview);
        ui.postDelayed(endReview, ms);
    }

    // ------------------------------------------------------------------ video

    private void startVideo() {
        if (gl == null) return;
        boolean analog = lofi();
        int res = analog ? 0 : videoRes, fps = VideoSpec.FPS[videoFps];
        String bad = VideoSpec.why(res, videoFps, RATIOS[ratio], videoCam());
        if (bad != null) { toast(bad + ". Ganti di SETUP \u2192 Kualitas video"); return; }
        int[] out = VideoSpec.size(res, RATIOS[ratio]);
        int reqW = out[0], reqH = out[1];
        int[] enc = analog ? out : VideoSpec.encSize(res, RATIOS[ratio], encStep);
        int w = enc[0], h = enc[1];
        int bps = analog ? 2_200_000 : VideoSpec.bitrateFor(res, videoFps, videoRate, w, h, reqW, reqH);
        if (minutesLeft() < 1) message("Penyimpanan hampir penuh");
        if (analog) {
            int[] size = Renderer.lofiSize(Preset.ALL[presetIdx], RATIOS[ratio]);
            w = size[0];
            h = size[1];
            // tiap rekaman dapat pola baru, kecuali seed dikunci
            if (!seedLock) seedNo = (int) (Math.random() * 10000);
            gl.setSeed(seedNo);
            gl.newTake();
        }
        ui.removeCallbacks(audioTick);
        stopMeter();
        cam.recordFast = res >= 2;
        if (res >= 2 && gear != null) {
            gear.use(Preset.ALL[presetIdx]);
            if (gear.rig.v[Gear.Rig.ASSIST] != 0) {
                savedAssist = gear.rig.v[Gear.Rig.ASSIST];
                gear.rig.v[Gear.Rig.ASSIST] = 0;
                gearApply();
                message("Assist Pro jeda selama rekam 1080p/4K, filter tetap aktif");
            }
        }
        boolean audio = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        try {
            videoUri = getContentResolver().insert(MediaStore.Video.Media.getContentUri("external_primary"),
                    Photo.values(".mp4", "video/mp4", "DCIM"));
            videoFd = getContentResolver().openFileDescriptor(videoUri, "rw");
            recorder = new MediaRecorder();
            // dengan desis: suara direkam terpisah lalu digabung setelah selesai
            if (gear.muted()) audio = false;
            float[] dsp = gear.audioFx();
            boolean mix = audio && (analog && hiss || dsp != null);
            if (mix) audio = false;
            if (audio) recorder.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setVideoEncoder(VideoSpec.useHevc(res, w, h, fps) ? 5 /* HEVC, API 24 */
                    : MediaRecorder.VideoEncoder.H264);
            recorder.setVideoSize(w, h);
            recorder.setVideoFrameRate(fps);
            recorder.setVideoEncodingBitRate(bps);
            if (audio) {
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                // kamera kaset: suara dibuat mendam seperti pita lama
                Preset p = Preset.ALL[presetIdx];
                boolean lofi = p.cat == Preset.TAPE || p.cat == Preset.REKAM;
                recorder.setAudioChannels(lofi || gear.mono() ? 1 : 2);
                recorder.setAudioEncodingBitRate(lofi ? 32000 : 192000);
                recorder.setAudioSamplingRate(lofi ? 16000 : 48000);
            }
            recorder.setOutputFile(videoFd.getFileDescriptor());
            // berhenti aman sebelum penyimpanan habis; juga membuka file di atas 4 GB
            long room = new android.os.StatFs(android.os.Environment.getExternalStorageDirectory().getPath()).getAvailableBytes() - 200_000_000L;
            if (room > 0) recorder.setMaxFileSize(room);
            recorder.setOnInfoListener(new MediaRecorder.OnInfoListener() {
                public void onInfo(MediaRecorder r, int what, int extra) {
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_FILESIZE_REACHED && recorder == r) {
                        stopVideo();
                        message("Penyimpanan penuh, rekaman disimpan");
                    }
                }
            });
            recorder.prepare();
            recorder.start();
            if (mix) {
                noise = new Hiss(new java.io.File(getCacheDir(), "suara.pcm"));
                noise.fx = dsp;
                noise.tape = analog && hiss;
                if (!noise.start()) noise = null;
            }
            lastCodec = VideoSpec.useHevc(res, w, h, fps) ? "H.265" : "H.264";
            lastW = w; lastH = h; lastFps = fps; lastReqW = reqW; lastReqH = reqH; lastStep = encStep;
            lastBps = bps;
            lastDur = 0;
            gl.startRecord(recorder.getSurface(), w, h, fps);
            cam.torch = !cam.front && (flashMode >= 2 || (flashMode == 1 && cam.isDark()));
            cam.update();
            lcd.recStart = SystemClock.elapsedRealtime();
            ui.postDelayed(tapeTick, 1000);
            play(MediaActionSound.START_VIDEO_RECORDING);
            refresh();
            if (!analog && (w != reqW || h != reqH))
                message("Rekam Cepat adaptif: file " + w + "x" + h + " supaya " + fps + "fps stabil, filter tetap");
        } catch (Exception e) {
            android.util.Log.e("digcam", "video", e);
            if (noise != null) noise.stop();
            noise = null;
            if (recorder != null) recorder.release();
            recorder = null;
            if (videoUri != null) getContentResolver().delete(videoUri, null, null);
            videoUri = null;
            // pilihan pengguna tidak diganti sendiri
            toast(analog || res == 0 ? "Video gagal dimulai" : VideoSpec.label(res, videoFps) + " ditolak HP ini. Coba "
                    + VideoSpec.label(res - 1, Math.min(videoFps, 2)));
        }
    }

    private void stopVideo() { stopVideo(false); }

    /**
     * Berhenti rekam. emergency=true (layar mati/power, onPause): finalisasi
     * sinkron sebelum kamera/GL dilepas, file MP4 dipublish ke galeri saat itu
     * juga, getar konfirmasi, pesan tersimpan ditampilkan saat dibuka lagi.
     * Idempoten: panggilan kedua tidak melakukan apa-apa.
     */
    private void stopVideo(boolean emergency) {
        final MediaRecorder r = recorder;
        if (r == null) return;
        final Uri u = videoUri;
        final ParcelFileDescriptor fd = videoFd;
        recorder = null;
        videoUri = null;
        videoFd = null;
        lastDur = Math.max(.1f, (SystemClock.elapsedRealtime() - lcd.recStart) / 1000f);
        long encF = gl == null ? 0 : gl.recFrames, dropF = gl == null ? 0 : gl.recDropped;
        if (lastDur >= 8 && encF + dropF >= 100 && dropF * 100 / Math.max(1, encF + dropF) > 10 && encStep < 2) {
            encStep++;
            getSharedPreferences("mora", MODE_PRIVATE).edit().putInt("encStep", encStep).apply();
            if (!emergency) toast("Drop tinggi: encoder diturunkan langkah " + encStep + " untuk rekaman berikutnya");
        }
        cam.recordFast = false;
        if (savedAssist >= 0 && gear != null) {
            gear.use(Preset.ALL[presetIdx]);
            gear.rig.v[Gear.Rig.ASSIST] = savedAssist;
            savedAssist = -1;
            gear.save(); gearApply();
        }
        ui.removeCallbacks(tapeTick);
        if (gear != null && gear.cls != Gear.FREE && gear.needSetup() && Gear.needsCard(gear.rig) && gear.rig.v[Gear.Rig.CARD] >= 0)
            gear.addRecording((int) Math.max(1, (SystemClock.elapsedRealtime() - lcd.recStart) / 1000));
        final Hiss sound = noise;
        noise = null;
        touching = false;
        glitch = 0;
        if (gl != null) gl.glitch = 0;
        endFlash();
        play(MediaActionSound.STOP_VIDEO_RECORDING);
        if (!emergency) refresh();
        if (emergency) {
            // sat set fixie: jangan antre async, proses bisa dibekukan layar mati
            if (gl != null) gl.stopRecordSync();
            finalizeVideo(r, u, fd, sound, true);
        } else if (gl != null) {
            gl.stopRecord(new Runnable() { public void run() { finalizeVideo(r, u, fd, sound, false); } });
        } else {
            finalizeVideo(r, u, fd, sound, false);
        }
    }

    private void finalizeVideo(MediaRecorder r, final Uri u, ParcelFileDescriptor fd,
                               final Hiss sound, boolean emergency) {
        boolean ok = true;
        try { r.stop(); } catch (RuntimeException e) { ok = false; }
        try { r.release(); } catch (Exception ignored) {}
        if (fd != null) { try { fd.close(); } catch (java.io.IOException e) { ok = false; } }
        if (sound != null) sound.stop();
        if (!ok || u == null) {
            if (u != null) getContentResolver().delete(u, null, null);
            if (emergency) getSharedPreferences("mora", MODE_PRIVATE).edit()
                .putString("savedRecMsg", "Rekaman terlalu pendek/gagal difinalisasi, file dibuang").apply();
            return;
        }
        if (sound != null && !emergency) {
            final Runnable done = new Runnable() { public void run() {
                Photo.publish(MainActivity.this, u);
                ui.post(new Runnable() { public void run() {
                    roll.add(0, new Media(u, true, System.currentTimeMillis() / 1000));
                    info();
                    message("Video tersimpan");
                }});
            }};
            ui.post(new Runnable() { public void run() { message("Menggabung suara..."); } });
            IO.execute(new Runnable() { public void run() {
                sound.mux(MainActivity.this, u);
                done.run();
            }});
            return;
        }
        // emergency: hiss tidak digabung (mux lama), video langsung publish utuh
        Photo.publish(MainActivity.this, u);
        String name = "";
        try (Cursor c = getContentResolver().query(u,
                new String[]{MediaStore.Video.Media.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) name = c.getString(0);
        } catch (Exception ignored) {}
        String msg = "Rekaman berhenti dan tersimpan " + String.format(Locale.US, "%.1f", lastDur)
            + " detik: DCIM/Mora Digcam/" + name;
        if (emergency) {
            getSharedPreferences("mora", MODE_PRIVATE).edit().putString("savedRecMsg", msg).commit();
            try {
                Haptic.powerStop(this);
            } catch (Exception ignored) {}
        }
        final String shown = msg;
        ui.post(new Runnable() { public void run() {
            roll.add(0, new Media(u, true, System.currentTimeMillis() / 1000));
            info();
            message(emergency ? shown : "Video tersimpan");
        }});
    }

    // ------------------------------------------------------------------ edit dari galeri

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req != 2 || res != RESULT_OK || data == null) return;
        pendingEdit = data.getData();
        // biasanya thread GL belum ada; diproses setelah siap
        if (gl != null && st != null) { Uri u = pendingEdit; pendingEdit = null; edit(u); }
    }

    private void edit(final Uri u) {
        final Renderer r = gl;
        if (r == null) return;
        busy = true;
        message("Mengolah...");
        r.noGear = true;
        final Job j = job(PHOTO, false);
        j.edit = true;
        IO.execute(new Runnable() { public void run() {
            try { render(r, ImageDecoder.load(getContentResolver(), u, 4000), j); }
            catch (Exception e) { failLater(e); }
            catch (OutOfMemoryError e) { failLater(e); }
        }});
    }
}
