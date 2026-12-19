package com.zephyra.console;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Thin line icons drawn with Canvas (24x24 grid). No image files needed. */
final class Ic extends View {
    static final int HOME = 0, APPS = 1, PHONE = 2, BOOK = 3, GEAR = 4, PLUS = 5, BACK = 6, COPY = 7, SEND = 8,
            REFRESH = 9, CHECK = 10, TRASH = 11, LINK = 12, KEY = 13, DB = 14, CLOSE = 15, LOGOUT = 16, PASTE = 17, USER = 18;

    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF r = new RectF();
    int type;
    int color;
    float sw = 1.7f;

    Ic(Context c, int type, int color) {
        super(c);
        this.type = type;
        this.color = color;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    void setColor(int c) {
        color = c;
        invalidate();
    }

    void setType(int t) {
        type = t;
        invalidate();
    }

    private void rect(Canvas c, float l, float t, float rr, float b, float rad) {
        r.set(l, t, rr, b);
        c.drawRoundRect(r, rad, rad, p);
    }

    private void line(Canvas c, float a, float b, float x, float y) {
        c.drawLine(a, b, x, y, p);
    }

    @Override protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight()) / 24f;
        c.save();
        c.scale(s, s);
        p.setColor(color);
        p.setStrokeWidth(sw);
        Path q = new Path();
        switch (type) {
            case HOME:
                q.moveTo(3.5f, 11f); q.lineTo(12f, 3.8f); q.lineTo(20.5f, 11f);
                q.moveTo(5.6f, 9.6f); q.lineTo(5.6f, 20f); q.lineTo(18.4f, 20f); q.lineTo(18.4f, 9.6f);
                q.moveTo(10f, 20f); q.lineTo(10f, 14.5f); q.lineTo(14f, 14.5f); q.lineTo(14f, 20f);
                c.drawPath(q, p);
                break;
            case APPS:
                rect(c, 4f, 4f, 10.5f, 10.5f, 2.2f); rect(c, 13.5f, 4f, 20f, 10.5f, 2.2f);
                rect(c, 4f, 13.5f, 10.5f, 20f, 2.2f); rect(c, 13.5f, 13.5f, 20f, 20f, 2.2f);
                break;
            case PHONE:
                rect(c, 7f, 2.8f, 17f, 21.2f, 2.6f);
                line(c, 10.5f, 18.4f, 13.5f, 18.4f);
                break;
            case BOOK:
                rect(c, 5f, 3.5f, 19f, 20.5f, 2.2f);
                line(c, 9f, 8.5f, 15f, 8.5f); line(c, 9f, 12f, 15f, 12f); line(c, 9f, 15.5f, 12.5f, 15.5f);
                break;
            case GEAR:
                c.drawCircle(12f, 12f, 3f, p);
                c.drawCircle(12f, 12f, 6.4f, p);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    float cs = (float) Math.cos(a), sn = (float) Math.sin(a);
                    line(c, 12f + cs * 6.4f, 12f + sn * 6.4f, 12f + cs * 9.2f, 12f + sn * 9.2f);
                }
                break;
            case PLUS:
                p.setStrokeWidth(2.3f);
                line(c, 12f, 5f, 12f, 19f); line(c, 5f, 12f, 19f, 12f);
                break;
            case BACK:
                q.moveTo(14.5f, 5f); q.lineTo(7.5f, 12f); q.lineTo(14.5f, 19f);
                c.drawPath(q, p);
                break;
            case COPY:
                rect(c, 8.5f, 8.5f, 19.5f, 19.5f, 2.4f);
                q.moveTo(15.5f, 8.5f); q.lineTo(15.5f, 6.9f); q.quadTo(15.5f, 4.5f, 13.1f, 4.5f);
                q.lineTo(6.9f, 4.5f); q.quadTo(4.5f, 4.5f, 4.5f, 6.9f); q.lineTo(4.5f, 13.1f);
                q.quadTo(4.5f, 15.5f, 6.9f, 15.5f); q.lineTo(8.5f, 15.5f);
                c.drawPath(q, p);
                break;
            case SEND:
                q.moveTo(3.5f, 9.5f); q.lineTo(21f, 3.5f); q.lineTo(14.5f, 20.5f); q.lineTo(10.5f, 13.5f); q.close();
                q.moveTo(10.5f, 13.5f); q.lineTo(21f, 3.5f);
                c.drawPath(q, p);
                break;
            case REFRESH:
                r.set(4.5f, 4.5f, 19.5f, 19.5f);
                c.drawArc(r, -50f, 280f, false, p);
                // arrow head at the end of the arc (angle 230deg)
                float tx = 12f + 7.5f * (float) Math.cos(Math.toRadians(230)), ty = 12f + 7.5f * (float) Math.sin(Math.toRadians(230));
                line(c, tx, ty, tx + 3.4f, ty - 0.2f);
                line(c, tx, ty, tx + 0.4f, ty + 3.4f);
                break;
            case CHECK:
                p.setStrokeWidth(2.2f);
                q.moveTo(5f, 12.5f); q.lineTo(10f, 17.5f); q.lineTo(19f, 7f);
                c.drawPath(q, p);
                break;
            case TRASH:
                line(c, 4.5f, 7f, 19.5f, 7f);
                q.moveTo(9.5f, 7f); q.lineTo(9.5f, 4.5f); q.lineTo(14.5f, 4.5f); q.lineTo(14.5f, 7f);
                q.moveTo(6.5f, 7f); q.lineTo(7.4f, 19.3f); q.quadTo(7.5f, 20.5f, 8.7f, 20.5f);
                q.lineTo(15.3f, 20.5f); q.quadTo(16.5f, 20.5f, 16.6f, 19.3f); q.lineTo(17.5f, 7f);
                c.drawPath(q, p);
                line(c, 10f, 10.5f, 10f, 17f); line(c, 14f, 10.5f, 14f, 17f);
                break;
            case LINK:
                c.save();
                c.rotate(-45f, 12f, 12f);
                rect(c, 2.6f, 8.8f, 13.4f, 15.2f, 3.2f);
                rect(c, 10.6f, 8.8f, 21.4f, 15.2f, 3.2f);
                c.restore();
                break;
            case KEY:
                c.drawCircle(8f, 15.5f, 4.2f, p);
                line(c, 11f, 12.5f, 20.5f, 3.5f);
                line(c, 16.8f, 7.2f, 19.2f, 9.6f);
                line(c, 14.4f, 9.6f, 16.4f, 11.6f);
                break;
            case DB:
                r.set(5f, 3.5f, 19f, 8.5f);
                c.drawOval(r, p);
                line(c, 5f, 6f, 5f, 18f); line(c, 19f, 6f, 19f, 18f);
                r.set(5f, 9.5f, 19f, 14.5f);
                c.drawArc(r, 0f, 180f, false, p);
                r.set(5f, 15.5f, 19f, 20.5f);
                c.drawArc(r, 0f, 180f, false, p);
                break;
            case CLOSE:
                line(c, 6f, 6f, 18f, 18f); line(c, 18f, 6f, 6f, 18f);
                break;
            case LOGOUT:
                q.moveTo(10f, 4.5f); q.lineTo(6.6f, 4.5f); q.quadTo(4.5f, 4.5f, 4.5f, 6.6f); q.lineTo(4.5f, 17.4f);
                q.quadTo(4.5f, 19.5f, 6.6f, 19.5f); q.lineTo(10f, 19.5f);
                q.moveTo(9.5f, 12f); q.lineTo(20f, 12f);
                q.moveTo(16.5f, 8.5f); q.lineTo(20f, 12f); q.lineTo(16.5f, 15.5f);
                c.drawPath(q, p);
                break;
            case PASTE:
                rect(c, 5.5f, 5f, 18.5f, 20.5f, 2.2f);
                rect(c, 9f, 3f, 15f, 6.8f, 1.4f);
                line(c, 9f, 12f, 15f, 12f); line(c, 9f, 15.5f, 13f, 15.5f);
                break;
            case USER:
                c.drawCircle(12f, 8.2f, 3.6f, p);
                r.set(4.5f, 14f, 19.5f, 28f);
                c.drawArc(r, 180f, 180f, false, p);
                break;
            default:
                break;
        }
        c.restore();
    }
}
