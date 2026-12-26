package com.mora.digcam;

import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;

/** Pemilih tema di paruh bawah layar, preview kamera tetap terlihat. */
final class ThemePick extends View {
    interface Pick { void pick(int theme); void close(); }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private final int current;
    private final Pick cb;

    ThemePick(Context c, int current, Pick cb) {
        super(c);
        this.current = current;
        this.cb = cb;
        d = c.getResources().getDisplayMetrics().density;
        setElevation(24 * d);
    }

    private static final int OLD = Theme.ALL.length - Material.NAMES.length;

    private float top() { return getHeight() - Math.min(getHeight() * .62f, 450 * d); }

    /** Kotak pilihan ke-i: 10 material dulu (5 kolom), lalu tema lama (4 kolom). */
    private RectF cell(int i) {
        float w = getWidth(), t = top() + 34 * d, h = getHeight() - t - 8 * d;
        float big = h * .34f, small = h * .12f;
        if (i < 10) {
            float cw = w / 5, x = (i % 5) * cw, y = t + (i / 5) * big;
            return new RectF(x + 3 * d, y + 3 * d, x + cw - 3 * d, y + big - 3 * d);
        }
        int k = i - 10;
        float cw = w / 4, x = (k % 4) * cw, y = t + 2 * big + 22 * d + (k / 4) * small;
        return new RectF(x + 3 * d, y + 2 * d, x + cw - 3 * d, y + small - 2 * d);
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

    @Override protected void onDraw(Canvas c) {
        float w = getWidth();
        p.setColor(0xFA141418);
        p.setStyle(Paint.Style.FILL);
        c.drawRect(0, top(), w, getHeight(), p);
        text(c, "PILIH TEMA", w / 2, top() + 23 * d, 15, 0xFFF4EFE6);
        text(c, "\u2715", w - 24 * d, top() + 24 * d, 18, 0xFFF4EFE6);
        for (int i = 0; i < 10 + OLD; i++) {
            RectF r = cell(i);
            int index = i < 10 ? OLD + i : i - 10;
            if (i < 10) {
                c.save();
                c.translate(r.left, r.top);
                Material.draw(c, r.width(), r.height() - 16 * d, i + 1, d * .42f);
                c.restore();
                text(c, Material.NAMES[i], r.centerX(), r.bottom - 3 * d, 9.5f, 0xFFF4EFE6);
            } else {
                p.setColor(Theme.ALL[index].body[0]);
                c.drawRoundRect(r, 8 * d, 8 * d, p);
                text(c, Theme.ALL[index].name, r.centerX(), r.centerY() + 4 * d, 11, Theme.ALL[index].body[4]);
            }
            if (index == current) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3 * d);
                p.setColor(0xFFFF8A1F);
                c.drawRoundRect(r, 8 * d, 8 * d, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(r.right - 9 * d, r.top + 9 * d, 9 * d, p);
                text(c, "\u2713", r.right - 9 * d, r.top + 13 * d, 12, 0xFF000000);
            }
        }
        text(c, "TEMA LAMA", w / 2, cell(10).top - 8 * d, 11, 0xFF9A9CA3);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() != MotionEvent.ACTION_UP) return true;
        float x = e.getX(), y = e.getY();
        if (y < top() + 34 * d) {
            cb.close();
            return true;
        }
        for (int i = 0; i < 10 + OLD; i++)
            if (cell(i).contains(x, y)) {
                cb.pick(i < 10 ? OLD + i : i - 10);
                break;
            }
        return true;
    }
}
