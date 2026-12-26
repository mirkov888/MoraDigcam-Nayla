package com.mora.digcam;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/** Menu "ANIMAL EASTER EGGS": kartu 13 hewan dan pengaturannya. */
final class ZooMenu extends LinearLayout {
    interface Host {
        void changed();
        void call();
        void close();
        /** Tanggal pertama ketemu, kosong bila belum. */
        String seen(int i);
    }

    private final Zoo zoo;
    private final Host host;
    private final float d;
    private final LinearLayout list;
    private final ScrollView scroll;

    ZooMenu(Context c, Zoo zoo, Host host) {
        super(c);
        this.zoo = zoo;
        this.host = host;
        d = c.getResources().getDisplayMetrics().density;
        setOrientation(VERTICAL);
        setBackgroundColor(0xFF1B1726);
        setClickable(true);
        setElevation(26 * d);

        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(px(14), px(8), px(4), px(4));
        LinearLayout words = new LinearLayout(c);
        words.setOrientation(VERTICAL);
        words.addView(label("ANIMAL EASTER EGGS", 19, 0xFFFFD6E4));
        words.addView(label("Hewan tersembunyi di viewfinder", 12, 0xFFB9B0D4));
        head.addView(words, new LayoutParams(0, -2, 1));
        TextView x = label("\u2715", 20, 0xFFFFFFFF);
        x.setGravity(Gravity.CENTER);
        x.setOnClickListener(new OnClickListener() { public void onClick(View v) { ZooMenu.this.host.close(); } });
        head.addView(x, new LayoutParams(px(48), px(48)));
        addView(head);

        scroll = new ScrollView(c);
        list = new LinearLayout(c);
        list.setOrientation(VERTICAL);
        list.setPadding(px(10), 0, px(10), px(24));
        scroll.addView(list);
        addView(scroll, new LayoutParams(-1, 0, 1));
        fill();
    }

    private int px(float v) { return Math.round(v * d); }

    private TextView label(String s, float size, int color) {
        TextView t = new TextView(getContext());
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        return t;
    }

    private void row(String name, String value, final Runnable action) {
        TextView t = label(value.length() == 0 ? name : name + "   \u00B7   " + value, 14, 0xFFF4EFFF);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(px(14), px(8), px(14), px(8));
        t.setMinHeight(px(46));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(px(12));
        g.setColor(0xFF2D2740);
        t.setBackground(g);
        t.setOnClickListener(new OnClickListener() { public void onClick(View v) {
            action.run();
            host.changed();
            fill();
        }});
        LayoutParams p = new LayoutParams(-1, -2);
        p.topMargin = px(6);
        list.addView(t, p);
    }

    private static String onOff(boolean b) { return b ? "ON" : "OFF"; }

    private void fill() {
        final int y = scroll.getScrollY();
        list.removeAllViews();
        int got = 0;
        for (int i = 0; i < Zoo.COUNT; i++) if (host.seen(i).length() > 0) got++;
        row("Easter Eggs (saklar utama)", onOff(zoo.on), new Runnable() { public void run() { zoo.on = !zoo.on; zoo.reset(); } });
        TextView k = label("Koleksi " + got + "/" + Zoo.COUNT + (got == Zoo.COUNT ? "   \u2605 Penjaga Rak Hewan \u2605" : "")
                + "\nKetuk hewan atau abadikan di foto/video untuk mengoleksi.", 12, got == Zoo.COUNT ? 0xFFFFD76E : 0xFFB9B0D4);
        k.setPadding(px(6), px(10), px(6), px(2));
        list.addView(k);

        LinearLayout line = null;
        for (int i = 0; i < Zoo.COUNT; i++) {
            if (i % 3 == 0) { line = new LinearLayout(getContext()); list.addView(line); }
            final int n = i;
            Card card = new Card(getContext(), i);
            card.setOnClickListener(new OnClickListener() { public void onClick(View v) {
                zoo.enabled ^= 1 << n;
                host.changed();
                v.invalidate();
            }});
            LayoutParams p = new LayoutParams(0, px(132), 1);
            p.setMargins(px(3), px(6), px(3), 0);
            line.addView(card, p);
        }
        for (int i = Zoo.COUNT; i % 3 != 0; i++) line.addView(new View(getContext()), new LayoutParams(0, 1, 1));

        row("Panggil Hewan Sekarang", "", new Runnable() { public void run() { host.call(); } });
        row("Frekuensi muncul", Zoo.FREQ[zoo.freq], new Runnable() { public void run() { zoo.freq = (zoo.freq + 1) % Zoo.FREQ.length; zoo.reset(); } });
        row("Ukuran", Zoo.SIZE[zoo.size], new Runnable() { public void run() { zoo.size = (zoo.size + 1) % Zoo.SIZE.length; } });
        row("Suara hewan", onOff(zoo.sound), new Runnable() { public void run() { zoo.sound = !zoo.sound; } });
        row("Ikut terekam di foto/video", onOff(zoo.record), new Runnable() { public void run() { zoo.record = !zoo.record; } });
        row("Hanya muncul di preview", onOff(!zoo.record), new Runnable() { public void run() { zoo.record = !zoo.record; } });
        TextView note = label("Suara pendek dan pelan, ikut mode senyap HP. Suara hanya bisa ikut terekam kalau Suara Hewan ON dan sedang merekam video "
                + "(tertangkap mikrofon). Di mode rekam 480p dengan \"hanya preview\", hewan disembunyikan selama merekam.", 11, 0xFF9890B4);
        note.setPadding(px(6), px(10), px(6), 0);
        list.addView(note);
        scroll.post(new Runnable() { public void run() { scroll.scrollTo(0, y); } });
    }

    private final class Card extends View {
        private final int i;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Card(Context c, int i) { super(c); this.i = i; }

        private void text(Canvas c, String s, float y, float size, int color) {
            p.setStyle(Paint.Style.FILL);
            p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(size * d);
            p.setColor(color);
            c.drawText(s, getWidth() / 2f, y, p);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            boolean on = (zoo.enabled & 1 << i) != 0;
            p.setStyle(Paint.Style.FILL);
            p.setColor(on ? 0xFF4A4166 : 0xFF292438);
            c.drawRoundRect(new RectF(0, 0, w, h), 14 * d, 14 * d, p);
            c.save();
            float s = Math.min(w / 170f, (h - 52 * d) / 130f);
            if (i == Zoo.GECKO) { c.translate(w / 2, (h - 36 * d) / 2 - 8 * s); s *= .6f; }
            else if (i == Zoo.FLY) c.translate(w / 2, h - 38 * d + 8 * s);
            else c.translate(w / 2, h - 46 * d);
            c.scale(s, s);
            Zoo.draw(c, i, 1.3f, -1, false);
            c.restore();
            text(c, Zoo.NAMES[i], h - 24 * d, 12, 0xFFFFFFFF);
            text(c, on ? "\u25CF AKTIF" : "\u25CB MATI", h - 9 * d, 10, on ? 0xFF8FE3B0 : 0xFF8A849C);
            String when = host.seen(i);
            if (when.length() > 0) {
                p.setColor(0xFFFFD76E);
                c.drawCircle(w - 13 * d, 13 * d, 9 * d, p);
                p.setTextAlign(Paint.Align.CENTER);
                p.setColor(0xFF2A1E00);
                p.setTextSize(12 * d);
                c.drawText("\u2713", w - 13 * d, 17 * d, p);
                p.setColor(0xFFFFE9A8);
                p.setTextSize(9 * d);
                p.setTextAlign(Paint.Align.LEFT);
                c.drawText(when, 7 * d, 14 * d, p);
            }
        }
    }
}
