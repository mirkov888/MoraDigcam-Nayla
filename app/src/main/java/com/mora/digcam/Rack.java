package com.mora.digcam;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.*;
import java.util.ArrayList;
import java.util.Locale;

/** RAK MEDIA: lemari kolektor tiga tingkat, tiap preset berupa benda fisik. */
final class Rack extends LinearLayout {
    interface Pick {
        void insert(int i);
        void close();
        /** Sisa kapasitas; -1 = tanpa batas. */
        int left(int i);
        void refill(int i);
        /** Buka menu Animal Easter Eggs. */
        void zoo();
        /** Buka Simulasi Rakit Tape Cam. */
        void rakit();
    }

    private final float d;
    private final Pick cb;
    private final int installed;
    private int tab, selected;
    private String query = "";
    private final Shelf shelf;
    private final ScrollView scroll;
    private final TextView[] tabs = new TextView[MediaKind.TABS.length];
    private TextView zooButton;
    /** Saringan kelompok di dalam tab; null = semua. */
    private String group;
    private LinearLayout chips;
    private HorizontalScrollView chipScroll;
    /** Saringan merek di tab FOTO dan VIDEO; null = semua. */
    private String brand;
    private LinearLayout brandChips;
    private HorizontalScrollView brandScroll;
    private final TextView name, detail, go;
    private final View thumb;

