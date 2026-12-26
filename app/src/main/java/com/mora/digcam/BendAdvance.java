package com.mora.digcam;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.util.Locale;

/** Layar penuh BEND ADVANCE: header di atas preview, tab dan isinya di bawah preview. */
final class BendAdvance {
    interface Host {
        void labChanged();
        void back();
        void shutter(boolean down);
        void mic();
        void sense();
        boolean micOn();
        boolean recording();
        float fps();
        void click();
        BendState bend();
        /** XY digeser: kirim ke gambar; done = simpan. */
        void morphed(boolean done);
        void undo();
        void redo();
        void mutate(float amount);
        void ab();
        void saveRecipe();
        void showCode();
        void typeCode();
        void recipes();
        void preset(int n);
        void performing(boolean on);
    }

    final View header;
    final LinearLayout body;
    private final Host host;
    private final LabView lab;
    private final RouteView route;
    private final TextView tabLab, tabRoute;
    private boolean routing;
    private int laid;
    private final MorphView morph;
    private final Extra4 more;
    private final PerformView perform;
    private boolean performing;
    private final LinearLayout jumps;
    private final ScrollView scroll;
    private final float d;
    BendLab state = new BendLab();
    int material = 1;

    void leave() { if (performing) perform(false); }

    BendAdvance(Context c, Host h) {
        host = h;
        d = c.getResources().getDisplayMetrics().density;
        header = new Header(c);
        body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(6), 0, dp(6), dp(4));
        LinearLayout tabs = new LinearLayout(c);
        tabLab = tab(c, "BEND LAB", true);
        tabRoute = tab(c, "ROUTING", false);
        tabs.addView(tabLab, new LinearLayout.LayoutParams(0, dp(44), 1));
        tabs.addView(tabRoute, new LinearLayout.LayoutParams(0, dp(44), 1));
        body.addView(tabs);
        LinearLayout bar = new LinearLayout(c);
        bar.addView(chip(c, "\u21B6 UNDO", new Runnable() { public void run() { host.undo(); } }), new LinearLayout.LayoutParams(0, dp(40), 1));
        bar.addView(chip(c, "\u21B7 REDO", new Runnable() { public void run() { host.redo(); } }), new LinearLayout.LayoutParams(0, dp(40), 1));
        jumps = new LinearLayout(c);
        String[] to = {"XY", "MUTASI", "RESEP"};
        final float[] at = {0, 352, 466};
        for (int i = 0; i < 3; i++) {
            final int n = i;
            jumps.addView(chip(c, to[i], new Runnable() { public void run() {
                scroll.smoothScrollTo(0, morph.getTop() + Math.round(at[n] * morph.getWidth() / 392f));
            }}), new LinearLayout.LayoutParams(0, dp(40), 1));
        }
        bar.addView(jumps, new LinearLayout.LayoutParams(0, dp(40), 3));
        body.addView(bar);
        scroll = new ScrollView(c);
        LinearLayout inner = new LinearLayout(c);
        inner.setOrientation(LinearLayout.VERTICAL);
        lab = new LabView(c);
        inner.addView(lab, new LinearLayout.LayoutParams(-1, -2));
        morph = new MorphView(c);
        inner.addView(morph, new LinearLayout.LayoutParams(-1, -2));
        more = new Extra4(c);
        inner.addView(more, new LinearLayout.LayoutParams(-1, -2));
        perform = new PerformView(c);
        perform.setVisibility(View.GONE);
        inner.addView(perform, new LinearLayout.LayoutParams(-1, -2));
        route = new RouteView(c);
        route.setVisibility(View.GONE);
        inner.addView(route, new LinearLayout.LayoutParams(-1, -2));
        scroll.addView(inner);
        body.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private int dp(float v) { return Math.round(v * d); }

