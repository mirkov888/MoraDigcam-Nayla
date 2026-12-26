package com.mora.digcam;

import android.content.Context;
import android.graphics.*;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/** Panel hardware circuit bend. Ruang gambar 392 x 432, diskalakan ke ukuran layar. */
final class BendPanel extends View {
    interface Host {
        /** Ada kontrol yang berubah. */
        void changed();
        void acak();
        void simpan();
        void reset();
        void asli();
        void tema();
        void code();
        void lock();
        void close();
        /** Tombol oranye: buka BEND ADVANCE. */
        void lab();
        /** Bunyi klik saklar. */
        void click();
    }

    private static final float VW = 392, VH = 432;
    private static final String[] TOGGLES = {"S1", "S2", "S3", "GELAP", "LELEH"};
    private static final String[] KNOBS = {"GARIS", "WARNA", "LELEH"};
    private static final int[] KNOB_BIT = {BendState.S1, BendState.S2, BendState.LELEH};
    private final float[] lever = new float[5];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Host host;
    BendState state = new BendState();
    int material = 1;
    boolean recording;
    /** Matriks sedang mengubah gambar. */
    boolean labActive;
    private float scale = 1, ox, oy;
    private int drag = -1, press = -1;
    private float lastX, lastY, lastAngle;
    private boolean rotary;
    private Bitmap back;
    private int backMaterial;

    BendPanel(Context c, Host host) {
        super(c);
        this.host = host;
    }

    /** Samakan posisi tuas dengan keadaan sekarang tanpa animasi. */
    void sync(BendState s) {
        state = s;
        for (int i = 0; i < 5; i++) lever[i] = s.on(1 << i) ? 1 : 0;
        invalidate();
    }

    private boolean dark() { return material == 1 || material == 2 || material == 10; }

    private int ink() { return dark() || material == 4 || material == 5 || material == 7 ? 0xFFF4F2EE : 0xFF26282C; }

    private int accent() {
        int[] a = {0xFFFF5A1E, 0xFF35E08A, 0xFF9BE80C, 0xFFFF7A1E, 0xFFFF4FB8, 0xFFF0608F, 0xFF8C5AE0, 0xFF12998A, 0xFFF0588C, 0xFFE8252A};
        return a[material - 1];
    }

    private int knobColor() {
        int[] a = {0xFF17181B, 0xFF17181B, 0xFF17181B, 0xFFF6F4F2, 0xFFC9CCD4, 0xFFF9C8D8, 0xFFDCCBF6, 0xFFEFE8CE, 0xFFF7A8C8, 0xFF17181B};
        return a[material - 1];
    }

