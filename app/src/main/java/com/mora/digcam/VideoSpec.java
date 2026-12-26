package com.mora.digcam;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Resolusi, fps, dan bitrate video, beserta pengecekan dukungan encoder dan kamera. */
final class VideoSpec {
    static final String[] RES = {"480p", "720p", "1080p", "4K"};
    static final int[] SHORT = {480, 720, 1080, 2160};
    static final int[] FPS = {15, 24, 30, 60};
    static final String[] RATE = {"Hemat", "Standar", "Tinggi"};
    private static final float[][] MBPS = {{3, 4, 5, 8}, {6, 8, 10, 16}, {10, 16, 20, 32}, {24, 32, 36, 48}};

    interface Camera {
        /** Ukuran stream kamera yang dipakai untuk sisi panjang ini; null = belum tahu. */
        int[] source(int longSide, int fps);
        /** 2 = HAL punya fps persis, 1 = disaring dari 30, 0 = tidak bisa. */
        int fps(int fps);
    }

    interface Picked { void picked(int res, int fps, int rate); }

    static int[] size(int res, float aspect) {
        int w = SHORT[res], h = Math.round(w / aspect / 2f) * 2;
        if (res == 0 && h > 640) h = 848;
        return new int[]{w, h};
    }

    static int bitrate(int res, int fps, int rate) {
        float k = rate == 0 ? .65f : rate == 2 ? 1.25f : 1f;
        return Math.round(MBPS[res][fps] * k * 1000000f);
    }

    /** Ukuran encoder nyata adaptif. Diagnostik tes19 HP user: encoder
        2160x2880 H.264 hanya 14,1fps (drop 54%) padahal UI p95 8,6ms dan
        thermal 0, jadi bottleneck permukaan encoder 6,2MP, bukan filter/UI.
        Langkah 1 = Rekam Cepat 1440, langkah 2 = 1080 bila masih drop. */
    static int[] encSize(int res, float aspect, int step) {
        int[] s = size(res, aspect);
        if (res < 2 || step <= 0) return s;
        int cap = res == 3 ? (step == 1 ? 1440 : 1080) : (step == 1 ? 900 : 720);
        if (s[0] <= cap) return s;
        return new int[]{cap, Math.round(cap / aspect / 2f) * 2};
    }

    /** Bitrate mengikuti pixel encoder, lantai 55% supaya kualitas per pixel naik. */
    static int bitrateFor(int res, int fps, int rate, int w, int h, int reqW, int reqH) {
        float ratio = reqW > 0 && reqH > 0 ? (float) w * h / ((float) reqW * reqH) : 1f;
        return Math.round(bitrate(res, fps, rate) * Math.max(.55f, Math.min(1f, ratio)));
    }

    static int mbPerMinute(int res, int fps, int rate) { return Math.round(bitrate(res, fps, rate) / 1000000f * 7.5f); }

    static boolean encodes(String mime, int w, int h, int fps) {
        for (MediaCodecInfo info : new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()) {
            String n = info.getName();
            if (!info.isEncoder() || n.startsWith("OMX.google.") || n.startsWith("c2.android.")) continue;
            for (String type : info.getSupportedTypes()) {
                if (!type.equalsIgnoreCase(mime)) continue;
                try {
                    MediaCodecInfo.VideoCapabilities v = info.getCapabilitiesForType(type).getVideoCapabilities();
                    if (sizeOk(v, w, h, fps) || sizeOk(v, h, w, fps)) return true;
                } catch (RuntimeException ignored) {}
            }
        }
        return false;
    }

    private static boolean sizeOk(MediaCodecInfo.VideoCapabilities v, int w, int h, int fps) {
        try { return v.areSizeAndRateSupported(w / 2 * 2, h / 2 * 2, fps); }
        catch (RuntimeException e) { return false; }
    }

    static boolean hevc(int w, int h, int fps) { return encodes("video/hevc", w, h, fps); }

    /** 1080p/4K: H.264 hardware lebih ringan/latensi rendah di sweet2 daripada
        H.265 70 Mbps (diagnostik tes18: 107 frame encoder, 248 drop).
        Bitrate tabel sudah disesuaikan supaya kualitas H.264 tetap tinggi. */
    static boolean useHevc(int res, int w, int h, int fps) {
        if (res >= 2 && encodes("video/avc", w, h, fps)) return false;
        return hevc(w, h, fps);
    }

    /** Alasan kombinasi tidak bisa dipakai; null = bisa. */
    static String why(int res, int fps, float aspect, Camera cam) {
        int[] s = size(res, aspect);
        int f = FPS[fps];
        if (cam.fps(f) == 0) return f + "fps tidak dibuka kamera ini";
        if (f == 60 && cam.source(s[1], f) == null) return "kamera tidak memberi 60fps di ukuran ini";
        if (!hevc(s[0], s[1], f) && !encodes("video/avc", s[0], s[1], f))
            return res == 3 && f > 30 ? "4K maks 30fps di perangkat ini" : "encoder tidak sanggup " + RES[res] + " " + f + "fps";
        return null;
    }

