package com.mora.digcam;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

/** Keadaan alat per kamera: rig, baterai, kaset, film, kartu. Semua hanya simulasi di penyimpanan aplikasi. */
final class GearState {
    private final SharedPreferences p;
    private String cam = "";
    Gear.Rig rig = new Gear.Rig();
    int cls;
    boolean brandCam, phone, video, filmCam, mechanical, actionCam;
    int shape = -1;
    String format, family = "GENERIC";
    /** Peringatan baterai terakhir yang sudah diumumkan. */
    private int warned = 100;

    GearState(Context c) { ctx = c; p = c.getSharedPreferences("alat", Context.MODE_PRIVATE); }

    boolean needSetup() { return p.getBoolean("wajibTape", true); }
    boolean needGear() { return p.getBoolean("wajibAks", true); }
    boolean instantCharge() { return p.getBoolean("isiInstan", false); }
    void flag(String k, boolean v) { p.edit().putBoolean(k, v).apply(); }

    void use(Preset preset) {
        String n = preset.name;
        boolean changed = !n.equals(cam);
        cam = n;
        int kind = MediaKind.of(preset);
        phone = kind == MediaKind.PHONE;
        boolean shaped = preset.shape >= 0 && preset.shape < 100;
        String[] named = {"VX1000", "VX2100", "DVX100", "HI8 CAM", "JVC VHS-C", "BETACAM SP", "IKEGAMI TUBE", "CCTV TUBE", "CCTV CLEAN", "CCTV FISHEYE",
                "CCTV PIGEON", "MAVICA", "TRV9", "TRV107", "TRV240E D8", "CCD-TRV21E", "SONY DCR-TRV900", "GAME BOY CAMERA"};
        boolean listed = shaped && preset.cat == Preset.TAPE;
        for (String x : named) listed |= x.equalsIgnoreCase(n);
        boolean tapeless = n.toUpperCase(Locale.US).contains("HANDYCAM") || kind == MediaKind.CARD;
        cls = listed ? Gear.classOf(n, true, phone, tapeless) : Gear.FREE;
        format = Gear.tapeFormat(n, cls);
        filmCam = shaped && preset.cat == Preset.FILM && kind != MediaKind.INSTANT && !preset.spec.toUpperCase(Locale.US).contains("MP");
        brandCam = shaped || listed && cls != Gear.GAMEBOY;
        shape = preset.shape;
        actionCam = shape >= 9 && shape <= 12;
        video = listed || preset.cat == Preset.TAPE || preset.cat == Preset.REKAM || actionCam;
        family = Gear.family(n, preset.brand);
        mechanical = filmCam && Gear.mechanical(n);
        if (changed) {
            String saved = p.getString("rig_" + n, "");
            rig = Gear.Rig.load(saved);
            warned = 100;
            if (actionCam && saved.isEmpty()) {
                // Rig awal realistis supaya preset langsung bisa rekam; user bebas mengganti di Rakit.
                rig.v[Gear.Rig.BATT] = defaultBattery(n);
                rig.v[Gear.Rig.CARD] = 1; // SanDisk Extreme 128GB V30
                rig.v[Gear.Rig.CARDGB] = 0;
                rig.v[Gear.Rig.MIC] = shape == 9 || shape == 12 ? 14 : 0;
                rig.v[Gear.Rig.MUFF] = 1;
                rig.v[Gear.Rig.SUPPORT] = shape == 11 ? 14 : n.contains("MOBILE") ? 7
                        : shape == 10 ? 0 : family.equals("DJI") ? 19 : 15;
                save();
            }
        }
    }

    private final android.content.Context ctx;
    void save() {
        p.edit().putString("rig_" + cam, rig.save()).apply();
        RigState.pullGear(ctx, cam, this);
    }

    String camera() { return cam; }

    boolean powered() { return brandCam && !phone; }

    private int defaultBattery(String n) {
        if (n.contains("HERO 4")) return 34;
        if (n.contains("HERO 5") || n.contains("HERO 7")) return 35;
        if (n.contains("OSMO ACTION")) return 36;
        if (n.contains("POCKET")) return 37;
        if (n.contains("MAVIC")) return 38;
        return family.equals("DJI") ? 22 : 21;
    }

    // ---------------------------------------------------------------- rig bernama
    String[] presets() {
        String s = p.getString("daftar", "");
        return s.length() == 0 ? new String[0] : s.split("\n");
    }

