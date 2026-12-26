package com.mora.digcam;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.media.ExifInterface;
import android.net.Uri;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

final class ImageDecoder {
    static Bitmap load(ContentResolver cr, Uri u, int maxSide) throws Exception {
        InputStream in = cr.openInputStream(u);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        in.close();
        int rot = 0;
        boolean mirror = false;
        android.os.ParcelFileDescriptor fd = cr.openFileDescriptor(u, "r");
        try {
            // ExifInterface(FileDescriptor) baru ada di API 24, dipanggil lewat refleksi (SDK build lama)
            ExifInterface ex = ExifInterface.class.getConstructor(java.io.FileDescriptor.class).newInstance(fd.getFileDescriptor());
            int o = ex.getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
            rot = o == 3 || o == 4 ? 180 : o == 5 || o == 6 ? 90 : o == 7 || o == 8 ? 270 : 0;
            mirror = o == 2 || o == 4 || o == 5 || o == 7;
        } catch (Exception ignored) {
        } finally { fd.close(); }
        return Photo.decode(out.toByteArray(), rot, mirror, 0, maxSide);
    }
}
