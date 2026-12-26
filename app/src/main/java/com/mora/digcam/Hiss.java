package com.mora.digcam;

import android.content.Context;
import android.media.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Random;

/** Suara mikrofon ditambah desis dan dengung pita, lalu digabung ke video. */
final class Hiss {
    private static final int RATE = 22050;
    private final File pcm;
    private AudioRecord mic;
    private Thread thread;
    private volatile boolean running;
    /** Puncak volume terakhir 0..1, dipakai AUDIO BEND. */
    volatile float peak;
    /** {highpass, lowpass, gain, dropout, hiss, hum} dari alat virtual; null = tidak ada. */
    float[] fx;
    /** Desis dan dengung pita lama. */
    boolean tape = true;

    Hiss(File pcm) { this.pcm = pcm; }

    boolean start() {
        try {
            final int size = Math.max(8192, AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT) * 2);
            mic = new AudioRecord(MediaRecorder.AudioSource.CAMCORDER, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size);
            if (mic.getState() != AudioRecord.STATE_INITIALIZED) { mic.release(); return false; }
            final OutputStream out = new BufferedOutputStream(new FileOutputStream(pcm));
            mic.startRecording();
            running = true;
            thread = new Thread() { public void run() {
                short[] in = new short[1024];
                byte[] bytes = new byte[2048];
                Random r = new Random();
                // tabel dengung 50+150Hz satu periode (441 sampel): tanpa sin per sampel
                float[] humTab = new float[441];
                for (int i = 0; i < 441; i++)
                    humTab[i] = (float) (Math.sin(i * 2 * Math.PI * 50 / RATE) * 420 + Math.sin(i * 2 * Math.PI * 150 / RATE) * 140);
                long at = 0;
                float low = 0, slow = 0, wind = 0;
                int gap = 0;
                try {
                    while (running) {
                        int n = mic.read(in, 0, in.length);
                        if (n <= 0) continue;
                        int top = 0;
                        for (int i = 0; i < n; i++) top = Math.max(top, Math.abs((int) in[i]));
                        peak = top / 32767f;
                        for (int i = 0; i < n; i++, at++) {
                            float hum = humTab[(int) (at % 441)];
                            float x = in[i] * .9f;
                            float[] m = fx;
                            if (m != null) {
                                slow += (x - slow) * m[0] * .4f;
                                x -= slow;
                                low += (x - low) * Math.max(.05f, m[1]);
                                x = low * m[2];
                                if (m[3] > 0) {
                                    if (gap > 0) { gap--; x = 0; }
                                    else if (r.nextFloat() < m[3] / 4000) gap = RATE / 12;
                                }
                                wind += ((r.nextFloat() * 2 - 1) * 1.73f - wind) * .004f;
                                x += wind * 9000 * Math.max(0, m[4] - .25f) + (r.nextFloat() * 2 - 1) * 208 * m[4] + hum * 2 * m[5];
                            }
                            int v = (int) (tape ? x + hum + (r.nextFloat() * 2 - 1) * 398 : x);
                            v = Math.max(-32768, Math.min(32767, v));
                            bytes[i * 2] = (byte) v;
                            bytes[i * 2 + 1] = (byte) (v >> 8);
                        }
                        out.write(bytes, 0, n * 2);
                    }
                    out.close();
                } catch (IOException e) { android.util.Log.e("digcam", "hiss", e); }
            }};
            thread.start();
            return true;
        } catch (Exception e) {
            android.util.Log.e("digcam", "hiss", e);
            return false;
        }
    }

    void stop() {
        if (!running) return;
        running = false;
        try { thread.join(1000); } catch (InterruptedException ignored) {}
        try { mic.stop(); } catch (RuntimeException ignored) {}
        mic.release();
    }

    private static final class Packet {
        byte[] data;
        long time;
        int flags;
    }

    /** Gabungkan suara ke video. Kalau gagal, video asli (tanpa suara) tetap utuh. */
    void mux(Context c, Uri video) {
        File tmp = new File(c.getCacheDir(), "gabung.mp4");
        ParcelFileDescriptor fd = null;
        MediaExtractor ex = new MediaExtractor();
        MediaMuxer mux = null;
        try {
            ArrayList<Packet> audio = new ArrayList<Packet>();
            MediaFormat sound = encode(audio);
            fd = c.getContentResolver().openFileDescriptor(video, "r");
            ex.setDataSource(fd.getFileDescriptor());
            MediaFormat picture = null;
            for (int i = 0; i < ex.getTrackCount(); i++)
                if (ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME).startsWith("video/")) {
                    picture = ex.getTrackFormat(i);
                    ex.selectTrack(i);
                    break;
                }
            mux = new MediaMuxer(tmp.getPath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            int v = mux.addTrack(picture), a = mux.addTrack(sound);
            mux.start();
            ByteBuffer buf = ByteBuffer.allocate(1 << 20);
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            long first = -1;
            for (int n; (n = ex.readSampleData(buf, 0)) >= 0; ex.advance()) {
                if (first < 0) first = ex.getSampleTime();
                info.set(0, n, ex.getSampleTime() - first,
                        (ex.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0 ? MediaCodec.BUFFER_FLAG_SYNC_FRAME : 0);
                mux.writeSampleData(v, buf, info);
            }
            for (Packet p : audio) {
                info.set(0, p.data.length, p.time, p.flags);
                mux.writeSampleData(a, ByteBuffer.wrap(p.data), info);
            }
            mux.stop();
            mux.release();
            mux = null;
            fd.close();
            fd = null;
            InputStream in = new FileInputStream(tmp);
            OutputStream out = c.getContentResolver().openOutputStream(video, "wt");
            byte[] chunk = new byte[65536];
            for (int n; (n = in.read(chunk)) > 0; ) out.write(chunk, 0, n);
            in.close();
            out.close();
        } catch (Exception e) {
            android.util.Log.e("digcam", "mux", e);
        } finally {
            ex.release();
            if (mux != null) try { mux.release(); } catch (RuntimeException ignored) {}
            if (fd != null) try { fd.close(); } catch (IOException ignored) {}
            tmp.delete();
            pcm.delete();
        }
    }

    /** PCM menjadi AAC. */
    private MediaFormat encode(ArrayList<Packet> out) throws IOException {
        MediaFormat f = MediaFormat.createAudioFormat("audio/mp4a-latm", RATE, 1);
        f.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        f.setInteger(MediaFormat.KEY_BIT_RATE, 48000);
        f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 8192);
        MediaCodec enc = MediaCodec.createEncoderByType("audio/mp4a-latm");
        InputStream in = new FileInputStream(pcm);
        try {
            enc.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            enc.start();
            MediaFormat result = null;
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            byte[] chunk = new byte[4096];
            long samples = 0;
            boolean fed = false;
            long deadline = System.currentTimeMillis() + 60000;
            while (System.currentTimeMillis() < deadline) {
                if (!fed) {
                    int i = enc.dequeueInputBuffer(5000);
                    if (i >= 0) {
                        int n = in.read(chunk);
                        ByteBuffer b = enc.getInputBuffer(i);
                        b.clear();
                        if (n > 0) b.put(chunk, 0, n);
                        fed = n <= 0;
                        enc.queueInputBuffer(i, 0, Math.max(0, n), samples * 1000000L / RATE,
                                fed ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
                        samples += Math.max(0, n) / 2;
                    }
                }
                int o = enc.dequeueOutputBuffer(info, 5000);
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) result = enc.getOutputFormat();
                else if (o >= 0) {
                    if ((info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && info.size > 0) {
                        Packet p = new Packet();
                        p.data = new byte[info.size];
                        ByteBuffer b = enc.getOutputBuffer(o);
                        b.position(info.offset);
                        b.get(p.data);
                        p.time = info.presentationTimeUs;
                        p.flags = info.flags & ~MediaCodec.BUFFER_FLAG_END_OF_STREAM;
                        out.add(p);
                    }
                    enc.releaseOutputBuffer(o, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                }
            }
            if (result == null) throw new IOException("encoder tanpa format");
            return result;
        } finally {
            in.close();
            enc.release();
        }
    }
}