    void savePreset(String name) {
        name = name.replace('\n', ' ').trim();
        if (name.length() == 0) return;
        String list = p.getString("daftar", "");
        for (String x : presets()) if (x.equals(name)) { p.edit().putString("rp_" + name, rig.save()).apply(); return; }
        p.edit().putString("daftar", list.length() == 0 ? name : list + "\n" + name).putString("rp_" + name, rig.save()).apply();
    }

    void loadPreset(String name) {
        rig = Gear.Rig.load(p.getString("rp_" + name, ""));
        save();
    }

    // ---------------------------------------------------------------- baterai
    float charge(int batt) {
        float v = p.getFloat("bat_" + batt, 100);
        long since = p.getLong("isi_" + batt, 0);
        // pengisian virtual: 100% dalam satu jam
        if (since > 0) v = Math.min(100, v + (System.currentTimeMillis() - since) / 36000f);
        return v;
    }

    void setCharge(int batt, float v) { p.edit().putFloat("bat_" + batt, Math.max(0, Math.min(100, v))).remove("isi_" + batt).apply(); }

    boolean charging(int batt) { return p.getLong("isi_" + batt, 0) > 0; }

    /** null = berhasil mulai, selain itu alasan. */
    String startCharge(int batt) {
        if (Gear.kindOfBattery(batt) == 2) return "Baterai kembung tidak boleh diisi. Buang dan ganti.";
        if (instantCharge()) { setCharge(batt, 100); return null; }
        p.edit().putFloat("bat_" + batt, charge(batt)).putLong("isi_" + batt, System.currentTimeMillis()).apply();
        return null;
    }

    /** Persen yang ditampilkan; baterai KW berbohong. */
    int shown(int batt) {
        float v = charge(batt);
        if (Gear.kindOfBattery(batt) == 1) v = v <= 30 ? 0 : Math.min(100, v + 18);
        return Math.round(v);
    }

    boolean dead() {
        int b = rig.v[Gear.Rig.BATT];
        if (b == 0) return false;
        float v = charge(b);
        int k = Gear.kindOfBattery(b);
        return k != 4 && (v <= .5f || k == 1 && v <= 30);
    }

    /** Pakai daya selama sekian detik; kembali teks peringatan atau null. */
    String drain(float seconds, float load) {
        int b = rig.v[Gear.Rig.BATT];
        if (!needGear() || !powered() || b == 0 || Gear.kindOfBattery(b) == 4) return null;
        if (rig.v[Gear.Rig.MONITOR] > 0) load += .4f;
        float v = charge(b);
        if (b == 25 && v < 20) load *= 2;
        setCharge(b, v - seconds * load * 100f / (Gear.life(b) * 60));
        int now = shown(b);
        int mark = now <= 10 ? 10 : now <= 20 ? 20 : 100;
        if (mark < warned) { warned = mark; return "Baterai " + now + "%"; }
        warned = mark;
        return null;
    }

    // ---------------------------------------------------------------- kaset dan film
    int tapeSeconds() { return p.getInt("pita_" + rig.v[Gear.Rig.TAPE], 0); }
    int tapeTotal() { return rig.v[Gear.Rig.TAPE] == 0 ? 0 : Integer.parseInt(Gear.field(Gear.TAPES, rig.v[Gear.Rig.TAPE])[2]) * 60; }

    int tapePass(int tape) { return Math.max(0, Integer.parseInt(Gear.field(Gear.TAPES, tape)[3])) + p.getInt("putar_" + tape, 0); }

    void tapeTick() { p.edit().putInt("pita_" + rig.v[Gear.Rig.TAPE], tapeSeconds() + 1).apply(); }

    void rewind() {
        int t = rig.v[Gear.Rig.TAPE];
        p.edit().putInt("pita_" + t, 0).putInt("putar_" + t, p.getInt("putar_" + t, 0) + (tapeSeconds() > 0 ? 1 : 0)).apply();
    }

    int framesUsed() { return p.getInt("film_" + rig.v[Gear.Rig.FILM], 0); }
    void newRoll() { p.edit().remove("film_" + rig.v[Gear.Rig.FILM]).apply(); }

    void shot() {
        if (needGear() && filmCam && rig.v[Gear.Rig.FILM] > 0) p.edit().putInt("film_" + rig.v[Gear.Rig.FILM], framesUsed() + 1).apply();
        drain(8, 1);
    }

