package com.mora.digcam;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * Pesan in-app kecil di atas layar (pengganti Toast Android bawah).
 * Tidak menutupi tombol aksi bawah, tidak bertumpuk: pesan baru
 * menggantikan pesan lama, lalu hilang otomatis.
 */
final class Msg {
    private static final String TAG = "mora-inapp-msg";
    private static View current;

    private Msg() {}

    static void show(Context ctx, String s) {
        if (ctx == null || s == null || s.isEmpty()) return;
        Activity act = null;
        Context c = ctx;
        while (c != null) {
            if (c instanceof Activity) { act = (Activity) c; break; }
            if (c instanceof ContextWrapper) c = ((ContextWrapper) c).getBaseContext();
            else break;
        }
        if (act == null || act.isFinishing()) return;
        final ViewGroup decor = (ViewGroup) act.getWindow().getDecorView();
        float d = act.getResources().getDisplayMetrics().density;
        // buang pesan lama supaya tidak bertumpuk
        if (current != null && current.getParent() != null)
            ((ViewGroup) current.getParent()).removeView(current);
        TextView t = new TextView(act);
        t.setTag(TAG);
        t.setText(s);
        t.setTextSize(13);
        t.setTextColor(0xFFFFFFFF);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding((int) (14 * d), (int) (9 * d), (int) (14 * d), (int) (9 * d));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xE61E1828);
        g.setCornerRadius(16 * d);
        g.setStroke((int) Math.max(1, 1.5f * d), 0xFFFF7A1A);
        t.setBackground(g);
        t.setElevation(12 * d);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        lp.setMargins((int) (16 * d), (int) (54 * d), (int) (16 * d), 0);
        decor.addView(t, lp);
        current = t;
        t.postDelayed(() -> {
            if (t.getParent() != null) ((ViewGroup) t.getParent()).removeView(t);
            if (current == t) current = null;
        }, 2300);
    }
}
