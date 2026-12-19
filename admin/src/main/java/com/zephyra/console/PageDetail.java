package com.zephyra.console;

import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.Iterator;

/** One app: connect key, database URL, APK link, send button, devices and settings. */
final class PageDetail extends FrameLayout {
    final Shell s;
    final String id;
    final Context c;
    JSONObject app;
    EditText urlIn, notesIn, nameIn;
    Ui.Sw forceSw, verifySw;
    TextView sendBtn, title, statusTx;
    Ui.Bar bar;
    LinearLayout devBox;
    TextView keyTx;
    boolean busy = false;
    boolean dead = false;
    String devSig = "";

    PageDetail(Shell shell, String id) {
        super(shell.act);
        this.s = shell;
        this.id = id;
        this.c = shell.act;
        app = St.apps.optJSONObject(id);
        if (app == null) app = new JSONObject();
        setBackgroundColor(Ui.BG);
        setClickable(true);
        build();
    }

    void stop() { dead = true; }

    private String key() { return app.optString("key"); }

    private void build() {
        addView(new Deco.Blobs(c, 0x99B9A8FF, 0x55FFB85C, 0x55A9CBFF), new LayoutParams(Ui.M, Ui.M));
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setFillViewport(false);
        LinearLayout body = Ui.col(c);
        body.setPadding(Ui.dp(20), Ui.dp(14), Ui.dp(20), Ui.dp(40));
        sv.addView(body, new LayoutParams(Ui.M, Ui.W));
        addView(sv, new LayoutParams(Ui.M, Ui.M));

        int n = 0;
        // top bar
        LinearLayout top = Ui.row(c);
        View back = Ui.iconBtn(c, Ic.BACK, 0xFFFFFFFF, Ui.INK, 44);
        top.addView(back, Ui.lp(Ui.dp(44), Ui.dp(44), 0, 0, 14, 0));
        back.setOnClickListener(v -> s.closeDetail());
        LinearLayout tt = Ui.col(c);
        title = Ui.tv(c, app.optString("name", "App"), 18, Ui.INK, Ui.MED);
        tt.addView(title);
        tt.addView(Ui.tv(c, "Connect, configure and send", 10.5f, Ui.MUTED, Ui.REG), Ui.lp(Ui.W, Ui.W, 0, 4, 0, 0));
        top.addView(tt, Ui.lpw(1f, Ui.W, 0, 0, 0, 0));
        body.addView(top, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 18));
        Ui.enter(top, n++);

