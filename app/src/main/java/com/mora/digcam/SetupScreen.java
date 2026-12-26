package com.mora.digcam;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.EditText;

/** View layar Advance Tape Setup: sentuh, gulir, animasi, dialog. Gambarnya di SetupArt. */
final class SetupScreen extends View implements SetupArt.Actions {
    private final GearState s;
    private final GearPanel.Host host;
    private final Runnable openAccessories;
    final SetupArt art;
    private float scale = 1, downX, downY, lastY, velocity;
    private boolean dragging;
    private SetupArt.Hit slide;
    private VelocityTracker tracker;
    private final int slop;
    private long frameAt;

    SetupScreen(Context c, GearState state, GearPanel.Host h, Runnable accessories, int start) {
        super(c);
        s = state;
        host = h;
        openAccessories = accessories;
        art = new SetupArt(state, this);
        art.step = start;
        art.accent = Theme.now.accent;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        setClickable(true);
    }

    @Override
    protected void onDraw(Canvas c) {
        scale = getWidth() / SetupArt.W;
        long now = System.nanoTime();
        float dt = frameAt == 0 ? 0 : Math.min(.05f, (now - frameAt) / 1e9f);
        frameAt = now;
        art.time += dt;
        if (!dragging && Math.abs(velocity) > 8) {
            if (art.sheet >= 0) art.sheetScroll += velocity * dt;
            else art.scroll += velocity * dt;
            velocity *= (float) Math.pow(.05, dt);
        }
        c.save();
        c.scale(scale, scale);
        art.draw(c, getHeight() / scale);
        c.restore();
        // sinyal mengalir dan animasi: gambar tiap frame layar
        postInvalidateOnAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX() / scale, y = e.getY() / scale;
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            downX = x; downY = y; lastY = y;
            dragging = false;
            velocity = 0;
            slide = null;
            tracker = VelocityTracker.obtain();
            SetupArt.Hit h = find(x, y);
            if (h != null && h.field >= 0) slide = h;
        }
        if (tracker != null) tracker.addMovement(e);
        if (action == MotionEvent.ACTION_MOVE) {
            if (!dragging && Math.hypot(x - downX, y - downY) * scale > slop) {
                dragging = true;
                // geser tegak di atas slider tetap menggulir
                if (slide != null && Math.abs(y - downY) > Math.abs(x - downX)) slide = null;
            }
            if (dragging) {
                if (slide != null) drag(x);
                else if (art.sheet >= 0) art.sheetScroll -= y - lastY;
                else if (downY > art.contentTop) art.scroll -= y - lastY;
            }
            lastY = y;
        } else if (action == MotionEvent.ACTION_UP) {
            if (dragging && slide == null && tracker != null) {
                tracker.computeCurrentVelocity(1000);
                if (downY > art.contentTop || art.sheet >= 0) velocity = -tracker.getYVelocity() / scale;
            } else if (slide != null) drag(x);
            else if (!dragging) {
                SetupArt.Hit h = find(x, y);
                if (h != null && h.run != null) h.run.run();
            }
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (tracker != null) tracker.recycle();
            tracker = null;
        }
        invalidate();
        return true;
    }

    private SetupArt.Hit find(float x, float y) {
        for (int i = art.hits.size() - 1; i >= 0; i--) {
            SetupArt.Hit h = art.hits.get(i);
            if (x >= h.l && x <= h.r && y >= h.t && y <= h.b) return h;
        }
        return null;
    }

    private void drag(float x) {
        float k = Math.max(0, Math.min(1, (x - 24) / (SetupArt.W - 48)));
        s.rig.v[slide.field] = Math.round(slide.min + k * (slide.max - slide.min));
        s.save();
        host.gearChanged();
    }

    private void animate(final boolean whole) {
        ValueAnimator a = ValueAnimator.ofFloat(0, 1);
        a.setDuration(whole ? 1100 : 320);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator v) {
                float x = (Float) v.getAnimatedValue();
                if (whole) art.build = x;
                else art.swap = 1 - (1 - x) * (1 - x);
                invalidate();
            }
        });
        a.start();
    }

    private void refresh() {
        s.save();
        host.gearChanged();
        invalidate();
    }

    public void back() { host.gearClose(); }

    public void click() {
    }

    private void feel() {
        host.click();
    }

    public void recommend() {
        s.recommend();
        art.sheet = -1;
        feel();
        refresh();
        animate(true);
    }

    public void device(int i) {
        s.rig.v[Gear.Rig.DEV] = i;
        feel();
        refresh();
        animate(false);
    }

    public void set(int field, int value) {
        s.rig.v[field] = value;
        if (field == Gear.Rig.VCABLE || field == Gear.Rig.AUDIO || field == Gear.Rig.PHONE) feel();
        else click();
        refresh();
    }

    public void step(int step) {
        click();
        if (art.step != step) { art.step = step; art.scroll = 0; velocity = 0; }
        invalidate();
    }

    public void insertCard(final int i) {
        Haptic.dialog(new AlertDialog.Builder(getContext()).setTitle("Masukkan kartu")
                .setItems(new String[]{"Label di atas, pin ke bawah", "Terbalik"}, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (w == 1) { refuse("Kartu tidak mau masuk. Putar: label harus menghadap atas dan pin menghadap slot."); return; }
                        s.rig.v[Gear.Rig.CARD] = i;
                        s.rig.v[Gear.Rig.CARDGB] = 0;
                        art.scroll = 0;
                        feel();
                        refresh();
                        animate(false);
                    }
                }).show());
    }

    public void ejectCard() {
        s.rig.v[Gear.Rig.CARD] = -1;
        feel();
        refresh();
    }

    public void format(final boolean full) {
        Haptic.dialog(new AlertDialog.Builder(getContext()).setTitle(full ? "Format penuh?" : "Format cepat?")
                .setMessage("Semua rekaman virtual di kartu ini dihapus. Foto dan video di galeri HP tidak tersentuh.")
                .setPositiveButton("Format", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { s.format(full); feel(); refresh(); }
                }).setNegativeButton("Batal", null).show());
    }

    public void deleteFile(int i) { s.deleteFile(i); refresh(); }

    public void saveRig() {
        final EditText e = new EditText(getContext());
        e.setSingleLine(true);
        Haptic.dialog(new AlertDialog.Builder(getContext()).setTitle("Nama rig").setView(e)
                .setPositiveButton("Simpan", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { s.savePreset(e.getText().toString()); feel(); }
                }).setNegativeButton("Batal", null).show());
    }

    public void loadRig() {
        final String[] names = s.presets();
        if (names.length == 0) { refuse("Belum ada rig tersimpan."); return; }
        Haptic.dialog(new AlertDialog.Builder(getContext()).setTitle("Muat rig").setItems(names, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) { s.loadPreset(names[w]); feel(); refresh(); animate(true); }
        }).show());
    }

    public void accessories() { openAccessories.run(); }

    public void refuse(String why) {
        Haptic.dialog(new AlertDialog.Builder(getContext()).setTitle("Tidak bisa dipasang").setMessage(why).setPositiveButton("OK", null).show());
    }
}
