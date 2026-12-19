package com.zephyra.agent;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Zephyra Agent: shows connection status. All the real work lives in Is.java. */
public class MainActivity extends Activity {

    TextView st, dt, ver, dev, key, host;
    Pbar bar;
    View dot;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(build());
    }

    @Override
    protected void onResume() {
        super.onResume();
        Is.onChange = this::refresh;
        Is.resume(this);          // starts the update service + shows the glass permission box
        refresh();
    }

    @Override
    protected void onPause() {
        if (Is.onChange != null) Is.onChange = null;
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        Is.onPermissionResult(this);
    }

    // ------------------------------------------------------------------ ui
    private int dp(float v) {
        return Is.dp(this, v);
    }

    private LinearLayout glassCard() {
        LinearLayout k = new LinearLayout(this);
        k.setOrientation(LinearLayout.VERTICAL);
        k.setBackground(Is.glass(this, 26));
        k.setPadding(dp(18), dp(16), dp(18), dp(16));
        return k;
    }

    private void in(View v, int i) {
        v.setAlpha(0f);
        v.setTranslationY(dp(24));
        v.animate().alpha(1f).translationY(0f).setStartDelay(i * 90L).setDuration(560)
                .setInterpolator(new DecelerateInterpolator(1.8f)).start();
    }

    private View build() {
        FrameLayout root = new FrameLayout(this);
        root.addView(new Is.Bg(this), new FrameLayout.LayoutParams(-1, -1));

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(22), dp(20), dp(30));
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        // header
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        int logoId = getResources().getIdentifier("logo", "drawable", getPackageName());
        if (logoId != 0) {
            ImageView iv = new ImageView(this);
            iv.setImageResource(logoId);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(48), dp(48));
            lp.rightMargin = dp(14);
            head.addView(iv, lp);
            iv.setScaleX(.5f);
            iv.setScaleY(.5f);
            iv.animate().scaleX(1f).scaleY(1f).setDuration(700).setInterpolator(new OvershootInterpolator(2f)).start();
        }
        LinearLayout ht = new LinearLayout(this);
        ht.setOrientation(LinearLayout.VERTICAL);
        ht.addView(Is.tv(this, "Zephyra Agent", 19, 0xFFFFFFFF, "sans-serif-medium"));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
        sp.topMargin = dp(4);
        ht.addView(Is.tv(this, "Over-the-air updates", 11, 0xA6FFFFFF, "sans-serif"), sp);
        head.addView(ht, new LinearLayout.LayoutParams(0, -2, 1f));
        dot = new View(this);
        dot.setBackground(Is.fill(this, 0xFF2CC38A, 6));
        head.addView(dot, new LinearLayout.LayoutParams(dp(12), dp(12)));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.bottomMargin = dp(22);
        col.addView(head, hp);
        in(head, 0);

        // status card
        LinearLayout s = glassCard();
        s.addView(Is.tv(this, "STATUS", 9.5f, 0x99FFFFFF, "sans-serif-medium"));
        st = Is.tv(this, "Starting...", 21, 0xFFFFFFFF, "sans-serif-medium");
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(-2, -2);
        p1.topMargin = dp(10);
        s.addView(st, p1);
        dt = Is.tv(this, "", 11.5f, 0xB3FFFFFF, "sans-serif");
        dt.setLineSpacing(0f, 1.3f);
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(-2, -2);
        p2.topMargin = dp(8);
        s.addView(dt, p2);
        bar = new Pbar(this);
        LinearLayout.LayoutParams p3 = new LinearLayout.LayoutParams(-1, dp(6));
        p3.topMargin = dp(16);
        s.addView(bar, p3);
        LinearLayout br = new LinearLayout(this);
        TextView chk = btn("Check now", true);
        TextView per = btn("Permissions", false);
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, dp(46), 1.3f);
        b1.rightMargin = dp(8);
        br.addView(chk, b1);
        br.addView(per, new LinearLayout.LayoutParams(0, dp(46), 1f));
        LinearLayout.LayoutParams p4 = new LinearLayout.LayoutParams(-1, -2);
        p4.topMargin = dp(18);
        s.addView(br, p4);
        col.addView(s, card());
        in(s, 1);
        chk.setOnClickListener(v -> {
            Is.set("Checking...", -1, "");
            Is.checkNow(this);
        });
        per.setOnClickListener(v -> Is.reopenPermissions(this));

        // this device
        LinearLayout d = glassCard();
        d.addView(Is.tv(this, "THIS DEVICE", 9.5f, 0x99FFFFFF, "sans-serif-medium"));
        ver = line(d, "App version");
        dev = line(d, "Device id");
        key = line(d, "Connect key");
        host = line(d, "Database");
        col.addView(d, card());
        in(d, 2);

        // hint
        LinearLayout h = glassCard();
        TextView ht2 = Is.tv(this, "Keep this app installed. When your admin sends an update it is downloaded, checked "
                + "and installed automatically. Android may ask for one tap on the first update.", 11, 0xB3FFFFFF, "sans-serif");
        ht2.setLineSpacing(0f, 1.35f);
        h.addView(ht2);
        col.addView(h, card());
        in(h, 3);
        return root;
    }

    private LinearLayout.LayoutParams card() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(14);
        return p;
    }

    private TextView btn(String t, boolean primary) {
        TextView b = Is.tv(this, t, 12.5f, primary ? 0xFF0B1020 : 0xFFFFFFFF, "sans-serif-medium");
        b.setGravity(Gravity.CENTER);
        b.setBackground(primary ? Is.fill(this, 0xFFFFFFFF, 23) : Is.fill(this, 0x26FFFFFF, 23));
        b.setOnTouchListener((x, e) -> {
            int a = e.getActionMasked();
            if (a == 0) x.animate().scaleX(.95f).scaleY(.95f).setDuration(90).start();
            else if (a == 1 || a == 3) x.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new OvershootInterpolator(2.4f)).start();
            return false;
        });
        return b;
    }

    private TextView line(LinearLayout into, String label) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        TextView l = Is.tv(this, label, 11.5f, 0xA6FFFFFF, "sans-serif");
        r.addView(l, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView v = Is.tv(this, "-", 11.5f, 0xFFFFFFFF, "monospace");
        r.addView(v, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(12);
        into.addView(r, p);
        return v;
    }

    private void refresh() {
        if (st == null) return;
        String s = Is.status;
        if (!s.contentEquals(st.getText())) {
            st.setText(s);
            st.setAlpha(0f);
            st.animate().alpha(1f).setDuration(280).start();
        }
        dt.setText(Is.detail.length() > 0 ? Is.detail : " ");
        bar.set(Is.progress);
        boolean ok = Is.configured(this) && (s.startsWith("Connected") || s.startsWith("Up to") || s.startsWith("Installed")
                || s.startsWith("Download") || s.startsWith("Install") || s.startsWith("Verif") || s.startsWith("Update"));
        dot.setBackground(Is.fill(this, ok ? 0xFF2CC38A : (Is.configured(this) ? 0xFFFFB85C : 0xFFF0506E), 6));
        ver.setText("v" + Is.versionName(this));
        dev.setText(Is.devId(this));
        String k = Is.key(this);
        key.setText(k.length() > 10 ? k.substring(0, 6) + "..." + k.substring(k.length() - 4) : (k.length() == 0 ? "not set" : k));
        String hs = Is.db(this).replace("https://", "");
        host.setText(hs.length() == 0 ? "not set" : (hs.length() > 26 ? hs.substring(0, 24) + ".." : hs));
    }

    /** Thin progress bar; a negative value shows nothing. */
    static class Pbar extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        float cur = 0f, target = 0f;

        Pbar(Context c) {
            super(c);
        }

        void set(int pct) {
            if (pct < 0) {
                setVisibility(View.INVISIBLE);
                cur = 0f;
                target = 0f;
                return;
            }
            setVisibility(View.VISIBLE);
            target = Math.min(100, pct) / 100f;
            postInvalidateOnAnimation();
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            cur += (target - cur) * 0.18f;
            if (Math.abs(target - cur) > 0.002f) postInvalidateOnAnimation();
            else cur = target;
            p.setColor(0x26FFFFFF);
            r.set(0, 0, w, h);
            c.drawRoundRect(r, h / 2, h / 2, p);
            p.setColor(0xFF9D86FF);
            r.set(0, 0, Math.max(h, w * cur), h);
            c.drawRoundRect(r, h / 2, h / 2, p);
        }
    }
}
