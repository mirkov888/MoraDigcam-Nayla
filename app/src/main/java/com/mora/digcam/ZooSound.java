package com.mora.digcam;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Handler;
import java.util.Random;

/** Suara hewan pendek dan pelan, dibuat sendiri (tanpa berkas). Diam bila HP mode senyap/getar. */
final class ZooSound {
    private static final int RATE = 22050;

    static void play(Context c, int animal, Handler ui) {
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (am.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return;
        short[] s = make(animal);
        try {
            final AudioTrack t = new AudioTrack(AudioManager.STREAM_SYSTEM, RATE, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, s.length * 2, AudioTrack.MODE_STATIC);
            t.write(s, 0, s.length);
            t.play();
            ui.postDelayed(new Runnable() { public void run() { t.release(); } }, s.length * 1000L / RATE + 200);
        } catch (RuntimeException ignored) {}
    }

    /** Nada meluncur dari f0 ke f1; rough = campuran desis, pulse = getaran putus-putus (Hz). */
    private static void tone(short[] out, float from, float len, float f0, float f1, float rough, float pulse, Random r) {
        int a = (int) (from * RATE), n = (int) (len * RATE);
        double ph = 0;
        for (int i = 0; i < n && a + i < out.length; i++) {
            float k = (float) i / n;
            ph += 2 * Math.PI * (f0 + (f1 - f0) * k) / RATE;
            double v = Math.sin(ph) + .35 * Math.sin(2 * ph) + .2 * Math.sin(3 * ph);
            v = v * (1 - rough) + (r.nextFloat() * 2 - 1) * rough * 1.4;
            if (pulse > 0) v *= .5 + .5 * Math.sin(2 * Math.PI * pulse * i / RATE);
            double env = Math.min(1, Math.min(k * 12, (1 - k) * 5));
            out[a + i] = (short) Math.max(-32000, Math.min(32000, v * env * 5200));
        }
    }

    private static short[] make(int animal) {
        Random r = new Random(animal);
        short[] s = new short[(int) (.9f * RATE)];
        switch (animal) {
            case Zoo.PIGEON: tone(s, 0, .3f, 420, 360, .05f, 18, r); tone(s, .4f, .4f, 450, 330, .05f, 16, r); break;
            case Zoo.CAT: tone(s, 0, .22f, 520, 880, .02f, 0, r); tone(s, .2f, .5f, 880, 430, .03f, 0, r); break;
            case Zoo.DOG: tone(s, 0, .14f, 330, 210, .35f, 0, r); tone(s, .26f, .16f, 350, 220, .35f, 0, r); break;
            case Zoo.HEN: for (int i = 0; i < 3; i++) tone(s, i * .16f, .09f, 700, 480, .2f, 0, r); tone(s, .52f, .22f, 620, 900, .15f, 0, r); break;
            case Zoo.DUCK: tone(s, 0, .16f, 900, 1700, 0, 0, r); tone(s, .17f, .2f, 1600, 800, 0, 0, r); break;
            case Zoo.OWL: tone(s, 0, .25f, 370, 340, .02f, 0, r); tone(s, .38f, .45f, 350, 300, .02f, 8, r); break;
            case Zoo.KOI: case Zoo.AXOLOTL: for (int i = 0; i < 3; i++) tone(s, i * .2f, .1f, 300 + i * 90, 900 + i * 90, 0, 0, r); break;
            case Zoo.FLY: tone(s, 0, .6f, 1500, 2100, 0, 24, r); break;
            case Zoo.GECKO: for (int i = 0; i < 5; i++) tone(s, i * .12f, .05f, 1900, 1400, .1f, 0, r); break;
            case Zoo.RACCOON: tone(s, 0, .3f, 500, 760, .4f, 30, r); tone(s, .34f, .2f, 800, 600, .3f, 24, r); break;
            case Zoo.CAPY: tone(s, 0, .3f, 260, 300, .1f, 14, r); break;
            default: tone(s, 0, .22f, 190, 150, .12f, 38, r); tone(s, .34f, .3f, 200, 140, .12f, 36, r); break;
        }
        return s;
    }
}
