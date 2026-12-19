package com.zephyra.console;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewPropertyAnimator;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.util.TypedValue;

import java.util.Calendar;

/** Small UI toolkit: colours, fonts, shapes, animations. Everything is built from Java. */
final class Ui {
    static float D = 3f;
    static final int M = ViewGroup.LayoutParams.MATCH_PARENT;
    static final int W = ViewGroup.LayoutParams.WRAP_CONTENT;

    static final int BG = 0xFFEBE7FF;
    static final int INK = 0xFF15141C;
    static final int MUTED = 0xFF7C7893;
    static final int SOFT = 0xFFF3F0FF;
    static final int LINE = 0xFFE3DDFF;
    static final int PURPLE = 0xFFB9A8FF;
    static final int PURPLE_D = 0xFF8C74F6;
    static final int ORANGE = 0xFFFFB85C;
    static final int BLUE = 0xFFA9CBFF;
    static final int PINK = 0xFFF7AEF2;
    static final int MINT = 0xFFA6EBD0;
    static final int GREEN = 0xFF2CC38A;
    static final int RED = 0xFFF0506E;
    static final int[] PALETTE = {ORANGE, BLUE, PINK, MINT, PURPLE};

    static Typeface MED, REG, LIGHT, MONO;

    static void init(Context c) {
        D = c.getResources().getDisplayMetrics().density;
        MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        REG = Typeface.create("sans-serif", Typeface.NORMAL);
        LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);
        MONO = Typeface.MONOSPACE;
    }

    static int dp(float v) { return Math.round(v * D); }

    // ---------- shapes ----------
    static GradientDrawable rr(int color, float rDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(rDp));
        return g;
    }

    static GradientDrawable rr(int color, float rDp, int stroke, float strokeDp) {
        GradientDrawable g = rr(color, rDp);
        g.setStroke(Math.max(1, dp(strokeDp)), stroke);
        return g;
    }

    static GradientDrawable grad(int c1, int c2, float rDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        g.setCornerRadius(dp(rDp));
        return g;
    }

    static GradientDrawable oval(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    // ---------- views ----------
    static TextView tv(Context c, CharSequence s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setIncludeFontPadding(false);
        return t;
    }

    static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    /** width/height in px (use M, W or dp()), margins in dp. */
    static LinearLayout.LayoutParams lp(int w, int h, float l, float t, float r, float b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    static LinearLayout.LayoutParams lpw(float weight, int h, float l, float t, float r, float b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, h, weight);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    static void lines(TextView t, float mult) { t.setLineSpacing(0f, mult); }

    static LinearLayout card(Context c) {
        LinearLayout l = col(c);
        l.setBackground(rr(0xFFFFFFFF, 24));
        l.setPadding(dp(16), dp(16), dp(16), dp(16));
        return l;
    }

    static TextView btn(Context c, String s, int bg, int fg) {
        TextView t = tv(c, s, 13, fg, MED);
        t.setGravity(Gravity.CENTER);
        t.setBackground(rr(bg, 24));
        t.setPadding(dp(20), 0, dp(20), 0);
        press(t);
        return t;
    }

    static TextView gbtn(Context c, String s, int c1, int c2, int fg) {
        TextView t = tv(c, s, 13, fg, MED);
        t.setGravity(Gravity.CENTER);
        t.setBackground(grad(c1, c2, 25));
        t.setPadding(dp(20), 0, dp(20), 0);
        press(t);
        return t;
    }

    static TextView tag(Context c, String s, int bg, int fg) {
        TextView t = tv(c, s, 9.5f, fg, MED);
        t.setBackground(rr(bg, 10));
        t.setPadding(dp(9), dp(4), dp(9), dp(4));
        return t;
    }

    static EditText input(Context c, String hint, int inputType) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(0xFFA9A6BD);
        e.setTextColor(INK);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        e.setTypeface(REG);
        e.setInputType(inputType);
        e.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        e.setBackground(rr(SOFT, 16, LINE, 1));
        e.setPadding(dp(16), 0, dp(16), 0);
        e.setGravity(Gravity.CENTER_VERTICAL);
        return e;
    }

    static View iconBtn(Context c, int type, int bg, int fg, int sizeDp) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(oval(bg));
        Ic ic = new Ic(c, type, fg);
        int s = dp(sizeDp * 0.5f);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(s, s, Gravity.CENTER);
        f.addView(ic, p);
        f.setTag(ic);
        press(f);
        return f;
    }

    // ---------- animation ----------
    static ViewPropertyAnimator an(View v) {
        return v.animate().setStartDelay(0).setListener(null);
    }

    static void press(View v) {
        v.setOnTouchListener((x, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                an(x).scaleX(.95f).scaleY(.95f).setDuration(90).setInterpolator(new DecelerateInterpolator()).start();
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                an(x).scaleX(1f).scaleY(1f).setDuration(280).setInterpolator(new OvershootInterpolator(2.4f)).start();
            }
            return false;
        });
    }

    static void enter(View v, int i) {
        v.setAlpha(0f);
        v.setTranslationY(dp(24));
        v.animate().setListener(null).alpha(1f).translationY(0f).setStartDelay(Math.min(i, 14) * 55L)
                .setDuration(480).setInterpolator(new DecelerateInterpolator(1.8f)).start();
    }

    static void pop(View v, long delay) {
        v.setScaleX(.6f);
        v.setScaleY(.6f);
        v.setAlpha(0f);
        v.animate().setListener(null).scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(delay).setDuration(520)
                .setInterpolator(new OvershootInterpolator(1.8f)).start();
    }

    static void shake(View v) {
        ObjectAnimator o = ObjectAnimator.ofFloat(v, View.TRANSLATION_X, 0, -dp(9), dp(9), -dp(6), dp(6), -dp(3), 0);
        o.setDuration(380);
        o.start();
    }

    static void bob(final View v, float ampDp, long dur) {
        final ObjectAnimator o = ObjectAnimator.ofFloat(v, View.TRANSLATION_Y, 0, -dp(ampDp));
        o.setDuration(dur);
        o.setRepeatMode(ValueAnimator.REVERSE);
        o.setRepeatCount(ValueAnimator.INFINITE);
        o.setInterpolator(new AccelerateDecelerateInterpolator());
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View x) { if (!o.isStarted()) o.start(); }
            @Override public void onViewDetachedFromWindow(View x) { o.cancel(); }
        });
        if (v.isAttachedToWindow()) o.start();
    }

    /** Expanding ring that fades out, repeated (used behind the FAB). */
    static void pulse(final View v) {
        final ValueAnimator o = ValueAnimator.ofFloat(0f, 1f);
        o.setDuration(1900);
        o.setRepeatCount(ValueAnimator.INFINITE);
        o.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            v.setScaleX(1f + f * .55f);
            v.setScaleY(1f + f * .55f);
            v.setAlpha((1f - f) * .55f);
        });
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View x) { if (!o.isStarted()) o.start(); }
            @Override public void onViewDetachedFromWindow(View x) { o.cancel(); }
        });
        if (v.isAttachedToWindow()) o.start();
    }

    static void spin(View v) {
        ObjectAnimator o = ObjectAnimator.ofFloat(v, View.ROTATION, 0f, 360f);
        o.setDuration(650);
        o.setInterpolator(new DecelerateInterpolator());
        o.start();
    }

    // ---------- helpers ----------
    static void copy(Activity a, String label, String text) {
        ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(label, text));
        toast(a, label + " copied");
    }

    static String paste(Context c) {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
            CharSequence s = cm.getPrimaryClip().getItemAt(0).coerceToText(c);
            return s == null ? "" : s.toString().trim();
        }
        return "";
    }

    static void toast(Activity a, String msg) {
        final ViewGroup root = a.findViewById(android.R.id.content);
        if (root == null) return;
        final TextView t = tv(a, msg, 12, 0xFFFFFFFF, MED);
        t.setBackground(rr(INK, 20));
        t.setPadding(dp(18), dp(11), dp(18), dp(11));
        t.setElevation(dp(14));
        t.setMaxWidth(dp(300));
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(W, W, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        p.bottomMargin = dp(104);
        root.addView(t, p);
        t.setAlpha(0f);
        t.setTranslationY(dp(24));
        t.animate().alpha(1f).translationY(0f).setDuration(320).setInterpolator(new OvershootInterpolator(1.4f)).start();
        t.postDelayed(() -> t.animate().alpha(0f).translationY(dp(16)).setDuration(260)
                .withEndAction(() -> root.removeView(t)).start(), 2300);
    }

    static String ago(long t) {
        long d = Math.abs(System.currentTimeMillis() - t) / 1000;
        if (d < 45) return "just now";
        if (d < 3600) return (d / 60 + 1) + "m ago";
        if (d < 86400) return (d / 3600) + "h ago";
        return (d / 86400) + "d ago";
    }

    static boolean sameDay(long a, long b) {
        Calendar x = Calendar.getInstance(), y = Calendar.getInstance();
        x.setTimeInMillis(a);
        y.setTimeInMillis(b);
        return x.get(Calendar.YEAR) == y.get(Calendar.YEAR) && x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR);
    }

    // ---------- custom controls ----------
    /** Rounded progress bar. p in 0..1, or negative for an indeterminate sweep. */
    static class Bar extends View {
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        float p = 0f;
        float sweep = 0f;
        ValueAnimator va;
        int track = 0xFFE9E4FF, fill = PURPLE_D;

        Bar(Context c) {
            super(c);
        }

        void setP(float v) {
            p = v;
            if (v < 0 && va == null) {
                va = ValueAnimator.ofFloat(0f, 1f);
                va.setDuration(1100);
                va.setRepeatCount(ValueAnimator.INFINITE);
                va.addUpdateListener(a -> { sweep = (float) a.getAnimatedValue(); invalidate(); });
                va.start();
            } else if (v >= 0 && va != null) {
                va.cancel();
                va = null;
            }
            invalidate();
        }

        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            if (va != null) { va.cancel(); va = null; }
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), rad = h / 2f;
            pt.setColor(track);
            r.set(0, 0, w, h);
            c.drawRoundRect(r, rad, rad, pt);
            pt.setColor(fill);
            if (p >= 0) {
                r.set(0, 0, Math.max(h, w * Math.min(1f, p)), h);
            } else {
                float seg = w * .35f;
                float x = -seg + (w + seg) * sweep;
                r.set(Math.max(0, x), 0, Math.min(w, x + seg), h);
            }
            c.drawRoundRect(r, rad, rad, pt);
        }
    }

    /** Animated on/off switch. */
    static class Sw extends View {
        interface Cb { void on(boolean v); }
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        boolean on;
        float t;
        Cb cb;

        Sw(Context c, boolean v) {
            super(c);
            on = v;
            t = v ? 1f : 0f;
            setOnClickListener(x -> set(!on, true));
            press(this);
        }

        void set(boolean v, boolean fire) {
            on = v;
            ValueAnimator a = ValueAnimator.ofFloat(t, v ? 1f : 0f);
            a.setDuration(240);
            a.setInterpolator(new OvershootInterpolator(1.2f));
            a.addUpdateListener(x -> { t = (float) x.getAnimatedValue(); invalidate(); });
            a.start();
            if (fire && cb != null) cb.on(v);
        }

        @Override protected void onMeasure(int w, int h) {
            setMeasuredDimension(dp(44), dp(26));
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            float k = Math.max(0f, Math.min(1f, t));
            int a = 0xFFD9D4EE, b = PURPLE_D;
            int col = 0xFF000000;
            int rr = (int) (((a >> 16) & 255) * (1 - k) + ((b >> 16) & 255) * k);
            int gg = (int) (((a >> 8) & 255) * (1 - k) + ((b >> 8) & 255) * k);
            int bb = (int) ((a & 255) * (1 - k) + (b & 255) * k);
            col = 0xFF000000 | (rr << 16) | (gg << 8) | bb;
            pt.setColor(col);
            r.set(0, 0, w, h);
            c.drawRoundRect(r, h / 2, h / 2, pt);
            pt.setColor(0xFFFFFFFF);
            float pad = dp(3), rad = h / 2 - pad;
            float cx = pad + rad + (w - 2 * pad - 2 * rad) * t;
            c.drawCircle(cx, h / 2, rad, pt);
        }
    }
}
