package com.mora.digcam;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/** Komponen bodi kamera: bodi, tombol, tombol arah, tuas zoom, shutter. */
final class Ui {
    /** Minta refresh rate tertinggi panel (120Hz bila ada) untuk layar ini. */
    static void fast(android.app.Activity a) {
        try {
            android.view.Display d = a.getWindowManager().getDefaultDisplay();
            android.view.Display.Mode now = d.getMode(), best = now;
            for (android.view.Display.Mode m : d.getSupportedModes())
                if (m.getPhysicalWidth() == now.getPhysicalWidth()
                        && m.getPhysicalHeight() == now.getPhysicalHeight()
                        && m.getRefreshRate() > best.getRefreshRate()) best = m;
            android.view.WindowManager.LayoutParams lp = a.getWindow().getAttributes();
            if (lp.preferredDisplayModeId != best.getModeId()) {
                lp.preferredDisplayModeId = best.getModeId();
                lp.preferredRefreshRate = best.getRefreshRate();
                a.getWindow().setAttributes(lp);
            }
        } catch (Exception ignored) {}
    }
    static GradientDrawable grad(float radius, int top, int bottom) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        g.setCornerRadius(radius);
        g.setStroke(2, 0xFF6F737A);
        return g;
    }

    private static float density(Context c) { return c.getResources().getDisplayMetrics().density; }

    /** Latar tombol pil, berubah saat ditekan. */
    static final class Key extends Drawable {
        private final float d;
        private boolean pressed;
        boolean lit;
        Key(Context c) { d = density(c); }
        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            c.save();
            c.translate(b.left, b.top);
            Draw.key(c, b.width(), b.height(), d, pressed, lit);
            c.restore();
        }
        @Override public boolean isStateful() { return true; }
        @Override protected boolean onStateChange(int[] state) {
            boolean now = false;
            for (int s : state) if (s == android.R.attr.state_pressed) now = true;
            if (now == pressed) return false;
            pressed = now;
            invalidateSelf();
            return true;
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    static final class Bezel extends Drawable {
        private final float d;
        Bezel(Context c) { d = density(c); }
        @Override public void draw(Canvas c) { Draw.bezel(c, getBounds().width(), getBounds().height(), d); }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Bodi kamera dengan garis sikat halus, warna bisa diganti. */
    static final class Body extends Drawable {
        private final Paint p = new Paint();
        private final int[] colors;
        private final float d;
        private final int texture;
        Body(Context c, int[] colors, int texture) { this.colors = colors; this.texture = texture; d = density(c); }
        @Override public void draw(Canvas c) {
            Rect r = getBounds();
            p.setShader(new LinearGradient(0, 0, r.width(), r.height(), colors, null, Shader.TileMode.CLAMP));
            c.drawRect(r, p);
            p.setShader(null);
            if (texture > 100) Material.draw(c, r.width(), r.height(), texture - 100, d);
            else texture(c, r.width(), r.height());
            Draw.screw(c, d * 9, r.height() - d * 9, d);
            Draw.screw(c, r.width() - d * 9, r.height() - d * 9, d);
        }
        /** 0 logam sikat, 1 kulit, 2 plastik mengilap, 3 kayu, 4 logam ventilasi, 5 pelangi instan. */
        private void texture(Canvas c, int w, int h) {
            java.util.Random rnd = new java.util.Random(7);
            if (texture == 1) {
                for (int i = 0; i < w * h / (int) (26 * d * d); i++) {
                    p.setColor(rnd.nextBoolean() ? 0x22FFFFFF : 0x38000000);
                    c.drawCircle(rnd.nextInt(w), rnd.nextInt(h), d * (.8f + rnd.nextFloat()), p);
                }
            } else if (texture == 2) {
                Path shine = new Path();
                shine.moveTo(0, 0);
                shine.lineTo(w * .62f, 0);
                shine.lineTo(0, h * .45f);
                shine.close();
                p.setColor(0x22FFFFFF);
                c.drawPath(shine, p);
            } else if (texture == 3) {
                p.setStyle(Paint.Style.STROKE);
                for (int y = 0; y < h; y += (int) (7 * d)) {
                    Path g = new Path();
                    g.moveTo(0, y);
                    g.cubicTo(w * .3f, y + rnd.nextInt((int) (10 * d)) - 5 * d, w * .65f, y + rnd.nextInt((int) (12 * d)) - 6 * d, w, y);
                    p.setStrokeWidth(d * (.6f + rnd.nextFloat() * 1.6f));
                    p.setColor(rnd.nextBoolean() ? 0x30200C00 : 0x18FFD9A0);
                    c.drawPath(g, p);
                }
                p.setStyle(Paint.Style.FILL);
            } else {
                for (int y = 0; y < h; y += 3) {
                    p.setColor(rnd.nextBoolean() ? 0x12FFFFFF : 0x0C000000);
                    c.drawRect(0, y, w, y + 1, p);
                }
            }
            if (texture == 4) {
                p.setColor(0x55000000);
                for (int i = 0; i < 7; i++)
                    for (int side = 0; side < 2; side++) {
                        float x = side == 0 ? d * 20 + i * d * 7 : w - d * 20 - i * d * 7 - d * 3;
                        c.drawRoundRect(new RectF(x, h - d * 15, x + d * 3, h - d * 3), d, d, p);
                    }
            } else if (texture == 6) { // gagang pistol di dua sudut bawah dan LED merah
                for (int side = 0; side < 2; side++) {
                    Path grip = new Path();
                    float x = side == 0 ? 0 : w, dir = side == 0 ? 1 : -1;
                    grip.moveTo(x, h - d * 210);
                    grip.lineTo(x + dir * d * 14, h - d * 190);
                    grip.lineTo(x + dir * d * 10, h);
                    grip.lineTo(x, h);
                    grip.close();
                    p.setColor(0xFF050506);
                    c.drawPath(grip, p);
                    p.setColor(0x33FFFFFF);
                    for (int i = 0; i < 12; i++) c.drawRect(side == 0 ? 0 : w - d * 9, h - d * 170 + i * d * 12, side == 0 ? d * 9 : w, h - d * 166 + i * d * 12, p);
                }
                p.setColor(0x66FF2A1A);
                c.drawCircle(w - d * 30, h - d * 11, d * 8, p);
                p.setColor(0xFFFF2A1A);
                c.drawCircle(w - d * 30, h - d * 11, d * 4, p);
            } else if (texture == 7) { // duri di tepi
                p.setColor(0xFF9EA0A6);
                for (float y = d * 30; y < h - d * 20; y += d * 22)
                    for (int side = 0; side < 2; side++) {
                        float x = side == 0 ? 0 : w, dir = side == 0 ? 1 : -1;
                        Path s = new Path();
                        s.moveTo(x, y - d * 7);
                        s.lineTo(x + dir * d * 8, y);
                        s.lineTo(x, y + d * 7);
                        s.close();
                        c.drawPath(s, p);
                    }
            } else if (texture == 8) { // stiker
                int[] col = {0xFFFF5A2D, 0xFFFFE45C, 0xFF35C4FF, 0xFFE64AA0, 0xFF7BD84A, 0xFFF4F4F4};
                String[] word = {"SKATE", "DV", "FIXIE", "NO RULES", "REC", "MORA", "PUSH", "60i"};
                p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC));
                p.setTextSize(11 * d);
                for (int i = 0; i < 46; i++) {
                    float x = rnd.nextInt(w), y = rnd.nextInt(h);
                    String t = word[rnd.nextInt(word.length)];
                    c.save();
                    c.rotate(rnd.nextInt(60) - 30, x, y);
                    p.setColor(col[rnd.nextInt(col.length)]);
                    c.drawRoundRect(new RectF(x - 4 * d, y - 13 * d, x + p.measureText(t) + 4 * d, y + 5 * d), 4 * d, 4 * d, p);
                    p.setColor(0xFF141416);
                    c.drawText(t, x, y, p);
                    c.restore();
                }
            } else if (texture == 5) {
                int[] rainbow = {0xFFE0393E, 0xFFF5882A, 0xFFF7CB2D, 0xFF5CB948, 0xFF2D8FD6};
                for (int i = 0; i < rainbow.length; i++) {
                    p.setColor(rainbow[i]);
                    c.drawRect(w / 2 - d * 15 + i * d * 6, h - d * 7, w / 2 - d * 9 + i * d * 6, h, p);
                }
            }
        }

        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    interface PadListener { void pad(int key); } // 0 atas,1 kanan,2 bawah,3 kiri,4 OK

    static final class Pad extends View {
        private final PadListener l;
        private final float d;
        private int down = -1, flash, timer, ev;
        Pad(Context c, PadListener l) { super(c); this.l = l; d = density(c); }

        /** Status yang ditulis di tombol. */
        void state(int flash, int timer, int ev) {
            this.flash = flash;
            this.timer = timer;
            this.ev = ev;
            invalidate();
        }

        @Override protected void onDraw(Canvas c) { Draw.pad(c, getWidth(), getHeight(), d, down, flash, timer, ev); }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX() - getWidth() / 2f, y = e.getY() - getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) / 2f;
            int k = Math.hypot(x, y) < r * .48f ? 4 : Math.abs(x) > Math.abs(y) ? (x > 0 ? 1 : 3) : (y > 0 ? 2 : 0);
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                down = k;
            } else if (e.getAction() == MotionEvent.ACTION_UP) {
                if (down == k) l.pad(k);
                down = -1;
            } else if (e.getAction() == MotionEvent.ACTION_CANCEL) down = -1;
            invalidate();
            return true;
        }
    }

    interface ZoomListener { void zoom(int dir, boolean down); }

    static final class Rocker extends View {
        private final ZoomListener l;
        private final float d;
        private int down = -1;
        Rocker(Context c, ZoomListener l) { super(c); this.l = l; d = density(c); }

        @Override protected void onDraw(Canvas c) { Draw.rocker(c, getWidth(), getHeight(), d, down); }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                down = e.getY() < getHeight() / 2f ? 0 : 1;
                l.zoom(down == 0 ? 1 : -1, true);
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                if (down >= 0) l.zoom(down == 0 ? 1 : -1, false);
                down = -1;
            }
            invalidate();
            return true;
        }
    }

    static final class Shutter extends View {
        private final float d;
        private int mode;
        Shutter(Context c) { super(c); d = density(c); }
        void mode(int m) { mode = m; invalidate(); }
        @Override public void setPressed(boolean p) { super.setPressed(p); invalidate(); }
        @Override protected void onDraw(Canvas c) { Draw.shutter(c, getWidth(), getHeight(), d, isPressed(), mode); }
    }
}