    Rack(Context c, int current, boolean inserted, int tab, final Pick cb) {
        super(c);
        this.cb = cb;
        installed = inserted ? current : -1;
        d = c.getResources().getDisplayMetrics().density;
        this.tab = tab;
        selected = MediaKind.tab(Preset.ALL[current]) == tab ? current : -1;
        setOrientation(VERTICAL);
        setBackgroundColor(0xFF17100B);
        setClickable(true);
        setElevation(px(20));
        setFocusableInTouchMode(true);

        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(px(12), px(6), px(4), 0);
        head.addView(label(c, "RAK MEDIA", 19, 0xFFF4E6CF), new LayoutParams(-2, -2));
        final EditText search = new EditText(c);
        search.setHint("cari preset...");
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setTextColor(0xFFF4E6CF);
        search.setHintTextColor(0xFF9A8670);
        search.setBackground(pill(0xFF2E2116, 0xFF2E2116));
        search.setPadding(px(14), 0, px(14), 0);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int n) {}
            public void onTextChanged(CharSequence s, int a, int b, int n) {}
            public void afterTextChanged(Editable s) {
                query = s.toString().trim().toUpperCase(Locale.US);
                selected = -1;
                fill();
            }
        });
        LayoutParams sp = new LayoutParams(0, px(44), 1);
        sp.setMargins(px(12), 0, px(4), 0);
        head.addView(search, sp);
        TextView close = label(c, "\u2715", 20, 0xFFF4E6CF);
        close.setOnClickListener(new OnClickListener() { public void onClick(View v) { cb.close(); } });
        head.addView(close, new LayoutParams(px(48), px(48)));
        addView(head);

        LinearLayout bar = new LinearLayout(c);
        bar.setPadding(px(6), px(4), px(6), px(4));
        for (int i = 0; i < tabs.length; i++) {
            final int n = i;
            tabs[i] = label(c, MediaKind.TABS[i], 11, 0xFFF4E6CF);
            tabs[i].setOnClickListener(new OnClickListener() { public void onClick(View v) {
                Rack.this.tab = n;
                group = null;
                brand = null;
                selected = -1;
                fill();
                scroll.scrollTo(0, 0);
            }});
            LayoutParams p = new LayoutParams(0, px(44), 1);
            p.setMargins(px(2), 0, px(2), 0);
            bar.addView(tabs[i], p);
        }
        addView(bar);

        chips = new LinearLayout(c);
        chips.setPadding(px(6), 0, px(6), 0);
        chipScroll = new HorizontalScrollView(c);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.addView(chips);
        addView(chipScroll, new LayoutParams(-1, -2));

        brandChips = new LinearLayout(c);
        brandChips.setPadding(px(6), 0, px(6), 0);
        brandScroll = new HorizontalScrollView(c);
        brandScroll.setHorizontalScrollBarEnabled(false);
        brandScroll.addView(brandChips);
        addView(brandScroll, new LayoutParams(-1, -2));

        zooButton = label(c, "ANIMAL EASTER EGGS  \u25B8", 13, 0xFF2A1230);
        zooButton.setBackground(pill(0xFFFFC6DA, 0xFFE79BC4));
        zooButton.setOnClickListener(new OnClickListener() { public void onClick(View v) { cb.zoo(); } });
        LayoutParams zp = new LayoutParams(-1, px(44));
        zp.setMargins(px(8), px(2), px(8), px(4));
        addView(zooButton, zp);
        TextView rakitButton = label(c, "SIMULASI RAKIT TAPE CAM  \u25B8", 14, 0xFF1A0E04);
        rakitButton.setBackground(pill(0xFFFF7A1A, 0xFFDB5A10));
        rakitButton.setOnClickListener(new OnClickListener() { public void onClick(View v) { cb.rakit(); } });
        LayoutParams rp = new LayoutParams(-1, px(48));
        rp.setMargins(px(8), px(2), px(8), px(6));
        addView(rakitButton, rp);

        scroll = new ScrollView(c);
        shelf = new Shelf(c);
        scroll.addView(shelf);
        addView(scroll, new LayoutParams(-1, 0, 1));

        LinearLayout foot = new LinearLayout(c);
        foot.setOrientation(VERTICAL);
        foot.setBackgroundColor(0xFF241A12);
        foot.setPadding(px(12), px(8), px(12), px(10));
        name = label(c, "", 16, 0xFFFFC27A);
        detail = label(c, "", 12, 0xFFD8C8B0);
        detail.setLines(2);
        go = label(c, "", 15, 0xFF1A0E04);
        go.setOnClickListener(new OnClickListener() { public void onClick(View v) {
            if (selected < 0) return;
            if (cb.left(selected) == 0) {
                cb.refill(selected);
                fill();
            } else if (selected != installed) cb.insert(selected);
        }});
        thumb = new View(c) {
            @Override protected void onDraw(Canvas canvas) {
                if (selected >= 0) MediaArt.draw(canvas, Preset.ALL[selected], getWidth() / 2f, getHeight() * .94f, getWidth() * .84f);
            }
        };
        LinearLayout info = new LinearLayout(c);
        info.setGravity(Gravity.CENTER_VERTICAL);
        info.addView(thumb, new LayoutParams(px(68), px(68)));
        LinearLayout words = new LinearLayout(c);
        words.setOrientation(VERTICAL);
        name.setGravity(Gravity.LEFT);
        detail.setGravity(Gravity.LEFT);
        words.addView(name);
        words.addView(detail);
        LayoutParams wp = new LayoutParams(0, -2, 1);
        wp.setMargins(px(10), 0, 0, 0);
        info.addView(words, wp);
        foot.addView(info);
        LayoutParams gp = new LayoutParams(-1, px(48));
        gp.setMargins(0, px(6), 0, 0);
        foot.addView(go, gp);
        addView(foot);
        fill();
    }

    private void fill() {
        for (int i = 0; i < tabs.length; i++)
            tabs[i].setBackground(pill(query.length() == 0 && i == tab ? 0xFFFFA53A : 0xFF4A3524, query.length() == 0 && i == tab ? 0xFFDB6A10 : 0xFF2C1E13));
        shelf.items.clear();
        zooButton.setVisibility(tab == 3 && query.length() == 0 ? VISIBLE : GONE);
        // pencarian mencari di semua tab
        for (int i = 0; i < Preset.ALL.length; i++) {
            Preset p = Preset.ALL[i];
            // saringan merek menampilkan semua kamera merek itu, foto maupun video
            boolean show = query.length() > 0 ? (p.name + " " + Collection.brandOf(p) + " " + p.brand + " " + p.year
                    + " " + p.info + " " + p.spec + " " + p.group + " " + MediaKind.format(p)).toUpperCase(Locale.US).contains(query)
                    : brand != null && tab < 2 ? brand.equalsIgnoreCase(Collection.brandOf(p))
                    : MediaKind.tab(p) == tab && (group == null || group.equals(p.group));
            if (show) shelf.items.add(i);
        }
        shelf.requestLayout();
        shelf.invalidate();
        fillChips();
        fillBrands();
        panel();
    }

    private void fillChips() {
        chips.removeAllViews();
        java.util.LinkedHashSet<String> groups = new java.util.LinkedHashSet<String>();
        for (Preset p : Preset.ALL) if (MediaKind.tab(p) == tab) groups.add(p.group);
        chipScroll.setVisibility(query.length() == 0 && brand == null && groups.size() > 1 ? VISIBLE : GONE);
        ArrayList<String> list = new ArrayList<String>();
        list.add(null);
        list.addAll(groups);
        for (final String g : list) {
            TextView t = label(getContext(), g == null ? "SEMUA" : g, 12, 0xFFF4E6CF);
            boolean on = g == null ? group == null : g.equals(group);
            t.setBackground(pill(on ? 0xFFFFA53A : 0xFF3A2A1C, on ? 0xFFDB6A10 : 0xFF2C1E13));
            t.setPadding(px(14), 0, px(14), 0);
            t.setOnClickListener(new OnClickListener() { public void onClick(View v) {
                group = g;
                selected = -1;
                fill();
                scroll.scrollTo(0, 0);
            }});
            LayoutParams lp = new LayoutParams(-2, px(44));
            lp.setMargins(px(3), 0, px(3), px(4));
            chips.addView(t, lp);
        }
    }

    private void fillBrands() {
        brandChips.removeAllViews();
        brandScroll.setVisibility(query.length() == 0 && tab < 2 ? VISIBLE : GONE);
        ArrayList<String> list = new ArrayList<String>();
        list.add(null);
        for (String b : Collection.BRANDS) list.add(b);
        for (final String b : list) {
            TextView t = label(getContext(), b == null ? "Semua merek" : b, 12, 0xFFF4E6CF);
            boolean on = b == null ? brand == null : b.equals(brand);
            t.setBackground(pill(on ? 0xFF4E9BD8 : 0xFF2A3038, on ? 0xFF24679F : 0xFF1C2127));
            t.setPadding(px(14), 0, px(14), 0);
            t.setOnClickListener(new OnClickListener() { public void onClick(View v) {
                brand = b;
                group = null;
                selected = -1;
                fill();
                scroll.scrollTo(0, 0);
            }});
            LayoutParams lp = new LayoutParams(-2, px(44));
            lp.setMargins(px(3), 0, px(3), px(4));
            brandChips.addView(t, lp);
        }
    }

    private void panel() {
        boolean can = selected >= 0;
        thumb.invalidate();
        if (!can) {
            name.setText(shelf.items.isEmpty() ? "Tidak ada yang cocok" : "Ketuk media di rak");
            detail.setText(shelf.items.size() + " media");
            go.setText("MASUKKAN KE KAMERA");
        } else {
            Preset p = Preset.ALL[selected];
            int left = cb.left(selected);
            name.setText(p.name);
            detail.setText(MediaKind.format(p) + (left >= 0 ? "  \u00B7  " + MediaKind.left(p, left) : "")
                    + (MediaKind.photo(p) && MediaKind.video(p) ? "  \u00B7  foto & video" : MediaKind.photo(p) ? "  \u00B7  foto" : "  \u00B7  video") + "\n" + p.info);
            go.setText(left == 0 ? "HABIS \u00B7 ISI ULANG" : selected == installed ? "SUDAH TERPASANG" : "MASUKKAN KE KAMERA");
            can = left == 0 || selected != installed;
        }
        go.setBackground(pill(can ? 0xFFFFB04A : 0xFF7A6854, can ? 0xFFEC7A14 : 0xFF554638));
    }

    private GradientDrawable pill(int top, int bottom) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        g.setCornerRadius(px(12));
        g.setStroke(px(1), 0x40FFE0B0);
        return g;
    }

    private int px(float v) { return Math.round(v * d); }

    private static TextView label(Context c, String s, float size, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        t.setGravity(Gravity.CENTER);
        return t;
    }

    /** Rak digambar sendiri; hanya tingkat yang terlihat yang digambar. */
    private final class Shelf extends View {
        final ArrayList<Integer> items = new ArrayList<Integer>();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Rect clip = new Rect();
        private float downX, downY;

        Shelf(Context c) { super(c); }

        private float rowH() { return Math.max(150 * d, scroll.getHeight() / 3f); }

        @Override protected void onMeasure(int w, int h) {
            int rows = Math.max(3, (items.size() + 2) / 3);
            setMeasuredDimension(MeasureSpec.getSize(w), Math.round(rows * rowH()));
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            post(new Runnable() { public void run() { requestLayout(); } });
        }

        @Override protected void onDraw(Canvas c) {
            c.getClipBounds(clip);
            float w = getWidth(), rh = rowH();
            int rows = Math.round(getHeight() / rh);
            for (int r = Math.max(0, (int) (clip.top / rh)); r < rows && r * rh < clip.bottom; r++) {
                float top = r * rh;
                wall(c, top, w, rh);
                for (int k = 0; k < 3; k++) {
                    int at = r * 3 + k;
                    if (at >= items.size()) break;
                    item(c, items.get(at), 7 * d + (w - 14 * d) * k / 3, top, (w - 14 * d) / 3, rh);
                }
                // tiang samping lemari
                for (int side = 0; side < 2; side++) {
                    float x = side == 0 ? 0 : w - 9 * d;
                    fade(c, x, top, x + 9 * d, top + rh, true, 0xFF3A2210, 0xFF9A6A3A, 0xFF2E1A0B);
                }
            }
        }

        private void fade(Canvas c, float l, float t, float r, float b, boolean across, int... col) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF000000);
            p.setShader(new LinearGradient(l, t, across ? r : l, across ? t : b, col, null, Shader.TileMode.CLAMP));
            c.drawRect(l, t, r, b, p);
            p.setShader(null);
        }

        /** Satu tingkat lemari: dinding belakang, lampu hangat, dan papan kayu. */
        private void wall(Canvas c, float top, float w, float rh) {
            float plank = top + rh - 54 * d;
            fade(c, 0, top, w, plank, false, 0xFF2A1A10, 0xFF3B2617, 0xFF1C110A);
            p.setStyle(Paint.Style.FILL);
            for (float x = w / 8; x < w; x += w / 8) {
                p.setColor(0x40000000);
                c.drawRect(x, top, x + 1.5f * d, plank, p);
                p.setColor(0x14FFE0B0);
                c.drawRect(x + 1.5f * d, top, x + 2.5f * d, plank, p);
            }
            // cahaya lampu dari atas
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(w / 2, top, w * .62f, 0x70FFC878, 0x00FFC878, Shader.TileMode.CLAMP));
            c.drawRect(0, top, w, plank, p);
            p.setShader(null);
            fade(c, w * .12f, top, w * .88f, top + 3 * d, true, 0x00FFE8B8, 0xFFFFE8B8, 0x00FFE8B8);
            fade(c, 0, plank - 20 * d, w, plank, false, 0x00000000, 0x80000000);
            // permukaan papan, bibir terang, muka kayu, bayangan
            fade(c, 0, plank, w, plank + 10 * d, false, 0xFF6A4222, 0xFFB07C46);
            fade(c, 0, plank + 10 * d, w, top + rh - 6 * d, false, 0xFF8A5A2E, 0xFF5A3618);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x99FFDCA8);
            c.drawRect(0, plank + 10 * d, w, plank + 11.2f * d, p);
            p.setColor(0x33200E00);
            for (int i = 0; i < 9; i++) {
                float x = (i * 137 % 100) / 100f * w, y = plank + 15 * d + (i * 53 % 30) * d;
                c.drawRect(x, y, x + w * .18f, y + d, p);
            }
            fade(c, 0, top + rh - 6 * d, w, top + rh, false, 0xFF120A04, 0xFF2A1A10);
        }

        private void text(Canvas c, String s, float x, float y, float size, int color, float max) {
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(size * d);
            float wide = p.measureText(s);
            if (wide > max) p.setTextSize(size * d * max / wide);
            p.setColor(color);
            c.drawText(s, x, y, p);
        }

        private void box(Canvas c, float l, float t, float r, float b, float radius, int color) {
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            c.drawRoundRect(new RectF(l, t, r, b), radius * d, radius * d, p);
        }

        private void item(Canvas c, int index, float x, float top, float w, float h) {
            Preset pr = Preset.ALL[index];
            boolean sel = index == selected;
            float plank = top + h - 54 * d;
            float cx = x + w / 2, base = plank + 7 * d - (sel ? 9 * d : 0);
            float s = Math.min(w * .84f, h - 74 * d);
            if (sel) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(cx, base - s / 2, s * .8f, 0xD0FF8A1F, 0x00FF8A1F, Shader.TileMode.CLAMP));
                c.drawCircle(cx, base - s / 2, s * .8f, p);
                p.setShader(null);
                s *= 1.06f;
            }
            // bayangan di papan
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x40000000);
            c.drawOval(new RectF(cx - s * .5f, plank + 2 * d, cx + s * .5f, plank + 11 * d), p);
            p.setColor(0x60000000);
            c.drawOval(new RectF(cx - s * .36f, plank + 4 * d, cx + s * .36f, plank + 9.5f * d), p);
            MediaArt.draw(c, pr, cx, base, s);

            // kartu nama di muka papan; sisa kapasitas menempel pada bendanya sendiri
            int left = cb.left(index);
            boolean here = index == installed;
            String sub = here ? "\u25CF TERPASANG" : left == 0 ? "HABIS" : left > 0 ? MediaKind.left(pr, left) : MediaKind.format(pr);
            float tl = x + 5 * d, tr = x + w - 5 * d, tt = plank + 15 * d, tb = tt + 30 * d;
            box(c, tl, tt + 2 * d, tr, tb + 2 * d, 5, 0x66000000);
            box(c, tl, tt, tr, tb, 5, sel ? 0xFFFF9A2E : 0xFFF3E6CC);
            text(c, pr.name, cx, tt + 14 * d, 11.5f, 0xFF231608, tr - tl - 8 * d);
            text(c, sub, cx, tt + 25.5f * d, 9, sel ? 0xFF3A1E00 : here ? 0xFFC0560A : left == 0 ? 0xFFC0261A : 0xFF7A6248, tr - tl - 8 * d);
            if (sel) {
                float kx = x + w - 17 * d, ky = base - s + 4 * d;
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(kx, ky, 12 * d, p);
                p.setColor(0xFFFF8A1F);
                c.drawCircle(kx, ky, 10 * d, p);
                text(c, "\u2713", kx, ky + 5 * d, 14, 0xFFFFFFFF, 20 * d);
            }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                downX = e.getX();
                downY = e.getY();
            } else if (e.getAction() == MotionEvent.ACTION_UP
                    && Math.hypot(e.getX() - downX, e.getY() - downY) < ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
                int at = (int) (e.getY() / rowH()) * 3 + Math.min(2, (int) (e.getX() * 3 / getWidth()));
                if (at >= 0 && at < items.size()) {
                    selected = items.get(at);
                    performClick();
                    panel();
                    invalidate();
                }
            }
            return true;
        }
    }
}
