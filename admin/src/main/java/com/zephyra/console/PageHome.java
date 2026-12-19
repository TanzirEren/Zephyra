package com.zephyra.console;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

final class PageHome implements Shell.Page {
    final Shell s;
    final Context c;
    LinearLayout body, grid, left, right;
    TextView stat, count;
    String sig = "";
    boolean animated = false;

    PageHome(Shell s) {
        this.s = s;
        this.c = s.act;
    }

    static boolean isOn(JSONObject d) {
        return d != null && Math.abs(System.currentTimeMillis() - d.optLong("t", 0)) < 150000;
    }

    static int onlineOf(String key) {
        JSONObject r = St.reports.optJSONObject(key);
        if (r == null) return 0;
        int n = 0;
        Iterator<String> it = r.keys();
        while (it.hasNext()) if (isOn(r.optJSONObject(it.next()))) n++;
        return n;
    }

    @Override public View view() {
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        body = Ui.col(c);
        body.setPadding(Ui.dp(20), Ui.dp(14), Ui.dp(20), Ui.dp(130));
        sv.addView(body, new FrameLayout.LayoutParams(Ui.M, Ui.W));

        // header: avatar | title | refresh
        FrameLayout head = new FrameLayout(c);
        TextView av = Ui.tv(c, St.initial(), 15, 0xFFFFFFFF, Ui.MED);
        av.setGravity(Gravity.CENTER);
        av.setBackground(Ui.grad(Ui.PURPLE_D, Ui.PINK, 22));
        head.addView(av, new FrameLayout.LayoutParams(Ui.dp(44), Ui.dp(44), Gravity.CENTER_VERTICAL | Gravity.START));
        LinearLayout mid = Ui.col(c);
        mid.setGravity(Gravity.CENTER_HORIZONTAL);
        mid.addView(Ui.tv(c, "Hello, " + St.name(), 14, Ui.INK, Ui.MED));
        mid.addView(Ui.tv(c, "Today " + new SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(new Date()),
                10.5f, Ui.MUTED, Ui.REG), Ui.lp(Ui.W, Ui.W, 0, 4, 0, 0));
        head.addView(mid, new FrameLayout.LayoutParams(Ui.W, Ui.W, Gravity.CENTER));
        final View rf = Ui.iconBtn(c, Ic.REFRESH, 0xFFFFFFFF, Ui.INK, 44);
        head.addView(rf, new FrameLayout.LayoutParams(Ui.dp(44), Ui.dp(44), Gravity.CENTER_VERTICAL | Gravity.END));
        rf.setOnClickListener(v -> {
            Ui.spin(((View) v.getTag()));
            s.reload(null);
        });
        body.addView(head, Ui.lp(Ui.M, Ui.dp(48), 0, 0, 0, 18));
        Ui.enter(head, 0);

        // hero
        FrameLayout hero = new FrameLayout(c);
        hero.setBackground(Ui.grad(0xFFC9BBFF, 0xFFA48CFF, 28));
        LinearLayout ht = Ui.col(c);
        ht.setPadding(Ui.dp(20), Ui.dp(20), Ui.dp(20), Ui.dp(18));
        TextView t1 = Ui.tv(c, "Ship updates\nthrough the air", 21, Ui.INK, Ui.MED);
        Ui.lines(t1, 1.1f);
        ht.addView(t1);
        stat = Ui.tv(c, "0 apps · 0 devices online", 10.5f, 0xCC15141C, Ui.REG);
        ht.addView(stat, Ui.lp(Ui.W, Ui.W, 0, 8, 0, 0));
        hero.addView(ht, new FrameLayout.LayoutParams(Ui.dp(190), Ui.M));
        Deco.Shapes sh = new Deco.Shapes(c);
        hero.addView(sh, new FrameLayout.LayoutParams(Ui.dp(150), Ui.dp(150), Gravity.END | Gravity.CENTER_VERTICAL));
        body.addView(hero, Ui.lp(Ui.M, Ui.dp(150), 0, 0, 0, 18));
        Ui.enter(hero, 1);

        // week strip
        LinearLayout week = Ui.row(c);
        List<Long> sends = St.sends();
        Calendar cal = Calendar.getInstance();
        long now = System.currentTimeMillis();
        for (int i = 6; i >= 0; i--) {
            cal.setTimeInMillis(now - i * 86400000L);
            boolean today = i == 0;
            boolean dot = false;
            for (long t : sends) if (Ui.sameDay(t, cal.getTimeInMillis())) dot = true;
            LinearLayout chip = Ui.col(c);
            chip.setGravity(Gravity.CENTER_HORIZONTAL);
            chip.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
            chip.setBackground(today ? Ui.rr(Ui.INK, 20) : Ui.rr(0x99FFFFFF, 20, 0xFFFFFFFF, 1));
            View d = new View(c);
            d.setBackground(Ui.oval(dot ? (today ? 0xFFFFFFFF : Ui.PURPLE_D) : 0x00000000));
            chip.addView(d, Ui.lp(Ui.dp(4), Ui.dp(4), 0, 0, 0, 5));
            chip.addView(Ui.tv(c, new SimpleDateFormat("EEE", Locale.getDefault()).format(cal.getTime()), 9.5f,
                    today ? 0xB3FFFFFF : Ui.MUTED, Ui.REG));
            chip.addView(Ui.tv(c, String.valueOf(cal.get(Calendar.DAY_OF_MONTH)), 12.5f, today ? 0xFFFFFFFF : Ui.INK, Ui.MED),
                    Ui.lp(Ui.W, Ui.W, 0, 4, 0, 0));
            week.addView(chip, Ui.lpw(1f, Ui.W, 3, 0, 3, 0));
            Ui.pop(chip, 200 + (6 - i) * 45L);
        }
        body.addView(week, Ui.lp(Ui.M, Ui.W, -3, 0, -3, 20));

        // section title
        LinearLayout st = Ui.row(c);
        st.addView(Ui.tv(c, "Your apps", 16, Ui.INK, Ui.MED), Ui.lpw(1f, Ui.W, 0, 0, 0, 0));
        count = Ui.tv(c, "0", 11, Ui.MUTED, Ui.MED);
        st.addView(count);
        body.addView(st, Ui.lp(Ui.M, Ui.W, 2, 0, 2, 12));
        Ui.enter(st, 3);

        grid = Ui.row(c);
        grid.setGravity(Gravity.TOP);
        left = Ui.col(c);
        right = Ui.col(c);
        grid.addView(left, Ui.lpw(1f, Ui.W, 0, 0, 6, 0));
        grid.addView(right, Ui.lpw(1f, Ui.W, 6, 0, 0, 0));
        body.addView(grid, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 0));
        return sv;
    }

    @Override public void data() {
        if (grid == null) return;
        int apps = St.apps.length();
        int on = 0;
        StringBuilder sg = new StringBuilder();
        Iterator<String> it = St.apps.keys();
        while (it.hasNext()) {
            String id = it.next();
            JSONObject a = St.apps.optJSONObject(id);
            if (a == null) continue;
            int o = onlineOf(a.optString("key"));
            on += o;
            sg.append(id).append(a.optString("name")).append(a.optLong("lastSent")).append(o).append(';');
        }
        stat.setText(apps + (apps == 1 ? " app" : " apps") + " · " + on + (on == 1 ? " device" : " devices") + " online");
        count.setText(String.valueOf(apps));
        if (sg.toString().equals(sig)) return;
        sig = sg.toString();
        left.removeAllViews();
        right.removeAllViews();
        if (apps == 0) {
            LinearLayout empty = Ui.col(c);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setBackground(Ui.rr(0x88FFFFFF, 26, 0xFFFFFFFF, 1));
            empty.setPadding(Ui.dp(20), Ui.dp(28), Ui.dp(20), Ui.dp(28));
            Ic ic = new Ic(c, Ic.PLUS, Ui.PURPLE_D);
            empty.addView(ic, Ui.lp(Ui.dp(34), Ui.dp(34), 0, 0, 0, 12));
            empty.addView(Ui.tv(c, "No apps yet", 14, Ui.INK, Ui.MED));
            TextView h = Ui.tv(c, "Tap the orange + button below to add your first app and get its connect key.", 11, Ui.MUTED, Ui.REG);
            h.setGravity(Gravity.CENTER);
            Ui.lines(h, 1.3f);
            empty.addView(h, Ui.lp(Ui.W, Ui.W, 0, 6, 0, 0));
            left.removeAllViews();
            grid.removeAllViews();
            grid.addView(empty, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 0));
            if (!animated) Ui.enter(empty, 4);
            animated = true;
            return;
        }
        if (grid.getChildCount() != 2) {
            grid.removeAllViews();
            grid.addView(left, Ui.lpw(1f, Ui.W, 0, 0, 6, 0));
            grid.addView(right, Ui.lpw(1f, Ui.W, 6, 0, 0, 0));
        }
        int i = 0;
        it = St.apps.keys();
        while (it.hasNext()) {
            final String id = it.next();
            JSONObject a = St.apps.optJSONObject(id);
            if (a == null) continue;
            View card = card(id, a, i);
            (i % 2 == 0 ? left : right).addView(card, Ui.lp(Ui.M, Ui.W, 0, 0, 0, 12));
            if (!animated) Ui.enter(card, 4 + i);
            i++;
        }
        animated = true;
    }

    private View card(final String id, JSONObject a, int i) {
        int col = Ui.PALETTE[i % Ui.PALETTE.length];
        LinearLayout k = Ui.col(c);
        k.setBackground(Ui.rr(col, 26));
        k.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(14));
        k.setMinimumHeight(Ui.dp(i % 2 == 0 ? 156 : 132));
        int on = onlineOf(a.optString("key"));
        k.addView(Ui.tag(c, on > 0 ? on + " online" : "Idle", 0x66FFFFFF, Ui.INK));
        TextView n = Ui.tv(c, a.optString("name", "App"), 16, Ui.INK, Ui.MED);
        n.setMaxLines(2);
        k.addView(n, Ui.lp(Ui.W, Ui.W, 0, 14, 0, 0));
        long ls = a.optLong("lastSent", 0);
        TextView sub = Ui.tv(c, ls > 0 ? "Last sent " + Ui.ago(ls) : "Never sent", 10.5f, 0xB315141C, Ui.REG);
        k.addView(sub, Ui.lp(Ui.W, Ui.W, 0, 6, 0, 0));
        View sp = new View(c);
        k.addView(sp, Ui.lp(Ui.M, 0, 0, 0, 0, 0));
        ((LinearLayout.LayoutParams) sp.getLayoutParams()).weight = 1f;
        LinearLayout b = Ui.row(c);
        FrameLayout kc = new FrameLayout(c);
        kc.setBackground(Ui.oval(0x88FFFFFF));
        kc.addView(new Ic(c, Ic.KEY, Ui.INK), new FrameLayout.LayoutParams(Ui.dp(14), Ui.dp(14), Gravity.CENTER));
        b.addView(kc, Ui.lp(Ui.dp(28), Ui.dp(28), 0, 0, 8, 0));
        String key = a.optString("key");
        b.addView(Ui.tv(c, "••••" + (key.length() > 4 ? key.substring(key.length() - 4) : key), 10.5f, Ui.INK, Ui.MONO));
        k.addView(b, Ui.lp(Ui.W, Ui.W, 0, 18, 0, 0));
        Ui.press(k);
        k.setOnClickListener(v -> s.openDetail(id));
        return k;
    }
}
