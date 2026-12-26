package com.mora.digcam;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Build;
import android.os.VibrationAttributes;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Feel haptic mekanik terpusat (tes30).
 * Level tersimpan di prefs "mora" kunci hapticLevel:
 * 0 Mati, 1 Lembut, 2 Standar (default), 3 Kuat.
 * Menghormati setting haptic sistem; pola pendek hemat baterai.
 */
final class Haptic {
    static final String[] NAMES = {"MATI", "LEMBUT", "STANDAR", "KUAT"};
    private static long lastDetent, lastAny;
    private static View downTarget;
    private static float downX, downY;
    private static long downAt;
    private static boolean downFired, downCancelled;
    private static int downProgress = -1;

    private Haptic() {}

    static int level(Context c) {
        if (c == null) return 2;
        int v = c.getSharedPreferences("mora", Context.MODE_PRIVATE).getInt("hapticLevel", 2);
        return Math.max(0, Math.min(3, v));
    }

    static void setLevel(Context c, int v) {
        c.getSharedPreferences("mora", Context.MODE_PRIVATE).edit()
                .putInt("hapticLevel", Math.max(0, Math.min(3, v))).apply();
    }

    private static boolean systemOn(Context c) {
        try {
            return Settings.System.getInt(c.getContentResolver(),
                    Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0;
        } catch (Exception e) {
            return true;
        }
    }

    private static int amp(Context c, int base) {
        int l = level(c);
        if (l == 0) return 0;
        // tes31: Standar amplitudo penuh. Tes30 12ms/112 terlalu lemah di sweet2.
        float k = l == 1 ? .65f : 1f;
        return Math.max(1, Math.min(255, Math.round(base * k)));
    }

    private static Vibrator vibrator(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                VibratorManager vm = (VibratorManager) c.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                if (vm != null) return vm.getDefaultVibrator();
            }
            return (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
        } catch (Exception e) { return null; }
    }

    static String diagnostic(Context c) {
        Vibrator v = c == null ? null : vibrator(c);
        return "level " + NAMES[level(c)] + " vibrator " + (v != null && v.hasVibrator() ? "ada" : "tidak ada")
                + " kontrol amplitudo " + (v != null && v.hasAmplitudeControl() ? "ya" : "tidak")
                + " setting sistem " + (c != null && systemOn(c) ? "nyala" : "mati")
                + " API " + Build.VERSION.SDK_INT
                + " pola Standar 30ms/255";
    }

    static void preview(Context c) {
        int l = level(c);
        if (l == 1) click(c);
        else if (l == 2) play(c, new long[]{0, 30, 55, 38}, new int[]{0, 255, 0, 255}, true);
        else if (l == 3) play(c, new long[]{0, 45, 55, 60, 55, 45}, new int[]{0, 255, 0, 255, 0, 255}, true);
    }