    // ---------------------------------------------------------------- microSD
    private String key() { return rig.v[Gear.Rig.CARD] + "_" + rig.v[Gear.Rig.CARDGB]; }

    int cardSize() {
        if (rig.v[Gear.Rig.CARD] < 0) return 0;
        String[] sizes = Gear.field(Gear.CARDS, rig.v[Gear.Rig.CARD])[1].split(",");
        return Integer.parseInt(sizes[Math.min(sizes.length - 1, rig.v[Gear.Rig.CARDGB])]);
    }

    /** GB yang benar-benar ada (kartu palsu lebih kecil). */
    int realSize() {
        int fake = Integer.parseInt(Gear.field(Gear.CARDS, rig.v[Gear.Rig.CARD])[5]);
        return fake > 0 ? fake : cardSize();
    }

    float cardSpeed() { return Float.parseFloat(Gear.field(Gear.CARDS, rig.v[Gear.Rig.CARD])[2]); }
    float needSpeed() { return Gear.DVR_MBS[rig.v[Gear.Rig.RATE]]; }
    boolean fat32() { return cardSize() <= 32; }
    boolean formatted() { return p.getBoolean("fmt_" + key(), !Gear.name(Gear.CARDS[rig.v[Gear.Rig.CARD]]).startsWith("Generik")); }

    void format(boolean full) { p.edit().putBoolean("fmt_" + key(), true).remove("isi_kartu_" + key()).apply(); }

    /** Daftar rekaman: "detik:MB" dipisah titik koma. */
    String[] files() {
        String s = p.getString("isi_kartu_" + key(), "");
        return s.length() == 0 ? new String[0] : s.split(";");
    }

