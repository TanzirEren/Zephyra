package com.zephyra.console;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.security.SecureRandom;

/** Main container: pages, the floating dock navigation bar with the centre FAB, detail overlay and add sheet. */
final class Shell extends FrameLayout {
    interface Page {
        View view();
        void data();
    }

    final MainActivity act;
    final FrameLayout pages;
    final Page[] pg = new Page[4];
    final View[] pv = new View[4];
    final Ic[] icons = new Ic[4];
    final int[] slotOf = {0, 1, 3, 4};
    int tab = -1;
    PageDetail detail;
    FrameLayout dock;
    View ind;
    View fab;
    int slotW, indSize;
    boolean alive = true;
    final Handler h = new Handler(Looper.getMainLooper());
    final Runnable poll = new Runnable() {
        @Override public void run() {
            if (!alive) return;
            reload(null);
            h.postDelayed(this, 9000);
        }
    };

    Shell(MainActivity a) {
        super(a);
        act = a;
        setClipChildren(false);
        addView(new Deco.Blobs(a, 0x99B9A8FF, 0x66FFB85C, 0x66A9CBFF), new LayoutParams(Ui.M, Ui.M));
        pages = new FrameLayout(a);
        addView(pages, new LayoutParams(Ui.M, Ui.M));
        pg[0] = new PageHome(this);
        pg[1] = new PageDevices(this);
        pg[2] = new PageGuide(this);
        pg[3] = new PageSettings(this);
        for (int i = 0; i < 4; i++) {
            pv[i] = pg[i].view();
            pv[i].setVisibility(View.GONE);
            pages.addView(pv[i], new LayoutParams(Ui.M, Ui.M));
        }
        buildDock();
        select(0);
        reload(null);
        h.postDelayed(poll, 9000);
    }

    void stop() {
        alive = false;
        h.removeCallbacksAndMessages(null);
    }

    // ------------------------------------------------------------------ dock
    private void buildDock() {
        int sw = getResources().getDisplayMetrics().widthPixels;
        final int dw = sw - Ui.dp(40), dh = Ui.dp(64);
        slotW = dw / 5;
        indSize = Ui.dp(46);

        dock = new FrameLayout(act);
        dock.setClipChildren(false);
        dock.setBackground(Ui.rr(0xFF121217, 32));
        dock.setElevation(Ui.dp(16));
        LayoutParams dp = new LayoutParams(dw, dh, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        dp.bottomMargin = Ui.dp(18);
        addView(dock, dp);

        ind = new View(act);
        ind.setBackground(Ui.oval(0xFFFFFFFF));
        dock.addView(ind, new LayoutParams(indSize, indSize));
        ind.setY((dh - indSize) / 2f);
        ind.setX(0);

        int[] types = {Ic.HOME, Ic.PHONE, Ic.BOOK, Ic.GEAR};
        for (int i = 0; i < 4; i++) {
            Ic ic = new Ic(act, types[i], 0xCCFFFFFF);
            icons[i] = ic;
            int s = Ui.dp(24);
            LayoutParams p = new LayoutParams(s, s);
            p.leftMargin = slotOf[i] * slotW + (slotW - s) / 2;
            p.topMargin = (dh - s) / 2;
            dock.addView(ic, p);
        }

        // centre FAB with a pulsing ring
        int fs = Ui.dp(56);
        View ring = new View(act);
        ring.setBackground(Ui.oval(0x66FFB85C));
        LayoutParams rp = new LayoutParams(fs, fs);
        rp.leftMargin = 2 * slotW + (slotW - fs) / 2;
        rp.topMargin = -Ui.dp(16);
        dock.addView(ring, rp);
        Ui.pulse(ring);

        FrameLayout fb = new FrameLayout(act);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFFFFC46B, 0xFFFF8A4D});
        g.setShape(GradientDrawable.OVAL);
        fb.setBackground(g);
        fb.setElevation(Ui.dp(10));
        Ic plus = new Ic(act, Ic.PLUS, Ui.INK);
        int ps = Ui.dp(26);
        fb.addView(plus, new LayoutParams(ps, ps, Gravity.CENTER));
        LayoutParams fp = new LayoutParams(fs, fs);
        fp.leftMargin = rp.leftMargin;
        fp.topMargin = rp.topMargin;
        dock.addView(fb, fp);
        Ui.press(fb);
        fb.setOnClickListener(v -> {
            plus.animate().rotationBy(180f).setDuration(380).start();
            showAdd();
        });
        fab = fb;
        Ui.pop(fb, 250);

