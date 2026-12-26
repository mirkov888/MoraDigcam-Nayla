package com.mora.digcam;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.OutputStream;
import java.util.*;

/** KUSTOMISASI BODI detail (tes6): ketuk bagian kamera untuk diganti bahan/warna/pola,
 *  mur, strap, label, LED, ring lensa, stiker, preset, simpan desain, ekspor PNG + QR.
 *  State yang sama dipakai model 3D Simulasi Rakit. */
public class KustomBodi extends Activity {
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) { Haptic.activity(this, e); return super.dispatchTouchEvent(e); }
    static final int BG = 0xFF17121F, CARD = 0xFF241E30, INK = 0xFFF4EFFF, SUB = 0xFFB9AEC9;
    static final int ORANGE = 0xFFFF7A1A, GREEN = 0xFF2EE66B, PINK = 0xFFFF4FA3;
    private SharedPreferences p;
    private Kustom kz;
    private int part;                 // bagian terpilih
    private int tab = 1;              // 0 Tema 1 Bodi 2 Panel 3 Mur 4 Stiker 5 Label 6 Icon
    private int screwAnim = -1; private long screwStart;
    private Preview pv;
    private TextView info;
    private LinearLayout root;
    private ScrollView sv;

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private android.graphics.drawable.GradientDrawable rr(int fill, int stroke, float rad) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(fill); g.setCornerRadius(dp(rad));
        if (stroke != 0) g.setStroke(dp(1.5f), stroke);
        return g;
    }
    private TextView tv(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(dp(4), dp(5), dp(4), dp(5)); return t;
    }
    private void toast(String s) { Msg.show(this, s); }
    private void save() { kz.save(p); RigState.pullKustom(this, kz.kamera); if (pv != null) pv.invalidate(); updateInfo(); }
    private void updateInfo() {
        if (info != null) info.setText("Bagian: " + Kustom.PART[part] + " · " + Kustom.MAT[kz.mat[part]]
            + " · pola " + Kustom.PATTERN[kz.pat[part]] + " · alpha " + kz.alp[part] + "%"
            + " · mur " + Kustom.MUR_MAT[kz.murMat] + " " + Kustom.MUR_HEAD[kz.murHead]
            + (kz.rainbow ? " belang" : "") + " · kamera " + kz.kamera);
    }

    @Override protected void onCreate(Bundle b) {
        CrashLog.install(this);
        super.onCreate(b);
        p = getSharedPreferences("tes", MODE_PRIVATE);
        kz = Kustom.load(p, Kustom.kameraTerpilih(p, getSharedPreferences("mora", MODE_PRIVATE)));
        tab = Math.max(0, Math.min(6, getIntent().getIntExtra("tab", 1)));
        sv = new ScrollView(this); sv.setBackgroundColor(BG);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(28));
        sv.addView(root); setContentView(sv);
        build();
    }

    private LinearLayout.LayoutParams lp() {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, -2, 1);
        l.setMargins(dp(3), dp(3), dp(3), dp(3)); return l;
    }
    private TextView btn(String s, boolean aktif, View.OnClickListener l) {
        TextView t = tv(s, 12, aktif ? 0xFF1A0E04 : INK, true);
        t.setGravity(Gravity.CENTER); t.setMinHeight(dp(48));
        t.setBackground(rr(aktif ? ORANGE : CARD, 0xFF3A3049, 14));
        t.setPadding(dp(6), dp(10), dp(6), dp(10)); t.setOnClickListener(l);
        return t;
    }
    private void grid(String[] items, int aktif, java.util.function.IntConsumer klik) {
        for (int r = 0; r < items.length; r += 3) {
            LinearLayout row = new LinearLayout(this);
            for (int c = 0; c < 3; c++) {
                int i = r + c;
                if (i >= items.length) { row.addView(new View(this), lp()); continue; }
                row.addView(btn(items[i], i == aktif, v -> klik.accept(i)), lp());
            }
            root.addView(row);
        }
    }
    private void judul(String s) {
        TextView t = tv(s, 16, INK, true);
        t.setBackground(rr(CARD, 0xFF3A3049, 14));
        t.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(14), 0, dp(6)); t.setLayoutParams(lp);
        root.addView(t);
    }
    private void slider(String label, int max, int val, java.util.function.IntConsumer c) {
        root.addView(tv(label + ": " + val, 12, SUB, false));
        SeekBar s = new SeekBar(this); s.setMax(max); s.setProgress(val);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int v, boolean u) { c.accept(v); }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) { save(); }
        });
        root.addView(s);
    }
    private void swatches(int[] cols, java.util.function.IntConsumer klik) {
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this); row.setPadding(0, dp(4), 0, dp(4));
        for (int col : cols) {
            View v = new View(this);
            v.setBackground(rr(col, 0xFF4A3F5E, 12));
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(dp(48), dp(48));
            l.setMargins(dp(3), 0, dp(3), 0); v.setLayoutParams(l);
            v.setOnClickListener(x -> klik.accept(col));
            row.addView(v);
        }
        hsv.addView(row); root.addView(hsv);
    }
    private int[] csvColors(String key) {
        String s = p.getString(key, "");
        if (s.isEmpty()) return new int[0];
        String[] a = s.split(",");
        int[] out = new int[a.length];
        for (int i = 0; i < a.length; i++) try { out[i] = Integer.parseInt(a[i]); } catch (Exception e) { out[i] = 0xFF888888; }
        return out;
    }
    private void pushColor(String key, int col, int max) {
        List<Integer> list = new ArrayList<>();
        list.add(col);
        for (int c : csvColors(key)) if (c != col && list.size() < max) list.add(c);
        StringBuilder sb = new StringBuilder();
        for (int c : list) { if (sb.length() > 0) sb.append(','); sb.append(c); }
        p.edit().putString(key, sb.toString()).apply();
    }
    private void pakaiWarna(int col) {
        kz.mat[part] = Kustom.CUSTOM; kz.col[part] = col;
        if (part == 11) kz.ledCol = col;
        pushColor("kz_recent", col, 12);
        save(); build();
    }

    /** Selesai kustomisasi: balik menu utama rekam, hasil terpasang di kamera ini. */
    private void selesaiBalikRekam() {
        kz.save(p, kz.kamera);
        SharedPreferences mora = getSharedPreferences("mora", MODE_PRIVATE);
        int inten = mora.getInt("inten2", 70);
        if (inten < 60 || inten > 75) inten = 70;
        mora.edit().putString("presetName", kz.kamera).putBoolean("inserted", true)
            .putInt("inten2", inten).putBoolean("dariKustom", true).apply();
        p.edit().putString("rakitPreset", kz.kamera).apply();
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }
    @Override protected void onResume() {
        super.onResume();
        Ui.fast(this);
        String nama = Kustom.kameraTerpilih(p, getSharedPreferences("mora", MODE_PRIVATE));
        if (!nama.equals(kz.kamera)) { kz = Kustom.load(p, nama); build(); }
    }
    private void build() {
        int scrollY = sv.getScrollY();
        root.removeAllViews();
        LinearLayout head = new LinearLayout(this); head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackground(rr(CARD, 0, 22)); head.setPadding(dp(14), dp(10), dp(10), dp(10));
        LinearLayout ht = new LinearLayout(this); ht.setOrientation(LinearLayout.VERTICAL);
        TextView back = tv("<  KUSTOMISASI", 20, INK, true);
        back.setOnClickListener(v -> finish());
        ht.addView(back);
        TextView sub = tv("Kamera: " + kz.kamera + " \u00B7 ketuk bagian untuk mengganti", 12, SUB, false); sub.setMaxLines(1); ht.addView(sub);
        head.addView(ht, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(head);

        pv = new Preview(this);
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, dp(300));
        pl.setMargins(0, dp(10), 0, 0); pv.setLayoutParams(pl);
        root.addView(pv);
        info = tv("", 12, 0xFFBFFFD2, true);
        info.setBackground(rr(0xFF12351F, GREEN, 14)); info.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(-1, -2);
        il.setMargins(0, dp(8), 0, 0); info.setLayoutParams(il);
        root.addView(info);
        updateInfo();
        LinearLayout nav = new LinearLayout(this); nav.setPadding(0, dp(8), 0, 0);
        nav.addView(btn("PILIH KAMERA", false,
            v -> startActivity(new Intent(this, KameraPilih.class))), lp());
        nav.addView(btn("RAKIT 3D", false,
            v -> startActivity(new Intent(this, RakitGame.class))), lp());
        root.addView(nav);
        TextView selesai = tv("SELESAI - BALIK KE REKAM", 16, 0xFF06280F, true);
        selesai.setGravity(Gravity.CENTER);
        selesai.setBackground(rr(GREEN, 0, 20)); selesai.setPadding(0, dp(15), 0, dp(15));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.setMargins(0, dp(8), 0, dp(4)); selesai.setLayoutParams(slp);
        selesai.setOnClickListener(v -> selesaiBalikRekam());
        root.addView(selesai);

        // satu pintu KUSTOMISASI: semua kustomisasi aplikasi di tab ini
        String[] tabNama = {"Tema", "Bodi", "Panel", "Mur", "Stiker", "Label", "Icon"};
        LinearLayout tabBar = new LinearLayout(this); tabBar.setPadding(0, dp(8), 0, 0);
        for (int i = 0; i < tabNama.length; i++) {
            final int ti = i;
            tabBar.addView(btn(tabNama[i], tab == ti, v -> { tab = ti; build(); }), lp());
        }
        root.addView(tabBar);
        if (tab == 0) {
            SharedPreferences mora = getSharedPreferences("mora", MODE_PRIVATE);
            judul("TEMA APLIKASI (10 material + tema lama)");
            String[] temaNama = new String[Theme.ALL.length];
            for (int i = 0; i < temaNama.length; i++) temaNama[i] = Theme.ALL[i].name;
            grid(temaNama, mora.getInt("body", 0) % Theme.ALL.length, i -> {
                mora.edit().putInt("body", i).apply();
                Theme.use(i);
                toast("Tema " + Theme.ALL[i].name + " aktif di menu, Rak Media, dan layar rekam");
                build();
            });
            judul("SKIN KAMERA");
            boolean skin = mora.getBoolean("skin", true);
            root.addView(btn(skin ? "Skin ikut kamera: NYALA" : "Skin ikut kamera: mati", skin,
                v -> { mora.edit().putBoolean("skin", !skin).apply(); build(); }));
            root.addView(tv("Bodi VX (VX1000/VX2100)", 12, SUB, true));
            grid(Skin.VX_NAMES, mora.getInt("vx", 0) % Skin.VX_NAMES.length,
                i -> { mora.edit().putInt("vx", i).apply(); build(); });
            root.addView(tv("Tema, skin, dan bodi VX tersimpan di state yang sama dengan menu SETUP dan langsung terlihat saat balik ke rekam.", 12, SUB, false));
        }
        if (tab == 4) {
            judul("STIKER 360 · 12 PAKET x 30");
            String[] packs = {"Skate Monster", "Street Graffiti", "JDM Racing", "Y2K Chrome",
                "Punk Zine", "Kawaii Maskot", "Tape Warning", "Hologram Reflective",
                "Racing Number", "Simbol Street", "Hewan Easter Eggs", "Label Servis"};
            grid(packs, -1, i -> {
                java.util.List<String> placed = new ArrayList<>();
                String old = p.getString("stiker", "");
                if (!old.isEmpty()) placed.addAll(Arrays.asList(old.split("\\|")));
                placed.add(packs[i] + " #" + (1 + placed.size() % 30));
                p.edit().putString("stiker", String.join("|", placed)).apply();
                kz.stickerN = Math.min(24, placed.size());
                save(); build();
                toast(packs[i] + " ditempel, total " + placed.size() + " stiker");
            });
            root.addView(tv("Stiker yang sama tampil di model 3D Rakit, bingkai layar rekam, dan editor Stiker 360.", 12, SUB, false));
        }
        if (tab == 6) {
            judul("ICON APLIKASI");
            grid(Icons.NAMES, Icons.current(this), i -> {
                Icons.use(this, i);
                toast("Icon diganti: " + Icons.NAMES[i]);
                build();
            });
            judul("SPLASH KASET");
            boolean splash = p.getBoolean("splashOn", false);
            root.addView(btn(splash ? "Splash kaset saat buka aplikasi: NYALA" : "Splash kaset saat buka aplikasi: mati", splash,
                v -> { p.edit().putBoolean("splashOn", !splash).apply(); build(); }));
            root.addView(tv("Splash kaset masuk 1,8 detik hanya cold start, ketuk untuk skip.", 12, SUB, false));
        }

        if (tab == 1 || tab == 2) {
        judul(tab == 2 ? "PANEL · BAGIAN KAMERA" : "1 · BAGIAN KAMERA");
        grid(Kustom.PART, part, i -> { part = i; build(); });

        judul("2 · BAHAN " + Kustom.PART[part].toUpperCase(Locale.US));
        grid(Kustom.MAT, kz.mat[part], i -> { kz.mat[part] = i; save(); build(); });
        slider("Transparansi bagian (alpha %)", 90, kz.alp[part] - 10, v -> { kz.alp[part] = v + 10; pv.invalidate(); updateInfo(); });
        if (part <= 2) {
            slider("Ketebalan panel", 100, kz.thick, v -> { kz.thick = v; pv.invalidate(); });
            slider("Tint panel (-50..50)", 100, kz.tint + 50, v -> { kz.tint = v - 50; pv.invalidate(); });
            root.addView(tv("Panel kiri dan kanan bisa beda bahan: pilih Panel kiri, ganti bahan, lalu Panel kanan.", 12, SUB, false));
        }
        judul("Pola permukaan");
        grid(Kustom.PATTERN, kz.pat[part], i -> { kz.pat[part] = i; save(); build(); });

        judul("3 · WARNA CUSTOM");
        float[] hsv = new float[3];
        Color.colorToHSV(kz.col[part], hsv);
        final float[] cur = {hsv[0], hsv[1], hsv[2]};
        slider("HSV Hue", 360, (int) cur[0], v -> { cur[0] = v; kz.mat[part] = Kustom.CUSTOM; kz.col[part] = Color.HSVToColor(cur); pv.invalidate(); });
        slider("HSV Saturation %", 100, (int) (cur[1] * 100), v -> { cur[1] = v / 100f; kz.mat[part] = Kustom.CUSTOM; kz.col[part] = Color.HSVToColor(cur); pv.invalidate(); });
        slider("HSV Value %", 100, (int) (cur[2] * 100), v -> { cur[2] = v / 100f; kz.mat[part] = Kustom.CUSTOM; kz.col[part] = Color.HSVToColor(cur); pv.invalidate(); });
        slider("RGB Merah", 255, Color.red(kz.col[part]), v -> { kz.mat[part] = Kustom.CUSTOM; kz.col[part] = Color.rgb(v, Color.green(kz.col[part]), Color.blue(kz.col[part])); pv.invalidate(); });
        slider("RGB Hijau", 255, Color.green(kz.col[part]), v -> { kz.mat[part] = Kustom.CUSTOM; kz.col[part] = Color.rgb(Color.red(kz.col[part]), v, Color.blue(kz.col[part])); pv.invalidate(); });
        slider("RGB Biru", 255, Color.blue(kz.col[part]), v -> { kz.mat[part] = Kustom.CUSTOM; kz.col[part] = Color.rgb(Color.red(kz.col[part]), Color.green(kz.col[part]), v); pv.invalidate(); });
        LinearLayout hexRow = new LinearLayout(this);
        EditText hex = new EditText(this);
        hex.setText(String.format(Locale.US, "#%06X", kz.col[part] & 0xFFFFFF));
        hex.setTextColor(INK); hex.setHint("#RRGGBB");
        hexRow.addView(hex, new LinearLayout.LayoutParams(0, -2, 1));
        hexRow.addView(btn("Pakai hex", false, v -> {
            try { pakaiWarna(Color.parseColor(hex.getText().toString().trim())); }
            catch (Exception e) { toast("Hex tidak valid, contoh #39FF6A"); }
        }), lp());
        root.addView(hexRow);
        LinearLayout favRow = new LinearLayout(this);
        favRow.addView(btn("Simpan ke favorit", false, v -> { pushColor("kz_fav", kz.col[part], 12); build(); toast("Warna favorit tersimpan"); }), lp());
        favRow.addView(btn(kz.grad ? "Gradasi: NYALA" : "Gradasi: mati", kz.grad, v -> { kz.grad = !kz.grad; save(); build(); }), lp());
        root.addView(favRow);
        int[] fav = csvColors("kz_fav");
        if (fav.length > 0) { root.addView(tv("Favorit", 12, SUB, true)); swatches(fav, this::pakaiWarna); }
        int[] recent = csvColors("kz_recent");
        if (recent.length > 0) { root.addView(tv("Terakhir dipakai", 12, SUB, true)); swatches(recent, this::pakaiWarna); }
        for (int i = 0; i < Kustom.PALET.length; i++) {
            root.addView(tv("Palet " + Kustom.PALET_NAMA[i], 12, SUB, true));
            swatches(Kustom.PALET[i], this::pakaiWarna);
        }
        root.addView(tv("Warna gradasi kedua", 12, SUB, true));
        swatches(new int[]{0xFFFF4FD8, 0xFF39FF6A, 0xFF2A7DFF, 0xFFFFE93C, 0xFFFF7A1A, 0xFF9A5CFF},
            c -> { kz.col2 = c; kz.grad = true; save(); build(); });

        }
        if (tab == 1 || tab == 3) {
        judul("4 · MUR PANEL");
        root.addView(tv("Bahan mur", 12, SUB, true));
        grid(Kustom.MUR_MAT, kz.murMat, i -> { kz.murMat = i; save(); build(); });
        root.addView(tv("Kepala mur", 12, SUB, true));
        grid(Kustom.MUR_HEAD, kz.murHead, i -> { kz.murHead = i; save(); build(); });
        root.addView(tv("Ukuran mur", 12, SUB, true));
        grid(new String[]{"Kecil", "Sedang", "Besar"}, kz.murSize, i -> { kz.murSize = i; save(); build(); });
        LinearLayout murRow = new LinearLayout(this);
        murRow.addView(btn(kz.rainbow ? "Belang pelangi: NYALA" : "Belang pelangi: mati", kz.rainbow,
            v -> { kz.rainbow = !kz.rainbow; save(); build(); }), lp());
        murRow.addView(btn(kz.loose ? "Mur kendur: NYALA" : "Mur kendur: mati", kz.loose,
            v -> { kz.loose = !kz.loose; save(); build(); toast(kz.loose ? "Mode mur kendur realistis nyala" : "Mur kendur mati"); }), lp());
        root.addView(murRow);
        root.addView(btn("Obeng virtual: putar 4 mur", false, v -> {
            screwAnim = 0; screwStart = System.currentTimeMillis(); pv.invalidate();
            toast("Obeng " + Kustom.MUR_HEAD[kz.murHead] + " memutar mur satu-satu");
        }));

        }
        if (tab == 1 || tab == 4 || tab == 5) {
        judul("5 · STRAP, LABEL, LED, RING, STIKER");
        root.addView(tv("Bahan strap", 12, SUB, true));
        grid(new String[]{"Kulit", "Kain", "Rantai", "Pastel"}, kz.strapMat, i -> { kz.strapMat = i; save(); build(); });
        root.addView(tv("Warna strap", 12, SUB, true));
        swatches(new int[]{0xFF14151B, 0xFFFFB6D2, 0xFFB6F2D2, 0xFFC24A32, 0xFF2A6FA8, 0xFFFFE93C},
            c -> { kz.strapCol = c; save(); build(); });
        root.addView(tv("Warna LED", 12, SUB, true));
        swatches(new int[]{0xFFE8263D, 0xFF39FF6A, 0xFF2A7DFF, 0xFFFFC93C, 0xFFFF4FD8, 0xFFFFFFFF},
            c -> { kz.ledCol = c; kz.col[11] = c; save(); build(); });
        teksInput("Label nama bodi", kz.label, s -> kz.label = s);
        teksInput("Nomor seri ukiran", kz.serial, s -> kz.serial = s);
        teksInput("Tulisan ring lensa", kz.ringText, s -> kz.ringText = s);
        slider("Jumlah stiker 360 di bodi", 24, kz.stickerN, v -> { kz.stickerN = v; pv.invalidate(); });
        LinearLayout stRow = new LinearLayout(this);
        stRow.addView(btn("Sticker bomb penuh", false, v -> { kz.stickerN = 24; save(); build(); }), lp());
        stRow.addView(btn("Bersihkan stiker", false, v -> { kz.stickerN = 0; save(); build(); }), lp());
        root.addView(stRow);

        }
        if (tab == 1) {
        judul("6 · PRESET, ACAK, RESET");
        grid(Kustom.PRESET, -1, i -> { kz.preset(i); save(); build(); toast("Preset " + Kustom.PRESET[i] + " terpasang"); });
        LinearLayout pr = new LinearLayout(this);
        pr.addView(btn("ACAK DESAIN", false, v -> { kz.acak(new Random()); save(); build(); }), lp());
        pr.addView(btn("RESET ASLI", false, v -> { kz.reset(); save(); build(); }), lp());
        root.addView(pr);

        judul("7 · SIMPAN DESAIN & KAMERA LAIN");
        root.addView(tv("Kamera tujuan desain", 12, SUB, true));
        root.addView(tv("Desain tersimpan khusus untuk " + kz.kamera
            + ". Ganti jenis kamera dari daftar Rak Media:", 12, SUB, false));
        root.addView(btn("PILIH JENIS KAMERA DARI DAFTAR", false,
            v -> startActivity(new Intent(this, KameraPilih.class))), lp());
        for (int s = 1; s <= 3; s++) {
            final int slot = s;
            String isi = p.getString("kz_slot" + slot, "");
            LinearLayout row = new LinearLayout(this);
            row.addView(btn("SIMPAN DESAIN " + slot, false, v -> {
                kz.saveSlot(p, "kz_slot" + slot); build(); toast("Desain " + slot + " tersimpan untuk " + kz.kamera);
            }), lp());
            row.addView(btn(isi.isEmpty() ? "Slot " + slot + " kosong" : "Terapkan desain " + slot, false, v -> {
                if (isi.isEmpty()) { toast("Slot " + slot + " kosong"); return; }
                terapkanKode(isi); save(); build(); toast("Desain " + slot + " diterapkan ke " + kz.kamera);
            }), lp());
            root.addView(row);
        }
        root.addView(btn("Terapkan desain ini ke semua kamera", false, v -> {
            String now = kz.kamera;
            for (Preset cam : Preset.ALL) kz.save(p, cam.name);
            kz.kamera = now; kz.save(p, now);
            toast("Desain diterapkan ke " + Preset.ALL.length + " kamera di daftar");
        }));

        judul("8 · EKSPOR");
        LinearLayout ex = new LinearLayout(this);
        ex.addView(btn("Ekspor PNG bodi transparan", false, v -> eksporPng()), lp());
        ex.addView(btn("QR desain", false, v -> qrDesain()), lp());
        root.addView(ex);
        root.addView(btn("Salin kode desain", false, v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("desain", kz.encode()));
            toast("Kode desain tersalin");
        }));
        root.addView(tv("Kustomisasi bodi tidak mengubah master foto/video. Desain yang sama tampil di model 3D Rakit dan mengelilingi viewfinder layar rekam.",
            12, SUB, false));
        }
        TextView selesai2 = tv("SELESAI - BALIK KE REKAM", 16, 0xFF06280F, true);
        selesai2.setGravity(Gravity.CENTER);
        selesai2.setBackground(rr(GREEN, 0, 20)); selesai2.setPadding(0, dp(15), 0, dp(15));
        LinearLayout.LayoutParams sl2 = new LinearLayout.LayoutParams(-1, -2);
        sl2.setMargins(0, dp(12), 0, 0); selesai2.setLayoutParams(sl2);
        selesai2.setOnClickListener(v -> selesaiBalikRekam());
        root.addView(selesai2);
        sv.post(() -> sv.scrollTo(0, scrollY));
    }
    private void teksInput(String label, String val, java.util.function.Consumer<String> c) {
        root.addView(tv(label, 12, SUB, true));
        LinearLayout row = new LinearLayout(this);
        EditText et = new EditText(this); et.setText(val); et.setTextColor(INK); et.setSingleLine(true);
        row.addView(et, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(btn("Pakai", false, v -> { c.accept(et.getText().toString().trim()); save(); build(); }), lp());
        root.addView(row);
    }
    private void terapkanKode(String isi) {
        try {
            String[] seg = isi.split("\\|");
            String[] tok = seg[0].split(" ");
            // tok[0..1] = MORA KUSTOM1, lalu 12 bagian, lalu mur
            for (int i = 0; i < Kustom.PART.length && i + 2 < tok.length; i++) {
                String[] a = tok[i + 2].split("-");
                kz.mat[i] = Integer.parseInt(a[0]); kz.pat[i] = Integer.parseInt(a[1]);
                kz.alp[i] = Integer.parseInt(a[2]);
                kz.col[i] = 0xFF000000 | Integer.parseInt(a[3], 16);
            }
            if (tok.length > 14) {
                String[] a = tok[14].split("-");
                kz.murMat = Integer.parseInt(a[0]); kz.murHead = Integer.parseInt(a[1]);
                kz.murSize = Integer.parseInt(a[2]); kz.rainbow = a[3].equals("1");
                kz.grad = a[4].equals("1");
                kz.col2 = 0xFF000000 | Integer.parseInt(a[5], 16);
                kz.ledCol = 0xFF000000 | Integer.parseInt(a[6], 16);
                kz.stickerN = Integer.parseInt(a[7]);
            }
            if (seg.length > 1) kz.label = seg[1];
            if (seg.length > 2) kz.serial = seg[2];
            if (seg.length > 3) kz.ringText = seg[3];
        } catch (Exception e) { toast("Kode desain tidak terbaca"); }
    }
    private void eksporPng() {
        try {
            Bitmap bmp = Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            Preview tmp = new Preview(this);
            tmp.measure(View.MeasureSpec.makeMeasureSpec(1200, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
            tmp.layout(0, 0, 1200, 800);
            tmp.exportMode = true;
            tmp.draw(c);
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Images.Media.DISPLAY_NAME, "MoraDigcam-bodi-" + System.currentTimeMillis() + ".png");
            cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            cv.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MoraDigcam");
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) { toast("Ekspor gagal: MediaStore menolak"); return; }
            OutputStream os = getContentResolver().openOutputStream(uri);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
            os.close();
            toast("PNG bodi transparan tersimpan di Pictures/MoraDigcam");
        } catch (Exception e) { toast("Ekspor gagal: " + e.getMessage()); }
    }
    private void qrDesain() {
        String code = kz.encode();
        boolean[][] m = Qr.make(code);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(10), dp(14), dp(6));
        if (m == null) {
            box.addView(tv("Kode terlalu panjang untuk QR, pakai Salin kode desain.\n" + code, 12, INK, false));
        } else {
            View qv = new View(this) {
                @Override protected void onDraw(Canvas c) {
                    Paint paint = new Paint();
                    paint.setColor(Color.WHITE); c.drawRect(0, 0, getWidth(), getHeight(), paint);
                    paint.setColor(Color.BLACK);
                    float cell = Math.min(getWidth(), getHeight()) / (float) (m.length + 2);
                    for (int r = 0; r < m.length; r++)
                        for (int col = 0; col < m.length; col++)
                            if (m[r][col]) c.drawRect((col + 1) * cell, (r + 1) * cell,
                                (col + 2) * cell, (r + 2) * cell, paint);
                }
            };
            box.addView(qv, new LinearLayout.LayoutParams(-1, dp(300)));
            box.addView(tv(code, 10, SUB, false));
        }
        Haptic.dialog(new android.app.AlertDialog.Builder(this).setTitle("QR desain " + kz.kamera)
            .setView(box).setPositiveButton("Tutup", null).show());
    }

    // ------------------------------------------------ pratinjau bodi, ketuk bagian
    class Preview extends View {
        boolean exportMode;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF[] region = new RectF[Kustom.PART.length];
        Preview(android.content.Context c) { super(c); }
        private void pola(Canvas c, RectF r, int patIdx, int base) {
            if (patIdx == 0) return;
            c.save(); c.clipRect(r);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3);
            paint.setColor(Color.argb(90, 255, 255, 255));
            Random rnd = new Random(7);
            switch (patIdx) {
                case 1: for (float x = r.left - r.height(); x < r.right; x += 26)
                    c.drawLine(x, r.bottom, x + r.height(), r.top, paint); break;
                case 2: paint.setStyle(Paint.Style.FILL); paint.setColor(Color.argb(70, 0, 0, 0));
                    for (float x = r.left; x < r.right; x += 36)
                        for (float y = r.top; y < r.bottom; y += 36)
                            if (((int) ((x - r.left) / 36) + (int) ((y - r.top) / 36)) % 2 == 0)
                                c.drawRect(x, y, x + 36, y + 36, paint); break;
                case 3: paint.setStyle(Paint.Style.FILL);
                    for (int i = 0; i < 26; i++) {
                        paint.setColor(Color.argb(110, 40 + rnd.nextInt(60), 70 + rnd.nextInt(60), 30));
                        c.drawOval(r.left + rnd.nextFloat() * r.width(), r.top + rnd.nextFloat() * r.height(),
                            r.left + rnd.nextFloat() * r.width() + 50, r.top + rnd.nextFloat() * r.height() + 26, paint);
                    } break;
                case 4: paint.setStyle(Paint.Style.FILL);
                    for (int i = 0; i < 90; i++) {
                        paint.setColor(Color.HSVToColor(160, new float[]{rnd.nextInt(360), .8f, .95f}));
                        c.drawCircle(r.left + rnd.nextFloat() * r.width(),
                            r.top + rnd.nextFloat() * r.height(), 2 + rnd.nextFloat() * 5, paint);
                    } break;
                case 5: for (int i = 0; i < 7; i++) {
                        Path ph = new Path();
                        float y = r.top + i * r.height() / 6f;
                        ph.moveTo(r.left, y);
                        ph.cubicTo(r.left + r.width() * .3f, y - 24, r.left + r.width() * .6f, y + 24, r.right, y - 8);
                        c.drawPath(ph, paint);
                    } break;
                default: paint.setStrokeWidth(2);
                    for (float x = r.left; x < r.right; x += 14) c.drawLine(x, r.bottom, x + r.height() * .4f, r.top, paint);
                    for (float x = r.left; x < r.right; x += 14) c.drawLine(x, r.top, x + r.height() * .4f, r.bottom, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            c.restore();
        }
        private void tekstur(Canvas c, RectF r, int tex) {
            if (tex == 0) return;
            c.save(); c.clipRect(r);
            Random rnd = new Random(11);
            switch (tex) {
                case 1: paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2); paint.setColor(0xFF3E4048);
                    for (float x = r.left - r.height(); x < r.right; x += 14) {
                        c.drawLine(x, r.bottom, x + r.height() * .5f, r.top, paint);
                        c.drawLine(x, r.top, x + r.height() * .5f, r.bottom, paint);
                    } break;
                case 2: paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3); paint.setColor(0x66000000);
                    for (int i = 0; i < 9; i++) {
                        Path ph = new Path(); float y = r.top + i * r.height() / 8f;
                        ph.moveTo(r.left, y);
                        ph.cubicTo(r.left + r.width() * .3f, y + 10, r.left + r.width() * .7f, y - 10, r.right, y + 4);
                        c.drawPath(ph, paint);
                    } break;
                case 3: paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2);
                    paint.setPathEffect(new DashPathEffect(new float[]{8f, 6f}, 0f));
                    paint.setColor(0xFFFFE9A8);
                    c.drawRoundRect(r.left + 10, r.top + 10, r.right - 10, r.bottom - 10, 18, 18, paint);
                    paint.setPathEffect(null); break;
                case 4: paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.5f);
                    paint.setColor(Color.argb(70, 255, 255, 255));
                    for (float y = r.top; y < r.bottom; y += 5) c.drawLine(r.left, y, r.right, y, paint); break;
                case 5: paint.setStyle(Paint.Style.FILL);
                    for (int i = 0; i < 140; i++) {
                        paint.setColor(Color.HSVToColor(220, new float[]{rnd.nextInt(360), .7f, 1f}));
                        c.drawCircle(r.left + rnd.nextFloat() * r.width(),
                            r.top + rnd.nextFloat() * r.height(), 2.2f, paint);
                    } break;
                case 6: paint.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                        new int[]{0x668AFFD8, 0x66FF8AC2, 0x668AC2FF, 0x66FFE98A}, null, Shader.TileMode.CLAMP));
                    c.drawRect(r, paint); paint.setShader(null); break;
                case 7: paint.setStyle(Paint.Style.FILL); paint.setColor(Color.argb(60, 182, 255, 92));
                    c.drawRect(r, paint); break;
                case 8: paint.setStyle(Paint.Style.FILL);
                    for (int i = 0; i < 16; i++) {
                        paint.setColor(Color.HSVToColor(new float[]{rnd.nextInt(360), .75f, .95f}));
                        float x = r.left + rnd.nextFloat() * (r.width() - 70);
                        float y = r.top + rnd.nextFloat() * (r.height() - 26);
                        c.save(); c.rotate(rnd.nextInt(41) - 20, x, y);
                        c.drawRoundRect(x, y, x + 66, y + 24, 12, 12, paint); c.restore();
                    } break;
            }
            paint.setStyle(Paint.Style.FILL);
            c.restore();
        }
        private void isi(Canvas c, RectF r, int partIdx, float rad) {
            int col = kz.partColor(partIdx);
            paint.setStyle(Paint.Style.FILL);
            if (kz.grad && partIdx <= 3) {
                paint.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                    col, Color.argb(Color.alpha(col), Color.red(kz.col2), Color.green(kz.col2), Color.blue(kz.col2)),
                    Shader.TileMode.CLAMP));
            } else paint.setShader(null);
            paint.setColor(col);
            c.drawRoundRect(r, rad, rad, paint);
            paint.setShader(null);
            tekstur(c, r, Kustom.MAT_TEX[kz.mat[partIdx]]);
            pola(c, r, kz.pat[partIdx], col);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.5f);
            paint.setColor(partIdx == part && !exportMode ? ORANGE : 0x55000000);
            c.drawRoundRect(r, rad, rad, paint);
            paint.setStyle(Paint.Style.FILL);
            region[partIdx] = new RectF(r);
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() != MotionEvent.ACTION_DOWN) return true;
            // mur dulu: putar obeng
            float w = getWidth(), h = getHeight();
            float[][] mur = {{w * .30f, h * .30f}, {w * .66f, h * .30f}, {w * .30f, h * .72f}, {w * .66f, h * .72f}};
            for (int i = 0; i < 4; i++) {
                float dx = e.getX() - mur[i][0], dy = e.getY() - mur[i][1];
                if (dx * dx + dy * dy < dp(30) * dp(30)) {
                    screwAnim = i; screwStart = System.currentTimeMillis(); invalidate();
                    toast("Obeng " + Kustom.MUR_HEAD[kz.murHead] + " memutar mur " + (i + 1)
                        + (kz.loose ? " (kendur, tidak rapat)" : " rapat"));
                    return true;
                }
            }
            for (int i = Kustom.PART.length - 1; i >= 0; i--) {
                if (region[i] != null && region[i].contains(e.getX(), e.getY())) {
                    part = i; build(); return true;
                }
            }
            return true;
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (!exportMode) {
                paint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{0xFF4A3421, 0xFF33261B, 0xFF241A12}, null, Shader.TileMode.CLAMP));
                paint.setStyle(Paint.Style.FILL);
                c.drawRoundRect(0, 0, w, h, dp(24), dp(24), paint);
                paint.setShader(null);
                paint.setColor(0xFFFFB04A); paint.setTextSize(dp(14)); paint.setTypeface(Typeface.DEFAULT_BOLD);
                c.drawText("BODI " + kz.kamera.toUpperCase(Locale.US) + " · ketuk bagian / mur", dp(16), dp(28), paint);
                paint.setColor(0x66000000);
                c.drawOval(w * .10f, h * .84f, w * .92f, h * .96f, paint);
            }
            float bx = w * .16f, by = h * .20f, bw = w * .68f, bh = h * .58f;
            // strap di belakang bodi
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(kz.strapMat == 2 ? dp(5) : dp(10));
            paint.setColor(kz.strapCol);
            if (kz.strapMat == 2) paint.setPathEffect(new DashPathEffect(new float[]{10f, 7f}, 0f));
            Path strap = new Path();
            strap.moveTo(bx + bw * .86f, by + bh * .18f);
            strap.quadTo(w * .99f, by + bh * .5f, bx + bw * .86f, by + bh * .82f);
            c.drawPath(strap, paint);
            paint.setPathEffect(null); paint.setStyle(Paint.Style.FILL);
            // bodi dasar + panel depan (kiri, blok lensa)
            RectF bodi = new RectF(bx, by, bx + bw, by + bh);
            paint.setColor(0xFF24252C); c.drawRoundRect(bodi, dp(28), dp(28), paint);
            isi(c, new RectF(bx, by + bh * .06f, bx + bw * .20f, by + bh * .94f), 2, dp(24));
            // PCB di balik panel kiri
            RectF panel = new RectF(bx + bw * .20f, by + bh * .08f, bx + bw * .72f, by + bh * .92f);
            paint.setColor(0xFF0E6B34); c.drawRoundRect(panel, dp(20), dp(20), paint);
            paint.setColor(0xFF5CFF9D); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3);
            c.drawLine(panel.left + 18, panel.bottom - 24, panel.centerX(), panel.centerY(), paint);
            c.drawLine(panel.centerX(), panel.centerY(), panel.right - 18, panel.bottom - 24, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF14161A);
            c.drawRoundRect(panel.left + 26, panel.top + 26, panel.left + 120, panel.top + 86, 8, 8, paint);
            paint.setColor(0xFFF4EFFF); paint.setTextSize(dp(11)); paint.setTypeface(Typeface.DEFAULT_BOLD);
            c.drawText("MORA DSP", panel.left + 36, panel.top + 62, paint);
            paint.setColor(0xFFC8A13A);
            for (int i = 0; i < 5; i++)
                c.drawRoundRect(panel.right - 130 + i * 24, panel.top + 30, panel.right - 112 + i * 24, panel.top + 66, 5, 5, paint);
            // kaset + reel, gear bergerak saat obeng/animasi
            RectF kaset = new RectF(panel.left + 30, panel.centerY() - bh * .13f, panel.right - 30, panel.centerY() + bh * .16f);
            paint.setColor(0xFF191A20); c.drawRoundRect(kaset, dp(12), dp(12), paint);
            paint.setColor(0xFFF2E7C9);
            c.drawRoundRect(kaset.left + 8, kaset.top + 8, kaset.right - 8, kaset.top + bh * .09f, 6, 6, paint);
            paint.setColor(0xFF22242A); paint.setTextSize(dp(11));
            paint.setTextAlign(Paint.Align.CENTER);
            c.drawText("MORA MiniDV 60", kaset.centerX(), kaset.top + bh * .075f, paint);
            paint.setTextAlign(Paint.Align.LEFT);
            for (float rx : new float[]{kaset.left + kaset.width() * .26f, kaset.left + kaset.width() * .74f}) {
                paint.setColor(0xFFF4F4F4); c.drawCircle(rx, kaset.centerY() + 12, bh * .075f, paint);
                paint.setColor(0xFF111111); c.drawCircle(rx, kaset.centerY() + 12, bh * .03f, paint);
            }
            isi(c, panel, 0, dp(20));
            // tutup kaset garis di panel
            RectF tutupKaset = new RectF(panel.left + 14, panel.bottom - bh * .20f, panel.right - 14, panel.bottom - 12);
            isi(c, tutupKaset, 8, dp(12));
            // panel kanan / tutup baterai belakang
            isi(c, new RectF(bx + bw * .72f, by + bh * .08f, bx + bw * .86f, by + bh * .92f), 1, dp(16));
            isi(c, new RectF(bx + bw * .86f, by + bh * .22f, bx + bw, by + bh * .92f), 7, dp(16));
            // grip bawah
            isi(c, new RectF(bx + bw * .30f, by + bh * .86f, bx + bw * .78f, by + bh * 1.02f), 3, dp(16));
            // handle + dial + shutter
            paint.setColor(0xFF2E2F38);
            c.drawRoundRect(bx + bw * .18f, by - bh * .13f, bx + bw * .78f, by + bh * .02f, dp(14), dp(14), paint);
            isi(c, new RectF(bx + bw * .56f, by - bh * .10f, bx + bw * .68f, by + bh * .04f), 6, dp(20));
            isi(c, new RectF(bx + bw * .76f, by - bh * .10f, bx + bw * .90f, by + bh * .04f), 5, dp(20));
            paint.setColor(Color.WHITE); paint.setTextSize(dp(11)); paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextAlign(Paint.Align.CENTER);
            c.drawText("REC", bx + bw * .83f, by - bh * .015f, paint);
            paint.setTextAlign(Paint.Align.LEFT);
            // strap lug
            isi(c, new RectF(bx + bw * .82f, by + bh * .12f, bx + bw * .90f, by + bh * .24f), 9, dp(8));
            // lensa + ring
            float lx = bx + bw * .10f, ly = by + bh * .50f, lr = bh * .34f;
            paint.setColor(0xFF101116); c.drawCircle(lx, ly, lr, paint);
            RectF ring = new RectF(lx - lr, ly - lr, lx + lr, ly + lr);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(7) + kz.thick / 12f);
            paint.setColor(kz.partColor(4));
            c.drawCircle(lx, ly, lr * .92f, paint);
            paint.setStyle(Paint.Style.FILL);
            region[4] = ring;
            paint.setShader(new RadialGradient(lx - lr * .3f, ly - lr * .3f, lr * .8f,
                new int[]{0xFFDFF2FF, 0xFF2A6FA8, 0xFF0A1E33, 0xFF05070C}, null, Shader.TileMode.CLAMP));
            c.drawCircle(lx, ly, lr * .68f, paint);
            paint.setShader(null);
            paint.setColor(0xCCFFFFFF);
            c.drawOval(lx - lr * .45f, ly - lr * .5f, lx - lr * .05f, ly - lr * .18f, paint);
            paint.setColor(0xFFF4EFFF); paint.setTextSize(dp(10)); paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextAlign(Paint.Align.CENTER);
            c.drawText(kz.ringText, lx, ly + lr + dp(16), paint);
            paint.setTextAlign(Paint.Align.LEFT);
            // label nama + seri ukiran
            RectF labelR = new RectF(bx + bw * .24f, by + bh * .12f, bx + bw * .58f, by + bh * .24f);
            isi(c, labelR, 10, dp(10));
            paint.setColor(0xFF16161A); paint.setTextSize(dp(15)); paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextAlign(Paint.Align.CENTER);
            c.drawText(kz.label, labelR.centerX(), labelR.centerY() + dp(5), paint);
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setColor(0xFFD8C7AE); paint.setTextSize(dp(10)); paint.setTypeface(Typeface.DEFAULT);
            c.drawText(kz.serial, bx + bw * .74f, by + bh * .97f, paint);
            // LED
            RectF led = new RectF(bx + bw * .90f, by + bh * .08f, bx + bw * .97f, by + bh * .16f);
            paint.setColor(kz.ledCol); c.drawOval(led, paint);
            paint.setColor(0x88FFFFFF); c.drawOval(led.left + 4, led.top + 3, led.centerX(), led.centerY(), paint);
            region[11] = new RectF(led.left - 14, led.top - 14, led.right + 14, led.bottom + 14);
            // stiker die-cut realistis di bodi (hindari lensa kiri dan LED kanan atas)
            if (kz.stickerN > 0) {
                Random r = new Random(9);
                for (int i = 0; i < kz.stickerN; i++) {
                    float x = bx + bw * .30f + r.nextFloat() * bw * .56f;
                    float y = by + bh * .30f + r.nextFloat() * bh * .56f;
                    StickerArt.draw(c, x, y, dp(52) * (.8f + r.nextFloat() * .5f),
                        r.nextInt(12), r.nextInt(30), 1 + r.nextInt(4), r.nextInt(41) - 20);
                }
            }
            // mur 4 titik + obeng animasi
            float[][] mur = {{w * .30f, h * .30f}, {w * .66f, h * .30f}, {w * .30f, h * .72f}, {w * .66f, h * .72f}};
            float mr = dp(11) + kz.murSize * dp(4);
            float spin = 0;
            if (screwAnim >= 0) {
                float t = (System.currentTimeMillis() - screwStart) / 900f;
                if (t >= 1f) screwAnim = -1; else { spin = t * 12.56f; postInvalidateDelayed(16); }
            }
            for (int i = 0; i < 4; i++) {
                float x = mur[i][0], y = mur[i][1];
                float ang = (screwAnim == i || screwAnim == 0) ? spin : (kz.loose ? 0.8f : 0f);
                paint.setColor(0x55000000); c.drawCircle(x + 3, y + 4, mr, paint);
                int mc = kz.murColor(i);
                paint.setShader(new RadialGradient(x - mr * .4f, y - mr * .4f, mr * 1.7f,
                    new int[]{0xFFFFFFFF, mc, 0xFF2A2B33}, new float[]{0f, .45f, 1f}, Shader.TileMode.CLAMP));
                c.drawCircle(x, y, mr, paint);
                paint.setShader(null);
                if (kz.murMat == 11) { // akrilik: tembus + outline
                    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.5f);
                    paint.setColor(0xFFDFF2FF); c.drawCircle(x, y, mr, paint);
                    paint.setStyle(Paint.Style.FILL);
                }
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(3)); paint.setColor(0xFF16161A);
                switch (kz.murHead) {
                    case 1: garis(c, x, y, mr * .62f, ang); break;
                    case 2: for (int k = 0; k < 3; k++) garis(c, x, y, mr * .62f, ang + k * 1.047f); break;
                    case 3: case 4: {
                        int sisi = kz.murHead == 3 ? 6 : 3;
                        Path ph = new Path();
                        for (int k = 0; k < sisi; k++) {
                            double a = ang + k * 2 * Math.PI / sisi;
                            float ex = x + mr * .55f * (float) Math.cos(a);
                            float ey = y + mr * .55f * (float) Math.sin(a);
                            if (k == 0) ph.moveTo(ex, ey); else ph.lineTo(ex, ey);
                        }
                        ph.close(); c.drawPath(ph, paint); break;
                    }
                    case 5: for (int k = 0; k < 12; k++) {
                        double a = ang + k * Math.PI / 6;
                        c.drawLine(x + mr * .78f * (float) Math.cos(a), y + mr * .78f * (float) Math.sin(a),
                            x + mr * .98f * (float) Math.cos(a), y + mr * .98f * (float) Math.sin(a), paint);
                    } break;
                    case 6: paint.setStyle(Paint.Style.FILL); paint.setColor(mc);
                        c.drawOval(x - mr * 1.5f, y - mr * .55f, x - mr * .2f, y + mr * .55f, paint);
                        c.drawOval(x + mr * .2f, y - mr * .55f, x + mr * 1.5f, y + mr * .55f, paint);
                        paint.setStyle(Paint.Style.STROKE); paint.setColor(0xFF16161A);
                        c.drawCircle(x, y, mr * .45f, paint); break;
                    default: paint.setStyle(Paint.Style.FILL); paint.setColor(0xFF16161A);
                        c.drawCircle(x, y, mr * .28f, paint); break;
                    case 0: garis(c, x, y, mr * .62f, ang); garis(c, x, y, mr * .62f, ang + 1.571f); break;
                }
                paint.setStyle(Paint.Style.FILL);
                if (screwAnim == i || screwAnim == 0) { // obeng virtual di atas mur
                    paint.setColor(0xFF8A8F99);
                    c.save(); c.rotate((float) Math.toDegrees(ang), x, y);
                    c.drawRect(x - dp(3), y - dp(64), x + dp(3), y - mr * .5f, paint);
                    paint.setColor(ORANGE);
                    c.drawRoundRect(x - dp(11), y - dp(108), x + dp(11), y - dp(62), dp(10), dp(10), paint);
                    c.restore();
                }
            }
            if (!exportMode) {
                paint.setColor(0xFFD8C7AE); paint.setTextSize(dp(11)); paint.setTypeface(Typeface.DEFAULT);
                c.drawText(Kustom.PART[part] + " · " + Kustom.MAT[kz.mat[part]]
                    + " · mur " + Kustom.MUR_MAT[kz.murMat] + " " + Kustom.MUR_HEAD[kz.murHead],
                    dp(16), h - dp(14), paint);
            }
        }
        private void garis(Canvas c, float x, float y, float r, float a) {
            c.drawLine(x - r * (float) Math.cos(a), y - r * (float) Math.sin(a),
                x + r * (float) Math.cos(a), y + r * (float) Math.sin(a), paint);
        }
    }
}