        // connect key card (dark)
        LinearLayout kc = Ui.col(c);
        kc.setBackground(Ui.grad(0xFF1B1A26, 0xFF2D2745, 26));
        kc.setPadding(Ui.dp(18), Ui.dp(18), Ui.dp(18), Ui.dp(18));
        kc.setElevation(Ui.dp(4));
        LinearLayout kh = Ui.row(c);
        kh.addView(new Ic(c, Ic.KEY, Ui.ORANGE), Ui.lp(Ui.dp(16), Ui.dp(16), 0, 0, 8, 0));
        kh.addView(Ui.tv(c, "CONNECT KEY", 9.5f, 0xB3FFFFFF, Ui.MED));
        kc.addView(kh, Ui.lp(Ui.W, Ui.W, 0, 0, 0, 10));
        keyTx = Ui.tv(c, key(), 14, 0xFFFFFFFF, Ui.MONO);
        keyTx.setTextIsSelectable(true);
        kc.addView(keyTx, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 14));
        TextView ck = Ui.btn(c, "Copy key", 0xFFFFFFFF, Ui.INK);
        kc.addView(ck, Ui.lp(Ui.W, Ui.dp(38), 0, 0, 0, 16));
        ck.setOnClickListener(v -> Ui.copy(s.act, "Connect key", key()));

        LinearLayout dh = Ui.row(c);
        dh.addView(new Ic(c, Ic.DB, Ui.BLUE), Ui.lp(Ui.dp(16), Ui.dp(16), 0, 0, 8, 0));
        dh.addView(Ui.tv(c, "DATABASE URL", 9.5f, 0xB3FFFFFF, Ui.MED));
        kc.addView(dh, Ui.lp(Ui.W, Ui.W, 0, 0, 0, 8));
        LinearLayout dr = Ui.row(c);
        TextView du = Ui.tv(c, St.dbUrl, 10.5f, 0xE6FFFFFF, Ui.MONO);
        du.setTextIsSelectable(true);
        dr.addView(du, Ui.lpw(1f, Ui.W, 0, 0, 10, 0));
        View cu = Ui.iconBtn(c, Ic.COPY, 0x33FFFFFF, 0xFFFFFFFF, 38);
        dr.addView(cu, Ui.lp(Ui.dp(38), Ui.dp(38), 0, 0, 0, 0));
        cu.setOnClickListener(v -> Ui.copy(s.act, "Database URL", St.dbUrl));
        kc.addView(dr);
        body.addView(kc, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 14));
        Ui.enter(kc, n++);

        // release card
        LinearLayout rc = Ui.card(c);
        rc.setElevation(Ui.dp(2));
        LinearLayout rh = Ui.row(c);
        rh.addView(new Ic(c, Ic.SEND, Ui.PURPLE_D), Ui.lp(Ui.dp(18), Ui.dp(18), 0, 0, 8, 0));
        rh.addView(Ui.tv(c, "Send update", 14, Ui.INK, Ui.MED));
        rc.addView(rh, Ui.lp(Ui.W, Ui.W, 0, 0, 0, 6));
        TextView hint = Ui.tv(c, "Paste a direct https link to the new .apk file.", 11, Ui.MUTED, Ui.REG);
        rc.addView(hint, Ui.lp(Ui.W, Ui.W, 0, 0, 0, 12));

        LinearLayout ur = Ui.row(c);
        urlIn = Ui.input(c, "https://.../app-release.apk", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlIn.setText(app.optString("url", ""));
        ur.addView(urlIn, Ui.lpw(1f, Ui.dp(48), 0, 0, 8, 0));
        View pb = Ui.iconBtn(c, Ic.PASTE, Ui.SOFT, Ui.INK, 48);
        ur.addView(pb, Ui.lp(Ui.dp(48), Ui.dp(48), 0, 0, 0, 0));
        pb.setOnClickListener(v -> {
            String t = Ui.paste(c);
            if (t.length() == 0) Ui.toast(s.act, "Clipboard is empty");
            else urlIn.setText(t);
        });
        rc.addView(ur, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 10));

        notesIn = Ui.input(c, "What's new (optional)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        notesIn.setText(app.optString("notes", ""));
        rc.addView(notesIn, Ui.lp(Ui.M, Ui.dp(48), 0, 0, 0, 14));

        forceSw = new Ui.Sw(c, app.optBoolean("force", false));
        rc.addView(toggle("Force install", "Install even if the version is not newer", forceSw), Ui.lp(Ui.M, Ui.W, 0, 0, 0, 12));
        verifySw = new Ui.Sw(c, true);
        rc.addView(toggle("Verify file", "Download once here to check it is a real APK and get its SHA-256", verifySw), Ui.lp(Ui.M, Ui.W, 0, 0, 0, 16));

        sendBtn = Ui.gbtn(c, "Send update", Ui.PURPLE_D, 0xFFB08CFF, 0xFFFFFFFF);
        rc.addView(sendBtn, Ui.lp(Ui.M, Ui.dp(52), 0, 0, 0, 0));
        bar = new Ui.Bar(c);
        bar.setVisibility(View.GONE);
        rc.addView(bar, Ui.lp(Ui.M, Ui.dp(6), 0, 12, 0, 0));
        statusTx = Ui.tv(c, "", 10.5f, Ui.MUTED, Ui.REG);
        statusTx.setVisibility(View.GONE);
        rc.addView(statusTx, Ui.lp(Ui.M, Ui.W, 2, 8, 0, 0));
        sendBtn.setOnClickListener(v -> send());
        body.addView(rc, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 14));
        Ui.enter(rc, n++);

        // devices card
        LinearLayout dc = Ui.card(c);
        dc.setElevation(Ui.dp(2));
        LinearLayout dt = Ui.row(c);
        dt.addView(new Ic(c, Ic.PHONE, Ui.PURPLE_D), Ui.lp(Ui.dp(18), Ui.dp(18), 0, 0, 8, 0));
        dt.addView(Ui.tv(c, "Devices", 14, Ui.INK, Ui.MED), Ui.lpw(1f, Ui.W, 0, 0, 0, 0));
        dc.addView(dt, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 12));
        devBox = Ui.col(c);
        dc.addView(devBox);
        body.addView(dc, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 14));
        Ui.enter(dc, n++);

        // settings card
        LinearLayout sc = Ui.card(c);
        sc.setElevation(Ui.dp(2));
        LinearLayout sh = Ui.row(c);
        sh.addView(new Ic(c, Ic.GEAR, Ui.PURPLE_D), Ui.lp(Ui.dp(18), Ui.dp(18), 0, 0, 8, 0));
        sh.addView(Ui.tv(c, "App settings", 14, Ui.INK, Ui.MED));
        sc.addView(sh, Ui.lp(Ui.W, Ui.W, 0, 0, 0, 12));
        nameIn = Ui.input(c, "App name", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        nameIn.setText(app.optString("name", ""));
        sc.addView(nameIn, Ui.lp(Ui.M, Ui.dp(48), 0, 0, 0, 10));
        LinearLayout sb = Ui.row(c);
        TextView save = Ui.btn(c, "Save name", Ui.INK, 0xFFFFFFFF);
        TextView del = Ui.btn(c, "Delete app", 0xFFFFE3E8, Ui.RED);
        sb.addView(save, Ui.lp(Ui.W, Ui.dp(42), 0, 0, 8, 0));
        sb.addView(del, Ui.lp(Ui.W, Ui.dp(42), 0, 0, 0, 0));
        sc.addView(sb);
        body.addView(sc, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 0));
        Ui.enter(sc, n++);
        save.setOnClickListener(v -> saveName());
        del.setOnClickListener(v -> confirmDelete(del));
        data();
    }

    private View toggle(String t, String sub, Ui.Sw sw) {
        LinearLayout r = Ui.row(c);
        LinearLayout m = Ui.col(c);
        m.addView(Ui.tv(c, t, 12.5f, Ui.INK, Ui.MED));
        TextView d = Ui.tv(c, sub, 10.5f, Ui.MUTED, Ui.REG);
        m.addView(d, Ui.lp(Ui.W, Ui.W, 0, 3, 0, 0));
        r.addView(m, Ui.lpw(1f, Ui.W, 0, 0, 12, 0));
        r.addView(sw);
        return r;
    }

    // ------------------------------------------------------------------ devices
    void data() {
        if (dead || devBox == null) return;
        JSONObject r = St.reports.optJSONObject(key());
        StringBuilder sg = new StringBuilder();
        if (r != null) {
            Iterator<String> it = r.keys();
            while (it.hasNext()) {
                String k = it.next();
                JSONObject d = r.optJSONObject(k);
                if (d != null) sg.append(k).append(d.optString("s")).append(d.optLong("t") / 20000).append(';');
            }
        }
        if (sg.toString().equals(devSig)) return;
        devSig = sg.toString();
        devBox.removeAllViews();
        if (r == null || r.length() == 0) {
            TextView e = Ui.tv(c, "No device has reported yet. Install the agent with this connect key and open it once.", 11, Ui.MUTED, Ui.REG);
            Ui.lines(e, 1.35f);
            devBox.addView(e);
            return;
        }
        Iterator<String> it = r.keys();
        while (it.hasNext()) {
            JSONObject d = r.optJSONObject(it.next());
            if (d != null) PageDevices.rowFor(c, devBox, "", "", d, -1);
        }
    }

    // ------------------------------------------------------------------ actions
    private void saveName() {
        final String n = nameIn.getText().toString().trim();
        if (n.length() == 0) { Ui.shake(nameIn); return; }
        try { app.put("name", n); } catch (Exception ignored) { }
        title.setText(n);
        Auth.hideKb(nameIn);
        Fb.async(() -> { Fb.put("apps/" + id, app); return true; }, new Fb.Cb<Boolean>() {
            @Override public void ok(Boolean x) {
                try { St.apps.put(id, app); } catch (Exception ignored) { }
                s.reload(null);
                Ui.toast(s.act, "Saved");
            }

            @Override public void err(String m) { Ui.toast(s.act, m); }
        });
    }

    private void confirmDelete(final TextView del) {
        if (!"Delete app".contentEquals(del.getText())) {
            del.setText("Deleting...");
            final String key = key();
            Fb.async(() -> {
                Fb.del("apps/" + id);
                Fb.del("agents/" + key);
                Fb.del("reports/" + key);
                return true;
            }, new Fb.Cb<Boolean>() {
                @Override public void ok(Boolean x) {
                    St.apps.remove(id);
                    s.closeDetail();
                    s.reload(null);
                    Ui.toast(s.act, "App deleted");
                }

                @Override public void err(String m) {
                    del.setText("Delete app");
                    Ui.toast(s.act, m);
                }
            });
            return;
        }
        del.setText("Tap again to confirm");
        del.postDelayed(() -> { if ("Tap again to confirm".contentEquals(del.getText())) del.setText("Delete app"); }, 3000);
    }

    private void send() {
        if (busy) return;
        final String url = urlIn.getText().toString().trim();
        if (!url.startsWith("https://") || url.length() < 12) {
            Ui.shake(urlIn);
            Ui.toast(s.act, "The link must start with https://");
            return;
        }
        Auth.hideKb(urlIn);
        busy = true;
        final boolean verify = verifySw.on, force = forceSw.on;
        final String notes = notesIn.getText().toString().trim();
        final String key = key();
        sendBtn.setText("Checking link...");
        sendBtn.setAlpha(.8f);
        bar.setVisibility(View.VISIBLE);
        bar.setP(-1f);
        statusTx.setVisibility(View.VISIBLE);
        statusTx.setText(verify ? "Downloading to verify the file..." : "Checking the link...");
        Ui.enter(bar, 0);
        Fb.async(() -> {
            String[] info = Fb.probe(url, verify, (done, total) -> Fb.H.post(() -> {
                if (dead) return;
                bar.setP(total > 0 ? (float) done / total : -1f);
                statusTx.setText(total > 0
                        ? "Verifying " + (done / 1024) + " / " + (total / 1024) + " KB"
                        : "Verifying " + (done / 1024) + " KB");
            }));
            long rid = System.currentTimeMillis();
            JSONObject rel = new JSONObject();
            rel.put("id", rid);
            rel.put("url", url);
            rel.put("sha256", info[0]);
            rel.put("size", Long.parseLong(info[1]));
            rel.put("notes", notes);
            rel.put("force", force);
            rel.put("sentAt", rid);
            app.put("url", url);
            app.put("notes", notes);
            app.put("force", force);
            app.put("lastSent", rid);
            Fb.put("agents/" + key + "/release", rel);
            Fb.put("apps/" + id, app);
            return rid;
        }, new Fb.Cb<Long>() {
            @Override public void ok(Long rid) {
                busy = false;
                St.addSend(rid);
                try { St.apps.put(id, app); } catch (Exception ignored) { }
                if (dead) return;
                bar.setP(1f);
                sendBtn.setAlpha(1f);
                sendBtn.setText("Sent");
                Ui.pop(sendBtn, 0);
                statusTx.setText("Update published. Devices that are online will start now.");
                s.reload(null);
                sendBtn.postDelayed(() -> {
                    if (dead) return;
                    sendBtn.setText("Send update");
                    bar.setVisibility(View.GONE);
                }, 2600);
            }

            @Override public void err(String m) {
                busy = false;
                if (dead) return;
                sendBtn.setAlpha(1f);
                sendBtn.setText("Send update");
                bar.setP(0f);
                bar.setVisibility(View.GONE);
                statusTx.setText(m);
                Ui.shake(sendBtn);
                Ui.toast(s.act, m);
            }
        });
    }
}
