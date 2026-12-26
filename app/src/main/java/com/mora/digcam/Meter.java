package com.mora.digcam;

import android.media.*;

/** Volume mikrofon untuk AUDIO BEND saat tidak merekam. */
final class Meter {
    private AudioRecord mic;
    private Thread thread;
    private volatile boolean running;
    volatile float peak;

    boolean start() {
        try {
            int size = Math.max(4096, AudioRecord.getMinBufferSize(8000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT) * 2);
            mic = new AudioRecord(MediaRecorder.AudioSource.MIC, 8000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size);
            if (mic.getState() != AudioRecord.STATE_INITIALIZED) { mic.release(); return false; }
            mic.startRecording();
            running = true;
            thread = new Thread() { public void run() {
                short[] in = new short[400];
                while (running) {
                    int n = mic.read(in, 0, in.length);
                    if (n <= 0) {
                        try { sleep(20); } catch (InterruptedException e) { return; }
                        continue;
                    }
                    int top = 0;
                    for (int i = 0; i < n; i++) top = Math.max(top, Math.abs((int) in[i]));
                    peak = top / 32767f;
                }
            }};
            thread.start();
            return true;
        } catch (Exception e) {
            android.util.Log.e("digcam", "meter", e);
            return false;
        }
    }

    void stop() {
        if (!running) return;
        running = false;
        try { thread.join(500); } catch (InterruptedException ignored) {}
        try { mic.stop(); } catch (RuntimeException ignored) {}
        mic.release();
    }
}