        // tap targets
        for (int i = 0; i < 4; i++) {
            final int t = i;
            View hit = new View(act);
            LayoutParams p = new LayoutParams(slotW, dh);
            p.leftMargin = slotOf[i] * slotW;
            dock.addView(hit, p);
            hit.setOnClickListener(v -> select(t));
        }
        dock.setTranslationY(Ui.dp(110));
        dock.animate().translationY(0).setStartDelay(150).setDuration(600).setInterpolator(new OvershootInterpolator(1.1f)).start();
    }

    private void moveIndicator(int t, boolean first) {
        float x = slotOf[t] * slotW + (slotW - indSize) / 2f;
        if (first) {
            ind.setX(x);
        } else {
            ind.animate().setListener(null).setStartDelay(0).x(x).setDuration(380).setInterpolator(new OvershootInterpolator(1.15f)).start();
        }
        for (int i = 0; i < 4; i++) {
            final Ic ic = icons[i];
            final int from = ic.color;
            final int to = i == t ? Ui.INK : 0xCCFFFFFF;
            if (from == to) continue;
            ValueAnimator va = ValueAnimator.ofObject(new ArgbEvaluator(), from, to);
            va.setDuration(260);
            va.addUpdateListener(a -> ic.setColor((int) a.getAnimatedValue()));
            va.start();
            if (i == t) {
                ic.animate().setListener(null).setStartDelay(0).scaleX(1.15f).scaleY(1.15f).setDuration(160)
                        .withEndAction(() -> ic.animate().scaleX(1f).scaleY(1f).setDuration(220).start()).start();
            }
        }
    }

    // ------------------------------------------------------------------ tabs
    void select(final int t) {
        if (detail != null) closeDetail();
        if (t == tab) return;
        final int old = tab;
        tab = t;
        final View nv = pv[t];
        nv.animate().cancel();
        nv.setVisibility(View.VISIBLE);
        nv.setAlpha(0f);
        nv.setTranslationX(old < 0 ? 0 : (t > old ? Ui.dp(34) : -Ui.dp(34)));
        nv.animate().setListener(null).setStartDelay(0).alpha(1f).translationX(0f).setDuration(340)
                .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        if (old >= 0) {
            final View ov = pv[old];
            ov.animate().cancel();
            ov.animate().setListener(null).setStartDelay(0).alpha(0f).translationX(t > old ? -Ui.dp(34) : Ui.dp(34))
                    .setDuration(220).withEndAction(() -> {
                        if (tab != old) ov.setVisibility(View.GONE);
                    }).start();
        }
        moveIndicator(t, old < 0);
        pg[t].data();
    }

    // ------------------------------------------------------------------ data
    void reload(final Runnable done) {
        Fb.async(() -> {
            Object a = Fb.get("apps");
            Object r = Fb.get("reports");
            return new Object[]{a, r};
        }, new Fb.Cb<Object[]>() {
            @Override public void ok(Object[] v) {
                if (!alive) return;
                St.apps = v[0] instanceof JSONObject ? (JSONObject) v[0] : new JSONObject();
                St.reports = v[1] instanceof JSONObject ? (JSONObject) v[1] : new JSONObject();
                for (int i = 0; i < 4; i++) pg[i].data();
                if (detail != null) detail.data();
                if (done != null) done.run();
            }

            @Override public void err(String m) {
                if (!alive) return;
                if (m.startsWith("Session expired")) {
                    St.logout();
                    Ui.toast(act, m);
                    act.route();
                } else if (done != null) {
                    Ui.toast(act, m);
                    done.run();
                }
            }
        });
    }

    // ------------------------------------------------------------------ detail overlay
    void openDetail(String id) {
        if (detail != null) return;
        detail = new PageDetail(this, id);
        detail.setElevation(Ui.dp(40));
        addView(detail, new LayoutParams(Ui.M, Ui.M));
        int w = getResources().getDisplayMetrics().widthPixels;
        detail.setTranslationX(w);
        detail.animate().setListener(null).setStartDelay(0).translationX(0f).setDuration(420)
                .setInterpolator(new DecelerateInterpolator(2f)).start();
        dock.animate().setListener(null).setStartDelay(0).translationY(Ui.dp(120)).setDuration(300).start();
    }

    void closeDetail() {
        if (detail == null) return;
        final PageDetail d = detail;
        detail = null;
        d.stop();
        Auth.hideKb(d);
        int w = getResources().getDisplayMetrics().widthPixels;
        d.animate().setListener(null).setStartDelay(0).translationX(w).setDuration(340)
                .setInterpolator(new DecelerateInterpolator(1.6f)).withEndAction(() -> removeView(d)).start();
        dock.animate().setListener(null).setStartDelay(60).translationY(0f).setDuration(420)
                .setInterpolator(new OvershootInterpolator(1.1f)).start();
    }

    boolean back() {
        if (detail != null) {
            closeDetail();
            return true;
        }
        if (tab != 0) {
            select(0);
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ add sheet
    static String newKey() {
        String al = "abcdefghijkmnpqrstuvwxyz23456789";
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder("zph-");
        for (int i = 0; i < 24; i++) {
            if (i > 0 && i % 6 == 0) sb.append('-');
            sb.append(al.charAt(r.nextInt(al.length())));
        }
        return sb.toString();
    }

    void showAdd() {
        final FrameLayout scrim = new FrameLayout(act);
        scrim.setElevation(Ui.dp(60));
        scrim.setClickable(true);

        final LinearLayout sheet = Ui.col(act);
        float r = Ui.dp(30);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFFFFF);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(bg);
        sheet.setPadding(Ui.dp(22), Ui.dp(12), Ui.dp(22), Ui.dp(24));
        sheet.setClickable(true);

        View grab = new View(act);
        grab.setBackground(Ui.rr(0xFFDAD5EE, 3));
        LinearLayout.LayoutParams gp = Ui.lp(Ui.dp(40), Ui.dp(4), 0, 0, 0, 18);
        gp.gravity = Gravity.CENTER_HORIZONTAL;
        sheet.addView(grab, gp);

        sheet.addView(Ui.tv(act, "New app", 18, Ui.INK, Ui.MED), Ui.lp(Ui.W, Ui.W, 0, 0, 0, 6));
        TextView sub = Ui.tv(act, "Name the app you want to update. A private connect key is created for it.", 11.5f, Ui.MUTED, Ui.REG);
        Ui.lines(sub, 1.3f);
        sheet.addView(sub, Ui.lp(Ui.W, Ui.W, 0, 0, 0, 18));

        final EditText name = Ui.input(act, "e.g. My Shop App", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        sheet.addView(name, Ui.lp(Ui.M, Ui.dp(50), 0, 0, 0, 16));

        LinearLayout btns = Ui.row(act);
        final TextView cancel = Ui.btn(act, "Cancel", Ui.SOFT, Ui.INK);
        final TextView create = Ui.gbtn(act, "Create app", Ui.PURPLE_D, 0xFFB08CFF, 0xFFFFFFFF);
        btns.addView(cancel, Ui.lpw(1f, Ui.dp(50), 0, 0, 6, 0));
        btns.addView(create, Ui.lpw(1.6f, Ui.dp(50), 6, 0, 0, 0));
        sheet.addView(btns, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 0));

        scrim.addView(sheet, new LayoutParams(Ui.M, Ui.W, Gravity.BOTTOM));
        addView(scrim, new LayoutParams(Ui.M, Ui.M));

        final ValueAnimator fade = ValueAnimator.ofObject(new ArgbEvaluator(), 0x00000000, 0x77100C24);
        fade.setDuration(300);
        fade.addUpdateListener(a -> scrim.setBackgroundColor((int) a.getAnimatedValue()));
        fade.start();
        sheet.setTranslationY(Ui.dp(420));
        sheet.animate().translationY(0f).setDuration(460).setInterpolator(new DecelerateInterpolator(2.2f)).start();
        name.postDelayed(() -> {
            name.requestFocus();
            InputMethodManager im = (InputMethodManager) act.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (im != null) im.showSoftInput(name, 0);
        }, 380);

        final Runnable close = () -> {
            Auth.hideKb(name);
            fade.reverse();
            sheet.animate().translationY(Ui.dp(420)).setDuration(300).withEndAction(() -> removeView(scrim)).start();
        };
        scrim.setOnClickListener(v -> close.run());
        cancel.setOnClickListener(v -> close.run());

        final boolean[] busy = {false};
        create.setOnClickListener(v -> {
            final String n = name.getText().toString().trim();
            if (n.length() == 0) {
                Ui.shake(name);
                return;
            }
            if (busy[0]) return;
            busy[0] = true;
            create.setText("Creating...");
            final String id = "a" + Long.toString(System.currentTimeMillis(), 36);
            final JSONObject app = new JSONObject();
            try {
                app.put("name", n);
                app.put("key", newKey());
                app.put("created", System.currentTimeMillis());
                app.put("url", "");
                app.put("notes", "");
                app.put("force", false);
                app.put("lastSent", 0);
            } catch (Exception ignored) {
            }
            Fb.async(() -> {
                Fb.put("apps/" + id, app);
                return true;
            }, new Fb.Cb<Boolean>() {
                @Override public void ok(Boolean x) {
                    try { St.apps.put(id, app); } catch (Exception ignored) { }
                    for (int i = 0; i < 4; i++) pg[i].data();
                    close.run();
                    openDetail(id);
                }

                @Override public void err(String m) {
                    busy[0] = false;
                    create.setText("Create app");
                    Ui.toast(act, m);
                }
            });
        });
    }
}
