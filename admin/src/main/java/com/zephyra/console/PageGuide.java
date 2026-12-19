package com.zephyra.console;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Step by step instructions for the admin. */
final class PageGuide implements Shell.Page {
    final Shell s;
    final Context c;

    PageGuide(Shell s) {
        this.s = s;
        this.c = s.act;
    }

    static final String CMD = "adb shell dpm set-device-owner com.zephyra.agent/.Is\\$Adm";

    @Override public View view() {
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body = Ui.col(c);
        body.setPadding(Ui.dp(20), Ui.dp(14), Ui.dp(20), Ui.dp(130));
        sv.addView(body, new FrameLayout.LayoutParams(Ui.M, Ui.W));
        body.addView(Ui.tv(c, "Guide", 24, Ui.INK, Ui.MED), Ui.lp(Ui.W, Ui.W, 2, 8, 0, 6));
        body.addView(Ui.tv(c, "From zero to your first update, step by step.", 11.5f, Ui.MUTED, Ui.REG), Ui.lp(Ui.W, Ui.W, 2, 0, 0, 18));

        int i = 0;
        step(body, ++i, Ui.ORANGE, "Create the Firebase project",
                "1. Open console.firebase.google.com and add a project.\n"
                        + "2. Build > Realtime Database > Create database. Copy the URL at the top of the Data tab.\n"
                        + "3. Build > Authentication > Get started > Email/Password > Enable.\n"
                        + "4. Project settings > General > copy the Web API Key.", null, null);
        step(body, ++i, Ui.BLUE, "Publish the security rules",
                "Realtime Database > Rules tab. Delete everything, paste the rules below, press Publish. "
                        + "Your own e-mail is already filled in, so only you can write.", "Copy rules", null);
        step(body, ++i, Ui.PINK, "Add your app",
                "Tap the orange + in the dock, give the app a name. Zephyra creates a private connect key. "
                        + "Copy the key and the database URL from the app page.", null, null);
        step(body, ++i, Ui.MINT, "Put the key inside the Agent",
                "Open Zephyra-Agent.apk in MT Manager > tap it > View > classes.dex > open it > Is.smali (class Is).\n"
                        + "Use Search and replace the text between the quotes:\n"
                        + "ZEPHYRA_CONNECT_KEY_HERE  >  your connect key\n"
                        + "ZEPHYRA_DB_URL_HERE  >  your database URL\n"
                        + "Save, go back, tap Yes to rebuild, sign the APK, then install it.", null, null);
        step(body, ++i, Ui.PURPLE, "Open the Agent and allow access",
                "A glass box lists the permissions: install unknown apps, notifications, battery and display over other apps. "
                        + "Tap Allow all and accept each screen. The agent then stays connected in the background.", null, null);
        step(body, ++i, Ui.ORANGE, "Host the new APK",
                "You need a direct https link that starts the download straight away, for example a GitHub release file "
                        + "or a Firebase Storage download URL. Google Drive, Mediafire and Telegram page links will not work.", null, null);
        step(body, ++i, Ui.BLUE, "Send the update",
                "Open your app here, paste the link, add what is new, press Send update. The console checks the file and its "
                        + "SHA-256, then the agent downloads, verifies and installs it. Watch the device status live on the app page.", null, null);
        step(body, ++i, Ui.PINK, "Make it fully silent (optional)",
                "Normal phones always ask for one tap the first time, this is an Android rule. After the agent has installed an "
                        + "update itself, Android 12+ may install later updates without asking. For zero taps, make the agent the Device Owner "
                        + "on your own phone (no Google account on it, or fresh after a reset) and run this on a computer:", "Copy command", CMD);
        step(body, ++i, Ui.MINT, "If something fails",
                "Permission denied: publish the rules again.\n"
                        + "Not an APK: the link is a web page, use a direct link.\n"
                        + "Install blocked: the new APK must be signed with the same key as the installed one and have a higher version code.\n"
                        + "Device offline: allow battery and notification access, then open the agent once.", null, null);
        return sv;
    }

    private void step(LinearLayout body, int n, int color, String title, String text, String btn, final String payload) {
        LinearLayout k = Ui.card(c);
        k.setElevation(Ui.dp(2));
        LinearLayout top = Ui.row(c);
        TextView num = Ui.tv(c, String.valueOf(n), 12.5f, Ui.INK, Ui.MED);
        num.setGravity(Gravity.CENTER);
        num.setBackground(Ui.oval(color));
        top.addView(num, Ui.lp(Ui.dp(28), Ui.dp(28), 0, 0, 12, 0));
        top.addView(Ui.tv(c, title, 14, Ui.INK, Ui.MED));
        k.addView(top, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 10));
        TextView t = Ui.tv(c, text, 11.5f, 0xFF4D4A61, Ui.REG);
        Ui.lines(t, 1.4f);
        k.addView(t, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 0));
        if (btn != null) {
            if (payload != null) {
                TextView code = Ui.tv(c, payload, 10, Ui.INK, Ui.MONO);
                code.setBackground(Ui.rr(Ui.SOFT, 12));
                code.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(10));
                code.setTextIsSelectable(true);
                k.addView(code, Ui.lp(Ui.M, Ui.W, 0, 10, 0, 0));
            }
            TextView b = Ui.btn(c, btn, Ui.INK, 0xFFFFFFFF);
            k.addView(b, Ui.lp(Ui.W, Ui.dp(40), 0, 12, 0, 0));
            b.setOnClickListener(v -> Ui.copy(s.act, btn.startsWith("Copy rules") ? "Rules" : "Command",
                    payload != null ? payload : St.rules()));
        }
        body.addView(k, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 12));
        Ui.enter(k, n);
    }

    @Override public void data() { }
}
