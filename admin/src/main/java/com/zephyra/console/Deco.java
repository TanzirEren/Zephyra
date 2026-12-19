package com.zephyra.console;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Decorative views: soft drifting background blobs and the 3D-looking hero shapes. */
final class Deco {
    private Deco() {}

    static void loop(final View v, final ValueAnimator va) {
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View x) { if (!va.isStarted()) va.start(); }
            @Override public void onViewDetachedFromWindow(View x) { va.cancel(); }
        });
        if (v.isAttachedToWindow()) va.start();
    }

    // ---------------------------------------------------------------- background blobs
    static class Blobs extends View {
        final int[] cols;
        final float[][] spec = {{0.85f, 0.10f, 0.55f}, {0.05f, 0.70f, 0.62f}, {0.75f, 0.95f, 0.45f}};
        final Paint[] ps;
        float ph;

        Blobs(Context c, int c1, int c2, int c3) {
            super(c);
            cols = new int[]{c1, c2, c3};
            ps = new Paint[3];
            for (int i = 0; i < 3; i++) ps[i] = new Paint(Paint.ANTI_ALIAS_FLAG);
            ValueAnimator va = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
            va.setDuration(16000);
            va.setInterpolator(new LinearInterpolator());
            va.setRepeatCount(ValueAnimator.INFINITE);
            va.addUpdateListener(a -> { ph = (float) a.getAnimatedValue(); invalidate(); });
            loop(this, va);
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            for (int i = 0; i < 3; i++) {
                float r = Math.max(w, h) * spec[i][2];
                ps[i].setShader(new RadialGradient(0, 0, r, cols[i], cols[i] & 0x00FFFFFF, Shader.TileMode.CLAMP));
            }
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            for (int i = 0; i < 3; i++) {
                float r = Math.max(w, h) * spec[i][2];
                float x = w * spec[i][0] + (float) Math.sin(ph + i * 2.1f) * w * 0.08f;
                float y = h * spec[i][1] + (float) Math.cos(ph * 1.3f + i) * h * 0.05f;
                c.save();
                c.translate(x, y);
                c.drawCircle(0, 0, r, ps[i]);
                c.restore();
            }
        }
    }

    // ---------------------------------------------------------------- hero shapes
    static class Shapes extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        float ph;

        Shapes(Context c) {
            super(c);
            ValueAnimator va = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
            va.setDuration(5200);
            va.setInterpolator(new LinearInterpolator());
            va.setRepeatCount(ValueAnimator.INFINITE);
            va.addUpdateListener(a -> { ph = (float) a.getAnimatedValue(); invalidate(); });
            loop(this, va);
        }

        private void donut(Canvas c, float cx, float cy, float w, float h, int top, int mid, int dark) {
            float eh = h * 0.30f;
            // body
            p.setShader(new LinearGradient(cx - w / 2, 0, cx + w / 2, 0, new int[]{dark, mid, dark}, null, Shader.TileMode.CLAMP));
            r.set(cx - w / 2, cy - h / 2 + eh / 2, cx + w / 2, cy + h / 2 - eh / 2);
            c.drawRoundRect(r, w * 0.12f, w * 0.12f, p);
            r.set(cx - w / 2, cy + h / 2 - eh, cx + w / 2, cy + h / 2);
            c.drawOval(r, p);
            // top face
            p.setShader(null);
            p.setColor(top);
            r.set(cx - w / 2, cy - h / 2, cx + w / 2, cy - h / 2 + eh);
            c.drawOval(r, p);
            // hole
            p.setColor(dark);
            r.set(cx - w * 0.22f, cy - h / 2 + eh * 0.24f, cx + w * 0.22f, cy - h / 2 + eh * 0.76f);
            c.drawOval(r, p);
        }

        private void ring(Canvas c, float cx, float cy, float rad, float th, int c1, int c2) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(th);
            p.setShader(new LinearGradient(cx - rad, cy - rad, cx + rad, cy + rad, c1, c2, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, rad, p);
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h);
            p.setStyle(Paint.Style.FILL);
            float b1 = (float) Math.sin(ph) * s * 0.025f;
            float b2 = (float) Math.sin(ph + 1.9f) * s * 0.025f;
            float b3 = (float) Math.sin(ph + 3.7f) * s * 0.03f;
            donut(c, w * 0.34f, h * 0.50f + b1, s * 0.42f, s * 0.46f, 0xFF8E8A92, 0xFF6C6870, 0xFF38353C);
            donut(c, w * 0.66f, h * 0.68f + b2, s * 0.44f, s * 0.48f, 0xFFD9CFD1, 0xFFB5AAAC, 0xFF7F7476);
            ring(c, w * 0.62f, h * 0.20f + b3, s * 0.19f, s * 0.085f, 0xFFFFD27D, 0xFFFF8F1F);
            ring(c, w * 0.10f, h * 0.84f - b3, s * 0.10f, s * 0.040f, 0xFFFFEA7A, 0xFFFFB800);
        }
    }
}
