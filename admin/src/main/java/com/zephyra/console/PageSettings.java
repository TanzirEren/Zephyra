package com.zephyra.console;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class PageSettings implements Shell.Page {
    final Shell s;
    final Context c;
    int n = 0;

    PageSettings(Shell s) {
        this.s = s;
        this.c = s.act;
    }

    @Override public View view() {
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body = Ui.col(c);
        body.setPadding(Ui.dp(20), Ui.dp(14), Ui.dp(20), Ui.dp(130));
        sv.addView(body, new FrameLayout.LayoutParams(Ui.M, Ui.W));
        body.addView(Ui.tv(c, "Settings", 24, Ui.INK, Ui.MED), Ui.lp(Ui.W, Ui.W, 2, 8, 0, 6));
        body.addView(Ui.tv(c, "Account, database and security.", 11.5f, Ui.MUTED, Ui.REG), Ui.lp(Ui.W, Ui.W, 2, 0, 0, 18));

        // account
        LinearLayout acc = Ui.card(c);
        LinearLayout r = Ui.row(c);
        TextView av = Ui.tv(c, St.initial(), 16, 0xFFFFFFFF, Ui.MED);
        av.setGravity(Gravity.CENTER);
        av.setBackground(Ui.grad(Ui.PURPLE_D, Ui.PINK, 26));
        r.addView(av, Ui.lp(Ui.dp(52), Ui.dp(52), 0, 0, 14, 0));
        LinearLayout m = Ui.col(c);
        m.addView(Ui.tv(c, St.name(), 15, Ui.INK, Ui.MED));
        m.addView(Ui.tv(c, St.email, 11, Ui.MUTED, Ui.REG), Ui.lp(Ui.W, Ui.W, 0, 5, 0, 0));
        r.addView(m);
        acc.addView(r);
        add(body, acc);

        // database
        LinearLayout db = Ui.card(c);
        db.addView(Ui.tv(c, "DATABASE", 9.5f, Ui.MUTED, Ui.MED), Ui.lp(Ui.W, Ui.W, 0, 0, 0, 8));
        TextView u = Ui.tv(c, St.dbUrl, 11, Ui.INK, Ui.MONO);
        u.setTextIsSelectable(true);
        db.addView(u, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 12));
        LinearLayout br = Ui.row(c);
        TextView cp = Ui.btn(c, "Copy URL", Ui.SOFT, Ui.INK);
        final TextView rl = Ui.btn(c, "Copy rules", Ui.SOFT, Ui.INK);
        final TextView ts = Ui.btn(c, "Test connection", Ui.INK, 0xFFFFFFFF);
        br.addView(cp, Ui.lp(Ui.W, Ui.dp(38), 0, 0, 8, 0));
        br.addView(rl, Ui.lp(Ui.W, Ui.dp(38), 0, 0, 0, 0));
        db.addView(br);
        db.addView(ts, Ui.lp(Ui.M, Ui.dp(44), 0, 10, 0, 0));
        cp.setOnClickListener(v -> Ui.copy(s.act, "Database URL", St.dbUrl));
        rl.setOnClickListener(v -> Ui.copy(s.act, "Rules", St.rules()));
        ts.setOnClickListener(v -> {
            ts.setText("Testing...");
            Fb.async(() -> {
                Fb.get("apps");
                return true;
            }, new Fb.Cb<Boolean>() {
                @Override public void ok(Boolean x) {
                    ts.setText("Test connection");
                    Ui.toast(s.act, "Connected. Rules and login work");
                }

                @Override public void err(String msg) {
                    ts.setText("Test connection");
                    Ui.toast(s.act, msg);
                }
            });
        });
        add(body, db);

        // key
        LinearLayout ak = Ui.card(c);
        ak.addView(Ui.tv(c, "WEB API KEY", 9.5f, Ui.MUTED, Ui.MED), Ui.lp(Ui.W, Ui.W, 0, 0, 0, 8));
        String k = St.apiKey;
        String masked = k.length() > 10 ? k.substring(0, 6) + "••••••••" + k.substring(k.length() - 4) : "••••";
        ak.addView(Ui.tv(c, masked, 11, Ui.INK, Ui.MONO));
        add(body, ak);

        // about
        LinearLayout ab = Ui.card(c);
        ab.addView(Ui.tv(c, "Zephyra Console", 13, Ui.INK, Ui.MED));
        TextView t = Ui.tv(c, "Version 1.0. Pairs with Zephyra Agent. Updates are checked with SHA-256 and Android's own signature rules.", 10.5f, Ui.MUTED, Ui.REG);
        Ui.lines(t, 1.35f);
        ab.addView(t, Ui.lp(Ui.M, Ui.W, 0, 6, 0, 0));
        add(body, ab);

        // logout
        TextView lo = Ui.btn(c, "Sign out", 0xFFFFE3E8, Ui.RED);
        body.addView(lo, Ui.lp(Ui.M, Ui.dp(50), 0, 4, 0, 0));
        Ui.enter(lo, ++n);
        lo.setOnClickListener(v -> {
            St.logout();
            s.act.route();
        });
        return sv;
    }

    private void add(LinearLayout body, View v) {
        body.addView(v, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 12));
        Ui.enter(v, ++n);
    }

    @Override public void data() { }
}
