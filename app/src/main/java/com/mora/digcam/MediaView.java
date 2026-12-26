package com.mora.digcam;

import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;

/** Penutup layar saat belum ada media, dan animasi media masuk ke kompartemen. */
final class MediaView extends View {
    static final long LENGTH = 580;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    int preset;
    private long start;
    private boolean out;
    private Runnable done;

    MediaView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
    }

    /** eject false = media masuk, true = media keluar. */
    void play(boolean eject, Runnable after) {
        out = eject;
        done = after;
        start = android.os.SystemClock.uptimeMillis();
        setVisibility(VISIBLE);
        invalidate();
    }

    boolean moving() { return start != 0; }

    /** Tampilan terkunci tanpa animasi. */
    void lock() {
        start = 0;
        setVisibility(VISIBLE);
        invalidate();
    }

    private void text(Canvas c, String s, float x, float y, float size, int color) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(size * d);
        p.setColor(color);
        c.drawText(s, x, y, p);
    }

    private void box(Canvas c, float l, float t, float r, float b, float radius, int color) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawRoundRect(new RectF(l, t, r, b), radius * d, radius * d, p);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float t = start == 0 ? 0 : Math.min(1, (android.os.SystemClock.uptimeMillis() - start) / (float) LENGTH);
        // preview diredupkan saat terkunci
        c.drawColor(start == 0 ? 0xE6101012 : 0xF0101012);
        Preset pr = Preset.ALL[preset];
        int kind = MediaKind.of(pr);
        float s = Math.min(w, h) * .5f, cx = w / 2, cy = h * .52f;
        boolean tape = kind == MediaKind.TAPE, card = kind == MediaKind.CARD || kind == MediaKind.TUBE;
        float bw = tape ? s * 1.25f : card ? s * .8f : s, bh = tape ? s * .72f : card ? s * .9f : s * .8f;
        box(c, cx - bw * .62f, cy - bh * .62f, cx + bw * .62f, cy + bh * .62f, 14, 0xFF3A3D44);
        box(c, cx - bw * .52f, cy - bh * .52f, cx + bw * .52f, cy + bh * .52f, 8, 0xFF0A0A0C);
        if (tape) for (int i = -1; i <= 1; i += 2) box(c, cx + i * bw * .22f - bw * .07f, cy - bw * .07f, cx + i * bw * .22f + bw * .07f, cy + bw * .07f, 40, 0xFF585C66);
        else if (card) for (int i = 0; i < 8; i++) box(c, cx - bw * .3f + i * bw * .08f, cy + bh * .36f, cx - bw * .26f + i * bw * .08f, cy + bh * .48f, 0, 0xFFD8B04A);
        else for (int i = -1; i <= 1; i += 2) box(c, cx + i * bw * .36f - bw * .05f, cy - bh * .4f, cx + i * bw * .36f + bw * .05f, cy + bh * .4f, 3, 0xFF585C66);

        // media meluncur selama 60% pertama, lalu pintu menutup
        if (start != 0) {
            float slide = Math.min(1, t / .6f);
            slide = 1 - (1 - slide) * (1 - slide);
            float shut = Math.max(0, (t - .6f) / .4f);
            if (out) {
                slide = 1 - Math.max(0, (t - .4f) / .6f);
                shut = 1 - Math.min(1, t / .4f);
            }
            float y = cy - (1 - slide) * h * .42f;
            MediaArt.draw(c, pr, cx, y + bh * .46f, Math.min(bw * .86f, bh * .92f));
            float door = cy - bh * .62f;
            box(c, cx - bw * .62f, door, cx + bw * .62f, door + bh * 1.24f * shut, 14, 0xFF4A4E57);
            if (t < 1) postInvalidateOnAnimation();
            else {
                start = 0;
                setVisibility(GONE);
                final Runnable r = done;
                done = null;
                if (r != null) post(r);
            }
        } else {
            // pintu terbuka di bawah kompartemen
            box(c, cx - bw * .6f, cy + bh * .66f, cx + bw * .6f, cy + bh * .82f, 6, 0xFF4A4E57);
            float ly = cy - bh * .02f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(5 * d);
            p.setColor(0xFFFF9A2E);
            c.drawArc(new RectF(cx - 13 * d, ly - 28 * d, cx + 13 * d, ly + 2 * d), 180, 180, false, p);
            box(c, cx - 20 * d, ly - 13 * d, cx + 20 * d, ly + 18 * d, 6, 0xFFFF9A2E);
            text(c, "MASUKKAN ROLL / TAPE", cx, Math.max(28 * d, cy - bh * .62f - 34 * d), 18, 0xFFF4EFE6);
            text(c, "Pilih media untuk mulai foto/video", cx, Math.max(48 * d, cy - bh * .62f - 14 * d), 12, 0xFFB8B4AC);
            String slot = tape ? "Slot kaset terbuka" : card ? "Slot kartu terbuka" : "Pintu film terbuka";
            text(c, slot + "  \u00B7  ketuk untuk buka Rak Media", cx, Math.min(h - 8 * d, cy + bh * .82f + 20 * d), 11, 0xFFB8B4AC);
        }
    }

    /** Sentuhan ditahan; ketukan diteruskan sebagai klik. */
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (start == 0 && e.getAction() == MotionEvent.ACTION_UP) performClick();
        return true;
    }
}
