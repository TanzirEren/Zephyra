package com.zephyra.console;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.Iterator;

/** Lists every device that has reported in, across all apps. */
final class PageDevices implements Shell.Page {
    final Shell s;
    final Context c;
    LinearLayout list;
    TextView sub;
    String sig = "";

    PageDevices(Shell s) {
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
        TextView t = Ui.tv(c, "Devices", 24, Ui.INK, Ui.MED);
        body.addView(t, Ui.lp(Ui.W, Ui.W, 2, 8, 0, 6));
        sub = Ui.tv(c, "Phones running the agent show up here.", 11.5f, Ui.MUTED, Ui.REG);
        body.addView(sub, Ui.lp(Ui.W, Ui.W, 2, 0, 0, 18));
        list = Ui.col(c);
        body.addView(list, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 0));
        return sv;
    }

    static void rowFor(Context c, LinearLayout into, String appName, String dev, JSONObject d, int i) {
        boolean on = PageHome.isOn(d);
        LinearLayout r = Ui.row(c);
        r.setBackground(Ui.rr(0xFFFFFFFF, 22));
        r.setPadding(Ui.dp(14), Ui.dp(13), Ui.dp(14), Ui.dp(13));
        View dot = new View(c);
        dot.setBackground(Ui.oval(on ? Ui.GREEN : 0xFFCFCBE0));
        r.addView(dot, Ui.lp(Ui.dp(9), Ui.dp(9), 0, 0, 12, 0));
        if (on) Ui.pulse(dot);
        LinearLayout m = Ui.col(c);
        String model = d.optString("m", "Device");
        m.addView(Ui.tv(c, model + "  ·  v" + d.optString("v", "?"), 12.5f, Ui.INK, Ui.MED));
        TextView st = Ui.tv(c, (appName.length() > 0 ? appName + "  ·  " : "") + d.optString("s", ""), 10.5f, Ui.MUTED, Ui.REG);
        st.setMaxLines(2);
        m.addView(st, Ui.lp(Ui.W, Ui.W, 0, 4, 0, 0));
        r.addView(m, Ui.lpw(1f, Ui.W, 0, 0, 8, 0));
        r.addView(Ui.tv(c, Ui.ago(d.optLong("t", 0)), 10, Ui.MUTED, Ui.REG));
        into.addView(r, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 10));
        if (i >= 0) Ui.enter(r, i);
    }

    @Override public void data() {
        if (list == null) return;
        StringBuilder sg = new StringBuilder();
        int total = 0, on = 0;
        Iterator<String> it = St.apps.keys();
        while (it.hasNext()) {
            JSONObject a = St.apps.optJSONObject(it.next());
            if (a == null) continue;
            JSONObject r = St.reports.optJSONObject(a.optString("key"));
            if (r == null) continue;
            Iterator<String> di = r.keys();
            while (di.hasNext()) {
                String dk = di.next();
                JSONObject d = r.optJSONObject(dk);
                if (d == null) continue;
                total++;
                if (PageHome.isOn(d)) on++;
                sg.append(dk).append(d.optString("s")).append(d.optLong("t") / 20000).append(';');
            }
        }
        sub.setText(total == 0 ? "Phones running the agent show up here." : total + " total · " + on + " online");
        if (sg.toString().equals(sig)) return;
        boolean first = sig.length() == 0;
        sig = sg.toString();
        list.removeAllViews();
        if (total == 0) {
            LinearLayout e = Ui.col(c);
            e.setGravity(Gravity.CENTER_HORIZONTAL);
            e.setBackground(Ui.rr(0x88FFFFFF, 26, 0xFFFFFFFF, 1));
            e.setPadding(Ui.dp(20), Ui.dp(30), Ui.dp(20), Ui.dp(30));
            e.addView(new Ic(c, Ic.PHONE, Ui.PURPLE_D), Ui.lp(Ui.dp(34), Ui.dp(34), 0, 0, 0, 12));
            e.addView(Ui.tv(c, "No devices yet", 14, Ui.INK, Ui.MED));
            TextView h = Ui.tv(c, "Install the Zephyra Agent with your connect key and open it once.", 11, Ui.MUTED, Ui.REG);
            h.setGravity(Gravity.CENTER);
            e.addView(h, Ui.lp(Ui.W, Ui.W, 0, 6, 0, 0));
            list.addView(e);
            return;
        }
        int i = 0;
        it = St.apps.keys();
        while (it.hasNext()) {
            JSONObject a = St.apps.optJSONObject(it.next());
            if (a == null) continue;
            JSONObject r = St.reports.optJSONObject(a.optString("key"));
            if (r == null) continue;
            Iterator<String> di = r.keys();
            while (di.hasNext()) {
                JSONObject d = r.optJSONObject(di.next());
                if (d != null) rowFor(c, list, a.optString("name"), "", d, first ? i++ : -1);
            }
        }
    }
}