    private TextView tab(Context c, String name, final boolean first) {
        TextView t = new TextView(c);
        t.setText(name);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(14);
        t.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            host.click();
            show(first);
        }});
        return t;
    }

    private TextView chip(Context c, String name, final Runnable r) {
        TextView t = new TextView(c);
        t.setText(name);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(12);
        t.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        t.setTextColor(0xFFF4F2EE);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0xFF45484F);
        g.setCornerRadius(dp(7));
        g.setStroke(dp(1), 0xFF8A8E96);
        t.setBackground(g);
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            host.click();
            r.run();
        }});
        return t;
    }

    private void show(boolean first) {
        performing = false;
        perform.setVisibility(View.GONE);
        lab.setVisibility(first ? View.VISIBLE : View.GONE);
        morph.setVisibility(first ? View.VISIBLE : View.GONE);
        more.setVisibility(first ? View.VISIBLE : View.GONE);
        if (first) more.build();
        jumps.setVisibility(first ? View.VISIBLE : View.INVISIBLE);
        lab.setVisibility(first ? View.VISIBLE : View.GONE);
        route.setVisibility(first ? View.GONE : View.VISIBLE);
        routing = !first;
        header.invalidate();
        scroll.scrollTo(0, 0);
        paintTab(tabLab, first);
        paintTab(tabRoute, !first);
    }

    private void paintTab(TextView t, boolean active) {
        t.setBackgroundColor(active ? 0xFF17181B : 0xFFE4E5E9);
        t.setTextColor(active ? accent() : 0xFF26282C);
    }

    void open(BendLab s) {
        state = s;
        show(true);
        more.build();
        refresh();
    }

    void refresh() {
        header.invalidate();
        lab.invalidate();
        if (performing) perform.sync(); else more.sync();
        route.invalidate();
        if (laid != state.chain.length) {
            laid = state.chain.length;
            route.requestLayout();
        }
        if (morph.auto && !host.recording()) morph.taping = morph.auto = false;
        morph.invalidate();
    }

    /** Hentikan rekam/putar gerak XY (ganti preset). */
    void stop() {
        morph.playing = morph.taping = false;
        morph.path.clear();
    }

    private boolean dark() { return material == 1 || material == 2 || material == 10; }

    private int accent() {
        int[] a = {0xFFFF5A1E, 0xFF35E08A, 0xFF9BE80C, 0xFFFF7A1E, 0xFFFF4FB8, 0xFFF0608F, 0xFF8C5AE0, 0xFF12998A, 0xFFF0588C, 0xFFE8252A};
        return a[Math.max(0, Math.min(9, material - 1))];
    }

    private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    private static void box(Canvas c, float l, float t, float r, float b, float radius, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawRoundRect(new RectF(l, t, r, b), radius, radius, p);
    }

    private static void word(Canvas c, String s, float x, float y, float size, int color, Paint.Align align) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextSize(size);
        p.setTextAlign(align);
        c.drawText(s, x, y, p);
    }

    private final class Header extends View {
        private boolean held;
        Header(Context c) { super(c); }

        @Override protected void onMeasure(int w, int h) {
            setMeasuredDimension(MeasureSpec.getSize(w), dp(52));
        }

        @Override protected void onDraw(Canvas c) {
            c.scale(d, d);
            float w = getWidth() / d;
            box(c, 8, 5, w - 8, 49, 10, dark() ? 0xCC17181B : 0xE6F1F1F3);
            int ink = dark() ? 0xFFF4F2EE : 0xFF26282C;
            box(c, 12, 8, 60, 46, 8, dark() ? 0xFF45484F : 0xFFFFFFFF);
            word(c, "\u2039", 36, 37, 34, ink, Paint.Align.CENTER);
            word(c, "BEND ADVANCE", w / 2, 27, 19, ink, Paint.Align.CENTER);
            word(c, routing ? "SIGNAL CHAIN" : "MODULATION MATRIX", w / 2, 42, 10, ink, Paint.Align.CENTER);
            p.setColor(0xFF8A8E96);
            c.drawCircle(w - 36, 27, 19, p);
            p.setColor(held ? 0xFFB8BCC4 : 0xFFEDEFF3);
            c.drawCircle(w - 36, 27, 16, p);
            p.setColor(0xFFE8251C);
            if (host.recording()) c.drawRect(w - 42, 21, w - 30, 33, p);
            else c.drawCircle(w - 36, 27, 7, p);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX() / d, w = getWidth() / d;
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                if (x > w - 64) {
                    held = true;
                    host.shutter(true);
                }
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                if (held) {
                    held = false;
                    host.shutter(false);
                } else if (a == MotionEvent.ACTION_UP && x < 68) host.back();
            }
            invalidate();
            return true;
        }
    }

    /** Ruang gambar selebar 392 satuan. */
    private final class LabView extends View {
        private static final float W = 392, COL = 46, LEFT = 66, ROW = 44;
        private static final float MATRIX = 108, BOTTOM = MATRIX + BendLab.NT * ROW, LFO_H = 250;
        private static final float H = BOTTOM + 12 + 2 * LFO_H + 64;
        private float k = 1, downX, downY;
        private int pressSource = -1, pressTarget = -1, slide = -1;
        private boolean longDone;

        private final Runnable longPress = new Runnable() { public void run() {
            if (pressSource < 0 || pressTarget < 0) return;
            longDone = true;
            depthDialog(pressSource, pressTarget);
        }};

        LabView(Context c) { super(c); }

        @Override protected void onMeasure(int w, int h) {
            int width = MeasureSpec.getSize(w);
            setMeasuredDimension(width, Math.round(H * width / W));
        }

        private int ink() { return dark() ? 0xFFF4F2EE : 0xFF26282C; }

        private void key(Canvas c, float l, float t, float r, float b, String label, boolean lit) {
            box(c, l, t, r, b, 7, lit ? accent() : dark() ? 0xFF45484F : 0xFFFFFFFF);
            word(c, label, (l + r) / 2, (t + b) / 2 + 4.5f, 12, lit ? 0xFF17181B : ink(), Paint.Align.CENTER);
        }

        @Override protected void onDraw(Canvas c) {
            BendLab s = state;
            k = getWidth() / W;
            c.scale(k, k);
            int plate = dark() ? 0xE6202226 : 0xEEECEDF0, line = dark() ? 0x33FFFFFF : 0x33000000;
            box(c, 0, 4, W, 56, 10, plate);
            key(c, 6, 8, 100, 52, s.on ? "LAB: ON" : "LAB: OFF", s.on);
            key(c, 104, 8, 190, 52, host.micOn() ? "MIC: ON" : "MIC: OFF", host.micOn());
            key(c, 194, 8, 292, 52, "SENSITIF", false);
            key(c, 296, 8, 386, 52, "PUTUS SEMUA", false);

            box(c, 0, 60, W, BOTTOM + 4, 10, plate);
            word(c, "MATRIKS  \u2022  ketuk titik = sambung, tahan = kedalaman", 8, 74, 10.5f, ink(), Paint.Align.LEFT);
            for (int i = 0; i < BendLab.NS; i++) {
                float x = LEFT + i * COL + COL / 2;
                word(c, BendLab.SOURCES[i], x, 91, 10.5f, ink(), Paint.Align.CENTER);
                box(c, x - 17, 96, x + 17, 103, 3, line);
                box(c, x - 17, 96, x - 17 + 34 * s.source[i], 103, 3, BendLab.COLORS[i]);
            }
            for (int t = 0; t < BendLab.NT; t++) {
                float top = MATRIX + t * ROW, mid = top + ROW / 2;
                box(c, 4, top, W - 4, top + 1, 0, line);
                String name = BendLab.TARGETS[t];
                int cut = name.indexOf(' ');
                if (cut < 0) word(c, name, 8, mid - 1, 11, ink(), Paint.Align.LEFT);
                else {
                    word(c, name.substring(0, cut), 8, mid - 8, 10, ink(), Paint.Align.LEFT);
                    word(c, name.substring(cut + 1), 8, mid + 3, 10, ink(), Paint.Align.LEFT);
                }
                box(c, 8, mid + 9, 60, mid + 14, 2, line);
                float now = s.connected(t) && s.on ? s.out[t] : t > 2 && s.on ? s.dasar(t) : 0;
                box(c, 8, mid + 9, 8 + 52 * now, mid + 14, 2, accent());
                if (t > 2 && s.dasar(t) > 0)
                    box(c, 8 + 52 * s.dasar(t) - 1, mid + 7, 8 + 52 * s.dasar(t) + 1, mid + 16, 0, ink());
                float last = -1;
                for (int i = 0; i < BendLab.NS; i++) if (s.depth[i][t] != 0) last = LEFT + i * COL + COL / 2;
                if (last > 0) box(c, LEFT - 4, mid - 1, last, mid + 1, 0, accent());
                for (int i = 0; i < BendLab.NS; i++) {
                    float x = LEFT + i * COL + COL / 2;
                    int v = s.depth[i][t];
                    if (v == 0) {
                        p.setColor(line);
                        c.drawCircle(x, mid, 6, p);
                    } else {
                        p.setColor(BendLab.COLORS[i] & 0x55FFFFFF);
                        c.drawCircle(x, mid, 20, p);
                        p.setColor(BendLab.COLORS[i]);
                        c.drawCircle(x, mid, 11 + 5 * Math.abs(v) / 100f, p);
                        word(c, (v > 0 ? "" : "-") + Math.abs(v), x, mid + 3.5f, 10, 0xFF101114, Paint.Align.CENTER);
                    }
                }
            }
            for (int i = 0; i < 2; i++) lfo(c, i, BOTTOM + 12 + i * LFO_H, plate, line);
            float foot = BOTTOM + 12 + 2 * LFO_H;
            box(c, 0, foot, W, foot + 58, 10, plate);
            float fps = host.fps();
            String load = fps <= 0 ? "menunggu kamera" : fps > 26 ? "ringan" : fps > 20 ? "sedang" : "berat";
            word(c, String.format(Locale.US, "Preview %.0f fps  \u2022  beban %s (perkiraan dari fps)", fps, load), 10, foot + 22, 12, ink(), Paint.Align.LEFT);
            word(c, "Ketuk nama efek untuk nilai dasar. SENTUH: geser jari di preview.", 10, foot + 40, 11, ink(), Paint.Align.LEFT);
            if (isShown()) postInvalidateDelayed(66);
        }

        private void slider(Canvas c, float y, String name, float at, String value, int line) {
            word(c, name, 10, y + 4, 11, ink(), Paint.Align.LEFT);
            box(c, 70, y - 3, 310, y + 3, 3, line);
            box(c, 70, y - 3, 70 + 240 * at, y + 3, 3, accent());
            p.setColor(ink());
            c.drawCircle(70 + 240 * at, y, 9, p);
            word(c, value, 384, y + 4, 11, ink(), Paint.Align.RIGHT);
        }

        private void lfo(Canvas c, int i, float y, int plate, int line) {
            BendLab s = state;
            BendLab.Lfo l = s.lfo[i];
            box(c, 0, y, W, y + LFO_H - 6, 10, plate);
            word(c, "LFO" + (i + 1), 10, y + 20, 15, BendLab.COLORS[i], Paint.Align.LEFT);
            box(c, 60, y + 14, 382, y + 18, 2, line);
            box(c, 60, y + 14, 60 + 322 * s.source[i], y + 18, 2, BendLab.COLORS[i]);
            for (int n = 0; n < 5; n++) key(c, 6 + n * 76.4f, y + 28, 6 + n * 76.4f + 72, y + 72, BendLab.SHAPES[n], l.shape == n);
            float rateAt = (float) (Math.log10(l.rate / .01f) / 3);
            slider(c, y + 96, l.sync ? "SYNC" : "RATE", l.sync ? l.beat / 4f : rateAt,
                    l.sync ? BendLab.BEAT_NAMES[l.beat] : String.format(Locale.US, "%.2f Hz", l.rate), line);
            slider(c, y + 140, "DEPTH", l.depth, Math.round(l.depth * 100) + "%", line);
            slider(c, y + 182, "FASE", l.phase, Math.round(l.phase * 360) + "\u00B0", line);
            key(c, 6, y + 200, 190, y + 240, l.sync ? "SYNC BPM: ON" : "SYNC BPM: OFF", l.sync);
            key(c, 196, y + 200, 386, y + 240, "KETUK TEMPO  " + Math.round(s.bpm) + " BPM", false);
        }

        private void set(int n, int which, float x) {
            BendLab.Lfo l = state.lfo[n];
            float at = Math.max(0, Math.min(1, (x - 70) / 240));
            if (which == 0) {
                if (l.sync) l.beat = Math.round(at * 4);
                else l.rate = (float) (.01 * Math.pow(10, at * 3));
            } else if (which == 1) l.depth = at;
            else l.phase = at;
        }

        private void depthDialog(final int src, final int t) {
            final int before = state.depth[src][t];
            final int[] v = {before == 0 ? 50 : before};
            percent(BendLab.SOURCES[src] + "  \u2192  " + BendLab.TARGETS[t], -100, 100, v, new Runnable() { public void run() {
                state.depth[src][t] = v[0];
                host.labChanged();
                invalidate();
            }}, new Runnable() { public void run() {
                state.depth[src][t] = before;
                host.labChanged();
                invalidate();
            }});
        }

        private void baseDialog(final int t) {
            final float before = state.dasar(t);
            final int[] v = {Math.round(before * 100)};
            percent("Nilai dasar " + BendLab.TARGETS[t], 0, 100, v, new Runnable() { public void run() {
                state.dasar(t, v[0] / 100f);
                host.labChanged();
                invalidate();
            }}, new Runnable() { public void run() {
                state.dasar(t, before);
                host.labChanged();
                invalidate();
            }});
        }

        private void percent(String title, final int min, int max, final int[] v, final Runnable apply, final Runnable undo) {
            LinearLayout col = new LinearLayout(getContext());
            col.setOrientation(LinearLayout.VERTICAL);
            final TextView label = new TextView(getContext());
            label.setGravity(Gravity.CENTER);
            label.setTextSize(20);
            label.setText(v[0] + "%");
            SeekBar b = new SeekBar(getContext());
            b.setMax(max - min);
            b.setProgress(v[0] - min);
            b.setPadding(dp(24), dp(16), dp(24), dp(8));
            b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar s, int at, boolean user) {
                    v[0] = at + min;
                    label.setText(v[0] + "%");
                    apply.run();
                }
                public void onStartTrackingTouch(SeekBar s) {}
                public void onStopTrackingTouch(SeekBar s) {}
            });
            col.addView(label);
            col.addView(b);
            AlertDialog a = Haptic.dialog(new AlertDialog.Builder(getContext()).setTitle(title).setView(col)
                    .setPositiveButton("Pakai", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int w) { apply.run(); }
                    })
                    .setNegativeButton("Batal", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int w) { undo.run(); }
                    }).create());
            a.show();
            a.getWindow().setGravity(Gravity.BOTTOM);
            a.getWindow().setDimAmount(0);
        }

        private void buzz() {
            host.click();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX() / k, y = e.getY() / k;
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                pressSource = pressTarget = slide = -1;
                longDone = false;
                downX = x;
                downY = y;
                if (y >= MATRIX && y < BOTTOM) {
                    pressTarget = (int) ((y - MATRIX) / ROW);
                    if (x >= LEFT) {
                        pressSource = Math.min(BendLab.NS - 1, (int) ((x - LEFT) / COL));
                        postDelayed(longPress, 450);
                    }
                } else if (y >= BOTTOM + 12 && y < BOTTOM + 12 + 2 * LFO_H && x > 60) {
                    int n = (int) ((y - BOTTOM - 12) / LFO_H);
                    float in = y - BOTTOM - 12 - n * LFO_H;
                    if (in >= 76 && in < 198 && x < 330) {
                        slide = n * 3 + Math.min(2, (int) ((in - 76) / 42));
                        getParent().requestDisallowInterceptTouchEvent(true);
                        set(n, slide % 3, x);
                        host.labChanged();
                    }
                }
            } else if (a == MotionEvent.ACTION_MOVE) {
                if (slide >= 0) {
                    set(slide / 3, slide % 3, x);
                    host.labChanged();
                } else if (Math.abs(x - downX) > 10 || Math.abs(y - downY) > 10) {
                    removeCallbacks(longPress);
                    longDone = true;
                }
            } else if (a == MotionEvent.ACTION_CANCEL) {
                removeCallbacks(longPress);
                pressSource = pressTarget = -1;
            } else if (a == MotionEvent.ACTION_UP) {
                removeCallbacks(longPress);
                if (!longDone && slide < 0) click(downX, downY);
                pressSource = pressTarget = -1;
            }
            invalidate();
            return true;
        }

        private void click(float x, float y) {
            BendLab s = state;
            if (y < 56) {
                buzz();
                if (x < 102) s.on = !s.on;
                else if (x < 192) host.mic();
                else if (x < 294) { host.sense(); return; }
                else s.clear();
                host.labChanged();
            } else if (pressTarget >= 0) {
                if (pressSource >= 0) {
                    s.depth[pressSource][pressTarget] = s.depth[pressSource][pressTarget] == 0 ? 60 : 0;
                    buzz();
                    host.labChanged();
                } else if (pressTarget > 2) baseDialog(pressTarget);
                else Msg.show(getContext(), "Nilai dasar " + BendLab.TARGETS[pressTarget] + " mengikuti knob di panel bend");
            } else if (y >= BOTTOM + 12 && y < BOTTOM + 12 + 2 * LFO_H) {
                int n = (int) ((y - BOTTOM - 12) / LFO_H);
                float in = y - BOTTOM - 12 - n * LFO_H;
                if (in >= 26 && in < 74) s.lfo[n].shape = Math.max(0, Math.min(4, (int) ((x - 6) / 76.4f)));
                else if (in >= 198 && x < 193) s.lfo[n].sync = !s.lfo[n].sync;
                else if (in >= 198) s.tempoTap(SystemClock.elapsedRealtime());
                else return;
                buzz();
                host.labChanged();
            }
        }
    }

    /** Rantai sinyal. Ruang gambar selebar 392 satuan. */
    private final class RouteView extends View {
        private static final float W = 392, TOP = 70, ROW = 100, IN = 48;
        private float k = 1, downX, downY;
        private int drag = -1, slide = -1;
        private boolean moved;

        RouteView(Context c) { super(c); }

        private float end() { return TOP + state.chain.length * ROW; }

        /** Awal panel feedback. */
        private float fbTop() { return end() + IN + 8; }

        private float height() { return fbTop() + 232; }

        @Override protected void onMeasure(int w, int h) {
            int width = MeasureSpec.getSize(w);
            setMeasuredDimension(width, Math.round(height() * width / W));
        }

        private int ink() { return dark() ? 0xFFF4F2EE : 0xFF26282C; }

        private void key(Canvas c, float l, float t, float r, float b, String label, boolean lit) {
            box(c, l, t, r, b, 7, lit ? accent() : dark() ? 0xFF45484F : 0xFFFFFFFF);
            word(c, label, (l + r) / 2, (t + b) / 2 + 4.5f, 12, lit ? 0xFF17181B : ink(), Paint.Align.CENTER);
        }

        private void slider(Canvas c, float l, float r, float y, float at, int line) {
            box(c, l, y - 3, r, y + 3, 3, line);
            box(c, l, y - 3, l + (r - l) * at, y + 3, 3, accent());
            p.setColor(ink());
            c.drawCircle(l + (r - l) * at, y, 9, p);
        }

        @Override protected void onDraw(Canvas c) {
            BendLab s = state;
            BendLab.Block[] chain = s.chain;
            k = getWidth() / W;
            c.scale(k, k);
            int plate = dark() ? 0xE6202226 : 0xEEECEDF0, line = dark() ? 0x33FFFFFF : 0x33000000;
            boolean solo = false;
            for (BendLab.Block b : chain) if (b.on && b.solo) solo = true;
            box(c, 0, 4, W, 64, 10, plate);
            word(c, "Sinyal mengalir dari atas ke bawah.", 10, 26, 12, ink(), Paint.Align.LEFT);
            word(c, "GARIS WARNA EDGE ZOOM RGB ada di INPUT.", 10, 46, 10.5f, ink(), Paint.Align.LEFT);
            key(c, 280, 14, 386, 56, "URUTAN ASLI", false);
            box(c, 195, 58, 197, end() + 8, 0, accent());
            for (int i = 0; i < chain.length; i++) {
                BendLab.Block b = chain[i];
                float y = TOP + i * ROW;
                boolean live = s.on && b.on && (!solo || b.solo);
                box(c, 0, y, W, y + ROW - 6, 10, i == drag ? (dark() ? 0xFF3A3D45 : 0xFFFFFFFF) : plate);
                box(c, 0, y, 5, y + ROW - 6, 2, live ? accent() : line);
                for (int n = 0; n < 3; n++) box(c, 14, y + 17 + n * 7, 34, y + 20 + n * 7, 1, ink());
                word(c, (i + 1) + "  " + BendLab.BLOCKS[b.type], 48, y + 28, 14, live ? ink() : (ink() & 0x00FFFFFF) | 0x77000000, Paint.Align.LEFT);
                key(c, 188, y + 5, 240, y + 45, b.on ? "ON" : "OFF", b.on);
                key(c, 244, y + 5, 308, y + 45, "SOLO", b.solo);
                key(c, 312, y + 5, 386, y + 45, s.count(b.type) < 2 ? "+ SALIN" : "\u2715 HAPUS", false);
                slider(c, 22, 260, y + 70, b.depth, line);
                int t = BendLab.BLOCK_TARGET[b.type];
                if (s.connected(t)) box(c, 22 + 238 * s.out[t] - 2, y + 60, 22 + 238 * s.out[t] + 2, y + 80, 1, 0xFF2D9CFF);
                word(c, Math.round(b.depth * 100) + "%", 296, y + 74, 12, ink(), Paint.Align.RIGHT);
                key(c, 312, y + 50, 386, y + 90, BendLab.CHANNELS[b.chan], b.chan > 0);
            }
            box(c, 0, end(), W, end() + IN, 10, plate);
            word(c, "OUTPUT  \u2192  preview, foto, video", 196, end() + 29, 13, ink(), Paint.Align.CENTER);
            float f = fbTop();
            box(c, 0, f, W, f + 224, 10, plate);
            word(c, "FEEDBACK  (Amount = slider blok FEEDBACK)", 10, f + 22, 12, ink(), Paint.Align.LEFT);
            String[] names = {"ZOOM", "ROTATE", "DECAY"};
            float[] at = {(s.fbZoom + 1) / 2, (s.fbRotate + 1) / 2, s.fbDecay};
            float[] val = {s.fbZoom, s.fbRotate, s.fbDecay};
            for (int i = 0; i < 3; i++) {
                float y = f + 54 + i * 44;
                word(c, names[i], 10, y + 4, 11, ink(), Paint.Align.LEFT);
                slider(c, 70, 310, y, at[i], line);
                word(c, Math.round(val[i] * 100) + "%", 384, y + 4, 11, ink(), Paint.Align.RIGHT);
            }
            key(c, 6, f + 172, 190, f + 216, s.freeze ? "BUFFER BEKU" : "FREEZE BUFFER", s.freeze);
            key(c, 196, f + 172, 386, f + 216, "CLEAR BUFFER", false);
            if (isShown()) postInvalidateDelayed(100);
        }

        private void set(float x) {
            BendLab s = state;
            if (slide >= 100) {
                float at = Math.max(0, Math.min(1, (x - 70) / 240));
                if (slide == 100) s.fbZoom = at * 2 - 1;
                else if (slide == 101) s.fbRotate = at * 2 - 1;
                else s.fbDecay = at;
            } else if (slide < s.chain.length) s.chain[slide].depth = Math.max(0, Math.min(1, (x - 22) / 238));
            host.labChanged();
        }

        private void changed() {
            host.click();
            host.labChanged();
            requestLayout();
            invalidate();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX() / k, y = e.getY() / k;
            int a = e.getActionMasked();
            BendLab s = state;
            if (a == MotionEvent.ACTION_DOWN) {
                drag = slide = -1;
                moved = false;
                downX = x;
                downY = y;
                if (y >= TOP && y < end()) {
                    int i = (int) ((y - TOP) / ROW);
                    float in = y - TOP - i * ROW;
                    if (x < 46) {
                        if (in < 46) drag = i;
                        else slide = i;
                    } else if (in >= 50 && x < 274) slide = i;
                } else if (y >= fbTop() + 32 && y < fbTop() + 164 && x > 50 && x < 330)
                    slide = 100 + Math.min(2, (int) ((y - fbTop() - 32) / 44));
                if (drag >= 0 || slide >= 0) getParent().requestDisallowInterceptTouchEvent(true);
                if (slide >= 0) set(x);
            } else if (a == MotionEvent.ACTION_MOVE) {
                if (Math.abs(x - downX) > 10 || Math.abs(y - downY) > 10) moved = true;
                if (slide >= 0) set(x);
                else if (drag >= 0) {
                    int to = Math.max(0, Math.min(s.chain.length - 1, (int) ((y - TOP) / ROW)));
                    if (to != drag) {
                        s.move(drag, to);
                        drag = to;
                        host.labChanged();
                    }
                    // gulir otomatis saat menyeret ke tepi
                    float seen = e.getY() - scroll.getScrollY();
                    if (seen < dp(36)) scroll.scrollBy(0, -dp(14));
                    else if (seen > scroll.getHeight() - dp(36)) scroll.scrollBy(0, dp(14));
                }
            } else {
                if (a == MotionEvent.ACTION_UP && !moved && drag < 0 && slide < 0) click(x, y);
                drag = slide = -1;
            }
            invalidate();
            return true;
        }

        private void click(float x, float y) {
            BendLab s = state;
            if (y < 64) {
                if (x < 280) return;
                BendLab.Block[] fresh = BendLab.defaults();
                for (BendLab.Block n : fresh)
                    for (BendLab.Block old : s.chain) if (old.type == n.type) {
                        n.depth = old.depth;
                        n.on = old.on;
                        n.chan = old.chan;
                        break;
                    }
                s.chain = fresh;
            } else if (y >= TOP && y < end()) {
                int i = (int) ((y - TOP) / ROW);
                float in = y - TOP - i * ROW;
                BendLab.Block b = s.chain[i];
                if (in < 48 && x >= 188 && x < 242) b.on = !b.on;
                else if (in < 48 && x >= 242 && x < 310) b.solo = !b.solo;
                else if (in < 48 && x >= 310) {
                    if (s.count(b.type) < 2) s.duplicate(i);
                    else s.remove(i);
                } else if (in >= 48 && x >= 310) b.chan = (b.chan + 1) % BendLab.CHANNELS.length;
                else return;
            } else if (y >= fbTop() + 168) {
                if (x < 193) s.freeze = !s.freeze;
                else s.clearBuffer = true;
            } else return;
            changed();
        }
    }

    /** XY Morph, Mutasi, Resep. Ruang gambar 392 x 586. */
    private final class MorphView extends View {
        private static final float W = 392, H = 586, L = 76, T = 40, SIDE = 240;
        private float k = 1, downX, downY;
        float amount = .3f;
        private int grab;
        private boolean moved;
        boolean playing, taping, auto;
        /** Jalur gerak: {milidetik, x, y}. */
        final java.util.ArrayList<float[]> path = new java.util.ArrayList<float[]>();
        private long started;
        private int step;
        private final android.os.Handler clock = new android.os.Handler(android.os.Looper.getMainLooper());

        private final Runnable play = new Runnable() { public void run() {
            clock.removeCallbacks(this);
            if (!playing || path.size() < 2) return;
            float length = path.get(path.size() - 1)[0] + 200;
            float now = (SystemClock.elapsedRealtime() - started) % (long) length;
            if (step >= path.size() || path.get(step)[0] > now) step = 0;
            while (step + 1 < path.size() && path.get(step + 1)[0] <= now) step++;
            float[] a = path.get(step);
            move(a[1], a[2]);
            invalidate();
            clock.postDelayed(this, 33);
        }};

        MorphView(Context c) { super(c); }

        @Override protected void onMeasure(int w, int h) {
            int width = MeasureSpec.getSize(w);
            setMeasuredDimension(width, Math.round(H * width / W));
        }

        private int ink() { return dark() ? 0xFFF4F2EE : 0xFF26282C; }

        private void key(Canvas c, float l, float t, float r, float b, String label, boolean lit) {
            box(c, l, t, r, b, 7, lit ? accent() : dark() ? 0xFF45484F : 0xFFFFFFFF);
            word(c, label, (l + r) / 2, (t + b) / 2 + 4.5f, 12, lit ? 0xFF17181B : ink(), Paint.Align.CENTER);
        }

        @Override protected void onDraw(Canvas c) {
            BendLab s = state;
            k = getWidth() / W;
            c.scale(k, k);
            int plate = dark() ? 0xE6202226 : 0xEEECEDF0, line = dark() ? 0x33FFFFFF : 0x33000000;
            box(c, 0, 4, W, 342, 10, plate);
            int n = Morph.filled(s.corner);
            word(c, n < 2 ? "XY MORPH  \u2022  isi minimal 2 sudut (" + n + "/2)" : "XY MORPH  \u2022  geser titik untuk mencampur", 10, 25, 12, ink(), Paint.Align.LEFT);
            box(c, L, T, L + SIDE, T + SIDE, 8, 0xFF101114);
            for (int i = 1; i < 4; i++) {
                box(c, L + i * 60, T, L + i * 60 + 1, T + SIDE, 0, 0x33FFFFFF);
                box(c, L, T + i * 60, L + SIDE, T + i * 60 + 1, 0, 0x33FFFFFF);
            }
            for (int i = 0; i < path.size(); i += 2) {
                p.setColor(0x88FFFFFF);
                c.drawCircle(L + path.get(i)[1] * SIDE, T + path.get(i)[2] * SIDE, 2, p);
            }
            float px = L + s.padX * SIDE, py = T + s.padY * SIDE;
            p.setColor(accent() & 0x55FFFFFF);
            c.drawCircle(px, py, 20, p);
            p.setColor(n < 2 ? 0xFF777A82 : accent());
            c.drawCircle(px, py, 10, p);
            String[] name = {"A", "B", "C", "D"};
            for (int i = 0; i < 4; i++) {
                float x = i % 2 == 0 ? 6 : 322, y = i < 2 ? T : T + SIDE - 56;
                key(c, x, y, x + 64, y + 56, name[i] + (s.corner[i] != null ? " \u2713" : " isi"), s.corner[i] != null);
            }
            word(c, "ketuk A-D =", 38, 150, 10, ink(), Paint.Align.CENTER);
            word(c, "simpan nilai", 38, 163, 10, ink(), Paint.Align.CENTER);
            word(c, "sekarang", 38, 176, 10, ink(), Paint.Align.CENTER);
            key(c, 6, 290, 132, 334, taping ? "STOP REKAM" : "REKAM GERAK", taping);
            key(c, 136, 290, 256, 334, playing ? "STOP PUTAR" : "PUTAR GERAK", playing);
            key(c, 260, 290, 386, 334, "KOSONGKAN", false);

            box(c, 0, 350, W, 456, 10, plate);
            word(c, "MUTASI  " + Math.round(amount * 100) + "%", 10, 372, 12, ink(), Paint.Align.LEFT);
            box(c, 120, 365, 372, 371, 3, line);
            box(c, 120, 365, 120 + 252 * amount, 371, 3, accent());
            p.setColor(ink());
            c.drawCircle(120 + 252 * amount, 368, 9, p);
            key(c, 6, 394, 262, 444, "MUTASI LAGI", true);
            key(c, 268, 394, 386, 444, "A / B", false);

            box(c, 0, 464, W, 584, 10, plate);
            word(c, "RESEP DNA", 10, 484, 12, ink(), Paint.Align.LEFT);
            key(c, 6, 490, 193, 532, "SIMPAN RESEP", false);
            key(c, 199, 490, 386, 532, "KODE & QR", false);
            key(c, 6, 538, 193, 578, "MASUKKAN KODE", false);
            key(c, 199, 538, 386, 578, "RESEP TERSIMPAN", false);
        }

        private void move(float x, float y) {
            state.padX = x;
            state.padY = y;
            float[] v = Morph.mix(state.corner, x, y);
            if (v != null) {
                Morph.set(host.bend(), state, v);
                host.morphed(false);
            }
        }

        private void touchPad(float x, float y) {
            float u = Math.max(0, Math.min(1, (x - L) / SIDE)), v = Math.max(0, Math.min(1, (y - T) / SIDE));
            playing = false;
            // saat video direkam, gerakan ikut dicatat otomatis
            if (auto && !host.recording()) taping = auto = false;
            if (!taping && host.recording()) begin(true);
            if (taping && path.size() < 3000) path.add(new float[]{SystemClock.elapsedRealtime() - started, u, v});
            move(u, v);
        }

        private void begin(boolean byVideo) {
            path.clear();
            taping = true;
            auto = byVideo;
            started = SystemClock.elapsedRealtime();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX() / k, y = e.getY() / k;
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                grab = 0;
                moved = false;
                downX = x;
                downY = y;
                if (x >= L && x <= L + SIDE && y >= T && y <= T + SIDE) grab = 1;
                else if (x > 100 && y >= 352 && y < 392) grab = 2;
                if (grab > 0) getParent().requestDisallowInterceptTouchEvent(true);
            }
            if (Math.abs(x - downX) > 10 || Math.abs(y - downY) > 10) moved = true;
            if (grab == 1 && a != MotionEvent.ACTION_CANCEL) {
                touchPad(x, y);
                if (a == MotionEvent.ACTION_UP) host.morphed(true);
            } else if (grab == 2) amount = Math.max(.01f, Math.min(1, (x - 120) / 252));
            else if (a == MotionEvent.ACTION_UP && !moved) click(x, y);
            invalidate();
            return true;
        }

        private void click(float x, float y) {
            host.click();
            if (y >= T && y <= T + SIDE && (x < 72 || x > 320)) {
                boolean top = y < T + 60, bottom = y > T + SIDE - 60;
                if (!top && !bottom) return;
                int i = (bottom ? 2 : 0) + (x > 320 ? 1 : 0);
                state.corner[i] = Morph.get(host.bend(), state);
                host.labChanged();
            } else if (y >= 290 && y < 340) {
                if (x < 134) {
                    playing = false;
                    if (taping) taping = false;
                    else begin(false);
                } else if (x < 258) {
                    taping = false;
                    if (playing) {
                        playing = false;
                        host.morphed(true);
                    } else if (path.size() > 1 && Morph.filled(state.corner) >= 2) {
                        playing = true;
                        started = SystemClock.elapsedRealtime();
                        step = 0;
                        play.run();
                    } else Msg.show(getContext(), "Isi 2 sudut, lalu rekam gerakan dulu");
                } else {
                    playing = taping = false;
                    path.clear();
                    for (int i = 0; i < 4; i++) state.corner[i] = null;
                    host.labChanged();
                }
            } else if (y >= 394 && y < 448) {
                playing = false;
                if (x < 265) host.mutate(amount);
                else host.ab();
            } else if (y >= 488 && y < 535) {
                if (x < 196) host.saveRecipe();
                else host.showCode();
            } else if (y >= 535 && y < 582) {
                playing = false;
                if (x < 196) host.typeCode();
                else host.recipes();
            }
        }
    }

    /** Kumpulan kontrol bawaan Android, dipakai bagian Tahap 4. */
    private class Sheet extends LinearLayout {
        private final java.util.ArrayList<Runnable> syncers = new java.util.ArrayList<Runnable>();

        Sheet(Context c) {
            super(c);
            setOrientation(VERTICAL);
        }

        void reset() {
            removeAllViews();
            syncers.clear();
        }

        void sync() { for (Runnable r : syncers) r.run(); }

        TextView title(String s) {
            TextView t = new TextView(getContext());
            t.setText(s);
            t.setTextColor(accent());
            t.setTextSize(13);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setPadding(dp(10), dp(12), dp(10), dp(4));
            t.setBackgroundColor(0xE6202226);
            addView(t, new LayoutParams(-1, -2));
            return t;
        }

        void slider(final String name, final int max, final java.util.concurrent.Callable<Integer> get, final Put put) {
            LinearLayout row = new LinearLayout(getContext());
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundColor(0xE6202226);
            final TextView label = new TextView(getContext());
            label.setTextColor(0xFFF4F2EE);
            label.setTextSize(11);
            label.setPadding(dp(10), 0, 0, 0);
            row.addView(label, new LayoutParams(dp(104), -2));
            final SeekBar b = new SeekBar(getContext());
            b.setMax(max);
            row.addView(b, new LayoutParams(0, dp(44), 1));
            final Runnable sync = new Runnable() { public void run() {
                try {
                    int v = get.call();
                    if (b.getProgress() != v) b.setProgress(v);
                    label.setText(name + "  " + v);
                } catch (Exception ignored) {}
            }};
            syncers.add(sync);
            sync.run();
            b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar s, int v, boolean user) {
                    if (!user) return;
                    put.put(v);
                    label.setText(name + "  " + v);
                }
                public void onStartTrackingTouch(SeekBar s) {}
                public void onStopTrackingTouch(SeekBar s) { host.labChanged(); }
            });
            addView(row, new LayoutParams(-1, -2));
        }

        /** Baris tombol: nama dan aksi berpasangan. */
        void buttons(Object... pairs) {
            LinearLayout row = new LinearLayout(getContext());
            row.setBackgroundColor(0xE6202226);
            row.setPadding(dp(4), dp(3), dp(4), dp(3));
            for (int i = 0; i < pairs.length; i += 2) {
                final Object name = pairs[i];
                final Runnable act = (Runnable) pairs[i + 1];
                final TextView t = chip(getContext(), "", act);
                LayoutParams lp = new LayoutParams(0, dp(46), 1);
                lp.setMargins(dp(3), 0, dp(3), 0);
                row.addView(t, lp);
                Runnable sync = new Runnable() { public void run() {
                    t.setText(name instanceof Label ? ((Label) name).text() : (String) name);
                }};
                syncers.add(sync);
                sync.run();
            }
            addView(row, new LayoutParams(-1, -2));
        }
    }

    interface Put { void put(int v); }

    interface Label { String text(); }

    private static java.util.concurrent.Callable<Integer> num(final Get g) {
        return new java.util.concurrent.Callable<Integer>() { public Integer call() { return Math.round(g.get()); }};
    }

    interface Get { float get(); }

    /** Datamosh, pixel sort, telat kanal, scanline, makro, perform, preset. */
    private final class Extra4 extends Sheet {
        Extra4(Context c) { super(c); }

        private void depth(final String name, final int t) {
            slider(name, 100, num(new Get() { public float get() { return state.dasar(t) * 100; }}), new Put() { public void put(int v) {
                state.dasar(t, v / 100f);
                host.labChanged();
            }});
        }

        private void macroRow(final int i) {
            slider(state.macros[i].name, 100, num(new Get() { public float get() { return state.macros[i].value * 100; }}), new Put() { public void put(int v) {
                state.macro(i, v / 100f);
                host.labChanged();
                sync();
            }});
        }

        void build() {
            reset();
            title("PRESET & PERFORM");
            buttons("PRESET LAB (12)", new Runnable() { public void run() { pickPreset(); }},
                    "MODE PERFORM", new Runnable() { public void run() { perform(true); }});
            title("MAKRO  (satu knob, banyak efek)");
            for (int i = 0; i < 4; i++) macroRow(i);
            buttons("EDIT MAKRO", new Runnable() { public void run() { editMacro(); }});
            title("DATAMOSH  (tiruan, bukan mosh codec)");
            depth("TAHAN", BendLab.MOSH);
            slider("BLOOM", 100, num(new Get() { public float get() { return state.bloom * 100; }}), new Put() { public void put(int v) { state.bloom = v / 100f; }});
            slider("MELT", 100, num(new Get() { public float get() { return state.melt * 100; }}), new Put() { public void put(int v) { state.melt = v / 100f; }});
            buttons("PUKUL BUFFER", new Runnable() { public void run() { pukul(); }});
            title("PIXEL SORT");
            depth("PANJANG", BendLab.SORT);
            slider("AMBANG", 100, num(new Get() { public float get() { return state.sortLimit * 100; }}), new Put() { public void put(int v) {
                state.sortLimit = v / 100f;
                host.labChanged();
            }});
            buttons(new Label() { public String text() { return "ARAH: " + new String[]{"BAWAH", "ATAS", "KANAN", "KIRI"}[state.sortDir]; }},
                    new Runnable() { public void run() { state.sortDir = (state.sortDir + 1) % 4; changed(); }},
                    new Label() { public String text() { return state.sortDark ? "BAGIAN GELAP" : "BAGIAN TERANG"; }},
                    new Runnable() { public void run() { state.sortDark = !state.sortDark; changed(); }});
            title("TELAT FRAME PER KANAL  (0-12)");
            slider("MERAH", 12, num(new Get() { public float get() { return state.delayR; }}), new Put() { public void put(int v) { state.delayR = v; host.labChanged(); }});
            slider("HIJAU", 12, num(new Get() { public float get() { return state.delayG; }}), new Put() { public void put(int v) { state.delayG = v; host.labChanged(); }});
            slider("BIRU", 12, num(new Get() { public float get() { return state.delayB; }}), new Put() { public void put(int v) { state.delayB = v; host.labChanged(); }});
            title("SCANLINE GEOMETRY");
            depth("CRT", BendLab.CRT);
            depth("BARREL", BendLab.BARREL);
            depth("GELOMBANG V", BendLab.WAVEV);
            depth("GELOMBANG H", BendLab.WAVEH);
            depth("ROLLING", BendLab.ROLL);
        }

        private void changed() {
            host.labChanged();
            sync();
        }
    }

    private void pukul() {
        state.hit = 1.6f;
        host.labChanged();
    }

    private void pickPreset() {
        Haptic.dialog(new AlertDialog.Builder(body.getContext()).setTitle("Preset Bend Lab").setItems(BendLab.PRESETS, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) { host.preset(w); }
        }).show());
    }

    private void editMacro() {
        final String[] names = new String[4];
        for (int i = 0; i < 4; i++) names[i] = state.macros[i].name;
        Haptic.dialog(new AlertDialog.Builder(body.getContext()).setTitle("Edit makro").setItems(names, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) { editMacro(w); }
        }).show());
    }

    /** Centang efek yang digerakkan; rentang diambil dari nilai efek sekarang (dari 0 sampai nilai itu). */
    private void editMacro(final int i) {
        final BendLab.Macro m = state.macros[i];
        final Context c = body.getContext();
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(8), dp(16), 0);
        final EditText name = new EditText(c);
        name.setText(m.name);
        name.setSingleLine(true);
        col.addView(name);
        TextView hint = new TextView(c);
        hint.setText("Centang efek. DARI = nilai saat knob 0, SAMPAI = nilai saat knob penuh (0-100).");
        col.addView(hint);
        final int[] targets = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18};
        final CheckBox[] on = new CheckBox[BendLab.NT];
        final EditText[] lo = new EditText[BendLab.NT], hi = new EditText[BendLab.NT];
        for (int t : targets) {
            if (t < 2) continue;
            float[] link = null;
            for (float[] l : m.links) if ((int) l[0] == t) link = l;
            LinearLayout row = new LinearLayout(c);
            on[t] = new CheckBox(c);
            on[t].setText(BendLab.TARGETS[t]);
            on[t].setChecked(link != null);
            row.addView(on[t], new LinearLayout.LayoutParams(0, -2, 1));
            lo[t] = number(c, link == null ? 0 : Math.round(link[1] * 100));
            hi[t] = number(c, link == null ? 80 : Math.round(link[2] * 100));
            row.addView(lo[t], new LinearLayout.LayoutParams(dp(48), -2));
            row.addView(hi[t], new LinearLayout.LayoutParams(dp(48), -2));
            col.addView(row);
        }
        ScrollView sc = new ScrollView(c);
        sc.addView(col);
        Haptic.dialog(new AlertDialog.Builder(c).setTitle("Makro " + (i + 1)).setView(sc)
                .setPositiveButton("Simpan", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String n = name.getText().toString().trim();
                        if (n.length() > 0) m.name = n.length() > 12 ? n.substring(0, 12) : n;
                        m.links.clear();
                        for (int t = 2; t < BendLab.NT; t++)
                            if (on[t].isChecked()) m.links.add(new float[]{t, value(lo[t]), value(hi[t])});
                        host.labChanged();
                        if (!performing) more.build();
                    }
                }).setNegativeButton("Batal", null).show());
    }

    private static EditText number(Context c, int v) {
        EditText e = new EditText(c);
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        e.setText(String.valueOf(v));
        e.setSelectAllOnFocus(true);
        return e;
    }

    private static float value(EditText e) {
        try { return Math.max(0, Math.min(100, Integer.parseInt(e.getText().toString()))) / 100f; }
        catch (NumberFormatException x) { return 0; }
    }

    private void perform(boolean open) {
        performing = open;
        lab.setVisibility(open ? View.GONE : View.VISIBLE);
        morph.setVisibility(open ? View.GONE : View.VISIBLE);
        more.setVisibility(open ? View.GONE : View.VISIBLE);
        perform.setVisibility(open ? View.VISIBLE : View.GONE);
        if (open) perform.build();
        else more.build();
        scroll.scrollTo(0, 0);
        host.performing(open);
    }

    /** Panggung: XY pad, 4 makro, Pukul, Freeze, Mutasi. */
    private final class PerformView extends Sheet {
        private View pad;

        PerformView(Context c) { super(c); }

        void build() {
            reset();
            LinearLayout top = new LinearLayout(getContext());
            top.setBackgroundColor(0xE6202226);
            pad = new View(getContext()) {
                @Override protected void onDraw(Canvas c) {
                    int w = getWidth(), h = getHeight();
                    box(c, 0, 0, w, h, dp(8), 0xFF101114);
                    box(c, w / 2, 0, w / 2 + 1, h, 0, 0x33FFFFFF);
                    box(c, 0, h / 2, w, h / 2 + 1, 0, 0x33FFFFFF);
                    p.setColor(accent());
                    c.drawCircle(state.padX * w, state.padY * h, dp(12), p);
                    word(c, Morph.filled(state.corner) < 2 ? "isi sudut A-D di Bend Lab" : "XY", w / 2, dp(16), dp(11), 0xFFF4F2EE, Paint.Align.CENTER);
                }
                @Override public boolean onTouchEvent(MotionEvent e) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                    morph.touchPad(76 + e.getX() / getWidth() * 240, 40 + e.getY() / getHeight() * 240);
                    if (e.getActionMasked() == MotionEvent.ACTION_UP) host.morphed(true);
                    invalidate();
                    return true;
                }
            };
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(150), 1);
            lp.setMargins(dp(8), dp(8), dp(8), dp(8));
            top.addView(pad, lp);
            addView(top);
            for (int i = 0; i < 4; i++) {
                final int n = i;
                slider(state.macros[i].name, 100, num(new Get() { public float get() { return state.macros[n].value * 100; }}), new Put() { public void put(int v) {
                    state.macro(n, v / 100f);
                    host.labChanged();
                }});
            }
            buttons("PUKUL", new Runnable() { public void run() { pukul(); }},
                    new Label() { public String text() { return state.freeze ? "BEKU \u2713" : "FREEZE"; }},
                    new Runnable() { public void run() { state.freeze = !state.freeze; host.labChanged(); perform.sync(); }},
                    "MUTASI", new Runnable() { public void run() { host.mutate(morph.amount); perform.sync(); }},
                    "KELUAR", new Runnable() { public void run() { perform(false); }});
        }

        @Override void sync() {
            super.sync();
            if (pad != null) pad.invalidate();
        }
    }
}
