package com.mora.digcam;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.Image;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;

import java.io.File;
import java.nio.ByteBuffer;
import java.util.List;

/** Encode rangkaian JPG menjadi MP4 AVC nyata (MediaCodec + MediaMuxer). */
public final class Mp4Encoder {
    public interface Progress { void onProgress(int done, int total); }

    private Mp4Encoder() {}

    public static void encode(List<File> frames, int width, int height, int fps,
                              File outFile, Progress progress) throws Exception {
        MediaFormat format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height);
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
        format.setInteger(MediaFormat.KEY_BIT_RATE, 8_000_000);
        format.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
        MediaCodec codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        codec.start();
        MediaMuxer muxer = new MediaMuxer(outFile.getAbsolutePath(),
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        int track = -1;
        boolean muxerStarted = false;
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        try {
            for (int i = 0; i <= frames.size(); i++) {
                boolean eos = i == frames.size();
                int inIndex = codec.dequeueInputBuffer(10_000);
                while (inIndex < 0) {
                    drain(codec, muxer, info, track, muxerStarted);
                    inIndex = codec.dequeueInputBuffer(10_000);
                }
                if (eos) {
                    codec.queueInputBuffer(inIndex, 0, 0,
                            (long) i * 1_000_000L / fps, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                } else {
                    Image image = codec.getInputImage(inIndex);
                    Bitmap bmp = BitmapFactory.decodeFile(frames.get(i).getAbsolutePath());
                    if (bmp == null) throw new IllegalStateException("Frame rusak: " + i);
                    if (bmp.getWidth() != width || bmp.getHeight() != height) {
                        Bitmap scaled = Bitmap.createScaledBitmap(bmp, width, height, true);
                        bmp.recycle();
                        bmp = scaled;
                    }
                    fillYuv(image, bmp, width, height);
                    bmp.recycle();
                    codec.queueInputBuffer(inIndex, 0, width * height * 3 / 2,
                            (long) i * 1_000_000L / fps, 0);
                    if (progress != null) progress.onProgress(i + 1, frames.size());
                }
                // drain keluaran yang tersedia
                int outIndex;
                while ((outIndex = codec.dequeueOutputBuffer(info, 0)) != MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (muxerStarted) throw new IllegalStateException("Format berubah dua kali");
                        track = muxer.addTrack(codec.getOutputFormat());
                        muxer.start();
                        muxerStarted = true;
                    } else if (outIndex >= 0) {
                        ByteBuffer buf = codec.getOutputBuffer(outIndex);
                        if (buf != null && info.size > 0 && muxerStarted
                                && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            buf.position(info.offset);
                            buf.limit(info.offset + info.size);
                            muxer.writeSampleData(track, buf, info);
                        }
                        boolean done = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                        codec.releaseOutputBuffer(outIndex, false);
                        if (done) return;
                    }
                }
            }
            // tunggu EOS
            long deadline = System.currentTimeMillis() + 10_000;
            while (System.currentTimeMillis() < deadline) {
                int outIndex = codec.dequeueOutputBuffer(info, 10_000);
                if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED && !muxerStarted) {
                    track = muxer.addTrack(codec.getOutputFormat());
                    muxer.start();
                    muxerStarted = true;
                } else if (outIndex >= 0) {
                    ByteBuffer buf = codec.getOutputBuffer(outIndex);
                    if (buf != null && info.size > 0 && muxerStarted
                            && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        buf.position(info.offset);
                        buf.limit(info.offset + info.size);
                        muxer.writeSampleData(track, buf, info);
                    }
                    boolean done = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                    codec.releaseOutputBuffer(outIndex, false);
                    if (done) return;
                }
            }
            throw new IllegalStateException("Encoder tidak selesai (timeout)");
        } finally {
            try { codec.stop(); } catch (Exception ignored) {}
            codec.release();
            try { if (muxerStarted) muxer.stop(); } catch (Exception ignored) {}
            muxer.release();
        }
    }

    private static void drain(MediaCodec codec, MediaMuxer muxer,
                              MediaCodec.BufferInfo info, int track, boolean started) {
        int outIndex = codec.dequeueOutputBuffer(info, 0);
        if (outIndex >= 0) {
            ByteBuffer buf = codec.getOutputBuffer(outIndex);
            if (buf != null && info.size > 0 && started && track >= 0
                    && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                buf.position(info.offset);
                buf.limit(info.offset + info.size);
                muxer.writeSampleData(track, buf, info);
            }
            codec.releaseOutputBuffer(outIndex, false);
        }
    }

    /** Bitmap ARGB -> YUV420 flexible (BT.601). */
    private static void fillYuv(Image image, Bitmap bmp, int w, int h) {
        int[] pixels = new int[w * h];
        bmp.getPixels(pixels, 0, w, 0, 0, w, h);
        Image.Plane[] planes = image.getPlanes();
        ByteBuffer yBuf = planes[0].getBuffer();
        ByteBuffer uBuf = planes[1].getBuffer();
        ByteBuffer vBuf = planes[2].getBuffer();
        int yStride = planes[0].getRowStride();
        int uStride = planes[1].getRowStride();
        int vStride = planes[2].getRowStride();
        int uPix = planes[1].getPixelStride();
        int vPix = planes[2].getPixelStride();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = pixels[y * w + x];
                int r = (p >> 16) & 0xFF, g = (p >> 8) & 0xFF, b = p & 0xFF;
                int yy = ((66 * r + 129 * g + 25 * b + 128) >> 8) + 16;
                yBuf.put(y * yStride + x, (byte) clamp(yy));
                if ((x & 1) == 0 && (y & 1) == 0) {
                    int uu = ((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128;
                    int vv = ((112 * r - 94 * g - 18 * b + 128) >> 8) + 128;
                    uBuf.put((y / 2) * uStride + (x / 2) * uPix, (byte) clamp(uu));
                    vBuf.put((y / 2) * vStride + (x / 2) * vPix, (byte) clamp(vv));
                }
            }
        }
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }
}