    static String label(int res, int fps) { return RES[res] + " " + FPS[fps] + "fps"; }

    static void dialog(final Context c, final float aspect, final boolean preset480, final Camera cam,
                       final int[] now, final Picked done) {
        final LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = px(c, 14);
        box.setPadding(pad, pad, pad, pad);
        final Runnable[] fill = new Runnable[1];
        fill[0] = new Runnable() { public void run() {
            box.removeAllViews();
            for (int row = 0; row < 3; row++) {
                final int r = row;
                box.addView(text(c, row == 0 ? "RESOLUSI" : row == 1 ? "FPS" : "BITRATE", 12, 0xFFFFB04A));
                LinearLayout line = new LinearLayout(c);
                int count = row == 0 ? RES.length : row == 1 ? FPS.length : RATE.length;
                for (int i = 0; i < count; i++) {
                    final int n = i;
                    // Pilihan pengguna adalah satu-satunya highlight. Preset analog
                    // boleh membatasi file ke 480p, tetapi tidak boleh menyalakan
                    // chip 480p bersamaan dengan pilihan tersimpan (mis. 4K).
                    final String bad = row == 0 ? why(n, now[1], aspect, cam)
                            : row == 1 ? why(now[0], n, aspect, cam) : null;
                    boolean on = now[row] == n;
                    TextView t = text(c, row == 0 ? RES[n] : row == 1 ? String.valueOf(FPS[n]) : RATE[n], 14,
                            bad != null ? 0xFF6E6A66 : on ? 0xFF1A0E04 : 0xFFF4E6CF);
                    t.setGravity(Gravity.CENTER);
                    GradientDrawable g = new GradientDrawable();
                    g.setCornerRadius(px(c, 10));
                    g.setColor(on ? 0xFFFFA53A : bad != null ? 0xFF222024 : 0xFF3A2E24);
                    t.setBackground(g);
                    t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                        if (bad != null) {
                            Msg.show(c, bad);
                            return;
                        }
                        now[r] = n;
                        done.picked(now[0], now[1], now[2]);
                        fill[0].run();
                    }});
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(c, 46), 1);
                    lp.setMargins(px(c, 3), px(c, 4), px(c, 3), px(c, 8));
                    line.addView(t, lp);
                }
                box.addView(line);
            }
            int res = now[0], f = FPS[now[1]];
            int[] s = size(res, aspect), src = cam.source(res >= 2 ? 1200 : s[1], f);
            StringBuilder info = new StringBuilder();
            String bad = why(res, now[1], aspect, cam);
            if (bad != null) info.append("Pilihan sekarang tidak bisa dipakai: ").append(bad).append('\n');
            info.append("Pilihan: ").append(label(res, now[1])).append("  \u00B7  ").append(s[0]).append('x').append(s[1]);
            info.append("  \u00B7  sekitar ").append(mbPerMinute(res, now[1], now[2])).append(" MB/menit");
            info.append("\nCodec: ").append(useHevc(res, s[0], s[1], f) ? "H.265" : "H.264 (lebih ringan di 1080p/4K)");
            if (src != null) info.append("\nSumber kamera: ").append(src[0]).append('x').append(src[1]);
            if (src != null && src[0] < s[1]) info.append(" (sumber filter efisien, file diperbesar GPU)");
            if (cam.fps(f) == 1) info.append("\n").append(f).append("fps disaring dari 30, gerak bisa sedikit tidak rata");
            if (preset480) info.append(res == 0
                    ? "\nPreset analog/rekam ini memang menghasilkan file 480p."
                    : "\nPreset analog/rekam ini file-nya tetap 480p. Pilihan " + RES[res]
                            + " tersimpan dan berlaku saat ganti preset non-analog.");
            if (res == 3 && !preset480) info.append("\n4K Rekam Cepat adaptif: encoder 1440 (turun 1080 bila drop), filter 720p, preview sepertiga frame. File jujur sesuai encoder, bukan upscale 2160 yang terbukti 14fps di HP ini");
            info.append("\nStabilisasi: HAL EIS/OIS bila dibuka ROM + gyro EIS crop GPU (menu KAMERA)");
            box.addView(text(c, info.toString(), 13, 0xFFD8C8B0));
        }};
        fill[0].run();
        ScrollView sv = new ScrollView(c);
        sv.addView(box);
        Haptic.dialog(new AlertDialog.Builder(c, android.R.style.Theme_Material_Dialog_Alert).setTitle("Kualitas video")
                .setView(sv).setPositiveButton("Selesai", null).show());
    }

    private static TextView text(Context c, String s, float size, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private static int px(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
}
