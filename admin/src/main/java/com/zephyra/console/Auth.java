package com.zephyra.console;

import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** First-run screens: database setup and admin login. */
final class Auth {
    private Auth() {}

    static void hideKb(View v) {
        InputMethodManager im = (InputMethodManager) v.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (im != null) im.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    private static LinearLayout frame(Context c, FrameLayout f) {
        f.addView(new Deco.Blobs(c, 0xAAB9A8FF, 0x88FFB85C, 0x77A9CBFF), new FrameLayout.LayoutParams(Ui.M, Ui.M));
        ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = Ui.col(c);
        col.setGravity(Gravity.CENTER);
        col.setPadding(Ui.dp(26), Ui.dp(24), Ui.dp(26), Ui.dp(32));
        sv.addView(col, new FrameLayout.LayoutParams(Ui.M, Ui.W));
        f.addView(sv, new FrameLayout.LayoutParams(Ui.M, Ui.M));
        return col;
    }

    private static void header(Context c, LinearLayout col, String title, String sub) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(R.drawable.logo);
        iv.setElevation(Ui.dp(10));
        col.addView(iv, Ui.lp(Ui.dp(84), Ui.dp(84), 0, 0, 0, 18));
        Ui.pop(iv, 0);
        Ui.bob(iv, 6, 2300);
        TextView t = Ui.tv(c, title, 23, Ui.INK, Ui.MED);
        t.setGravity(Gravity.CENTER);
        col.addView(t, Ui.lp(Ui.W, Ui.W, 0, 0, 0, 6));
        Ui.enter(t, 1);
        TextView s = Ui.tv(c, sub, 12, Ui.MUTED, Ui.REG);
        s.setGravity(Gravity.CENTER);
        Ui.lines(s, 1.3f);
        col.addView(s, Ui.lp(Ui.W, Ui.W, 10, 0, 10, 22));
        Ui.enter(s, 2);
    }

    // ------------------------------------------------------------------ step 1
    static View setup(final MainActivity a) {
        final FrameLayout f = new FrameLayout(a);
        LinearLayout col = frame(a, f);
        header(a, col, "Zephyra Console", "Connect your own Firebase Realtime Database.\nOnly you hold the keys.");

        LinearLayout card = Ui.card(a);
        card.setElevation(Ui.dp(3));
        col.addView(card, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 0));
        Ui.enter(card, 3);

        card.addView(Ui.tv(a, "DATABASE URL", 9.5f, Ui.MUTED, Ui.MED), Ui.lp(Ui.W, Ui.W, 4, 0, 0, 7));
        final android.widget.EditText db = Ui.input(a, "https://xxxx-default-rtdb.firebaseio.com",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        db.setText(St.dbUrl);
        card.addView(db, Ui.lp(Ui.M, Ui.dp(48), 0, 0, 0, 14));

        card.addView(Ui.tv(a, "WEB API KEY", 9.5f, Ui.MUTED, Ui.MED), Ui.lp(Ui.W, Ui.W, 4, 0, 0, 7));
        final android.widget.EditText api = Ui.input(a, "AIzaSy...",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        api.setText(St.apiKey);
        card.addView(api, Ui.lp(Ui.M, Ui.dp(48), 0, 0, 0, 16));

        final TextView go = Ui.gbtn(a, "Continue", Ui.PURPLE_D, 0xFFB08CFF, 0xFFFFFFFF);
        card.addView(go, Ui.lp(Ui.M, Ui.dp(50), 0, 0, 0, 0));

        final TextView help = Ui.tv(a, "Firebase console > Build > Realtime Database: copy the URL shown at the top of the Data tab.\n"
                + "Project settings > General > Web API Key.\n"
                + "Also enable Authentication > Sign-in method > Email/Password.", 11, Ui.MUTED, Ui.REG);
        Ui.lines(help, 1.35f);
        help.setVisibility(View.GONE);
        final TextView q = Ui.tv(a, "Where do I find these?", 11.5f, Ui.PURPLE_D, Ui.MED);
        q.setGravity(Gravity.CENTER);
        q.setPadding(0, Ui.dp(16), 0, Ui.dp(8));
        col.addView(q, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 0));
        col.addView(help, Ui.lp(Ui.M, Ui.W, 14, 0, 14, 0));
        Ui.enter(q, 4);
        q.setOnClickListener(v -> {
            boolean show = help.getVisibility() != View.VISIBLE;
            help.setVisibility(show ? View.VISIBLE : View.GONE);
            if (show) Ui.enter(help, 0);
        });

        go.setOnClickListener(v -> {
            String d = db.getText().toString().trim();
            String k = api.getText().toString().trim();
            if (d.length() < 8) { Ui.shake(db); Ui.toast(a, "Enter the database URL"); return; }
            if (k.length() < 20) { Ui.shake(api); Ui.toast(a, "Enter the Web API key"); return; }
            d = St.normDb(d);
            if (!d.contains("firebaseio.com") && !d.contains("firebasedatabase.app")) {
                Ui.shake(db);
                Ui.toast(a, "That does not look like a Firebase database URL");
                return;
            }
            hideKb(go);
            St.dbUrl = d;
            St.apiKey = k;
            St.save();
            a.route();
        });
        return f;
    }

