package com.mora.digcam;

/**
 * Jembatan ke inti Rust (rust/mora-core). Selalu ada fallback Java:
 * bila libmora_core.so tidak ada di APK, aplikasi jalan persis seperti
 * sebelumnya. Migrasi bertahap, satu fungsi sekali jalan, dites dulu.
 */
final class RustCore {
    private static final boolean LOADED;

    static {
        boolean ok = false;
        try {
            System.loadLibrary("mora_core");
            ok = nativeVersion() == 1;
        } catch (Throwable t) {
            ok = false; // fallback Java, bukan error
        }
        LOADED = ok;
    }

    private RustCore() {}

    static boolean available() {
        return LOADED;
    }

    private static native int nativeVersion();

    private static native int nativeBlendPixel(int master, int effect, float intensity);

    private static native int nativeRigScore(
            int signalOk, int batteryPct, int mediaLeftPct, int partsInstalled, int partsTotal);

    /** Blend pixel 0xAARRGGBB, alpha master dipertahankan. */
    static int blendPixel(int master, int effect, float intensity) {
        if (LOADED) return nativeBlendPixel(master, effect, intensity);
        float t = Math.max(0f, Math.min(1f, intensity));
        int a = master & 0xFF000000;
        int r = blendChannel((master >> 16) & 0xFF, (effect >> 16) & 0xFF, t);
        int g = blendChannel((master >> 8) & 0xFF, (effect >> 8) & 0xFF, t);
        int b = blendChannel(master & 0xFF, effect & 0xFF, t);
        return a | (r << 16) | (g << 8) | b;
    }

    private static int blendChannel(int master, int effect, float t) {
        return Math.round(master + (effect - master) * t);
    }

    /** Skor rig 0..1000, NO SIGNAL = 0. */
    static int rigScore(boolean signalOk, int batteryPct, int mediaLeftPct,
                        int partsInstalled, int partsTotal) {
        if (LOADED) {
            return nativeRigScore(signalOk ? 1 : 0, batteryPct, mediaLeftPct,
                    partsInstalled, partsTotal);
        }
        if (!signalOk) return 0;
        float bat = Math.max(0, Math.min(100, batteryPct)) / 100f;
        float media = Math.max(0, Math.min(100, mediaLeftPct)) / 100f;
        float parts = partsTotal > 0
                ? Math.max(0, Math.min(partsTotal, partsInstalled)) / (float) partsTotal
                : 1f;
        return Math.round((bat * 0.3f + media * 0.3f + parts * 0.4f) * 1000f);
    }
}
