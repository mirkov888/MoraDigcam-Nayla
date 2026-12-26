package com.mora.digcam;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.Random;

/**
 * Bingkai hasil kustomisasi di layar rekam utama (tes7): panel kiri/kanan,
 * label nama, LED, mur sudut, strap, dan stiker mengelilingi viewfinder.
 * Hanya tampilan bodi; tidak masuk ke master foto/video.
 */
final class KustomFrame extends View {
    Kustom kz;
    String kamera = "";
    boolean menuOpen;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path strapPath = new Path();
    // cache bitmap: bingkai statis digambar sekali, onDraw hanya blit.
    // Dibangun ulang hanya bila kustomisasi/menu/ukuran berubah, jadi
    // overlay tidak ikut membebani frame rekam.
    private Bitmap cache; private Kustom cacheKz; private String cacheKam;
    private boolean cacheMenu; private int cacheW, cacheH;

    KustomFrame(Context c) { super(c); setClickable(false); setFocusable(false); }

    /** Menu/panel terbuka: bingkai menyusut halus, tidak menutupi opsi. */
    void setMenuOpen(boolean open) {
        if (menuOpen == open) return;
        menuOpen = open;
        animate().alpha(open ? 0.12f : 1f).setDuration(180).start();
        invalidate();
    }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onDraw(Canvas c) {
        if (kz == null || !kz.on) return;
        int vw = getWidth(), vh = getHeight();
        if (vw <= 0 || vh <= 0) return;
        if (cache == null || cacheKz != kz || cacheMenu != menuOpen
                || cacheW != vw || cacheH != vh || !kamera.equals(cacheKam)) {
            if (cache != null) cache.recycle();
            cache = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888);
            drawFrame(new Canvas(cache));
            cacheKz = kz; cacheKam = kamera; cacheMenu = menuOpen;
            cacheW = vw; cacheH = vh;
        }
        c.drawBitmap(cache, 0, 0, null);
    }

    private void drawFrame(Canvas c) {
        float w = getWidth(), h = getHeight();
        // strap melengkung di sisi
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(5)); p.setColor(kz.strapCol);
        p.setStrokeCap(Paint.Cap.ROUND);
        strapPath.reset();
        strapPath.moveTo(dp(6), h * 0.22f);
        strapPath.quadTo(-dp(14), h * 0.5f, dp(6), h * 0.78f);
        c.drawPath(strapPath, p);
        strapPath.reset();
        strapPath.moveTo(w - dp(6), h * 0.22f);
        strapPath.quadTo(w + dp(14), h * 0.5f, w - dp(6), h * 0.78f);
        c.drawPath(strapPath, p);
        // vignette bodi halus di tepi viewfinder
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(2)); p.setColor(0x33000000);
        c.drawRoundRect(dp(17), dp(8), w - dp(17), h - dp(8), dp(18), dp(18), p);
        // panel kiri/kanan transparan sesuai bahan
        strip(c, 0, kz.partColor(0), kz.pat[0]);
        strip(c, w - dp(16), kz.partColor(1), kz.pat[1]);
        // panel depan atas tipis
        p.setStyle(Paint.Style.FILL); p.setColor(kz.partColor(2));
        c.drawRect(0, 0, w, dp(7), p);
        // mur 4 sudut
        float[][] mur = {{dp(24), dp(24)}, {w - dp(24), dp(24)}, {dp(24), h - dp(24)}, {w - dp(24), h - dp(24)}};
        float r = dp(7) + kz.murSize * dp(2.5f);
        for (int i = 0; i < 4; i++) {
            int mc = kz.murColor(i);
            p.setShader(new RadialGradient(mur[i][0] - r * .4f, mur[i][1] - r * .4f, r * 1.6f,
                new int[]{0xFFFFFFFF, mc, 0xFF2A2B33}, new float[]{0f, .45f, 1f}, Shader.TileMode.CLAMP));
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(mur[i][0], mur[i][1], r, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(2)); p.setColor(0xFF16161A);
            c.drawLine(mur[i][0] - r * .55f, mur[i][1], mur[i][0] + r * .55f, mur[i][1], p);
            c.drawLine(mur[i][0], mur[i][1] - r * .55f, mur[i][0], mur[i][1] + r * .55f, p);
        }
        if (menuOpen) return; // menu/panel: hanya tepi tipis, opsi bebas dibaca/diketuk
        // label nama + kamera terpilih (pill atas)
        String label = kz.label + " · " + kamera;
        while (label.length() > 4 && p.measureText(label) > w - dp(90)) label = label.substring(0, label.length() - 1);
        p.setStyle(Paint.Style.FILL); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(dp(12));
        float tw = p.measureText(label) + dp(36);
        float lx = (w - tw) / 2;
        p.setColor(0xB3101116);
        c.drawRoundRect(lx, dp(10), lx + tw, dp(38), dp(14), dp(14), p);
        p.setColor(kz.ledCol);
        c.drawCircle(lx + dp(16), dp(24), dp(5), p);
        p.setColor(0xFFF4EFFF); p.setTextAlign(Paint.Align.LEFT);
        c.drawText(label, lx + dp(27), dp(28), p);
        // ring lensa text bawah + serial
        p.setTextSize(dp(10)); p.setColor(0xCCFFFFFF); p.setTextAlign(Paint.Align.CENTER);
        c.drawText(kz.ringText + "  ·  " + kz.serial, w / 2, h - dp(10), p);
        p.setTextAlign(Paint.Align.LEFT);
        // stiker die-cut realistis di tepi (tidak menutup tengah viewfinder/menu)
        Random rnd = new Random(9);
        for (int i = 0; i < Math.min(kz.stickerN, 8); i++) {
            boolean kiri = i % 2 == 0;
            float sx = kiri ? dp(24) : w - dp(24);
            float sy = h * 0.16f + rnd.nextFloat() * h * 0.68f;
            StickerArt.draw(c, sx, sy, dp(42), rnd.nextInt(12), rnd.nextInt(30),
                1 + rnd.nextInt(4), rnd.nextInt(31) - 15);
        }
    }

    private void strip(Canvas c, float x, int col, int pat) {
        float h = getHeight();
        p.setStyle(Paint.Style.FILL); p.setShader(new LinearGradient(x, 0, x + dp(16), 0,
            new int[]{col, Color.argb(30, Color.red(col), Color.green(col), Color.blue(col))},
            null, Shader.TileMode.CLAMP));
        c.drawRect(x, 0, x + dp(16), h, p);
        p.setShader(null);
        if (pat == 2) { // checker
            p.setColor(0x66000000);
            for (int i = 0; i < h / dp(16); i += 2) c.drawRect(x, i * dp(16), x + dp(16), (i + 1) * dp(16), p);
        } else if (pat == 1) { // garis
            p.setColor(0x66FFFFFF);
            for (int i = 0; i < h / dp(22); i++) c.drawRect(x, i * dp(22), x + dp(16), i * dp(22) + dp(4), p);
        }
        // PCB samar di balik panel transparan
        if (Color.alpha(col) < 200) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.5f)); p.setColor(0xAA5CFF9D);
            for (int i = 0; i < 5; i++) {
                float y = h * (0.15f + i * 0.17f);
                c.drawLine(x + dp(2), y, x + dp(14), y + dp(18), p);
            }
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFC8A13A);
            c.drawCircle(x + dp(8), h * 0.5f, dp(3), p);
        }
    }
}
