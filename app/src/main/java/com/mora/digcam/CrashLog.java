package com.mora.digcam;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Log crash lokal: handler menyimpan stack trace ke SharedPreferences
 *  sebelum proses mati, supaya bisa disalin dari SETUP > Log Crash. */
final class CrashLog {
    private static boolean installed;

    static synchronized void install(final Context ctx) {
        if (installed) return;
        installed = true;
        final Context app = ctx.getApplicationContext();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, err) -> {
            try {
                StringWriter sw = new StringWriter();
                err.printStackTrace(new PrintWriter(sw));
                String when = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
                String log = "Mora Digcam Nayla 5.3-tes33 crash " + when
                        + "\nAndroid " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ") "
                        + Build.MANUFACTURER + " " + Build.MODEL
                        + "\nThread: " + thread.getName() + "\n" + sw;
                // commit() sinkron: proses akan mati sesudah ini
                app.getSharedPreferences("crash", Context.MODE_PRIVATE)
                        .edit().putString("last", log).commit();
            } catch (Throwable ignored) {
            }
            if (prev != null) prev.uncaughtException(thread, err);
        });
    }

    static String last(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences("crash", Context.MODE_PRIVATE);
        return p.getString("last", "");
    }

    static void clear(Context ctx) {
        ctx.getSharedPreferences("crash", Context.MODE_PRIVATE).edit().remove("last").apply();
    }
}