    private void fill(int color) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
    }

    private void stroke(int color, float width) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(color);
    }

    private void text(Canvas c, String s, float x, float y, float size, int color) {
        fill(color);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(size);
        c.drawText(s, x, y, p);
    }

    private void plate(Canvas c, RectF r, float radius, int top, int bottom, int edge) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, top, bottom, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, radius, radius, p);
        stroke(edge, 1.5f);
        c.drawRoundRect(r, radius, radius, p);
    }

    private void key(Canvas c, float l, float t, float r, float b, String label, int size, boolean down) {
        RectF box = new RectF(l, t + (down ? 2 : 0), r, b + (down ? 2 : 0));
        plate(c, box, 8, dark() ? 0xFF55585F : 0xFFFFFFFF, dark() ? 0xFF1C1D21 : 0xFFCDD0D6, dark() ? 0xFF90949C : 0xFF80848C);
        text(c, label, box.centerX(), box.centerY() + size * .36f, size, dark() ? 0xFFF4F2EE : 0xFF26282C);
    }

    private static float toggleX(int i) { return 47 + i * 74.5f; }

    private static float knobX(int i) { return 72 + i * 124; }

    private static float dipX(int i) { return 37 + i * 35.3f; }

    @Override protected void onDraw(Canvas c) {
        scale = Math.min(getWidth() / VW, getHeight() / VH);
        ox = (getWidth() - VW * scale) / 2;
        oy = (getHeight() - VH * scale) / 2;
        if (back == null || back.getWidth() != getWidth() || back.getHeight() != getHeight() || backMaterial != material) {
            if (getWidth() == 0 || getHeight() == 0) return;
            back = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.RGB_565);
            backMaterial = material;
            Material.draw(new Canvas(back), getWidth(), getHeight(), material, getResources().getDisplayMetrics().density);
        }
        c.drawBitmap(back, 0, 0, null);
        c.save();
        c.translate(ox, oy);
        c.scale(scale, scale);
        float d = 1;
        Draw.screw(c, 10, 10, d);
        Draw.screw(c, VW - 10, 10, d);
        Draw.screw(c, 10, VH - 10, d);
        Draw.screw(c, VW - 10, VH - 10, d);

        key(c, 24, 4, 108, 34, "TEMA", 13, press == 20);
        key(c, 116, 4, 222, 34, state.locked ? "DIP TERKUNCI" : "KUNCI DIP", 12, press == 27);
        key(c, 230, 4, 368, 34, state.engaged ? "POLA ASLI" : "POLA ASLI \u2713", 13, press == 21);

        boolean moving = false;
        for (int i = 0; i < 5; i++) {
            float x = toggleX(i);
            boolean on = state.on(1 << i);
            float to = on ? 1 : 0;
            lever[i] += (to - lever[i]) * .45f;
            if (Math.abs(to - lever[i]) > .02f) moving = true;
            else lever[i] = to;
            text(c, TOGGLES[i], x, 51, 14, ink());
            nut(c, x, 80);
            float tip = 98 - 36 * lever[i];
            stroke(0xFF5B5F68, 11);
            c.drawLine(x, 80, x, tip, p);
            stroke(0xFFD9DCE2, 6);
            c.drawLine(x - 1, 80, x - 1, tip, p);
            fill(0xFFEFF1F4);
            c.drawCircle(x, tip, 7.5f, p);
            fill(on ? accent() & 0x55FFFFFF : 0x00000000);
            c.drawCircle(x, 116, 11, p);
            fill(on ? accent() : 0xFF3A2C24);
            c.drawCircle(x, 116, 5.5f, p);
            text(c, on ? "ON" : "OFF", x, 134, 11, on ? accent() : ink());
        }

        for (int i = 0; i < 3; i++) knob(c, i);

        RectF dip = new RectF(14, 240, VW - 14, 340);
        plate(c, dip, 8, material == 9 ? 0xFF6FA8E8 : 0xFF2A78D8, material == 9 ? 0xFF4A7CC8 : 0xFF124C9C, 0xFF0A2E62);
        text(c, "DIP " + state.code(), VW / 2, 259, 15, 0xFFFFFFFF);
        for (int i = 0; i < 10; i++) {
            float x = dipX(i);
            boolean on = state.sw(i + 1);
            fill(0xFF0B1E3E);
            c.drawRoundRect(new RectF(x - 10, 266, x + 10, 320), 3, 3, p);
            float y = on ? 268 : 294;
            fill(on ? 0xFFFFFFFF : 0xFFC4C8D0);
            c.drawRoundRect(new RectF(x - 8, y, x + 8, y + 24), 3, 3, p);
            stroke(on ? accent() : 0xFF8A8E96, 2);
            c.drawLine(x - 5, y + 12, x + 5, y + 12, p);
            text(c, String.valueOf(i + 1), x, 335, 12, 0xFFFFFFFF);
        }

        key(c, 22, 364, 82, 414, "ACAK", 13, press == 22);
        key(c, 88, 364, 148, 414, "SIMPAN", 13, press == 23);
        key(c, 154, 364, 214, 414, "RESET", 13, press == 24);
        // tombol LAB: pintu ke BEND ADVANCE
        fill(press == 26 ? 0xFFC2560A : 0xFFFF7A12);
        c.drawCircle(248, 389, 28, p);
        stroke(0xFFFFFFFF, 3);
        c.drawCircle(248, 389, 21, p);
        if (recording) {
            if (System.currentTimeMillis() / 500 % 2 == 0) {
                fill(0xFFE8251C);
                c.drawCircle(248, 381, 6, p);
            }
            text(c, "REC", 248, 399, 12, 0xFFFFFFFF);
            postInvalidateDelayed(250);
        } else text(c, "LAB", 248, 394, 14, 0xFFFFFFFF);
        if (labActive) {
            fill(accent());
            c.drawCircle(271, 369, 5, p);
        }
        text(c, "BEND ADVANCE", 248, 428, 10, ink());
        RectF close = new RectF(284, 364, 376, 414);
        plate(c, close, 9, Theme.mix(accent(), 0xFFFFFFFF, .15f), Theme.mix(accent(), 0xFF000000, .3f), 0xFFFFFFFF);
        text(c, "TUTUP", close.centerX(), 386, 15, 0xFFFFFFFF);
        text(c, "PANEL", close.centerX(), 404, 15, 0xFFFFFFFF);
        c.restore();
        if (moving) postInvalidateOnAnimation();
    }

    private void nut(Canvas c, float x, float y) {
        Path hex = new Path();
        for (int k = 0; k < 6; k++) {
            float a = (float) (Math.PI / 3 * k);
            float px = x + 17 * (float) Math.cos(a), py = y + 17 * (float) Math.sin(a);
            if (k == 0) hex.moveTo(px, py);
            else hex.lineTo(px, py);
        }
        hex.close();
        fill(0xFFA9ADB6);
        c.drawPath(hex, p);
        stroke(0xFF4A4E56, 1.5f);
        c.drawPath(hex, p);
        fill(0xFF6C7078);
        c.drawCircle(x, y, 10, p);
    }

    private float value(int i) { return i == 0 ? state.garis : i == 1 ? state.warna : state.leleh; }

    private void value(int i, float v) {
        v = Math.max(0, Math.min(1, v));
        if (i == 0) state.garis = v;
        else if (i == 1) state.warna = v;
        else state.leleh = v;
    }

    private void knob(Canvas c, int i) {
        float x = knobX(i), y = 180;
        boolean live = state.on(KNOB_BIT[i]);
        for (int k = 0; k <= 10; k++) {
            double a = Math.toRadians(135 + k * 27);
            stroke(live ? accent() : 0x66888888, 2);
            c.drawLine(x + 33 * (float) Math.cos(a), y + 33 * (float) Math.sin(a),
                    x + 39 * (float) Math.cos(a), y + 39 * (float) Math.sin(a), p);
        }
        fill(0x55000000);
        c.drawCircle(x + 2, y + 3, 29, p);
        fill(knobColor());
        c.drawCircle(x, y, 29, p);
        stroke(Theme.mix(knobColor(), 0xFF808080, .45f), 3);
        c.drawCircle(x, y, 23, p);
        double a = Math.toRadians(135 + value(i) * 270);
        stroke(knobColor() == 0xFF17181B ? 0xFFFFFFFF : accent(), 4);
        c.drawLine(x + 6 * (float) Math.cos(a), y + 6 * (float) Math.sin(a),
                x + 25 * (float) Math.cos(a), y + 25 * (float) Math.sin(a), p);
        if (!live) {
            fill(0x88303036);
            c.drawCircle(x, y, 30, p);
        }
        text(c, KNOBS[i] + "  " + Math.round(value(i) * 100), x, 231, 12, live ? ink() : (ink() & 0x00FFFFFF) | 0x77000000);
    }

    private void buzz() {
        host.click();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = (e.getX() - ox) / scale, y = (e.getY() - oy) / scale;
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            drag = press = -1;
            if (y < 40) press = x < 112 ? 20 : x < 226 ? 27 : 21;
            else if (y < 142) {
                int i = Math.max(0, Math.min(4, Math.round((x - 47) / 74.5f)));
                state.toggles ^= 1 << i;
                state.engaged = true;
                buzz();
                host.changed();
            } else if (y < 238) {
                int i = Math.max(0, Math.min(2, Math.round((x - 72) / 124)));
                if (state.on(KNOB_BIT[i])) {
                    drag = i;
                    getParent().requestDisallowInterceptTouchEvent(true);
                    // mulai di tepi knob = putar, di tengah = geser naik-turun
                    rotary = Math.hypot(x - knobX(i), y - 180) > 20;
                    lastAngle = (float) Math.toDegrees(Math.atan2(y - 180, x - knobX(i)));
                } else buzz();
            } else if (y < 344) {
                int i = Math.max(0, Math.min(9, Math.round((x - 37) / 35.3f)));
                if (y < 262) host.code();
                else {
                    state.dip ^= 1 << i;
                    state.engaged = true;
                    buzz();
                    host.changed();
                }
            } else if (y > 354) {
                press = x < 85 ? 22 : x < 151 ? 23 : x < 216 ? 24 : x < 281 ? 26 : 25;
            }
            lastX = x;
            lastY = y;
        } else if (a == MotionEvent.ACTION_MOVE && drag >= 0) {
            float v = value(drag);
            if (rotary) {
                float now = (float) Math.toDegrees(Math.atan2(y - 180, x - knobX(drag)));
                float turn = now - lastAngle;
                if (turn > 180) turn -= 360;
                if (turn < -180) turn += 360;
                lastAngle = now;
                value(drag, v + turn / 270);
            } else value(drag, v + (lastY - y + x - lastX) / 140);
            lastX = x;
            lastY = y;
            state.engaged = true;
            host.changed();
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            int k = press;
            press = drag = -1;
            if (a == MotionEvent.ACTION_UP && k >= 20) {
                if (k == 20) host.tema();
                else if (k == 21) host.asli();
                else if (k == 22) host.acak();
                else if (k == 23) host.simpan();
                else if (k == 24) host.reset();
                else if (k == 25) host.close();
                else if (k == 27) host.lock();
                else if (k == 26) host.lab();
            }
        }
        invalidate();
        return true;
    }
}
