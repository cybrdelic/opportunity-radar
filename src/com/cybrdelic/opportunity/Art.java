package com.cybrdelic.opportunity;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import java.util.Locale;

/** Graphics primitives: score rings, source avatars, deterministic colors. */
public final class Art {

    /** Curated palette — hand-tuned, all readable on dark, none muddy. */
    private static final int[] PALETTE = {
        0xFF6EA8FE, // blue
        0xFF5FD0FF, // cyan
        0xFF63E6BE, // teal
        0xFFC8F25A, // lime
        0xFFFFD43B, // amber
        0xFFFF9D5C, // orange
        0xFFFF6FA0, // pink
        0xFFC58BFF, // violet
        0xFF8CE99A, // mint
        0xFFFFA8A8  // coral
    };

    /** Stable curated color for a source name. */
    public static int sourceColor(String key) {
        if (key == null) key = "";
        int h = 0;
        for (int i = 0; i < key.length(); i++) h = key.charAt(i) + ((h << 5) - h);
        return PALETTE[Math.abs(h) % PALETTE.length];
    }

    public static int hsv(float h, float s, float v) {
        float c = v * s;
        float x = c * (1 - Math.abs((h / 60f) % 2 - 1));
        float m = v - c;
        float r = 0, g = 0, b = 0;
        if (h < 60) { r = c; g = x; }
        else if (h < 120) { r = x; g = c; }
        else if (h < 180) { g = c; b = x; }
        else if (h < 240) { g = x; b = c; }
        else if (h < 300) { r = x; b = c; }
        else { r = c; b = x; }
        return 0xFF000000 | ((int) ((r + m) * 255) << 16)
            | ((int) ((g + m) * 255) << 8) | (int) ((b + m) * 255);
    }

    public static int darken(int color, float f) {
        int r = (int) (((color >> 16) & 0xFF) * f);
        int g = (int) (((color >> 8) & 0xFF) * f);
        int b = (int) ((color & 0xFF) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = Math.round(ar + (br - ar) * t);
        int g = Math.round(ag + (bg - ag) * t);
        int bl = Math.round(ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Circular progress ring: soft track + a sweep-gradient arc with a glow. */
    public static final class Ring extends Drawable {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF arcRect = new RectF();
        private final float progress;
        private final float strokeDp;
        private final float density;
        private final int color;

        public Ring(float progress, int color, int trackColor, float strokeDp, float density) {
            this.progress = Math.max(0f, Math.min(1f, progress));
            this.strokeDp = strokeDp;
            this.density = density;
            this.color = color;
            track.setStyle(Paint.Style.STROKE);
            track.setStrokeWidth(strokeDp * density);
            track.setColor(trackColor);
            track.setStrokeCap(Paint.Cap.ROUND);
            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeWidth(strokeDp * density);
            arc.setStrokeCap(Paint.Cap.ROUND);
            glow.setStyle(Paint.Style.STROKE);
            glow.setStrokeWidth(strokeDp * density * 2.1f);
            glow.setStrokeCap(Paint.Cap.ROUND);
            glow.setColor(alpha(color, 44));
        }

        @Override
        protected void onBoundsChange(Rect b) {
            super.onBoundsChange(b);
            float pad = strokeDp * density / 2f + density * 2f;
            arcRect.set(b.left + pad, b.top + pad, b.right - pad, b.bottom - pad);
            if (arcRect.width() > 0 && arcRect.height() > 0) {
                arc.setShader(new android.graphics.SweepGradient(arcRect.centerX(), arcRect.centerY(),
                    new int[]{darken(color, 0.7f), color, color},
                    new float[]{0f, 0.7f, 1f}));
            }
        }

        public void draw(Canvas c) {
            if (arcRect.width() <= 0 || arcRect.height() <= 0) return;
            c.drawArc(arcRect, 0, 360, false, track);
            float sweep = 360 * progress;
            c.save();
            c.rotate(-90, arcRect.centerX(), arcRect.centerY());
            c.drawArc(arcRect, 0, sweep, false, glow);
            c.drawArc(arcRect, 0, sweep, false, arc);
            c.restore();
        }

        public void setAlpha(int a) { arc.setAlpha(a); track.setAlpha(a); }
        public void setColorFilter(ColorFilter cf) { arc.setColorFilter(cf); }
        public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Circular gradient avatar with a monogram. */
    public static final class Avatar extends Drawable {
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String letter;
        private final int c1, c2;
        private final float density;

        public Avatar(String label, float density) {
            this.density = density;
            String s = label == null ? "?" : label.trim();
            this.letter = s.isEmpty() ? "?" : s.substring(0, 1).toUpperCase(Locale.US);
            int base = sourceColor(label);
            this.c1 = base;
            this.c2 = darken(base, 0.55f);
            ring.setStyle(Paint.Style.STROKE);
            ring.setColor(alpha(0xFFFFFFFF, 40));
            ring.setStrokeWidth(density);
            txt.setColor(0xFF0B0D10);
            txt.setTextAlign(Paint.Align.CENTER);
            txt.setFakeBoldText(true);
        }

        @Override
        protected void onBoundsChange(Rect b) {
            super.onBoundsChange(b);
            if (b.width() > 0 && b.height() > 0) {
                bg.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom,
                    c1, c2, Shader.TileMode.CLAMP));
            }
        }

        public void draw(Canvas c) {
            Rect b = getBounds();
            float cx = b.exactCenterX(), cy = b.exactCenterY();
            float rad = Math.min(b.width(), b.height()) / 2f - density;
            c.drawCircle(cx, cy, rad, bg);
            c.drawCircle(cx, cy, rad, ring);
            txt.setTextSize(rad * 1.05f);
            float ty = cy - (txt.descent() + txt.ascent()) / 2f;
            c.drawText(letter, cx, ty, txt);
        }

        public void setAlpha(int a) { bg.setAlpha(a); txt.setAlpha(a); }
        public void setColorFilter(ColorFilter cf) {}
        public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