    private static void play(Context c, long[] timings, int[] amps) { play(c,timings,amps,false); }
    private static void play(Context c, long[] timings, int[] amps, boolean force) {
        if (c == null || level(c) == 0) return;
        long now = SystemClock.elapsedRealtime();
        if (!force && now - lastAny < 12) return;
        lastAny = now;
        try {
            Vibrator v = vibrator(c);
            if (v == null || !v.hasVibrator()) return;
            long[] t = timings.clone();
            if (level(c) == 3) for (int i = 0; i < t.length; i++) if (t[i] > 0) t[i] = Math.round(t[i] * 1.35f);
            VibrationEffect fx;
            if (v.hasAmplitudeControl()) {
                int[] a = new int[amps.length];
                for (int i = 0; i < amps.length; i++) a[i] = amps[i] == 0 ? 0 : amp(c, amps[i]);
                fx = VibrationEffect.createWaveform(t, a, -1);
            } else {
                // Tanpa kontrol amplitudo, durasi yang menentukan rasa.
                fx = VibrationEffect.createWaveform(t, -1);
            }
            if (Build.VERSION.SDK_INT >= 33) {
                v.vibrate(fx, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH));
            } else v.vibrate(fx);
        } catch (Exception ignored) {}
    }

    /** Klik tombol biasa: ketuk pendek mekanik. */
    static void click(Context c) { play(c, new long[]{0, 30}, new int[]{0, 255}); }
    static void click(View v) { if (v != null) click(v.getContext()); }

    /** Shutter/record/power/selesai: lebih kuat, dua tahap klik. */
    static void strong(Context c) { play(c, new long[]{0, 35, 40, 48}, new int[]{0, 255, 0, 255}, true); }
    static void strong(View v) { if (v != null) strong(v.getContext()); }

    /** Detent dial/rocker/slider: sangat pendek, dibatasi laju. */
    static void detent(Context c) {
        long now = SystemClock.elapsedRealtime();
        if (now - lastDetent < 35) return;
        lastDetent = now;
        play(c, new long[]{0, 18}, new int[]{0, 235});
    }
    static void detent(View v) { if (v != null) detent(v.getContext()); }

    /** Toggle on/off: klik ganda ringan. */
    static void toggle(Context c) { play(c, new long[]{0, 24, 42, 30}, new int[]{0, 255, 0, 255}); }
    static void toggle(View v) { if (v != null) toggle(v.getContext()); }

    /** Part/slot/mur snap terpasang: klik tegas. */
    static void snap(Context c) { play(c, new long[]{0, 28, 36, 38}, new int[]{0, 255, 0, 255}, true); }
    static void snap(View v) { if (v != null) snap(v.getContext()); }

    /** Error/ditolak: dua getar pendek beda pola. */
    static void error(Context c) { play(c, new long[]{0, 45, 60, 45}, new int[]{0, 255, 0, 255}, true); }
    static void error(View v) { if (v != null) error(v.getContext()); }

    /** Stop rekam karena power/layar mati: tetap terasa walau level lembut. */
    static void powerStop(Context c) {
        if (c == null || level(c) == 0) return;
        try {
            Vibrator v = vibrator(c);
            if (v != null && v.hasVibrator())
                v.vibrate(VibrationEffect.createWaveform(
                        new long[]{0, 80, 50, 110},
                        new int[]{0, amp(c, 255), 0, amp(c, 255)}, -1));
        } catch (Exception ignored) {}
    }

    // ------------------------------------------------------------ hook sentuh

    private static boolean actionable(View v) {
        if (v == null || v.getVisibility() != View.VISIBLE || !v.isEnabled()) return false;
        if (v instanceof EditText) return false;
        String n = v.getClass().getSimpleName();
        if (n.equals("Pad") || n.equals("Rocker") || n.equals("Shutter") || n.equals("Lcd")
                || n.equals("BendPanel") || n.equals("BendAdvance") || n.equals("SetupArt")
                || n.equals("GearPanel") || n.equals("Rack") || n.equals("ZooMenu")
                || n.equals("MediaView") || n.equals("Meja") || n.equals("MejaView") || n.equals("BodiView")
                || n.equals("StickerBody") || n.equals("Header") || n.equals("LabView")
                || n.equals("RouteView") || n.equals("MorphView") || n.equals("Shelf")
                || n.equals("Thumb") || n.equals("PartThumb") || n.equals("Card")
                || n.equals("Preview") || n.equals("StickerView") || n.equals("PanelView")
                || n.equals("ThemePick")) return true;
        return v.isClickable() || v.isLongClickable() || v instanceof Button
                || v instanceof SeekBar || v instanceof AdapterView;
    }

    private static View hit(View v, float x, float y) {
        if (v == null || v.getVisibility() != View.VISIBLE) return null;
        int[] loc = new int[2];
        v.getLocationOnScreen(loc);
        // x/y di sini koordinat layar (raw), cocok untuk activity dan dialog.
        if (x < loc[0] || y < loc[1] || x > loc[0] + v.getWidth() || y > loc[1] + v.getHeight())
            return null;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = g.getChildCount() - 1; i >= 0; i--) {
                View r = hit(g.getChildAt(i), x, y);
                if (r != null) return r;
            }
        }
        return actionable(v) ? v : null;
    }

    private static String label(View v) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) return t.toString().toUpperCase(java.util.Locale.US);
        }
        CharSequence d = v.getContentDescription();
        return d == null ? "" : d.toString().toUpperCase(java.util.Locale.US);
    }

    private static boolean strongLabel(String s) {
        return s.contains("REC") || s.contains("POWER") || s.contains("SELESAI")
                || s.contains("SHUTTER") || s.contains("JEPRET");
    }

    private static boolean toggleLabel(String s) {
        return s.equals("B/W") || s.equals("FISH") || s.equals("OSD") || s.equals("DESIS")
                || s.contains(" ON") || s.contains(" OFF") || s.contains("AKTIF")
                || s.contains("MATI") || s.contains("NYALA");
    }

    private static boolean snapLabel(String s) {
        return s.contains("PASANG") || s.contains("MUR") || s.contains("SLOT")
                || s.contains("SNAP") || s.contains("TERPASANG");
    }

    /**
     * Dipanggil dari dispatchTouchEvent activity/dialog sebelum super.
     * Klik biasa bergetar saat jari lepas di target yang sama; gerakan scroll
     * membatalkan, jadi scroll pasif tidak bergetar. Pad/rocker/shutter/LCD
     * bergetar saat ditekan seperti tombol mekanik.
     */
    static void touch(Context c, View root, MotionEvent e) {
        if (c == null || root == null || e == null || level(c) == 0) return;
        int a = e.getActionMasked();
        float x = e.getRawX(), y = e.getRawY();
        if (a == MotionEvent.ACTION_DOWN) {
            downTarget = hit(root, x, y);
            downX = x; downY = y; downAt = SystemClock.elapsedRealtime();
            downFired = false; downCancelled = false; downProgress = -1;
            if (downTarget != null) {
                String n = downTarget.getClass().getSimpleName();
                if (n.equals("Shutter")) { strong(c); downFired = true; }
                else if (n.equals("Pad") || n.equals("Rocker")) { detent(c); downFired = true; }
                else if (downTarget instanceof SeekBar) {
                    downProgress = ((SeekBar) downTarget).getProgress();
                    detent(c); downFired = true;
                } else if (downTarget instanceof Button || downTarget instanceof Switch
                        || downTarget instanceof CheckBox
                        || (downTarget instanceof TextView && downTarget.isClickable())) {
                    String s = label(downTarget);
                    if (downTarget instanceof Switch || downTarget instanceof CheckBox || toggleLabel(s)) toggle(c);
                    else if (strongLabel(s)) strong(c);
                    else if (snapLabel(s)) snap(c);
                    else click(c);
                    downFired = true;
                }
            }
        } else if (a == MotionEvent.ACTION_MOVE) {
            if (downTarget == null || downCancelled) return;
            float d = c.getResources().getDisplayMetrics().density;
            if (Math.hypot(x - downX, y - downY) > 28 * d
                    && !(downTarget instanceof SeekBar)) downCancelled = true;
            if (downTarget instanceof SeekBar) {
                int p = ((SeekBar) downTarget).getProgress();
                int step = Math.max(1, ((SeekBar) downTarget).getMax() / 20);
                if (downProgress < 0 || Math.abs(p - downProgress) >= step) {
                    downProgress = p;
                    detent(c);
                }
            }
        } else if (a == MotionEvent.ACTION_UP) {
            View t = downTarget;
            boolean cancelled = downCancelled, fired = downFired;
            long dur = SystemClock.elapsedRealtime() - downAt;
            downTarget = null; downFired = false; downCancelled = false;
            if (t == null || cancelled || fired || dur > 900) return;
            View now = hit(root, x, y);
            if (now == null) return;
            // target boleh berubah jadi anak/parent yang sama-sama actionable
            if (now != t && !isDescendant(now, t) && !isDescendant(t, now)) return;
            String s = label(t);
            if (t instanceof Switch || t instanceof CheckBox || toggleLabel(s)) toggle(c);
            else if (strongLabel(s)) strong(c);
            else if (snapLabel(s)) snap(c);
            else click(c);
        } else if (a == MotionEvent.ACTION_CANCEL) {
            downTarget = null; downCancelled = true; downFired = false;
        }
    }

    private static boolean isDescendant(View v, View parent) {
        View p = v;
        while (p != null) {
            if (p == parent) return true;
            Object par = p.getParent();
            p = par instanceof View ? (View) par : null;
        }
        return false;
    }

    static void activity(Activity a, MotionEvent e) {
        if (a != null && a.getWindow() != null)
            touch(a, a.getWindow().getDecorView(), e);
    }

    /** Pasang hook ke dialog yang sudah show; aman dipanggil sekali. */
    static <T extends Dialog> T dialog(T d) {
        if (d == null) return null;
        try {
            final Window w = d.getWindow();
            if (w == null) return d;
            final View decor = w.getDecorView();
            if ("haptic".equals(decor.getTag())) return d;
            decor.setTag("haptic");
            final Window.Callback old = w.getCallback();
            final Context c = d.getContext();
            w.setCallback(new Window.Callback() {
                public boolean dispatchKeyEvent(android.view.KeyEvent e) { return old.dispatchKeyEvent(e); }
                public boolean dispatchKeyShortcutEvent(android.view.KeyEvent e) { return old.dispatchKeyShortcutEvent(e); }
                public boolean dispatchTouchEvent(MotionEvent e) {
                    touch(c, decor, e);
                    return old.dispatchTouchEvent(e);
                }
                public boolean dispatchTrackballEvent(MotionEvent e) { return old.dispatchTrackballEvent(e); }
                public boolean dispatchGenericMotionEvent(MotionEvent e) { return old.dispatchGenericMotionEvent(e); }
                public boolean dispatchPopulateAccessibilityEvent(android.view.accessibility.AccessibilityEvent e) { return old.dispatchPopulateAccessibilityEvent(e); }
                public View onCreatePanelView(int f) { return old.onCreatePanelView(f); }
                public boolean onCreatePanelMenu(int f, android.view.Menu m) { return old.onCreatePanelMenu(f, m); }
                public boolean onPreparePanel(int f, View v, android.view.Menu m) { return old.onPreparePanel(f, v, m); }
                public boolean onMenuOpened(int f, android.view.Menu m) { return old.onMenuOpened(f, m); }
                public boolean onMenuItemSelected(int f, android.view.MenuItem i) { return old.onMenuItemSelected(f, i); }
                public void onWindowAttributesChanged(android.view.WindowManager.LayoutParams a) { old.onWindowAttributesChanged(a); }
                public void onContentChanged() { old.onContentChanged(); }
                public void onWindowFocusChanged(boolean f) { old.onWindowFocusChanged(f); }
                public void onAttachedToWindow() { old.onAttachedToWindow(); }
                public void onDetachedFromWindow() { old.onDetachedFromWindow(); }
                public void onPanelClosed(int f, android.view.Menu m) { old.onPanelClosed(f, m); }
                public boolean onSearchRequested() { return old.onSearchRequested(); }
                public boolean onSearchRequested(android.view.SearchEvent e) { return old.onSearchRequested(e); }
                public android.view.ActionMode onWindowStartingActionMode(android.view.ActionMode.Callback cb) { return old.onWindowStartingActionMode(cb); }
                public android.view.ActionMode onWindowStartingActionMode(android.view.ActionMode.Callback cb, int t) { return old.onWindowStartingActionMode(cb, t); }
                public void onActionModeStarted(android.view.ActionMode m) { old.onActionModeStarted(m); }
                public void onActionModeFinished(android.view.ActionMode m) { old.onActionModeFinished(m); }
            });
        } catch (Exception ignored) {}
        return d;
    }
}
