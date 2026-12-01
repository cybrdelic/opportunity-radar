package com.cybrdelic.opportunity;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/** A rounded skeleton block with a sweeping highlight. Used for loading cards. */
public final class Shimmer extends View {
    private static final long PERIOD_MS = 1200L;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Matrix shaderMatrix = new Matrix();
    private final float radius;
    private final int base;
    private final int hi;
    private LinearGradient gradient;
    private float sweep;

    public Shimmer(Context ctx, int base, int hi, float radiusPx) {
        super(ctx);
        this.base = base;
        this.hi = hi;
        this.radius = radiusPx;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rect.set(0, 0, w, h);
        if (w <= 0 || h <= 0) {
            gradient = null;
            paint.setShader(null);
            return;
        }
        sweep = w * 1.5f;
        gradient = new LinearGradient(0, 0, sweep, 0,
            new int[]{base, hi, base}, new float[]{0.35f, 0.5f, 0.65f}, Shader.TileMode.CLAMP);
        paint.setShader(gradient);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0 || gradient == null) return;
        float phase = (SystemClock.uptimeMillis() % PERIOD_MS) / (float) PERIOD_MS;
        float x = -sweep + (w + sweep) * phase;
        shaderMatrix.setTranslate(x, 0f);
        gradient.setLocalMatrix(shaderMatrix);
        c.drawRoundRect(rect, radius, radius, paint);
        if (isAttachedToWindow() && getVisibility() == View.VISIBLE) {
            postInvalidateOnAnimation();
        }
    }
}
