package com.mora.digcam;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.StateListDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;

/** Layar Advance Tape Setup dan Aksesoris Rig. */
final class GearPanel extends LinearLayout {
    interface Host {
        void gearChanged();
        void gearClose();
        void click();
    }

    static final int CAPTURE = 0, CABLE = 1, CARD = 2, LENS = 3, FLASH = 4, BATT = 5, MEDIA = 6, AUDIO = 7, SUPPORT = 8;
    private static final String[] TABS = {"1 CAPTURE", "2 KABEL", "microSD", "LENSA", "FLASH", "BATERAI", "MEDIA", "AUDIO", "SUPPORT"};
    private static final int ORANGE = 0xFFFF8A1E, DIM = 0xFF9A9DA6, GREEN = 0xFF54D66A, RED = 0xFFFF5A4C;

    private final GearState s;
    private final Host host;
    private final LinearLayout bar, list;
    private final ScrollView scroll;
    private final float dp;
    private int tab;

    GearPanel(Context c, GearState state, Host h, int start) {
        super(c);
        s = state;
        host = h;
        tab = start;
        dp = c.getResources().getDisplayMetrics().density;
        setOrientation(VERTICAL);
        setBackgroundColor(0xFF111216);
        setClickable(true);
        setElevation(20 * dp);

        LinearLayout head = row();
        head.setPadding(d(12), d(12), d(12), d(6));
        TextView back = chip("\u2039 KAMERA", false, new Runnable() { public void run() { host.gearClose(); } });
        head.addView(back);
        TextView title = label("AKSESORIS RIG\n" + s.camera(), 13, 0xFFFFFFFF);
        title.setPadding(d(10), 0, 0, 0);
        head.addView(title, new LayoutParams(0, -2, 1));
        head.addView(chip("PASANG REKOMENDASI", true, new Runnable() { public void run() {
            s.recommend();
            feel();
            changed();
        }}));
        addView(head);

        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        bar = row();
        bar.setPadding(d(8), 0, d(8), d(4));
        hs.addView(bar);
        addView(hs);

        scroll = new ScrollView(c);
        list = new LinearLayout(c);
        list.setOrientation(VERTICAL);
        list.setPadding(d(12), d(4), d(12), d(40));
        scroll.addView(list);
        addView(scroll, new LayoutParams(-1, 0, 1));
        build();
    }

    private int d(float v) { return Math.round(v * dp); }

    private void slide() {
        list.setAlpha(0);
        list.setTranslationY(d(18));
        list.animate().alpha(1).translationY(0).setDuration(180).withLayer().start();
    }

    private void feel() {
        host.click();
    }

    private void changed() {
        s.save();
        host.gearChanged();
        int y = scroll.getScrollY();
        build();
        final int keep = y;
        scroll.post(new Runnable() { public void run() { scroll.scrollTo(0, keep); } });
    }

    // ------------------------------------------------------------------ bagian kecil
    private LinearLayout row() {
        LinearLayout r = new LinearLayout(getContext());
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }

    private TextView label(String t, int size, int color) {
        TextView v = new TextView(getContext());
        v.setText(t);
        v.setTextSize(size);
        v.setTextColor(color);
        return v;
    }

    private GradientDrawable box(int fill, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(8 * dp);
        g.setStroke(d(1), stroke);
        return g;
    }

    private TextView chip(String t, boolean on, final Runnable r) {
        TextView v = label(t, 12, on ? 0xFF14151A : 0xFFE8E9EE);
        GradientDrawable pill = box(on ? ORANGE : 0xFF1F222A, on ? ORANGE : 0xFF343844);
        pill.setCornerRadius(18 * dp);
        v.setBackground(pill);
        v.setPadding(d(11), d(8), d(11), d(8));
        v.setGravity(Gravity.CENTER);
        v.setOnClickListener(new OnClickListener() { public void onClick(View x) { r.run(); } });
        LayoutParams lp = new LayoutParams(-2, -2);
        lp.setMargins(d(3), d(3), d(3), d(3));
        v.setLayoutParams(lp);
        return v;
    }

    private void title(String t) {
        TextView v = label(t, 12, ORANGE);
        v.setPadding(0, d(12), 0, d(4));
        list.addView(v);
    }

    private void note(String t, int color) {
        TextView v = label(t, 12, color);
        v.setPadding(0, d(3), 0, d(3));
        list.addView(v);
    }