    // ------------------------------------------------------------------ step 2
    static View login(final MainActivity a) {
        final FrameLayout f = new FrameLayout(a);
        LinearLayout col = frame(a, f);
        header(a, col, "Welcome back", "Sign in with your admin account.");

        LinearLayout card = Ui.card(a);
        card.setElevation(Ui.dp(3));
        col.addView(card, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 0));
        Ui.enter(card, 3);

        card.addView(Ui.tv(a, "E-MAIL", 9.5f, Ui.MUTED, Ui.MED), Ui.lp(Ui.W, Ui.W, 4, 0, 0, 7));
        final android.widget.EditText em = Ui.input(a, "admin@example.com",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        em.setText(St.email);
        card.addView(em, Ui.lp(Ui.M, Ui.dp(48), 0, 0, 0, 14));

        card.addView(Ui.tv(a, "PASSWORD", 9.5f, Ui.MUTED, Ui.MED), Ui.lp(Ui.W, Ui.W, 4, 0, 0, 7));
        final android.widget.EditText pw = Ui.input(a, "At least 6 characters",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        card.addView(pw, Ui.lp(Ui.M, Ui.dp(48), 0, 0, 0, 16));

        final TextView go = Ui.gbtn(a, "Sign in", Ui.PURPLE_D, 0xFFB08CFF, 0xFFFFFFFF);
        card.addView(go, Ui.lp(Ui.M, Ui.dp(50), 0, 0, 0, 0));

        final boolean[] create = {false};
        final boolean[] busy = {false};
        final TextView mode = Ui.tv(a, "New here? Create the admin account", 11.5f, Ui.PURPLE_D, Ui.MED);
        mode.setGravity(Gravity.CENTER);
        mode.setPadding(0, Ui.dp(16), 0, Ui.dp(6));
        col.addView(mode, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 0));
        Ui.enter(mode, 4);
        mode.setOnClickListener(v -> {
            create[0] = !create[0];
            go.setText(create[0] ? "Create account" : "Sign in");
            mode.setText(create[0] ? "Already have an account? Sign in" : "New here? Create the admin account");
        });

        TextView host = Ui.tv(a, "Database: " + St.host(), 10.5f, Ui.MUTED, Ui.REG);
        host.setGravity(Gravity.CENTER);
        col.addView(host, Ui.lp(Ui.M, Ui.W, 0, 6, 0, 0));
        TextView change = Ui.tv(a, "Change database", 11, Ui.MUTED, Ui.MED);
        change.setGravity(Gravity.CENTER);
        change.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
        col.addView(change, Ui.lp(Ui.M, Ui.W, 0, 2, 0, 0));
        change.setOnClickListener(v -> {
            St.dbUrl = "";
            St.save();
            a.route();
        });

        go.setOnClickListener(v -> {
            final String e = em.getText().toString().trim();
            final String p = pw.getText().toString();
            if (!e.contains("@")) { Ui.shake(em); Ui.toast(a, "Enter a valid e-mail"); return; }
            if (p.length() < 6) { Ui.shake(pw); Ui.toast(a, "Password needs 6+ characters"); return; }
            if (busy[0]) return;
            busy[0] = true;
            hideKb(go);
            final CharSequence label = go.getText();
            go.setText(create[0] ? "Creating..." : "Signing in...");
            go.setAlpha(.7f);
            Fb.async(() -> {
                Fb.signIn(e, p, create[0]);
                return true;
            }, new Fb.Cb<Boolean>() {
                @Override public void ok(Boolean r) {
                    busy[0] = false;
                    a.route();
                }

                @Override public void err(String m) {
                    busy[0] = false;
                    go.setText(label);
                    go.setAlpha(1f);
                    Ui.shake(go);
                    Ui.toast(a, m);
                }
            });
        });
        return f;
    }
}