    private void putFiles(String[] f, int skip) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < f.length; i++) if (i != skip) b.append(f[i]).append(';');
        p.edit().putString("isi_kartu_" + key(), b.toString()).apply();
    }

    void deleteFile(int i) { putFiles(files(), i); }
    void deleteAll() { p.edit().remove("isi_kartu_" + key()).apply(); }

    long usedMB() {
        long u = 0;
        for (String f : files()) u += Long.parseLong(f.substring(f.indexOf(':') + 1));
        return u;
    }

    long freeMB() { return Math.max(0, cardSize() * 1000L - usedMB()); }

    int minutesFree() { return (int) (freeMB() / needSpeed() / 60); }

    void addRecording(int seconds) {
        long mb = Math.max(1, Math.round(seconds * needSpeed()));
        StringBuilder b = new StringBuilder(p.getString("isi_kartu_" + key(), ""));
        // FAT32 memecah file di 4 GB
        long per = fat32() ? 4000 : Long.MAX_VALUE;
        long left = mb;
        while (left > 0) {
            long part = Math.min(per, left);
            b.append(Math.max(1, seconds * part / mb)).append(':').append(part).append(';');
            left -= part;
        }
        p.edit().putString("isi_kartu_" + key(), b.toString()).apply();
    }

    // ---------------------------------------------------------------- gating
    Gear.Chain chain() { return Gear.chain(rig, cls); }

    boolean noSignal() { return cls != Gear.FREE && needSetup() && !chain().ok; }

    /** Teks layar penuh yang menutup kamera, atau null. */
    String blackout() {
        if (needGear() && powered() && !mechanical) {
            if (rig.v[Gear.Rig.BATT] == 0) return "PASANG BATERAI DULU";
            if (dead()) return "BATERAI HABIS\nIsi daya atau ganti baterai";
        }
        return null;
    }

    String signalText() {
        return noSignal() ? "NO SIGNAL\n" + cam + " belum tersambung. Butuh " + Gear.CLASS_NEEDS[cls] + ".\n" + chain().why : null;
    }

    /** Alasan tidak bisa memotret/merekam, atau null. */
    String block(boolean recording) {
        String b = blackout();
        if (b != null) return b.replace('\n', ' ');
        if (noSignal()) return "NO SIGNAL: " + chain().why;
        if (needSetup() && recording && cls != Gear.FREE && Gear.needsCard(rig)) {
            if (rig.v[Gear.Rig.CARD] < 0) return "TANPA MICROSD DVR TIDAK BISA SIMPAN VIDEO";
            if (!formatted()) return "Kartu belum diformat";
            if (freeMB() <= 0) return "microSD PENUH. Ganti kartu atau hapus rekaman";
        }
        if (needGear() && recording && actionCam) {
            if (rig.v[Gear.Rig.CARD] < 0) return "TANPA MICROSD ACTION CAM TIDAK BISA SIMPAN VIDEO";
            if (!formatted()) return "microSD belum diformat";
            if (freeMB() <= 0) return "microSD PENUH. Ganti kartu atau hapus rekaman";
        }
        if (needGear()) {
            if (recording && format != null) {
                int t = rig.v[Gear.Rig.TAPE];
                if (t == 0) return "Belum ada kaset. Pasang kaset dulu";
                if (!Gear.field(Gear.TAPES, t)[1].equals(format)) return Gear.name(Gear.TAPES[t]) + " tidak masuk kamera ini";
                if (tapeSeconds() >= tapeTotal()) return "Kaset habis. Rewind atau ganti";
            }
            if (!recording && filmCam) {
                if (rig.v[Gear.Rig.FILM] == 0) return "Belum ada film. Pasang roll dulu";
                if (framesUsed() >= rig.v[Gear.Rig.FRAMES]) return "Roll habis. Ganti roll baru";
            }
        }
        return null;
    }

    /** Pasang semua yang dibutuhkan kamera ini dengan sekali ketuk. */
    void recommend() {
        int[] v = rig.v;
        if (actionCam) {
            if (v[Gear.Rig.CARD] < 0) { v[Gear.Rig.CARD] = 1; v[Gear.Rig.CARDGB] = 0; }
            if (v[Gear.Rig.MUFF] == 0) v[Gear.Rig.MUFF] = 1;
            if (v[Gear.Rig.SUPPORT] == 0 && shape != 10)
                v[Gear.Rig.SUPPORT] = shape == 11 ? 14 : family.equals("DJI") ? 19 : 15;
        }
        if (cls != Gear.FREE) {
            Gear.recommend(rig, cls);
            if (Gear.needsCard(rig) && v[Gear.Rig.CARD] < 0) { v[Gear.Rig.CARD] = 2; v[Gear.Rig.CARDGB] = 0; }
        }
        if (powered() && !mechanical && (v[Gear.Rig.BATT] == 0 || dead() || Gear.batteryBlock(v[Gear.Rig.BATT], family, video, v[Gear.Rig.PLATE] == 1) != null)) {
            if (actionCam) {
                v[Gear.Rig.BATT] = defaultBattery(cam);
                if (charge(v[Gear.Rig.BATT]) < 40) setCharge(v[Gear.Rig.BATT], 100);
                save();
                return;
            }
            v[Gear.Rig.BATT] = 0;
            for (int i = 1; i < Gear.BATTERIES.length && v[Gear.Rig.BATT] == 0; i++)
                if (Gear.kindOfBattery(i) == 0 && Gear.batteryBlock(i, family, video, false) == null && !Gear.field(Gear.BATTERIES, i)[1].equals("ANY")) v[Gear.Rig.BATT] = i;
            if (v[Gear.Rig.BATT] == 0) v[Gear.Rig.BATT] = 32;
            if (charge(v[Gear.Rig.BATT]) < 40) setCharge(v[Gear.Rig.BATT], 100);
        }
        if (format != null) {
            int t = v[Gear.Rig.TAPE];
            if (t == 0 || !Gear.field(Gear.TAPES, t)[1].equals(format) || tapeSeconds() >= tapeTotal())
                for (int i = 1; i < Gear.TAPES.length; i++)
                    if (Gear.field(Gear.TAPES, i)[1].equals(format)) { v[Gear.Rig.TAPE] = i; if (tapeSeconds() >= tapeTotal()) rewind(); break; }
        }
        if (filmCam) {
            if (v[Gear.Rig.FILM] == 0) v[Gear.Rig.FILM] = 2;
            if (framesUsed() >= v[Gear.Rig.FRAMES]) newRoll();
        }
        save();
    }

    // ---------------------------------------------------------------- suara
    boolean muted() { return cls != Gear.FREE && needSetup() && !chain().audio.startsWith("Stereo") && !chain().audio.equals("Mono"); }
    boolean mono() { return cls != Gear.FREE && needSetup() && chain().audio.equals("Mono"); }

    /** {highpass, lowpass, gain, dropout, hiss, hum}; null = suara tidak diolah. */
    float[] audioFx() {
        int m = needGear() ? rig.v[Gear.Rig.MIC] : 0;
        float hum = 0;
        if (cls != Gear.FREE && needSetup() && rig.v[Gear.Rig.DEV] >= 0) {
            hum = Gear.DEVICES[rig.v[Gear.Rig.DEV]].hum;
            if (rig.v[Gear.Rig.LONG] == 1) hum += .3f;
        }
        boolean windy = m > 0 && rig.v[Gear.Rig.MUFF] == 0;
        if (actionCam && needGear() && m == 0 && hum == 0) {
            // Mic bawaan action cam: wind muff menekan deru angin, tanpa muff lebih kasar.
            return rig.v[Gear.Rig.MUFF] == 0
                    ? new float[]{.12f, .72f, .92f, 0, .68f, 0}
                    : new float[]{.06f, .90f, 1.02f, 0, .18f, 0};
        }
        if (m == 0 && hum == 0) return null;
        String[] f = Gear.field(Gear.MICS, m)[1].split(" ");
        float noise = Float.parseFloat(f[4]);
        return new float[]{Float.parseFloat(f[0]), Float.parseFloat(f[1]), Float.parseFloat(f[2]), Float.parseFloat(f[3]),
                noise < 0 ? 0 : windy ? .8f : .25f, hum};
    }

    // ---------------------------------------------------------------- gambar
    /** still = untuk hasil foto (flash kilat ikut); null kalau tidak ada efek. */
    RigFx.Params params(boolean still, boolean videoMode) {
        RigFx.Params q = new RigFx.Params();
        int[] v = rig.v;
        float k = v[Gear.Rig.INTENS] / 100f;
        if (cls != Gear.FREE && needSetup()) {
            Gear.Chain c = chain();
            q.noSignal = !c.ok;
            if (c.ok && v[Gear.Rig.DEV] >= 0) {
                Gear.Device d = Gear.DEVICES[v[Gear.Rig.DEV]];
                int bit = v[Gear.Rig.VCABLE] < 0 ? 0 : Integer.parseInt(Gear.field(Gear.CABLES, v[Gear.Rig.VCABLE])[1]);
                boolean digital = bit == Gear.FW;
                float cable = v[Gear.Rig.VCABLE] < 0 ? 0 : Float.parseFloat(Gear.field(Gear.CABLES, v[Gear.Rig.VCABLE])[2]);
                boolean longer = v[Gear.Rig.LONG] == 1;
                q.noise = (digital ? 0 : d.noise + cable + (longer ? .12f : 0)) * k;
                q.bleed = (digital || bit == Gear.SVIDEO ? 0 : d.bleed + (longer ? .2f : 0)) * k;
                q.sat = 1 + (d.sat - 1) * k;
                q.warm = d.warm * k;
                q.soft = d.soft * k;
                q.hum = d.hum * k * .7f;
                q.drop = d.drop * k;
                // dongle murah kadang longgar
                if (d.name.startsWith("Rantai") && System.currentTimeMillis() / 4000 % 7 == 0) q.tear = .5f * k;
            }
        }
        if (videoMode && !still && cls != Gear.FREE && needSetup() && Gear.needsCard(rig) && v[Gear.Rig.CARD] >= 0 && cardSpeed() < needSpeed())
            q.drop = Math.max(q.drop, .15f);
        if (needGear()) {
            if (format != null && v[Gear.Rig.TAPE] > 0) {
                String[] t = Gear.field(Gear.TAPES, v[Gear.Rig.TAPE]);
                int pass = tapePass(v[Gear.Rig.TAPE]);
                q.tear = Math.max(q.tear, Math.min(1, pass * .09f));
                q.noise += Math.min(.25f, pass * .02f);
                if (t[4].equals("1")) { q.noise += .15f; q.tear = 1; q.sat *= .8f; }
                if (t[3].equals("-1")) q.noise = Math.max(0, q.noise - .05f);
            }
            if (filmCam && v[Gear.Rig.FILM] > 0) {
                String[] f = Gear.field(Gear.FILMS, v[Gear.Rig.FILM])[1].split(" ");
                for (int i = 0; i < 8; i++) q.film[i] = Float.parseFloat(f[i]);
                int push = v[Gear.Rig.PUSH];
                q.film[1] += push * .1f;
                q.film[4] = Math.max(0, q.film[4] + push * .07f);
                q.scan = v[Gear.Rig.SCAN];
            }
            int b = v[Gear.Rig.BATT];
            if (powered() && b > 0) {
                if (Gear.kindOfBattery(b) == 1 && charge(b) < 45) q.drop = Math.max(q.drop, .12f);
                if (Gear.kindOfBattery(b) == 4 && v[Gear.Rig.STYLE] == 14) q.drop = Math.max(q.drop, .04f);
            }
            int s = v[Gear.Rig.SUPPORT];
            if (s > 0) {
                String[] m = Gear.field(Gear.SUPPORTS, s);
                q.sway = Float.parseFloat(m[1]);
                q.slide = videoMode ? Float.parseFloat(m[2]) : 0;
                q.roll = Float.parseFloat(m[3]);
                if (actionCam) {
                    float stab = shape == 10 || shape == 11 ? .22f : shape == 12 ? .38f
                            : cam.contains("HERO 4") || cam.contains("HERO 5") ? .72f
                            : cam.contains("HERO 7") || cam.contains("ACTION 1") ? .52f : .34f;
                    q.sway *= stab;
                    q.roll *= stab;
                }
                if (b > 0 && Gear.life(b) > 250) q.sway *= .7f;
            }
            if (!still && v[Gear.Rig.MONITOR] > 0)
                for (int i = 0; i < 4; i++) q.assist[i] = (v[Gear.Rig.ASSIST] >> i) & 1;
        }
        lensInto(q, 0, v[Gear.Rig.LENS1], v[Gear.Rig.AMT1]);
        lensInto(q, 1, v[Gear.Rig.LENS2], v[Gear.Rig.AMT2]);
        int fl = v[Gear.Rig.FLASH];
        if (fl > 0) {
            String[] f = Gear.field(Gear.FLASHES, fl);
            int type = Integer.parseInt(f[1]);
            boolean burst = type == 1 || type == 3 || type == 4 && fl != 13 || type == 5;
            if (still || !burst) {
                q.flashType = type;
                q.flashPower = v[Gear.Rig.POWER] / 100f;
                String[] c = f[2].split(" ");
                float warm = v[Gear.Rig.TEMP] / 250f;
                q.flashColor[0] = Float.parseFloat(c[0]) + warm;
                q.flashColor[1] = Float.parseFloat(c[1]);
                q.flashColor[2] = Float.parseFloat(c[2]) - warm;
                q.bpm = v[Gear.Rig.BPM];
                q.strobeSafe = v[Gear.Rig.WARN] == 1;
            }
        }
        return q.same() && q.drop == 0 ? null : q;
    }

    private void lensInto(RigFx.Params q, int slot, int lens, int amount) {
        if (lens == 0 || Gear.lensBlock(lens, cls) != null) return;
        String[] f = Gear.field(Gear.LENSES, lens);
        q.lens[slot * 2] = Float.parseFloat(f[1]);
        q.lens[slot * 2 + 1] = Float.parseFloat(f[2]);
        q.amount[slot] = amount / 100f;
    }

    /** Baris status kecil di layar. */
    String status() {
        StringBuilder b = new StringBuilder();
        if (cls != Gear.FREE && needSetup()) {
            Gear.Chain c = chain();
            b.append("SINYAL ").append(c.percent).append("% \u00b7 ").append(c.audio).append(" \u00b7 ").append(c.latency).append("ms");
        }
        if (needGear()) {
            int bt = rig.v[Gear.Rig.BATT];
            if (powered() && bt > 0) add(b, "BAT " + shown(bt) + "%");
            if (format != null && rig.v[Gear.Rig.TAPE] > 0) add(b, "TAPE " + Math.max(0, tapeTotal() - tapeSeconds()) / 60 + "m");
            if (filmCam && rig.v[Gear.Rig.FILM] > 0) add(b, "FRAME " + framesUsed() + "/" + rig.v[Gear.Rig.FRAMES]);
        }
        if (cls != Gear.FREE && Gear.needsCard(rig)) add(b, rig.v[Gear.Rig.CARD] < 0 ? "SD -" : "SD " + minutesFree() + "m");
        return b.toString();
    }

    private static void add(StringBuilder b, String s) {
        if (b.length() > 0) b.append(" \u00b7 ");
        b.append(s);
    }
}