    private GearIcon icon(int kind, int color, int variant, int size) { return new GearIcon(kind, color, variant, d(size)); }

    /** Kartu besar: gambar produk, nama, keterangan. */
    private void card(ProductArt pic, String name, String sub, String badge, boolean on, final Runnable r) {
        LinearLayout line = row();
        line.setPadding(d(8), d(10), d(10), d(10));
        line.setBackground(ripple(on));
        ImageView image = new ImageView(getContext());
        image.setImageDrawable(pic);
        image.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        line.addView(image, new LayoutParams(pic.getIntrinsicWidth(), pic.getIntrinsicHeight()));
        LinearLayout text = new LinearLayout(getContext());
        text.setOrientation(VERTICAL);
        text.setPadding(d(10), 0, 0, 0);
        TextView n = label(name, 14, 0xFFF6F7FA);
        n.setTypeface(Typeface.DEFAULT_BOLD);
        text.addView(n);
        text.addView(label(sub, 11, DIM));
        if (badge.length() > 0) text.addView(label(badge, 10, on ? ORANGE : 0xFF6F96D0));
        line.addView(text, new LayoutParams(0, -2, 1));
        if (on) line.addView(label("\u2713", 18, ORANGE));
        line.setOnClickListener(new OnClickListener() { public void onClick(View v) { r.run(); } });
        LayoutParams lp = new LayoutParams(-1, -2);
        lp.setMargins(0, d(4), 0, d(4));
        list.addView(line, lp);
    }

