package com.mora.digcam;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import android.provider.MediaStore;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Olah bitmap: crop, cap tanggal, bingkai, simpan. */
final class Photo {
    static final String[] FRAMES = {"TANPA", "POLAROID", "POLAROID HITAM", "FILM", "PUTIH"};

    static Bitmap decode(byte[] d, int rotate, boolean mirror, float aspect, int maxSide) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(d, 0, d.length, o);
        o.inSampleSize = 1;
        while (Math.max(o.outWidth, o.outHeight) / (o.inSampleSize * 2) >= maxSide) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        Bitmap b = BitmapFactory.decodeByteArray(d, 0, d.length, o);
        Matrix m = new Matrix();
        m.postRotate(rotate);
        if (mirror) m.postScale(-1, 1);
        Bitmap turned = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
        if (turned != b) b.recycle();
        Bitmap out = fit(turned, aspect, maxSide);
        if (out != turned) turned.recycle();
        return out;
    }

    /** Crop tengah ke rasio (0 = asli) lalu batasi sisi terpanjang. */
    static Bitmap fit(Bitmap b, float aspect, int maxSide) {
        int w = b.getWidth(), h = b.getHeight();
        if (aspect > 0) {
            if ((float) w / h > aspect) { int nw = Math.round(h * aspect); b = Bitmap.createBitmap(b, (w - nw) / 2, 0, nw, h); }
            else { int nh = Math.round(w / aspect); b = Bitmap.createBitmap(b, 0, (h - nh) / 2, w, nh); }
        }
        w = b.getWidth(); h = b.getHeight();
        float s = (float) maxSide / Math.max(w, h);
        if (s < 1) b = Bitmap.createScaledBitmap(b, Math.round(w * s), Math.round(h * s), true);
        return b;
    }

    /**
     * Cap di layar/foto. Gaya: 0 tanggal oranye kamera saku, 1 jam camcorder,
     * 2 tulisan VHS, 3 night vision. recMs < 0 berarti tidak sedang merekam.
     */
    /** Cap kamera merek / HP lawas: nama, tahun, spesifikasi, bentuk. */
    static volatile String[] cap;

    private static Bitmap camStamp(int w, int h, String[] info, Date date) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        String name = info[0], year = info[1], spec = info[2];
        int shape = Integer.parseInt(info[3]), y = Integer.parseInt(year);
        p.setShadowLayer(2, 2, 2, 0xC0000000);
        if (shape == 5) { // instant: tulisan tangan di bingkai bawah
            p.setShadowLayer(0, 0, 0, 0);
            p.setColor(0xFF2A2F55);
            p.setTypeface(Typeface.create("casual", Typeface.ITALIC));
            p.setTextSize(34);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText(new SimpleDateFormat("d MMM yyyy", Locale.US).format(date), w / 2, h - 40, p);
            return b;
        }
        if (shape >= 100) { // HP: nama di kiri bawah, tanggal gaya era
            p.setTypeface(Typeface.create(y < 2008 ? Typeface.MONOSPACE : Typeface.SANS_SERIF, Typeface.BOLD));
            p.setTextSize(24);
            p.setColor(0xFFF4F4F4);
            c.drawText(name, 24, h - 52, p);
            p.setTextSize(19);
            c.drawText(year + "  " + spec, 24, h - 24, p);
            p.setTextAlign(Paint.Align.RIGHT);
            String f = y < 2008 ? "dd/MM/yyyy HH:mm" : y < 2013 ? "d MMM yyyy HH:mm" : "yyyy.MM.dd  HH:mm";
            c.drawText(new SimpleDateFormat(f, Locale.US).format(date), w - 24, h - 24, p);
            return b;
        }
        p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        p.setTextSize(21);
        p.setColor(0xFFF2F0EA);
        c.drawText(name + "  " + year, 26, h - 28, p);
        // tanggal: merah untuk Yashica, kuning untuk digicam saku, oranye untuk film
        p.setColor(y < 2000 ? 0xFFFF8A2A : 0xFFFFD84A);
        p.setTextSize(28);
        p.setTextAlign(Paint.Align.RIGHT);
        if (shape == 2 || y < 2000) c.drawText(new SimpleDateFormat("''yy MM dd", Locale.US).format(date), w - 30, h - 28, p);
        return b;
    }

    /** OSD action cam/gimbal/drone modern: model, spec, REC/timecode, baterai, tanggal. */
    private static Bitmap actionStamp(int w, int h, String[] info, long recMs, Date date) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        String name = info[0], year = info[1], spec = info[2];
        long sec = Math.max(0, recMs) / 1000;
        String tc = String.format(Locale.US, "%02d:%02d:%02d", sec / 3600, sec / 60 % 60, sec % 60);
        p.setColor(0x66000000);
        c.drawRoundRect(new RectF(18, 18, w - 18, 86), 18, 18, p);
        c.drawRoundRect(new RectF(18, h - 78, w - 18, h - 18), 18, 18, p);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setShadowLayer(2, 2, 2, 0xC0000000);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(25);
        p.setColor(0xFFFFFFFF);
        c.drawText(name, 36, 50, p);
        p.setTextSize(19);
        p.setColor(0xFFBFE3FF);
        c.drawText(spec + "  " + year, 36, 76, p);
        p.setTextAlign(Paint.Align.RIGHT);
        p.setTextSize(25);
        p.setColor(recMs >= 0 ? 0xFFFF4535 : 0xFF7BD88F);
        c.drawText(recMs >= 0 ? "\u25CF REC " + tc : "READY", w - 36, 52, p);
        p.setTextSize(19);
        p.setColor(0xFFFFFFFF);
        String batt = hud != null && hud.length > 1 ? hud[1] : "";
        c.drawText((batt.length() > 0 ? "BATT " + batt + "  " : "")
                + new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.US).format(date), w - 36, h - 38, p);
        p.setTextAlign(Paint.Align.LEFT);
        p.setColor(0xFFD7DEE8);
        c.drawText(name.contains("DJI") ? (name.contains("POCKET") || name.contains("MOBILE") || name.contains("MAVIC") ? "GIMBAL" : "ROCKSTEADY")
                : name.contains("MAX") ? "MAX HYPERSMOOTH" : "HYPERSMOOTH", 36, h - 38, p);
        return b;
    }

    static Bitmap stamp(float aspect, int style, long recMs, Date date, String title) {
        int w = 720, h = Math.round(720 / aspect);
        if (style == 15 && cap != null) return actionStamp(w, h, cap, recMs, date);
        if (style == 14 && cap != null) return camStamp(w, h, cap, date);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (style >= 6) {
            String[] info = hud;
            p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            p.setTextSize(28);
            p.setColor(0xFFF2F2F2);
            p.setShadowLayer(2, 2, 2, 0xFF000000);
            String day = new SimpleDateFormat("dd.MM.yyyy", Locale.US).format(date);
            String clock = new SimpleDateFormat("HH:mm", Locale.US).format(date);
            long sec = Math.max(0, recMs) / 1000;
            String tc = String.format(Locale.US, "%d:%02d:%02d", sec / 3600, sec / 60 % 60, sec % 60);
            boolean blink = sec % 2 == 0;
            if (style == 6) { // MiniDV manual
                c.drawText((recMs >= 0 ? "\u25CF REC" : "STBY") + "  SP  12bit", 30, 100, p);
                c.drawText("MNL  " + info[0], 30, h - 74, p);
                c.drawText("BATT " + info[1], 30, h - 36, p);
                p.setTextAlign(Paint.Align.RIGHT);
                c.drawText(day + "  " + clock, w - 30, h - 36, p);
            } else if (style == 7) { // handycam per model
                c.drawText(info[2], 30, 52, p);
                c.drawText("SP  " + info[1], 30, h - 36, p);
                p.setTextAlign(Paint.Align.RIGHT);
                c.drawText((recMs >= 0 ? "REC " : "STBY ") + tc, w - 30, 52, p);
                c.drawText(day, w - 30, h - 36, p);
            } else if (style == 8) { // label kaset tulisan tangan
                p.setShadowLayer(0, 0, 0, 0);
                p.setColor(0xEEF3EEDD);
                c.drawRect(24, h - 126, 410, h - 26, p);
                p.setColor(0xFFC8362E);
                c.drawRect(24, h - 126, 410, h - 112, p);
                p.setTypeface(Typeface.create("casual", Typeface.BOLD_ITALIC));
                p.setTextSize(32);
                p.setColor(0xFF1B2A6B);
                c.drawText(title.length() > 0 ? title : "tape #3  " + day, 40, h - 74, p);
                c.drawText(sec % 7 == 6 ? "TC BREAK!!  " + clock : "jangan ditimpa", 40, h - 40, p);
                p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
                p.setTextSize(30);
                p.setColor(sec % 7 == 6 ? 0xFFFF5540 : 0xFFF2F2F2);
                c.drawText(sec % 7 == 6 ? "TC --:--:--" : "TC " + tc, 30, 52, p);
            } else if (style == 9) { // log VHS horor
                p.setColor(0xFFE8F0E8);
                c.drawText("PLAY \u25B6  SP", 30, 52, p);
                c.drawText("LOG 04  " + tc, 30, h - 74, p);
                c.drawText(new SimpleDateFormat("MMM dd ", Locale.US).format(date).toUpperCase(Locale.US) + "1997  " + clock, 30, h - 36, p);
                if (sec % 9 >= 6 && blink) {
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setTextSize(58);
                    c.drawText("SIGNAL LOST", w / 2, h / 2, p);
                }
            } else if (style == 13) { // bingkai software capture
                p.setShadowLayer(0, 0, 0, 0);
                p.setColor(0xFF1D1F24);
                c.drawRect(0, 0, w, 40, p);
                c.drawRect(0, h - 36, w, h, p);
                p.setTextSize(22);
                p.setColor(0xFFDADCE0);
                c.drawText("USB VIDEO CAPTURE - AV/CVBS", 14, 28, p);
                c.drawText("NTSC 720x480  MJPEG", 14, h - 11, p);
                p.setTextAlign(Paint.Align.RIGHT);
                p.setColor(recMs >= 0 ? 0xFFFF4535 : 0xFF7BD88F);
                c.drawText((recMs >= 0 ? "\u25CF REC " : "PREVIEW ") + tc, w - 14, h - 11, p);
                c.drawText("\u2014  \u25A1  \u2715", w - 14, 28, p);
            }
            return b;
        }
        if (style == 5) {
            p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            p.setTextSize(32);
            p.setTextAlign(Paint.Align.RIGHT);
            p.setColor(0xFFF2F2F2);
            p.setShadowLayer(2, 2, 2, 0xFF000000);
            c.drawText(new SimpleDateFormat("h:mm a", Locale.US).format(date), w - 34, h - 74, p);
            c.drawText(new SimpleDateFormat("MMM d yyyy", Locale.US).format(date).toUpperCase(Locale.US), w - 34, h - 34, p);
            return b;
        }
        if (style == 4) {
            cctv(c, p, w, h, recMs, date, title);
            return b;
        }
        if (style >= 2) {
            osd(c, p, w, h, style == 3, recMs, date, title);
            return b;
        }
        if (style == 1) {
            p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            p.setTextSize(36);
            p.setColor(0xFFF4F4F4);
            p.setShadowLayer(3, 3, 3, 0xFF000000);
            c.drawText(new SimpleDateFormat("a h:mm", Locale.US).format(date), 38, h - 84, p);
            c.drawText(new SimpleDateFormat("MMM.dd yyyy", Locale.US).format(date).toUpperCase(Locale.US), 38, h - 40, p);
            if (title.length() > 0) c.drawText(title, 38, 70, p);
            return b;
        }
        p.setColor(0xFFFF9A2E);
        p.setStrokeWidth(4.5f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setShadowLayer(6, 0, 0, 0xDDFF3D00);
        if (title.length() > 0) {
            p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            p.setTextSize(28);
            c.drawText(title, 36, h - 42, p);
        }
        String s = new SimpleDateFormat("''yy MM dd", Locale.US).format(date);
        // bit: atas, kanan-atas, kanan-bawah, bawah, kiri-bawah, kiri-atas, tengah
        int[] seg = {63, 6, 91, 79, 102, 109, 125, 7, 127, 111};
        float dw = 17, dh = 32, adv = 27;
        float x = w - 36 - adv * s.length(), y = h - 70;
        for (char ch : s.toCharArray()) {
            if (ch == '\'') c.drawLine(x + 12, y, x + 8, y + 9, p);
            else if (ch >= '0' && ch <= '9') {
                int m = seg[ch - '0'];
                float x2 = x + dw, ym = y + dh / 2, y2 = y + dh;
                float[][] l = {{x+3,y,x2-3,y},{x2,y+3,x2,ym-3},{x2,ym+3,x2,y2-3},{x+3,y2,x2-3,y2},{x,ym+3,x,y2-3},{x,y+3,x,ym-3},{x+3,ym,x2-3,ym}};
                for (int i = 0; i < 7; i++) if ((m >> i & 1) == 1) c.drawLine(l[i][0], l[i][1], l[i][2], l[i][3], p);
            }
            x += adv;
        }
        return b;
    }

    private static void cctv(Canvas c, Paint p, int w, int h, long recMs, Date date, String title) {
        p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        p.setTextSize(32);
        p.setShadowLayer(2, 2, 2, 0xFF000000);
        p.setColor(0xFFEDEDED);
        c.drawText(title.length() > 0 ? title : "CAM 01", 30, 52, p);
        c.drawText(new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.US).format(date), 30, h - 30, p);
        if (recMs < 0) return;
        long s = recMs / 1000;
        p.setTextAlign(Paint.Align.RIGHT);
        c.drawText(String.format(Locale.US, "REC %02d:%02d", s / 60, s % 60), w - 30, 52, p);
        if (s % 2 == 0) { p.setColor(0xFFFF2D20); c.drawCircle(w - 220, 41, 11, p); }
    }

    /** Tulisan di layar ala camcorder (hijau untuk night vision). */
    private static void osd(Canvas c, Paint p, int w, int h, boolean night, long recMs, Date date, String title) {
        int ink = night ? 0xFFB8FFC0 : 0xFFF4F4F4;
        p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        p.setTextSize(34);
        p.setShadowLayer(3, 3, 3, 0xFF000000);
        p.setColor(recMs >= 0 ? 0xFFFF3B30 : ink);
        c.drawText(recMs >= 0 ? "\u25CF REC" : "PLAY \u25B6", 36, 62, p);
        p.setColor(ink);
        p.setTextAlign(Paint.Align.RIGHT);
        long s = Math.max(0, recMs) / 1000;
        c.drawText(String.format(Locale.US, "SP %d:%02d:%02d", s / 3600, s / 60 % 60, s % 60), w - 36, 62, p);
        if (night) c.drawText("IR  ON", w - 36, h - 40, p);
        if (title.length() > 0) {
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText(title, w / 2f, 156, p);
        }
        p.setTextAlign(Paint.Align.LEFT);
        if (night) c.drawText("NIGHTSHOT", 36, 106, p);
        c.drawText(new SimpleDateFormat("a h:mm", Locale.US).format(date), 36, h - 82, p);
        c.drawText(new SimpleDateFormat("MMM.dd yyyy", Locale.US).format(date).toUpperCase(Locale.US), 36, h - 40, p);
        if (!night) return;
        p.setStrokeWidth(3);
        float m = 20, l = 46;
        for (int a = 0; a < 2; a++) for (int k = 0; k < 2; k++) {
            float x = a == 0 ? m : w - m, y = k == 0 ? m : h - m;
            c.drawLine(x, y, x + (a == 0 ? l : -l), y, p);
            c.drawLine(x, y, x, y + (k == 0 ? l : -l), p);
        }
        c.drawLine(w / 2f - 28, h / 2f, w / 2f - 8, h / 2f, p);
        c.drawLine(w / 2f + 8, h / 2f, w / 2f + 28, h / 2f, p);
        c.drawLine(w / 2f, h / 2f - 28, w / 2f, h / 2f - 8, p);
        c.drawLine(w / 2f, h / 2f + 8, w / 2f, h / 2f + 28, p);
    }

    static Bitmap frame(Bitmap in, int type, String label) {
        if (type == 0) return in;
        boolean instant = type == 1 || type == 2, black = type == 2, film = type == 3;
        int w = in.getWidth(), h = in.getHeight(), u = w / 20;
        int l = film ? u * 2 : u, t = u, r = l, bt = instant ? u * 5 : u;
        Bitmap out = Bitmap.createBitmap(w + l + r, h + t + bt, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(film ? 0xFF0B0B0B : black ? 0xFF17171A : 0xFFF6F3EC);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (!film) {
            if (!black) paper(c, out.getWidth(), out.getHeight(), u);
            c.drawBitmap(in, l, t, null);
            // bayangan tipis di tepi dalam foto
            float edge = Math.max(2, u * .12f);
            p.setStyle(Paint.Style.STROKE);
            for (int i = 0; i < 6; i++) {
                p.setStrokeWidth(edge);
                p.setColor(Color.argb(60 - i * 10, 40, 30, 20));
                float k = edge * (i + .5f);
                c.drawRect(l + k, t + k, l + w - k, t + h - k, p);
            }
            p.setStyle(Paint.Style.FILL);
        } else c.drawBitmap(in, l, t, null);
        if (instant && label.length() > 0) {
            p.setColor(black ? 0xE6F1EEE6 : 0xD9363A52);
            p.setTypeface(Typeface.create("casual", Typeface.NORMAL));
            p.setTextSize(u * 1.05f);
            p.setTextAlign(Paint.Align.CENTER);
            c.save();
            c.rotate(-1.4f, out.getWidth() / 2f, h + t + bt / 2f);
            c.drawText(label, out.getWidth() / 2f, h + t + bt / 2f + u * .4f, p);
            c.restore();
        } else if (film) {
            p.setColor(0xFFE8E6E1);
            for (float y = u * .6f; y < out.getHeight() - u; y += u * 1.8f) {
                c.drawRoundRect(new RectF(u * .5f, y, u * 1.5f, y + u), u * .2f, u * .2f, p);
                c.drawRoundRect(new RectF(out.getWidth() - u * 1.5f, y, out.getWidth() - u * .5f, y + u), u * .2f, u * .2f, p);
            }
        }
        return out;
    }

    /** Photobooth: empat foto disusun jadi satu strip panjang. */
    static Bitmap booth(java.util.List<Bitmap> shots, Date date) {
        int w = shots.get(0).getWidth(), h = shots.get(0).getHeight(), m = w / 16;
        int total = m + shots.size() * (h + m) + w / 5;
        Bitmap out = Bitmap.createBitmap(w + 2 * m, total, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        paper(c, out.getWidth(), out.getHeight(), m);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        for (int i = 0; i < shots.size(); i++)
            c.drawBitmap(shots.get(i), null, new Rect(m, m + i * (h + m), m + w, m + i * (h + m) + h), p);
        p.setColor(0xFF33364A);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextSize(w * .075f);
        c.drawText("\u2726 M O R A   B O O T H \u2726", out.getWidth() / 2f, total - w * .105f, p);
        p.setTextSize(w * .042f);
        c.drawText(new SimpleDateFormat("dd . MM . yyyy", Locale.US).format(date), out.getWidth() / 2f, total - w * .04f, p);
        return out;
    }

    /** Lembar kontak: semua foto satu roll, seperti hasil cuci film. */
    static Bitmap contactSheet(java.util.List<Bitmap> shots, String title, Date date) {
        int cols = 4, cell = 360, gap = 18, sprocket = 44;
        int rows = (shots.size() + cols - 1) / cols, rowH = cell + sprocket * 2 + 30;
        int w = cols * (cell + gap) + gap, h = 120 + rows * rowH + gap;
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(0xFF0E0D0C);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        p.setColor(0xFFF2B53A);
        p.setTextSize(46);
        c.drawText(title, gap, 76, p);
        p.setTextAlign(Paint.Align.RIGHT);
        c.drawText(new SimpleDateFormat("dd.MM.yyyy", Locale.US).format(date), w - gap, 76, p);
        p.setTextAlign(Paint.Align.LEFT);
        for (int row = 0; row < rows; row++) {
            float top = 120 + row * rowH;
            p.setColor(0xFF2A1D14);
            c.drawRect(0, top, w, top + rowH - 30, p);
            p.setColor(0xFFD9CBB8);
            for (float x = 10; x < w; x += 46) {
                c.drawRoundRect(new RectF(x, top + 12, x + 20, top + 32), 4, 4, p);
                c.drawRoundRect(new RectF(x, top + rowH - 62, x + 20, top + rowH - 42), 4, 4, p);
            }
        }
        for (int i = 0; i < shots.size(); i++) {
            int x = gap + (i % cols) * (cell + gap), y = 120 + (i / cols) * rowH + sprocket;
            Bitmap b = shots.get(i);
            float s = Math.min((float) cell / b.getWidth(), (float) cell / b.getHeight());
            float bw = b.getWidth() * s, bh = b.getHeight() * s;
            c.drawBitmap(b, null, new RectF(x + (cell - bw) / 2, y + (cell - bh) / 2, x + (cell + bw) / 2, y + (cell + bh) / 2), p);
            p.setColor(0xFFF2B53A);
            p.setTextSize(24);
            c.drawText("\u25B8 " + (i + 1) + "A", x + 4, y + cell + sprocket + 20, p);
        }
        return out;
    }

    /** Kertas krem dengan serat halus. */
    private static void paper(Canvas c, int w, int h, int u) {
        int n = 128;
        int[] px = new int[n * n];
        java.util.Random r = new java.util.Random(11);
        for (int i = 0; i < px.length; i++) {
            int g = r.nextInt(11) - 5;
            px[i] = Color.rgb(242 + g, 238 + g, 228 + g);
        }
        Paint p = new Paint();
        p.setShader(new BitmapShader(Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        c.drawRect(0, 0, w, h, p);
    }

    /** Eksposur ganda: gabung dua foto dengan mode screen. */
    static Bitmap blend(Bitmap a, Bitmap b) {
        Bitmap out = b.copy(Bitmap.Config.ARGB_8888, true);
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
        p.setAlpha(210);
        new Canvas(out).drawBitmap(a, null, new Rect(0, 0, out.getWidth(), out.getHeight()), p);
        return out;
    }

    /** Half-frame: dua foto berdampingan. */
    static Bitmap pair(Bitmap a, Bitmap b) {
        int gap = a.getWidth() / 40;
        Bitmap out = Bitmap.createBitmap(a.getWidth() * 2 + gap * 3, a.getHeight() + gap * 2, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(Color.BLACK);
        c.drawBitmap(a, gap, gap, null);
        c.drawBitmap(b, null, new Rect(gap * 2 + a.getWidth(), gap, gap * 2 + a.getWidth() * 2, gap + a.getHeight()), null);
        return out;
    }

    static ContentValues values(String ext, String mime, String dir) {
        ContentValues v = new ContentValues();
        v.put("_display_name", "MORA_" + new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date()) + ext);
        v.put("mime_type", mime);
        v.put("relative_path", dir + "/Mora Digcam");
        v.put("is_pending", 1);
        return v;
    }

    static void publish(Context c, Uri u) {
        ContentValues v = new ContentValues();
        v.put("is_pending", 0);
        c.getContentResolver().update(u, v, null, null);
    }

    /** Simpan JPEG asli dari sensor apa adanya, tanpa dikompres ulang. */
    static void saveRaw(Context c, byte[] jpeg) { saveRaw(c, jpeg, "_BERSIH.jpg"); }

    static void saveRaw(Context c, byte[] jpeg, String suffix) {
        Uri u = null;
        try {
            u = c.getContentResolver().insert(MediaStore.Images.Media.getContentUri("external_primary"), values(suffix, "image/jpeg", "DCIM"));
            OutputStream o = c.getContentResolver().openOutputStream(u);
            o.write(jpeg);
            o.close();
            publish(c, u);
        } catch (Exception e) {
            android.util.Log.e("digcam", "raw", e);
            if (u != null) c.getContentResolver().delete(u, null, null);
        }
    }

    /** Tulisan dari sensor/baterai untuk OSD kamera tertentu. */
    static volatile String[] hud = {"", "", ""};

    static Uri save(Context c, Bitmap b) {
        Uri u = null;
        try {
            u = c.getContentResolver().insert(MediaStore.Images.Media.getContentUri("external_primary"), values(".jpg", "image/jpeg", "DCIM"));
            OutputStream o = c.getContentResolver().openOutputStream(u);
            b.compress(Bitmap.CompressFormat.JPEG, 96, o);
            o.close();
            publish(c, u);
            return u;
        } catch (Exception e) {
            android.util.Log.e("digcam", "save", e);
            if (u != null) c.getContentResolver().delete(u, null, null);
            return null;
        }
    }
}
