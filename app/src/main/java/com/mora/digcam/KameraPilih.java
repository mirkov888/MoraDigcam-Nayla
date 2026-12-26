package com.mora.digcam;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.*;
import android.widget.*;
import java.util.*;

/**
 * PILIH JENIS KAMERA (tes7): daftar nyata dari Rak Media / Preset.ALL
 * (BASE + Extra + Collection merek & HP lawas), bisa dicari dan difilter kategori.
 * Ketuk kamera = kamera itu jadi bodi 3D Rakit, target Kustomisasi, dan preset
 * efek layar rekam utama. Tahan / INFO = spesifikasi + aksesoris cocok.
 */
public class KameraPilih extends Activity {
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) { Haptic.activity(this, e); return super.dispatchTouchEvent(e); }
    static final int BG = 0xFF17121F, CARD = 0xFF241E30, INK = 0xFFF4EFFF, SUB = 0xFFB9AEC9;
    static final int ORANGE = 0xFFFF7A1A, GREEN = 0xFF2EE66B, PINK = 0xFFFF4FA3;
    private static final String[] FILTER = {"SEMUA", "FOTO", "VIDEO", "CCTV", "EKSPERIMEN", "HP LAWAS", "MEREK"};
    private SharedPreferences tes, mora;
    private int filter;
    private String cari = "";
    private LinearLayout chipRow;
    private ListView listBox;
    private final java.util.List<Preset> tampilList = new ArrayList<>();
    private TextView judul;

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private GradientDrawable rr(int fill, int stroke, float rad) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill); g.setCornerRadius(dp(rad));
        if (stroke != 0) g.setStroke(dp(1.5f), stroke);
        return g;
    }
    private TextView tv(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    private String terpilih() { return Kustom.kameraTerpilih(tes, mora); }

    @Override protected void onCreate(Bundle b) {
        CrashLog.install(this);
        super.onCreate(b);
        Ui.fast(this);
        tes = getSharedPreferences("tes", MODE_PRIVATE);
        mora = getSharedPreferences("mora", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(12), dp(12), dp(12), dp(12));
        setContentView(root);

        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.VERTICAL);
        head.setBackground(rr(CARD, 0, 22)); head.setPadding(dp(14), dp(12), dp(14), dp(12));
        TextView back = tv("<  PILIH JENIS KAMERA", 21, INK, true);
        back.setOnClickListener(v -> finish());
        head.addView(back);
        judul = tv("", 12, SUB, false);
        head.addView(judul);
        root.addView(head);

        EditText search = new EditText(this);
        search.setHint("Cari kamera: VX2100, Hi8, Leica, Nokia, CCTV...");
        search.setHintTextColor(SUB); search.setTextColor(INK); search.setTextSize(15);
        search.setBackground(rr(0xFF1E1828, 0xFF3A3049, 18)); search.setMinHeight(dp(52));
        search.setPadding(dp(14), dp(12), dp(14), dp(12));
        search.setSingleLine(true);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.setMargins(0, dp(10), 0, 0); search.setLayoutParams(sl);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            public void onTextChanged(CharSequence s, int a, int c, int d) {
                cari = s.toString().trim().toUpperCase(Locale.US); rebuild();
            }
            public void afterTextChanged(Editable s) {}
        });
        root.addView(search);

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        chipRow = new LinearLayout(this); chipRow.setPadding(0, dp(10), 0, dp(4));
        hsv.addView(chipRow); root.addView(hsv);

        listBox = new ListView(this);
        listBox.setDivider(null); listBox.setDividerHeight(0);
        listBox.setAdapter(new BaseAdapter() {
            public int getCount() { return tampilList.size(); }
            public Object getItem(int i) { return tampilList.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View cv, ViewGroup parent) {
                Preset p = tampilList.get(i);
                if (cv == null) cv = row(p, false);
                isiRow(cv, p, p.name.equals(terpilih()));
                return cv;
            }
        });
        root.addView(listBox, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView kosong = tv("Tidak ada kamera cocok.\nCoba kata lain atau filter SEMUA.", 15, SUB, false);
        kosong.setGravity(Gravity.CENTER); kosong.setPadding(dp(20), dp(40), dp(20), dp(40));
        ((ViewGroup) root).addView(kosong);
        listBox.setEmptyView(kosong);
        rebuild();
    }

    private boolean cocokFilter(Preset p) {
        if (filter == 6) return Collection.brandOf(p).length() > 0 || p.brand.length() > 0;
        if (filter == 0) return true;
        return MediaKind.tab(p) == filter - 1;
    }
    private boolean cocokCari(Preset p) {
        if (cari.isEmpty()) return true;
        String hay = (p.name + " " + p.info + " " + p.brand + " " + p.group + " "
            + MediaKind.format(p)).toUpperCase(Locale.US);
        for (String kata : cari.split("\\s+")) if (!hay.contains(kata)) return false;
        return true;
    }

    private void rebuild() {
        chipRow.removeAllViews();
        for (int i = 0; i < FILTER.length; i++) {
            final int fi = i;
            TextView chip = tv(FILTER[i], 13, i == filter ? 0xFF1A0E04 : INK, true);
            chip.setBackground(rr(i == filter ? ORANGE : CARD, 0xFF4A3F5E, 18));
            chip.setPadding(dp(14), dp(11), dp(14), dp(11)); chip.setMinHeight(dp(44)); chip.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(0, 0, dp(6), 0); chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> { filter = fi; rebuild(); });
            chipRow.addView(chip);
        }
        String now = terpilih();
        tampilList.clear();
        for (Preset p : Preset.ALL)
            if (cocokFilter(p) && cocokCari(p)) tampilList.add(p);
        int tampil = tampilList.size();
        ((BaseAdapter) listBox.getAdapter()).notifyDataSetChanged();
        judul.setText(Preset.ALL.length + " kamera \u00B7 tampil " + tampil + " \u00B7 terpilih: " + now);

    }

    class Thumb extends View {
        Preset p;
        Thumb(Preset p) { super(KameraPilih.this); this.p = p; }
        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight()) * 0.96f;
            // alas meja mini + bayangan
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(0xFF33261B);
            c.drawRoundRect(0, 0, getWidth(), getHeight(), dp(12), dp(12), paint);
            paint.setColor(0x55000000);
            c.drawOval(getWidth() * 0.12f, getHeight() * 0.80f, getWidth() * 0.88f, getHeight() * 0.94f, paint);
            if (p.shape >= 0) CameraArt.draw(c, p, getWidth() / 2f, getHeight() * 0.92f, s);
            else MediaArt.draw(c, p, getWidth() / 2f, getHeight() * 0.92f, s);
        }
    }

    private View row(final Preset p, boolean aktif) {
        LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(rr(aktif ? 0xFF12351F : CARD, aktif ? GREEN : 0xFF3A3049, 18));
        row.setPadding(dp(8), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(4), 0, dp(4)); row.setLayoutParams(lp);
        Thumb th = new Thumb(p); th.setTag("thumb");
        row.addView(th, new LinearLayout.LayoutParams(dp(76), dp(76)));
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(10), 0, dp(4), 0);
        TextView nm = tv("", 15, INK, true); nm.setMaxLines(1); nm.setEllipsize(android.text.TextUtils.TruncateAt.END); nm.setTag("name"); col.addView(nm);
        TextView inf = tv("", 12, SUB, false); inf.setMaxLines(2); inf.setEllipsize(android.text.TextUtils.TruncateAt.END); inf.setTag("info"); col.addView(inf);
        String meta = MediaKind.TABS[MediaKind.tab(p)] + " · " + MediaKind.format(p);
        if (p.brand.length() > 0) meta += " · " + p.brand;
        if (p.year.length() > 0) meta += " " + p.year;
        if (p.spec.length() > 0) meta += " · " + p.spec;
        int cap = MediaKind.capacity(p);
        if (cap > 0) meta += " · isi " + cap;
        TextView mt = tv("", 11, 0xFFFFC27A, true); mt.setMaxLines(1); mt.setEllipsize(android.text.TextUtils.TruncateAt.END); mt.setTag("meta"); col.addView(mt);
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        TextView info = tv("ⓘ", 20, 0xFF7AC7FF, true);
        info.setPadding(dp(8), dp(10), dp(4), dp(10));
        info.setOnClickListener(v -> detail(p));
        row.addView(info);
        row.setOnClickListener(v -> pilih(p));
        row.setOnLongClickListener(v -> { detail(p); return true; });
        return row;
    }

    private void isiRow(View row, final Preset p, boolean aktif) {
        row.setBackground(rr(aktif ? 0xFF12351F : CARD, aktif ? GREEN : 0xFF3A3049, 18));
        Thumb th = row.findViewWithTag("thumb");
        if (th != null) { th.p = p; th.invalidate(); }
        TextView nm = row.findViewWithTag("name");
        if (nm != null) { nm.setText((aktif ? "✓ " : "") + p.name); nm.setTextColor(aktif ? GREEN : INK); }
        TextView inf = row.findViewWithTag("info");
        if (inf != null) inf.setText(p.info);
        TextView mt = row.findViewWithTag("meta");
        if (mt != null) {
            String meta = MediaKind.TABS[MediaKind.tab(p)] + " · " + MediaKind.format(p);
            if (p.brand.length() > 0) meta += " · " + p.brand;
            if (p.year.length() > 0) meta += " " + p.year;
            if (p.spec.length() > 0) meta += " · " + p.spec;
            int cap = MediaKind.capacity(p);
            if (cap > 0) meta += " · isi " + cap;
            mt.setText(meta);
        }
        row.setOnClickListener(v -> pilih(p));
        row.setOnLongClickListener(v -> { detail(p); return true; });
    }
    private void pilih(Preset p) {
        tes.edit().putString("rakitPreset", p.name).apply();
        int inten = mora.getInt("inten2", 70);
        if (inten < 60 || inten > 75) inten = 70;
        mora.edit().putString("presetName", p.name).putBoolean("inserted", true)
            .putInt("inten2", inten).apply();
        Msg.show(this, p.name + " terpasang: bodi 3D, kustomisasi, dan efek rekam mengikuti");
        finish();
    }

    /** Spesifikasi + aksesoris cocok per jenis kamera. */
    static String spek(Preset p) {
        int kind = MediaKind.of(p);
        StringBuilder sb = new StringBuilder();
        sb.append(p.info).append("\n\n");
        sb.append("Kategori: ").append(MediaKind.TABS[MediaKind.tab(p)])
          .append(" · Kelompok: ").append(p.group).append("\n");
        sb.append("Media: ").append(MediaKind.format(p));
        int cap = MediaKind.capacity(p);
        if (cap > 0) sb.append(" · isi penuh ").append(cap);
        sb.append("\n");
        if (p.brand.length() > 0) sb.append("Merek: ").append(p.brand);
        if (p.year.length() > 0) sb.append(" · Tahun: ").append(p.year);
        if (p.spec.length() > 0) sb.append(" · ").append(p.spec);
        if (p.brand.length() > 0 || p.year.length() > 0) sb.append("\n");
        sb.append("Mode: ").append(MediaKind.photo(p) ? "foto" : "video saja")
          .append(MediaKind.video(p) ? " + video" : "").append("\n\n");
        sb.append("Bodi & detail: ");
        if (p.shape >= 100) sb.append("HP lawas layar kecil, lensa belakang, keypad/slide sesuai era, baterai tanam, microSD bila era mendukung.");
        else if (kind == MediaKind.TAPE) sb.append("camcorder handle atas, LCD flip, viewfinder, dial mode, tombol REC, port AV/FireWire, slot kaset dan baterai belakang.");
        else if (kind == MediaKind.CARD) sb.append("kamera digital ringkas, LCD belakang, dial mode, slot kartu SD/microSD, baterai kotak.");
        else if (kind == MediaKind.FILM) sb.append("kamera film, dial shutter/ISO, tuas kokang, jendela bidik, tutup roll belakang.");
        else if (kind == MediaKind.INSTANT) sb.append("kamera instant, lensa depan, jendela flash, slot pack film, cermin selfie.");
        else if (kind == MediaKind.REEL) sb.append("kamera cine, reel film, lensa turret, pegangan pistol, engkol/motor.");
        else if (kind == MediaKind.TUBE) sb.append("unit eksperimen/CCTV tabung, lensa C-mount, port BNC, bodi logam ventilasi.");
        else sb.append("bodi kamera sesuai bentuk koleksi, lensa, dial, LCD/viewfinder, label merek.");
        sb.append("\n\nAksesoris cocok: ");
        if (kind == MediaKind.TAPE) sb.append("kaset ").append(MediaKind.format(p))
            .append(", baterai NP-F, capture FireWire/EasyCAP/PowerPlay/Mini DVR, kabel FireWire/TRRS/RCA/S-Video, mic shotgun, lampu LED, grip/cage, tripod/gimbal, monitor, field recorder, panel transparan + mur titanium, stiker 360.");
        else if (p.shape >= 100) sb.append("microSD, baterai cadangan era HP, strap, stiker 360, panel warna custom.");
        else if (kind == MediaKind.FILM || kind == MediaKind.INSTANT) sb.append("roll/pack film, flash xenon/slave, strap kulit, grip, tripod, stiker 360, panel/mur custom.");
        else if (kind == MediaKind.TUBE) sb.append("kabel BNC coax, DVR CCTV, IR illuminator, field recorder, panel transparan PCB.");
        else sb.append("kartu SD/microSD V30, baterai cadangan, lensa wide/tele/macro, mic lavalier/wireless, flash, LED ring, cage, monitor, field recorder, stiker 360.");
        sb.append("\n\nKustomisasi panel/mur/warna/stiker/strap/label/LED tersimpan khusus untuk kamera ini dan tampil di layar rekam.");
        return sb.toString();
    }

    private void detail(final Preset p) {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(10), dp(14), dp(6));
        box.addView(new Thumb(p), new LinearLayout.LayoutParams(-1, dp(200)));
        TextView t = tv(p.name, 19, INK, true); t.setPadding(0, dp(10), 0, dp(4));
        box.addView(t);
        box.addView(tv(spek(p), 13, SUB, false));
        Haptic.dialog(new android.app.AlertDialog.Builder(this)
            .setView(box)
            .setPositiveButton("Pakai kamera ini", (d, w) -> pilih(p))
            .setNeutralButton("Kustomisasi", (d, w) -> {
                tes.edit().putString("rakitPreset", p.name).apply();
                mora.edit().putString("presetName", p.name).putBoolean("inserted", true).apply();
                startActivity(new Intent(this, KustomBodi.class));
            })
            .setNegativeButton("Tutup", null)
            .show());
    }
}