    private StateListDrawable ripple(boolean on) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, box(0xFF343844, ORANGE));
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, on ? new int[]{0xFF3D2D18, 0xFF2A2012} : new int[]{0xFF20232C, 0xFF171920});
        g.setCornerRadius(14 * dp);
        g.setStroke(d(on ? 2 : 1), on ? ORANGE : 0xFF2E323C);
        states.addState(new int[0], g);
        return states;
    }

    private String ports(int bits) {
        String[] names = {"RCA", "S-Video", "Component", "FireWire", "BNC", "HDMI"};
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < names.length; i++) if ((bits & (1 << i)) != 0) b.append(b.length() > 0 ? " \u00b7 " : "").append(names[i]);
        return b.toString();
    }

    /** Baris pilihan dengan ikon. */
    private void item(String name, String sub, GearIcon pic, boolean on, final Runnable r) {
        LinearLayout line = row();
        line.setPadding(d(10), d(8), d(10), d(8));
        line.setBackground(box(on ? 0xFF33281A : 0xFF1A1C22, on ? ORANGE : 0xFF2C2F37));
        ImageView image = new ImageView(getContext());
        image.setImageDrawable(pic);
        line.addView(image, new LayoutParams(d(34), d(34)));
        LinearLayout text = new LinearLayout(getContext());
        text.setOrientation(VERTICAL);
        text.setPadding(d(10), 0, 0, 0);
        text.addView(label(name, 14, 0xFFF2F3F6));
        if (sub.length() > 0) text.addView(label(sub, 11, DIM));
        line.addView(text, new LayoutParams(0, -2, 1));
        if (on) line.addView(label("\u2713", 16, ORANGE));
        line.setOnClickListener(new OnClickListener() { public void onClick(View v) { r.run(); } });
        LayoutParams lp = new LayoutParams(-1, -2);
        lp.setMargins(0, d(2), 0, d(2));
        list.addView(line, lp);
    }

    /** Deretan chip yang bisa digeser. */
    private void choices(String[] names, int selected, final Pick pick) {
        HorizontalScrollView hs = new HorizontalScrollView(getContext());
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout r = row();
        for (int i = 0; i < names.length; i++) {
            final int n = i;
            r.addView(chip(names[i], i == selected, new Runnable() { public void run() { pick.pick(n); } }));
        }
        hs.addView(r);
        list.addView(hs);
    }

    private interface Art { GearIcon at(int i, int color); }

    /** Petak bergambar yang bisa digeser. */
    private void tiles(String[] names, int selected, Art art, final Pick pick) {
        HorizontalScrollView hs = new HorizontalScrollView(getContext());
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout r = row();
        r.setGravity(Gravity.TOP);
        for (int i = 0; i < names.length; i++) {
            final int n = i;
            boolean on = i == selected;
            TextView v = label(names[i], 11, on ? ORANGE : 0xFFD0D2D8);
            v.setGravity(Gravity.CENTER_HORIZONTAL);
            v.setMaxLines(2);
            v.setCompoundDrawablePadding(d(5));
            v.setCompoundDrawables(null, art.at(i, on ? ORANGE : 0xFF9FB4D8), null, null);
            v.setBackground(box(on ? 0xFF33281A : 0xFF1A1C22, on ? ORANGE : 0xFF2C2F37));
            v.setPadding(d(4), d(9), d(4), d(6));
            v.setOnClickListener(new OnClickListener() { public void onClick(View x) { pick.pick(n); } });
            LayoutParams lp = new LayoutParams(d(84), d(90));
            lp.setMargins(d(3), d(3), d(3), d(3));
            r.addView(v, lp);
        }
        hs.addView(r);
        list.addView(hs);
        // gulung ke pilihan aktif
        final HorizontalScrollView scroller = hs;
        final int at = selected;
        hs.post(new Runnable() { public void run() { scroller.scrollTo(Math.max(0, d(90) * at - d(120)), 0); } });
    }

    private interface Pick { void pick(int i); }

    private void set(int field, int value) {
        s.rig.v[field] = value;
        feel();
        changed();
    }

    private Pick into(final int field) {
        return new Pick() { public void pick(int i) { set(field, i); } };
    }

    private void slider(final String name, final int field, int min, final int max) {
        final int lo = min;
        final TextView t = label(name + "  " + s.rig.v[field], 12, 0xFFE8E9EE);
        list.addView(t);
        SeekBar b = new SeekBar(getContext());
        b.setMax(max - min);
        b.setProgress(s.rig.v[field] - min);
        b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar x, int v, boolean user) {
                if (!user) return;
                s.rig.v[field] = lo + v;
                t.setText(name + "  " + (lo + v));
                s.save();
                host.gearChanged();
            }
            public void onStartTrackingTouch(SeekBar x) {}
            public void onStopTrackingTouch(SeekBar x) {}
        });
        list.addView(b);
    }

    private void refuse(String why) {
        Haptic.dialog(new AlertDialog.Builder(getContext()).setTitle("Tidak bisa dipasang").setMessage(why).setPositiveButton("OK", null).show());
    }

    // ------------------------------------------------------------------ isi
    private void build() {
        bar.removeAllViews();
        for (int i = BATT; i < TABS.length; i++) {
            final int n = i;
            TextView t = chip(TABS[i], i == tab, new Runnable() { public void run() {
                tab = n;
                build();
                scroll.scrollTo(0, 0);
                slide();
            }});
            int[][] pics = {{GearIcon.CAPTURE, 0}, {GearIcon.CABLE, 0}, {GearIcon.SDCARD, 0}, {GearIcon.LENS, 10}, {GearIcon.FLASH, 1}, {GearIcon.BATTERY, 0},
                    {GearIcon.TAPE, 0}, {GearIcon.MIC, 1}, {GearIcon.SUPPORT, 1}};
            int col = i == CAPTURE ? 0xFFF2C81E : i == CABLE ? 0xFFFF4F8B : i == FLASH ? 0xFFFFF0C0 : i == BATT ? 0xFF2E9E64 : i == CARD ? 0xFFC8102E : 0xFF5B86C8;
            t.setCompoundDrawables(null, icon(pics[i][0], col, pics[i][1], 26), null, null);
            t.setCompoundDrawablePadding(d(3));
            bar.addView(t);
        }
        list.removeAllViews();
        if (tab == MEDIA) media();
        else if (tab == AUDIO) audio();
        else if (tab == SUPPORT) support();
        else battery();
    }

    private void battery() {
        final int b = s.rig.v[Gear.Rig.BATT];
        if (!s.powered()) note("Kamera ini memakai baterai bawaan, tidak perlu dipasang.", DIM);
        if (s.mechanical) note("Kamera mekanik: tetap bisa jepret tanpa baterai, light meter mati.", DIM);
        if (b > 0) {
            int k = Gear.kindOfBattery(b);
            note(Gear.name(Gear.BATTERIES[b]) + " \u00b7 " + s.shown(b) + "%" + (s.charging(b) ? " (mengisi)" : "") + " \u00b7 \u00b1" + Math.round(Gear.life(b)) + " menit preview", 0xFFFFFFFF);
            if (k == 2) note("BAHAYA: baterai kembung. Jangan diisi, segera buang di tempat limbah baterai.", RED);
            LinearLayout r = row();
            r.addView(chip("ISI DAYA", false, new Runnable() { public void run() {
                String why = s.startCharge(b);
                if (why != null) refuse(why);
                changed();
            }}));
            r.addView(chip("Charger: dinding", false, new Runnable() { public void run() {
                Haptic.dialog(new AlertDialog.Builder(getContext()).setTitle("Charger").setMessage("Charger dinding, mobil, dan panel surya virtual mengisi 100% dalam 1 jam.").setPositiveButton("OK", null).show());
            }}));
            list.addView(r);
        }
        title("PENGISIAN");
        choices(new String[]{"Butuh waktu", "Isi instan"}, s.instantCharge() ? 1 : 0, new Pick() { public void pick(int i) { s.flag("isiInstan", i == 1); changed(); } });
        title("V-PLATE / CAGE");
        choices(new String[]{"Tanpa", "Pasang"}, s.rig.v[Gear.Rig.PLATE], into(Gear.Rig.PLATE));
        title("BATERAI");
        for (int i = 0; i < Gear.BATTERIES.length; i++) {
            final int n = i;
            String why = Gear.batteryBlock(i, s.family, s.video, s.rig.v[Gear.Rig.PLATE] == 1);
            int k = Gear.kindOfBattery(i);
            item(Gear.name(Gear.BATTERIES[i]), i == 0 ? "" : why != null ? "tidak cocok" : s.shown(i) + "%", i == 0 ? icon(GearIcon.NONE, 0, 0, 34) : icon(GearIcon.BATTERY, why != null ? 0xFF55575F : k == 2 ? RED : k == 1 ? 0xFF888888 : k == 3 ? 0xFFD0A020 : 0xFF2E7D54, k == 1 || k == 2 ? k : 0, 34),
                    b == i, new Runnable() { public void run() {
                        String no = Gear.batteryBlock(n, s.family, s.video, s.rig.v[Gear.Rig.PLATE] == 1);
                        if (no != null) refuse(no);
                        else {
                            set(Gear.Rig.BATT, n);
                            if (Gear.kindOfBattery(n) == 2) refuse("Baterai kembung berbahaya: bisa panas dan terbakar. Di simulasi ini tidak bisa diisi.");
                        }
                    }});
        }
    }

    private void media() {
        final int[] v = s.rig.v;
        if (s.format != null) {
            int t = v[Gear.Rig.TAPE];
            title("KASET (format kamera: " + s.format + ")");
            if (t > 0) {
                note(Gear.name(Gear.TAPES[t]) + " \u00b7 terpakai " + s.tapeSeconds() / 60 + " dari " + s.tapeTotal() / 60 + " menit \u00b7 putaran " + (s.tapePass(t) + 1), 0xFFFFFFFF);
                list.addView(chip("REWIND (rekam ulang)", false, new Runnable() { public void run() { s.rewind(); feel(); changed(); } }));
                if (Gear.field(Gear.TAPES, t)[4].equals("1")) note("Kaset berjamur: gambar rusak berat, di dunia nyata bisa mengotori head.", RED);
            }
            for (int i = 0; i < Gear.TAPES.length; i++) {
                final int n = i;
                String[] f = Gear.field(Gear.TAPES, i);
                boolean fit = i == 0 || f[1].equals(s.format);
                item(f[0], i == 0 ? "" : f[2] + " menit" + (fit ? "" : " \u00b7 format tidak cocok"), i == 0 ? icon(GearIcon.NONE, 0, 0, 34) : icon(GearIcon.TAPE, fit ? 0xFF3D5A80 : 0xFF55575F, f[4].equals("1") ? 1 : 0, 34), t == i,
                        new Runnable() { public void run() {
                            if (n > 0 && !Gear.field(Gear.TAPES, n)[1].equals(s.format)) refuse(Gear.name(Gear.TAPES[n]) + " tidak masuk mekanik kamera ini.");
                            else set(Gear.Rig.TAPE, n);
                        }});
            }
        } else if (s.filmCam) {
            int f = v[Gear.Rig.FILM];
            title("ROLL FILM");
            if (f > 0) {
                note(Gear.name(Gear.FILMS[f]) + " \u00b7 frame " + s.framesUsed() + "/" + v[Gear.Rig.FRAMES], 0xFFFFFFFF);
                list.addView(chip("Roll baru", false, new Runnable() { public void run() { s.newRoll(); feel(); changed(); } }));
            }
            choices(new String[]{"12", "24", "36 frame"}, v[Gear.Rig.FRAMES] / 12 - 1, new Pick() { public void pick(int i) { set(Gear.Rig.FRAMES, (i + 1) * 12); } });
            title("PUSH / PULL");
            choices(new String[]{"Pull -1", "Box speed", "Push +1", "Push +2"}, v[Gear.Rig.PUSH] + 1, new Pick() { public void pick(int i) { set(Gear.Rig.PUSH, i - 1); } });
            title("SCAN");
            choices(Gear.SCANS, v[Gear.Rig.SCAN], into(Gear.Rig.SCAN));
            title("STOK");
            for (int i = 0; i < Gear.FILMS.length; i++) {
                final int n = i;
                String fn = Gear.name(Gear.FILMS[i]);
                int can = fn.startsWith("Kodak") ? 0xFFF2B81E : fn.startsWith("Fuji") || fn.startsWith("Superia") ? 0xFF1E8A4A : fn.startsWith("Ilford") ? 0xFFD8D8DC
                        : fn.startsWith("CineStill") ? 0xFF2A2C34 : fn.startsWith("Lomo") ? 0xFF7A4FB0 : 0xFF8A6A50;
                item(fn, "", i == 0 ? icon(GearIcon.NONE, 0, 0, 34) : icon(GearIcon.FILM, can, 0, 34), f == i, new Runnable() { public void run() { set(Gear.Rig.FILM, n); } });
            }
        } else note("Kamera ini digital atau tanpa kaset/film. Media diatur lewat Kapasitas media seperti biasa.", DIM);
    }

    private void audio() {
        title("MIKROFON");
        String[] names = Gear.names(Gear.MICS);
        for (int i = 0; i < names.length; i++) {
            final int n = i;
            item(names[i], "", icon(GearIcon.MIC, 0xFF6C9C86, i, 34), s.rig.v[Gear.Rig.MIC] == i, new Runnable() { public void run() {
                if (n == 11 && s.rig.v[Gear.Rig.XLR] == 0) refuse("Mic XLR butuh adapter XLR. Pasang adapternya dulu di bawah.");
                else set(Gear.Rig.MIC, n);
            }});
        }
        title("ADAPTER XLR");
        choices(new String[]{"Tanpa", "Pasang"}, s.rig.v[Gear.Rig.XLR], new Pick() { public void pick(int i) {
            if (i == 0 && s.rig.v[Gear.Rig.MIC] == 11) s.rig.v[Gear.Rig.MIC] = 0;
            set(Gear.Rig.XLR, i);
        }});
        title("PEREDAM ANGIN (dead cat)");
        choices(new String[]{"Tanpa", "Pasang"}, s.rig.v[Gear.Rig.MUFF], into(Gear.Rig.MUFF));
        note("Karakter mic diolah saat merekam video. Suara jadi mono.", DIM);
    }

    private void support() {
        title("SUPPORT DAN GRIP");
        tiles(Gear.names(Gear.SUPPORTS), s.rig.v[Gear.Rig.SUPPORT], new Art() { public GearIcon at(int i, int c) { return icon(GearIcon.SUPPORT, c, i, 40); } }, into(Gear.Rig.SUPPORT));
        title("MONITOR EKSTERNAL");
        tiles(Gear.MONITORS, s.rig.v[Gear.Rig.MONITOR], new Art() { public GearIcon at(int i, int c) { return icon(i == 0 ? GearIcon.NONE : GearIcon.MONITOR, c, 0, 40); } }, into(Gear.Rig.MONITOR));
        int m = s.rig.v[Gear.Rig.MONITOR];
        if (m == 0) return;
        if (m <= 2) note("SSD Samsung T7 " + m + " TB \u2248 " + m * 76 + " menit ProRes HQ 1080p (hitungan; file HP tetap MP4).", DIM);
        note("Monitor membuat baterai lebih boros. Alat bantu hanya tampil di layar, tidak ikut terekam.", DIM);
        for (int i = 0; i < Gear.ASSISTS.length - 1; i++) {
            final int bit = 1 << i;
            boolean on = (s.rig.v[Gear.Rig.ASSIST] & bit) != 0;
            item(Gear.ASSISTS[i], on ? "ON" : "OFF", icon(GearIcon.ASSIST, on ? GREEN : 0xFF8A8E96, i, 34), on, new Runnable() { public void run() { set(Gear.Rig.ASSIST, s.rig.v[Gear.Rig.ASSIST] ^ bit); } });
        }
    }
}
