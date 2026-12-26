package com.mora.digcam;

import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/** Ganti icon aplikasi: tiap icon punya activity-alias sendiri, hanya satu yang aktif. */
final class Icons {
    static final String[] NAMES = {"Klasik", "VHS Pop", "Handycam", "Camcorder", "MiniDV", "Kaset VHS",
            "Digicam", "Instant", "Roll Film", "Super 8", "Layar LCD"};
    private static final String[] ART = {"ic_launcher", "icon_vhspop", "icon_handycam", "icon_shoulder", "icon_minidv",
            "icon_vhs", "icon_digicam", "icon_instant", "icon_roll", "icon_super8", "icon_mcd"};

    private static ComponentName alias(Context c, int i) {
        return new ComponentName(c.getPackageName(), c.getPackageName() + ".Icon" + i);
    }

    static int current(Context c) {
        PackageManager pm = c.getPackageManager();
        for (int i = 1; i < NAMES.length; i++)
            if (pm.getComponentEnabledSetting(alias(c, i)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return i;
        return 0;
    }

    /** Nyalakan yang baru dulu supaya aplikasi tidak pernah hilang dari laci. */
    static void use(Context c, int n) {
        PackageManager pm = c.getPackageManager();
        pm.setComponentEnabledSetting(alias(c, n), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
        for (int i = 0; i < NAMES.length; i++)
            if (i != n) pm.setComponentEnabledSetting(alias(c, i), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
    }

    static void pick(final Context c) {
        float d = c.getResources().getDisplayMetrics().density;
        LinearLayout all = new LinearLayout(c);
        all.setOrientation(LinearLayout.VERTICAL);
        all.setPadding((int) (8 * d), (int) (8 * d), (int) (8 * d), 0);
        final AlertDialog[] box = new AlertDialog[1];
        int now = current(c);
        LinearLayout row = null;
        for (int i = 0; i < NAMES.length; i++) {
            final int n = i;
            if (i % 3 == 0) { row = new LinearLayout(c); all.addView(row); }
            LinearLayout cell = new LinearLayout(c);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
            if (i == now) {
                GradientDrawable g = new GradientDrawable();
                g.setCornerRadius(14 * d);
                g.setColor(0x33FF9DB6);
                g.setStroke((int) (2 * d), 0xFFFF7FA8);
                cell.setBackground(g);
            }
            ImageView im = new ImageView(c);
            im.setImageResource(c.getResources().getIdentifier(ART[i], "mipmap", c.getPackageName()));
            cell.addView(im, (int) (60 * d), (int) (60 * d));
            TextView t = new TextView(c);
            t.setText(NAMES[i]);
            t.setTextSize(12);
            t.setGravity(Gravity.CENTER);
            cell.addView(t);
            cell.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                use(c, n);
                box[0].dismiss();
                Msg.show(c, "Icon diganti: " + NAMES[n] + ". Launcher bisa butuh beberapa detik.");
            }});
            row.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
        }
        for (int i = NAMES.length; i % 3 != 0; i++) row.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1));
        ScrollView scroll = new ScrollView(c);
        scroll.addView(all);
        box[0] = Haptic.dialog(new AlertDialog.Builder(c).setTitle("Icon aplikasi").setView(scroll).setNegativeButton("Tutup", null).show());
    }
}
