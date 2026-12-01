package com.cybrdelic.opportunity;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

/**
 * Interactive, Quantitative 120Hz Hardware-Accelerated Insights Visualizations:
 *  1. CompCurveView — Touch-scrubbable cubic-bezier salary distribution curve with exact
 *     P25 / Median / P75 / P90 labels and live band readout (role count + top-% percentile).
 *  2. MarketDonutView — Segmented optical ring showing Remote vs Hybrid/Onsite + Remote pay delta.
 *  3. CompDumbbellView — Precision horizontal P25–Median–P75 range dumbbell for top-paying companies.
 */
final class InsightsChartViews {
    private static int sPrimary = 0xFF818CF8;
    private static int sSecondary = 0xFF60A5FA;

    static void setThemePalette(int primary, int secondary) {
        sPrimary = primary;
        sSecondary = secondary;
    }

    static final class CompCurveView extends View {
        private final int[] counts;
        private final String[] labels;
        private final String[] bandRanges;
        private final int totalCount;
        private final float p25Frac, medFrac, p75Frac, p90Frac;
        private final String p25Lbl, medLbl, p75Lbl;
        private final boolean lightMode;
        private final float d;
        private int scrubIdx = -1;

        private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint beaconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint lblPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tipBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path linePath = new Path();
        private final Path fillPath = new Path();
        private final RectF tipRect = new RectF();

        CompCurveView(Context ctx, int[] counts, String[] labels, String[] bandRanges, int totalCount,
                      float p25Frac, float medFrac, float p75Frac, float p90Frac,
                      String p25Lbl, String medLbl, String p75Lbl, boolean lightMode) {
            super(ctx);
            this.counts = counts;
            this.labels = labels;
            this.bandRanges = bandRanges;
            this.totalCount = Math.max(1, totalCount);
            this.p25Frac = clamp01(p25Frac);
            this.medFrac = clamp01(medFrac);
            this.p75Frac = clamp01(p75Frac);
            this.p90Frac = clamp01(p90Frac);
            this.p25Lbl = p25Lbl;
            this.medLbl = medLbl;
            this.p75Lbl = p75Lbl;
            this.lightMode = lightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;

            gridPaint.setColor(lightMode ? 0x160F172A : 0x1AFFFFFF);
            gridPaint.setStrokeWidth(Math.max(1f, d * 0.7f));

            linePaint.setStyle(Paint.Style.STROKE);
            linePaint.setStrokeWidth(d * 2.4f);
            linePaint.setStrokeCap(Paint.Cap.ROUND);
            linePaint.setStrokeJoin(Paint.Join.ROUND);

            beaconPaint.setColor(lightMode ? 0x9915803D : 0xAA4ADE80);
            beaconPaint.setStrokeWidth(d * 1.3f);

            pLinePaint.setColor(lightMode ? 0x330F172A : 0x36FFFFFF);
            pLinePaint.setStrokeWidth(d * 0.9f);

            lblPaint.setTextSize(d * 10.5f);
            lblPaint.setColor(lightMode ? 0xFF52525B : 0xFF94A3B8);
            lblPaint.setTextAlign(Paint.Align.CENTER);
            lblPaint.setFontFeatureSettings("tnum");

            tipBgPaint.setColor(lightMode ? 0xEE0F172A : 0xEE111827);
        }

        private static float clamp01(float v) { return Math.max(0.04f, Math.min(0.96f, v)); }

        private static float sampleSplineY(float[] xs, float[] ys, float targetX) {
            int n = xs.length;
            if (targetX <= xs[0]) return ys[0];
            if (targetX >= xs[n - 1]) return ys[n - 1];
            for (int i = 0; i < n - 1; i++) {
                if (targetX >= xs[i] && targetX <= xs[i + 1]) {
                    float x0 = xs[i], x1 = xs[i + 1], y0 = ys[i], y1 = ys[i + 1];
                    float cx = (x0 + x1) * 0.5f;
                    // Binary search t in [0,1] on cubic x(t) = (1-t)^3 x0 + 3(1-t)^2 t cx + 3(1-t) t^2 cx + t^3 x1
                    float lo = 0f, hi = 1f, t = 0.5f;
                    for (int iter = 0; iter < 10; iter++) {
                        t = (lo + hi) * 0.5f;
                        float mt = 1f - t;
                        float bx = mt * mt * mt * x0 + 3f * mt * mt * t * cx + 3f * mt * t * t * cx + t * t * t * x1;
                        if (bx < targetX) lo = t; else hi = t;
                    }
                    float mt = 1f - t;
                    return mt * mt * mt * y0 + 3f * mt * mt * t * y0 + 3f * mt * t * t * y1 + t * t * t * y1;
                }
            }
            return ys[n - 1];
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            int a = ev.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                float padL = d * 12f, padR = d * 12f;
                float chartW = Math.max(1f, getWidth() - padL - padR);
                float frac = Math.max(0f, Math.min(1f, (ev.getX() - padL) / chartW));
                int idx = Math.round(frac * (counts.length - 1));
                if (idx != scrubIdx) {
                    scrubIdx = idx;
                    performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                    invalidate();
                }
                return true;
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            }
            return super.onTouchEvent(ev);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0 || counts == null || counts.length < 2) return;

            float padL = d * 12f, padR = d * 12f, padT = d * 32f, padB = d * 24f;
            float chartW = w - padL - padR;
            float chartH = h - padT - padB;
            float baseY = padT + chartH;

            int maxC = 1;
            for (int v : counts) if (v > maxC) maxC = v;

            // Single crisp baseline (replaces heavy 4-line box grid)
            c.drawLine(padL, baseY, w - padR, baseY, gridPaint);

            int n = counts.length;
            float[] xs = new float[n];
            float[] ys = new float[n];
            for (int i = 0; i < n; i++) {
                xs[i] = padL + chartW * (i / (float) (n - 1));
                float norm = counts[i] / (float) maxC;
                ys[i] = baseY - norm * (chartH * 0.86f);
            }

            linePath.reset();
            fillPath.reset();
            linePath.moveTo(xs[0], ys[0]);
            fillPath.moveTo(xs[0], baseY);
            fillPath.lineTo(xs[0], ys[0]);
            for (int i = 0; i < n - 1; i++) {
                float cx = (xs[i] + xs[i + 1]) * 0.5f;
                linePath.cubicTo(cx, ys[i], cx, ys[i + 1], xs[i + 1], ys[i + 1]);
                fillPath.cubicTo(cx, ys[i], cx, ys[i + 1], xs[i + 1], ys[i + 1]);
            }
            fillPath.lineTo(xs[n - 1], baseY);
            fillPath.close();

            fillPaint.setShader(new LinearGradient(0, padT, 0, baseY,
                lightMode ? new int[]{0x284F46E5, 0x0C6366F1, 0x006366F1}
                          : new int[]{0x386366F1, 0x1238BDF8, 0x0009090B},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawPath(fillPath, fillPaint);

            // P25–P75 Core Interquartile Illuminated Band
            float x25 = padL + chartW * p25Frac;
            float x75 = padL + chartW * p75Frac;
            c.save();
            c.clipRect(x25, padT, x75, baseY);
            fillPaint.setShader(new LinearGradient(0, padT, 0, baseY,
                lightMode ? new int[]{Art.alpha(sPrimary, 0x44), Art.alpha(sPrimary, 0x16), 0x00000000}
                          : new int[]{Art.alpha(sPrimary, 0x56), Art.alpha(sSecondary, 0x1E), 0x0209090B},
                new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
            c.drawPath(fillPath, fillPaint);
            c.restore();

            linePaint.setShader(new LinearGradient(padL, 0, w - padR, 0,
                new int[]{sPrimary, sSecondary},
                null, Shader.TileMode.CLAMP));
            c.drawPath(linePath, linePaint);

            // P25 and P75 subtle vertical percentile hairlines
            c.drawLine(x25, padT + d * 4f, x25, baseY, pLinePaint);
            c.drawLine(x75, padT + d * 4f, x75, baseY, pLinePaint);

            if (scrubIdx >= 0 && scrubIdx < n) {
                // Interactive Touch Crosshair + Unboxed Clean Band Readout!
                float sx = xs[scrubIdx], sy = ys[scrubIdx];
                c.drawLine(sx, padT - d * 2f, sx, baseY, beaconPaint);
                dotPaint.setColor(lightMode ? 0x33059669 : 0x4434D399);
                c.drawCircle(sx, sy, d * 9f, dotPaint);
                dotPaint.setColor(lightMode ? 0xFF059669 : 0xFF34D399);
                c.drawCircle(sx, sy, d * 4.2f, dotPaint);

                int above = 0;
                for (int k = scrubIdx; k < n; k++) above += counts[k];
                int topPct = Math.max(1, Math.round(above * 100f / totalCount));
                String tip = bandRanges[scrubIdx] + " · " + counts[scrubIdx] + " roles (Top " + topPct + "%)";
                lblPaint.setTextSize(d * 11f);
                lblPaint.setTypeface(Typeface.DEFAULT_BOLD);
                lblPaint.setTextAlign(Paint.Align.CENTER);
                float tw = lblPaint.measureText(tip);
                float tx = Math.max(padL + tw * 0.5f, Math.min(w - padR - tw * 0.5f, sx));
                lblPaint.setColor(sSecondary);
                c.drawText(tip, tx, d * 15.5f, lblPaint);
            } else {
                // Default P25 / Median / P75 quantitative callouts — dot sits FLUSH ON the spline!
                float mx = padL + chartW * medFrac;
                float my = sampleSplineY(xs, ys, mx);
                c.drawLine(mx, padT - d * 2f, mx, baseY, beaconPaint);
                dotPaint.setColor(lightMode ? 0x33059669 : 0x4434D399);
                c.drawCircle(mx, my, d * 8f, dotPaint);
                dotPaint.setColor(lightMode ? 0xFF059669 : 0xFF34D399);
                c.drawCircle(mx, my, d * 3.8f, dotPaint);

                lblPaint.setTextSize(d * 10f);
                lblPaint.setTypeface(Typeface.DEFAULT_BOLD);
                lblPaint.setTextAlign(Paint.Align.CENTER);
                float minGap = d * 68f;
                float x25Draw = Math.max(padL + d * 28f, Math.min(x25, mx - minGap));
                float x75Draw = Math.min(w - padR - d * 28f, Math.max(x75, mx + minGap));
                lblPaint.setColor(lightMode ? 0xFF52525B : 0xFF94A3B8);
                c.drawText("P25 " + p25Lbl, x25Draw, padT - d * 5f, lblPaint);
                lblPaint.setColor(lightMode ? 0xFF059669 : 0xFF34D399);
                c.drawText("Med " + medLbl, mx, padT - d * 17f, lblPaint);
                lblPaint.setColor(lightMode ? 0xFF52525B : 0xFF94A3B8);
                c.drawText("P75 " + p75Lbl, x75Draw, padT - d * 5f, lblPaint);
            }

            // X-axis labels (LEFT/RIGHT aligned at endpoints so "$340k+" never clips!)
            lblPaint.setTextSize(d * 10f);
            lblPaint.setColor(lightMode ? 0xFF52525B : 0xFF94A3B8);
            lblPaint.setTypeface(Typeface.DEFAULT);
            for (int i = 0; i < n; i++) {
                if (i == 0 || i == n - 1 || i % 2 == 0) {
                    lblPaint.setTextAlign(i == 0 ? Paint.Align.LEFT : (i == n - 1 ? Paint.Align.RIGHT : Paint.Align.CENTER));
                    c.drawText(labels[i], xs[i], h - d * 5f, lblPaint);
                }
            }
            lblPaint.setTextAlign(Paint.Align.CENTER);
        }
    }

    static final class MarketDonutView extends View {
        private final float remoteFrac;
        private final String centerBig;
        private final String centerSub;
        private final boolean lightMode;
        private final float d;

        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bigPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();

        MarketDonutView(Context ctx, float remoteFrac, String centerBig, String centerSub, boolean lightMode) {
            super(ctx);
            this.remoteFrac = Math.max(0.03f, Math.min(0.97f, remoteFrac));
            this.centerBig = centerBig;
            this.centerSub = centerSub;
            this.lightMode = lightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;

            trackPaint.setStyle(Paint.Style.STROKE);
            trackPaint.setStrokeWidth(d * 6.5f);
            trackPaint.setColor(lightMode ? 0x140F172A : 0x1AFFFFFF);

            arcPaint.setStyle(Paint.Style.STROKE);
            arcPaint.setStrokeWidth(d * 6.5f);
            arcPaint.setStrokeCap(Paint.Cap.ROUND);

            bigPaint.setTextSize(d * 20f);
            bigPaint.setTypeface(Typeface.DEFAULT_BOLD);
            bigPaint.setColor(lightMode ? 0xFF09090B : 0xFFF8FAFC);
            bigPaint.setTextAlign(Paint.Align.CENTER);
            bigPaint.setFontFeatureSettings("tnum");

            subPaint.setTextSize(d * 10.5f);
            subPaint.setColor(lightMode ? 0xFF52525B : 0xFF94A3B8);
            subPaint.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float size = Math.min(w, h) - d * 16f;
            float cx = w * 0.5f, cy = h * 0.5f;
            oval.set(cx - size * 0.5f, cy - size * 0.5f, cx + size * 0.5f, cy + size * 0.5f);

            c.drawArc(oval, 0, 360, false, trackPaint);
            arcPaint.setShader(new LinearGradient(oval.left, oval.top, oval.right, oval.bottom,
                lightMode ? new int[]{0xFF4F46E5, 0xFF0284C7} : new int[]{0xFF818CF8, 0xFF38BDF8},
                null, Shader.TileMode.CLAMP));
            c.drawArc(oval, -90f, 360f * remoteFrac, false, arcPaint);

            c.drawText(centerBig, cx, cy + d * 4f, bigPaint);
            c.drawText(centerSub, cx, cy + d * 18f, subPaint);
        }
    }

    /** Horizontal P25 -> Median -> P75 Salary Range Dumbbell bar for a company. */
    static final class RangeDumbbellView extends View {
        private final float fMin, fMed, fMax;
        private final boolean lightMode;
        private final float d;
        private final Paint trackP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rangeP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotP = new Paint(Paint.ANTI_ALIAS_FLAG);

        RangeDumbbellView(Context ctx, float fMin, float fMed, float fMax, boolean lightMode) {
            super(ctx);
            this.fMin = Math.max(0f, Math.min(1f, fMin));
            this.fMed = Math.max(this.fMin, Math.min(1f, fMed));
            this.fMax = Math.max(this.fMed, Math.min(1f, fMax));
            this.lightMode = lightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;

            trackP.setColor(lightMode ? 0x160F172A : 0x1894A3B8);
            trackP.setStrokeWidth(d * 3f);
            trackP.setStrokeCap(Paint.Cap.ROUND);

            rangeP.setStrokeWidth(d * 4f);
            rangeP.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float pad = d * 6f, cy = h * 0.5f, rw = w - pad * 2f;
            c.drawLine(pad, cy, w - pad, cy, trackP);
            float x1 = pad + rw * fMin, xm = pad + rw * fMed, x2 = pad + rw * fMax;
            rangeP.setShader(new LinearGradient(x1, 0, Math.max(x1 + d * 2f, x2), 0,
                new int[]{sPrimary, lightMode ? 0xFF059669 : 0xFF34D399},
                null, Shader.TileMode.CLAMP));
            c.drawLine(x1, cy, Math.max(x1 + d * 2f, x2), cy, rangeP);
            dotP.setColor(lightMode ? 0xFF09090B : 0xFFFFFFFF);
            c.drawCircle(xm, cy, d * 3.6f, dotP);
        }
    }

    /** Organic 30dp luminous radial arc ring for Feed match scores (replaces repetitive rectangular pills!). */
    static final class MatchRingView extends View {
        private int score = 0;
        private boolean saved = false;
        private boolean lightMode = false;
        private final float d;
        private final Paint trackP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txtP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();

        MatchRingView(Context ctx, boolean lightMode) {
            super(ctx);
            this.lightMode = lightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;
            trackP.setStyle(Paint.Style.STROKE);
            trackP.setStrokeWidth(d * 2.2f);
            arcP.setStyle(Paint.Style.STROKE);
            arcP.setStrokeWidth(d * 2.2f);
            arcP.setStrokeCap(Paint.Cap.ROUND);
            txtP.setTextSize(d * 9.5f);
            txtP.setTypeface(Typeface.DEFAULT_BOLD);
            txtP.setTextAlign(Paint.Align.CENTER);
            txtP.setFontFeatureSettings("tnum");
        }

        void bind(int score, boolean saved, boolean lightMode) {
            this.score = Math.max(0, Math.min(99, score));
            this.saved = saved;
            this.lightMode = lightMode;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float pad = d * 2.5f;
            oval.set(pad, pad, w - pad, h - pad);
            trackP.setColor(lightMode ? 0x1A0F172A : 0x24FFFFFF);
            c.drawArc(oval, 0, 360, false, trackP);

            int col = saved ? (lightMode ? 0xFF15803D : 0xFF4ADE80)
                    : (score >= 72 ? (lightMode ? 0xFF15803D : 0xFF4ADE80)
                    : (score >= 58 ? (lightMode ? 0xFF4F46E5 : 0xFFA5B4FC)
                    : (lightMode ? 0xFF64748B : 0xFF94A3B8)));
            arcP.setColor(col);
            float sweep = saved ? 360f : (360f * (score / 100f));
            c.drawArc(oval, -90f, sweep, false, arcP);

            txtP.setColor(saved ? col : (lightMode ? 0xFF0F172A : 0xFFE2E8F0));
            String label = saved ? "✓" : String.valueOf(score);
            float ty = h * 0.5f - (txtP.descent() + txtP.ascent()) * 0.5f;
            c.drawText(label, w * 0.5f, ty, txtP);
        }
    }

    /** 14-Day Touch-Scrubbable Dual-Series Posting Velocity Chart (SWE Jobs + Bounties per day). */
    static final class PostingTimelineView extends View {
        private final int[] jobCounts;
        private final int[] bountyCounts;
        private final String[] dayLabels;
        private final boolean lightMode;
        private final float d;
        private int scrubIdx = -1;

        private final Paint gridP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint jobP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bountyP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint lblP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tipBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF barR = new RectF();
        private final RectF tipR = new RectF();

        PostingTimelineView(Context ctx, int[] jobCounts, int[] bountyCounts, String[] dayLabels, boolean lightMode) {
            super(ctx);
            this.jobCounts = jobCounts;
            this.bountyCounts = bountyCounts;
            this.dayLabels = dayLabels;
            this.lightMode = lightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;

            gridP.setColor(lightMode ? 0x160F172A : 0x1AFFFFFF);
            gridP.setStrokeWidth(Math.max(1f, d * 0.7f));
            bountyP.setColor(lightMode ? 0xFFD97706 : 0xFFFBBF24);
            lblP.setTextSize(d * 10f);
            lblP.setTextAlign(Paint.Align.CENTER);
            lblP.setFontFeatureSettings("tnum");
            tipBg.setColor(lightMode ? 0xEE0F172A : 0xEE111827);
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            int a = ev.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                float padL = d * 10f, padR = d * 10f;
                float cw = Math.max(1f, getWidth() - padL - padR);
                float f = Math.max(0f, Math.min(0.999f, (ev.getX() - padL) / cw));
                int idx = Math.min(jobCounts.length - 1, (int) (f * jobCounts.length));
                if (idx != scrubIdx) {
                    scrubIdx = idx;
                    performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                    invalidate();
                }
                return true;
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            }
            return super.onTouchEvent(ev);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0 || jobCounts == null || jobCounts.length == 0) return;
            float padL = d * 10f, padR = d * 10f, padT = d * 30f, padB = d * 22f;
            float cw = w - padL - padR, ch = h - padT - padB;
            float baseY = padT + ch;

            int maxT = 1;
            for (int i = 0; i < jobCounts.length; i++) {
                int tot = jobCounts[i] + bountyCounts[i];
                if (tot > maxT) maxT = tot;
            }

            c.drawLine(padL, padT, w - padR, padT, gridP);
            c.drawLine(padL, padT + ch * 0.5f, w - padR, padT + ch * 0.5f, gridP);
            c.drawLine(padL, baseY, w - padR, baseY, gridP);

            int n = jobCounts.length;
            float slotW = cw / n;
            float bw = Math.max(d * 6f, slotW * 0.58f);

            for (int i = 0; i < n; i++) {
                float cx = padL + slotW * (i + 0.5f);
                float jH = (jobCounts[i] / (float) maxT) * (ch * 0.90f);
                float bH = (bountyCounts[i] / (float) maxT) * (ch * 0.90f);
                boolean hi = (i == scrubIdx);

                if (jH > 0.5f) {
                    if (hi) {
                        jobP.setShader(new LinearGradient(0, baseY - jH, 0, baseY,
                            lightMode ? new int[]{0xFF4F46E5, 0xFF0284C7} : new int[]{0xFFA5B4FC, 0xFF38BDF8},
                            null, Shader.TileMode.CLAMP));
                    } else {
                        jobP.setShader(null);
                        jobP.setColor(lightMode ? 0x554F46E5 : 0x66818CF8);
                    }
                    barR.set(cx - bw * 0.5f, baseY - jH, cx + bw * 0.5f, baseY);
                    c.drawRoundRect(barR, d * 3f, d * 3f, jobP);
                }
                if (bH > 0.5f) {
                    float topB = Math.max(padT, baseY - jH - bH - d * 1.5f);
                    barR.set(cx - bw * 0.5f, topB, cx + bw * 0.5f, Math.max(topB + d * 2f, baseY - jH - d * 1.5f));
                    c.drawRoundRect(barR, d * 2.5f, d * 2.5f, bountyP);
                }

                if (i == 0 || i == n - 1 || i == n / 2) {
                    lblP.setColor(lightMode ? 0xFF52525B : 0xFF94A3B8);
                    lblP.setTypeface(Typeface.DEFAULT);
                    c.drawText(dayLabels[i], cx, h - d * 5f, lblP);
                }
            }

            if (scrubIdx >= 0 && scrubIdx < n) {
                float cx = padL + slotW * (scrubIdx + 0.5f);
                String tip = dayLabels[scrubIdx] + " · " + jobCounts[scrubIdx] + " jobs"
                    + (bountyCounts[scrubIdx] > 0 ? (" · " + bountyCounts[scrubIdx] + " bounties") : "");
                lblP.setTypeface(Typeface.DEFAULT_BOLD);
                float tw = lblP.measureText(tip) + d * 16f;
                float tx = Math.max(padL + tw * 0.5f, Math.min(w - padR - tw * 0.5f, cx));
                tipR.set(tx - tw * 0.5f, d * 2f, tx + tw * 0.5f, d * 22f);
                c.drawRoundRect(tipR, d * 8f, d * 8f, tipBg);
                lblP.setColor(0xFFF8FAFC);
                c.drawText(tip, tx, d * 15.5f, lblP);
            } else {
                lblP.setTypeface(Typeface.DEFAULT);
                lblP.setColor(lightMode ? 0xFF52525B : 0xFF94A3B8);
                c.drawText("■ SWE Jobs   ■ Bounties (drag any day)", w * 0.5f, d * 15f, lblP);
            }
        }
    }

    /** 7-Day Weekday Hiring Drop Intensity Heatmap (Mon–Sun). */
    static final class WeekdayHeatView extends View {
        private final int[] counts;
        private final String[] days = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        private final boolean lightMode;
        private final float d;
        private final Paint cellP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txtP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();

        WeekdayHeatView(Context ctx, int[] counts, boolean lightMode) {
            super(ctx);
            this.counts = counts;
            this.lightMode = lightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;
            txtP.setTextAlign(Paint.Align.CENTER);
            txtP.setFontFeatureSettings("tnum");
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0 || counts == null || counts.length < 7) return;
            int maxC = 1;
            for (int v : counts) if (v > maxC) maxC = v;
            float slotW = w / 7f;
            float barW = d * 8f;
            float baseY = h - d * 20f;
            float maxBarH = Math.max(d * 14f, baseY - d * 18f);

            // Hairline baseline
            cellP.setColor(lightMode ? 0x18000000 : 0x18FFFFFF);
            c.drawLine(d * 6f, baseY, w - d * 6f, baseY, cellP);

            for (int i = 0; i < 7; i++) {
                float cx = slotW * (i + 0.5f);
                float t = counts[i] / (float) maxC;
                float bh = Math.max(d * 5f, t * maxBarH);
                int barCol;
                if (counts[i] == maxC) barCol = lightMode ? 0xFF059669 : 0xFF34D399;
                else if (t >= 0.70f) barCol = sPrimary;
                else barCol = lightMode ? 0xFF94A3B8 : 0x5571717A;

                cellP.setColor(barCol);
                r.set(cx - barW * 0.5f, baseY - bh, cx + barW * 0.5f, baseY);
                c.drawRoundRect(r, barW * 0.5f, barW * 0.5f, cellP);

                txtP.setTextSize(d * 10.5f);
                txtP.setTypeface(counts[i] == maxC ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                txtP.setColor(counts[i] == maxC ? (lightMode ? 0xFF059669 : 0xFF34D399) : (lightMode ? 0xFF3F3F46 : 0xFFD4D4D8));
                c.drawText(String.valueOf(counts[i]), cx, baseY - bh - d * 5f, txtP);

                txtP.setTextSize(d * 10f);
                txtP.setTypeface(Typeface.DEFAULT);
                txtP.setColor(lightMode ? 0xFF52525B : 0xFF94A3B8);
                c.drawText(days[i], cx, h - d * 4f, txtP);
            }
        }
    }

    /**
     * All-Time Job Postings Line & Area Chart:
     * X-axis = Calendar Date across the full posted range, Y-axis = Number of Jobs Posted.
     * Supports smooth finger scrubbing to inspect exact date & job count.
     */
    static final class AllTimeTimelineView extends View {
        private final String[] labels;
        private final int[] counts;
        private final int maxCount;
        private final boolean lightMode;
        private final float d;
        private int scrubIdx = -1;

        private final Paint gridP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint lineP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint lblP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint yLblP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tipP = new Paint(Paint.ANTI_ALIAS_FLAG);

        AllTimeTimelineView(Context ctx, String[] labels, int[] counts, boolean lightMode) {
            super(ctx);
            this.labels = labels == null ? new String[0] : labels;
            this.counts = counts == null ? new int[0] : counts;
            this.lightMode = lightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;
            int mx = 1;
            for (int v : this.counts) if (v > mx) mx = v;
            this.maxCount = mx;

            gridP.setStrokeWidth(Math.max(1f, d * 0.7f));
            gridP.setColor(lightMode ? 0x16000000 : 0x18FFFFFF);

            lineP.setStyle(Paint.Style.STROKE);
            lineP.setStrokeWidth(d * 2.2f);
            lineP.setStrokeCap(Paint.Cap.ROUND);
            lineP.setStrokeJoin(Paint.Join.ROUND);

            fillP.setStyle(Paint.Style.FILL);
            dotP.setStyle(Paint.Style.FILL);

            lblP.setTextSize(d * 10f);
            lblP.setColor(lightMode ? 0xFF64748B : 0xFF94A3B8);

            yLblP.setTextSize(d * 9.5f);
            yLblP.setTextAlign(Paint.Align.RIGHT);
            yLblP.setColor(lightMode ? 0xFF64748B : 0xFF94A3B8);

            tipP.setTextSize(d * 11.5f);
            tipP.setTypeface(Typeface.DEFAULT_BOLD);
            tipP.setTextAlign(Paint.Align.RIGHT);
            tipP.setColor(lightMode ? 0xFF0F172A : 0xFFF8FAFC);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (counts.length < 2) return super.onTouchEvent(e);
            float left = d * 34f;
            float right = getWidth() - d * 10f;
            float usable = Math.max(1f, right - left);
            int act = e.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                float t = Math.max(0f, Math.min(1f, (e.getX() - left) / usable));
                scrubIdx = Math.round(t * (counts.length - 1));
                invalidate();
                return true;
            } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                scrubIdx = -1;
                invalidate();
                return true;
            }
            return super.onTouchEvent(e);
        }

        @Override
        protected void onDraw(Canvas c) {
            int n = counts.length;
            if (n == 0) return;
            float w = getWidth(), h = getHeight();
            float padL = d * 34f, padR = d * 10f, padT = d * 24f, padB = d * 22f;
            float cw = Math.max(1f, w - padL - padR);
            float ch = Math.max(1f, h - padT - padB);
            float baseY = padT + ch;

            // Y-axis ticks (0, mid, max) + horizontal gridlines
            int midCount = maxCount / 2;
            int[] yTicks = {0, midCount, maxCount};
            for (int i = 0; i < yTicks.length; i++) {
                float frac = yTicks[i] / (float) maxCount;
                float y = baseY - frac * ch;
                c.drawLine(padL, y, padL + cw, y, gridP);
                c.drawText(String.valueOf(yTicks[i]), padL - d * 6f, y + d * 3.5f, yLblP);
            }

            // Build smooth curve & area paths
            Path linePath = new Path();
            Path fillPath = new Path();
            float stepX = n > 1 ? (cw / (float) (n - 1)) : 0f;
            float prevX = padL, prevY = baseY;
            for (int i = 0; i < n; i++) {
                float x = n > 1 ? (padL + i * stepX) : (padL + cw * 0.5f);
                float y = baseY - (counts[i] / (float) maxCount) * ch;
                if (i == 0) {
                    linePath.moveTo(x, y);
                    fillPath.moveTo(x, baseY);
                    fillPath.lineTo(x, y);
                } else {
                    float midX = (prevX + x) * 0.5f;
                    linePath.cubicTo(midX, prevY, midX, y, x, y);
                    fillPath.cubicTo(midX, prevY, midX, y, x, y);
                }
                prevX = x; prevY = y;
            }
            fillPath.lineTo(prevX, baseY);
            fillPath.close();

            fillP.setShader(new LinearGradient(0, padT, 0, baseY,
                Art.alpha(sSecondary, lightMode ? 0x36 : 0x38), Art.alpha(sSecondary, 0x00), Shader.TileMode.CLAMP));
            c.drawPath(fillPath, fillP);

            lineP.setShader(new LinearGradient(padL, 0, padL + cw, 0,
                sSecondary, sPrimary, Shader.TileMode.CLAMP));
            c.drawPath(linePath, lineP);

            // X-axis date ticks (start, 1/3, 2/3, end)
            if (labels.length == n && n >= 2) {
                int[] xIdxs = n >= 4 ? new int[]{0, n / 3, (2 * n) / 3, n - 1} : new int[]{0, n - 1};
                for (int k = 0; k < xIdxs.length; k++) {
                    int idx = xIdxs[k];
                    float x = padL + idx * stepX;
                    lblP.setTextAlign(k == 0 ? Paint.Align.LEFT : (k == xIdxs.length - 1 ? Paint.Align.RIGHT : Paint.Align.CENTER));
                    c.drawText(labels[idx], x, h - d * 4f, lblP);
                }
            }

            // Rightmost 72h highlight window
            if (n >= 4) {
                float hiLeft = padL + Math.max(0, n - 3) * stepX;
                Paint winP = new Paint(Paint.ANTI_ALIAS_FLAG);
                winP.setColor(lightMode ? 0x0E059669 : 0x1434D399);
                c.drawRect(hiLeft, padT, padL + cw, baseY, winP);
            }

            // Active scrub readout or peak readout at top-right (clean unboxed text)
            int showIdx = scrubIdx;
            if (showIdx < 0) {
                showIdx = 0;
                for (int i = 1; i < n; i++) if (counts[i] >= counts[showIdx]) showIdx = i;
            }
            float sx = n > 1 ? (padL + showIdx * stepX) : (padL + cw * 0.5f);
            float sy = baseY - (counts[showIdx] / (float) maxCount) * ch;
            if (scrubIdx >= 0) {
                gridP.setColor(lightMode ? 0x55059669 : 0x6634D399);
                c.drawLine(sx, padT, sx, baseY, gridP);
                gridP.setColor(lightMode ? 0x16000000 : 0x18FFFFFF);
            }
            dotP.setColor(lightMode ? 0x33059669 : 0x4434D399);
            c.drawCircle(sx, sy, d * (scrubIdx >= 0 ? 8.5f : 7f), dotP);
            dotP.setColor(lightMode ? 0xFF059669 : 0xFF34D399);
            c.drawCircle(sx, sy, d * (scrubIdx >= 0 ? 4.4f : 3.4f), dotP);
            String prefix = scrubIdx >= 0 ? "" : "Peak: ";
            String lbl = showIdx < labels.length ? labels[showIdx] : "";
            String readout = prefix + lbl + " · " + counts[showIdx] + " jobs";
            tipP.setColor(sSecondary);
            c.drawText(readout, padL + cw, d * 13f, tipP);
        }
    }

    /** Slim 4dp P10–P25–Med–P75–P90 jewel-toned quantile spectrum bar. */
    static final class CompQuantileStripView extends View {
        private final int p10, p25, med, p75, p90, userMed, userYoe;
        private final boolean lightMode;
        private final float d;
        private final Paint trackP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint iqrP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pinP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint lblP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();

        CompQuantileStripView(Context ctx, int p10, int p25, int med, int p75, int p90, int userMed, int userYoe, boolean lightMode) {
            super(ctx);
            this.p10 = p10;
            this.p25 = Math.max(p10, p25);
            this.med = Math.max(this.p25, med);
            this.p75 = Math.max(this.med, p75);
            this.p90 = Math.max(p10 + 10000, Math.max(this.p75, p90));
            this.userMed = userMed;
            this.userYoe = userYoe;
            this.lightMode = lightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;
            trackP.setColor(lightMode ? 0x1A0F172A : 0x1E71717A);
            iqrP.setColor(sPrimary);
            lblP.setFontFeatureSettings("tnum");
        }

        private static String fmtShortK(int v) { return "$" + Math.round(v / 1000f) + "k"; }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float padL = d * 6f, padR = d * 6f;
            float cw = Math.max(1f, w - padL - padR);
            float cy = h * 0.50f;
            float barH = d * 4f;
            float span = Math.max(10000f, p90 - p10);

            rf.set(padL, cy - barH * 0.5f, w - padR, cy + barH * 0.5f);
            c.drawRoundRect(rf, barH * 0.5f, barH * 0.5f, trackP);

            float x25 = padL + cw * Math.max(0f, Math.min(1f, (p25 - p10) / span));
            float xm = padL + cw * Math.max(0f, Math.min(1f, (med - p10) / span));
            float x75 = padL + cw * Math.max(0f, Math.min(1f, (p75 - p10) / span));
            rf.set(x25, cy - barH * 0.5f, Math.max(x25 + d * 4f, x75), cy + barH * 0.5f);
            c.drawRoundRect(rf, barH * 0.5f, barH * 0.5f, iqrP);

            // Market median hairline tick
            pinP.setColor(lightMode ? 0xCC0F172A : 0xFFF8FAFC);
            c.drawRoundRect(xm - d * 1.1f, cy - d * 7f, xm + d * 1.1f, cy + d * 7f, d, d, pinP);

            // P90 warm champagne gold right tick
            pinP.setColor(lightMode ? 0xFFB45309 : 0xFFF5C469);
            c.drawRoundRect(w - padR - d * 2f, cy - d * 5.5f, w - padR, cy + d * 5.5f, d, d, pinP);

            // User's YoE glowing emerald optical marker
            float xu = padL + cw * Math.max(0.02f, Math.min(0.98f, (userMed - p10) / span));
            pinP.setColor(lightMode ? 0x33059669 : 0x4434D399);
            c.drawCircle(xu, cy, d * 8f, pinP);
            pinP.setColor(lightMode ? 0xFF059669 : 0xFF34D399);
            c.drawCircle(xu, cy, d * 4f, pinP);

            // Top callout for You vs Market Median
            lblP.setTextSize(d * 10.5f);
            lblP.setTypeface(Typeface.DEFAULT_BOLD);
            String uLbl = userYoe + "y Benchmark " + fmtShortK(userMed);
            float uHalf = lblP.measureText(uLbl) * 0.5f;
            float uTx = Math.max(padL + uHalf, Math.min(w - padR - uHalf, xu));
            lblP.setTextAlign(Paint.Align.CENTER);
            lblP.setColor(lightMode ? 0xFF059669 : 0xFF34D399);
            c.drawText(uLbl, uTx, cy - d * 12f, lblP);

            // Bottom P10 / P25..P75 / P90 labels
            lblP.setTextSize(d * 9.5f);
            lblP.setTypeface(Typeface.DEFAULT);
            lblP.setColor(lightMode ? 0xFF71717A : 0xFFA1A1AA);
            lblP.setTextAlign(Paint.Align.LEFT);
            c.drawText("P10 " + fmtShortK(p10), padL, h - d * 3f, lblP);
            lblP.setTextAlign(Paint.Align.CENTER);
            lblP.setColor(sPrimary);
            c.drawText("IQR " + fmtShortK(p25) + "–" + fmtShortK(p75), (x25 + x75) * 0.5f, h - d * 3f, lblP);
            lblP.setTextAlign(Paint.Align.RIGHT);
            lblP.setColor(lightMode ? 0xFFB45309 : 0xFFF5C469);
            c.drawText("P90 " + fmtShortK(p90), w - padR, h - d * 3f, lblP);
        }
    }

    /** Slim 5dp semantic jewel-toned segmented hairline bar + colored legend. */
    static final class ProportionSplitBarView extends View {
        private final float[] fracs;
        private final String[] labels;
        private final int[] colors;
        private final boolean lightMode;
        private final float d;
        private final Paint segP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txtP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();

        ProportionSplitBarView(Context ctx, float[] fracs, String[] labels, int[] colors, boolean lightMode) {
            super(ctx);
            this.fracs = fracs == null ? new float[0] : fracs;
            this.labels = labels == null ? new String[0] : labels;
            this.colors = colors == null ? new int[0] : colors;
            this.lightMode = lightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;
            txtP.setTextSize(d * 10.5f);
            txtP.setFontFeatureSettings("tnum");
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0 || fracs.length == 0) return;
            float gap = d * 3f;
            float barY = d * 4f, barH = d * 5f;
            int nonZero = 0;
            float sum = 0f;
            for (float f : fracs) if (f > 0.005f) { nonZero++; sum += f; }
            if (sum <= 0f) return;

            float availW = Math.max(1f, w - gap * Math.max(0, nonZero - 1));
            float curX = 0f;
            for (int i = 0; i < fracs.length; i++) {
                if (fracs[i] <= 0.005f) continue;
                float sw = Math.max(d * 6f, (fracs[i] / sum) * availW);
                if (curX + sw > w) sw = Math.max(0f, w - curX);
                int col = i < colors.length ? colors[i] : 0xFF818CF8;
                segP.setColor(col);
                rf.set(curX, barY, curX + sw, barY + barH);
                c.drawRoundRect(rf, barH * 0.5f, barH * 0.5f, segP);
                curX += sw + gap;
            }

            // Single-row clean dot legend underneath
            float lx = 0f, ly = barY + barH + d * 17f;
            for (int i = 0; i < labels.length; i++) {
                int col = i < colors.length ? colors[i] : 0xFF818CF8;
                segP.setColor(col);
                c.drawCircle(lx + d * 3.5f, ly - d * 3.5f, d * 3.2f, segP);
                txtP.setColor(i == 0 ? (lightMode ? 0xFF09090B : 0xFFFAFAFA) : (lightMode ? 0xFF52525B : 0xFFA1A1AA));
                txtP.setTypeface(i == 0 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                c.drawText(labels[i], lx + d * 10f, ly, txtP);
                lx += d * 10f + txtP.measureText(labels[i]) + d * 13f;
                if (lx > w - d * 40f && i < labels.length - 1) {
                    lx = 0f;
                    ly += d * 15f;
                }
            }
        }
    }

    /** Crisp 240-deg hardware-accelerated radial arc gauge for ATS & Human readiness scores. */
    static final class ScoreArcView extends View {
        private final int score;
        private final String centerText;
        private final String label;
        private final int arcColor;
        private final boolean lightMode;
        private final float d;
        private final Paint trackP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint valP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint lblP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();

        ScoreArcView(Context ctx, int score, String centerText, String label, int arcColor, boolean lightMode) {
            super(ctx);
            this.score = Math.max(0, Math.min(100, score));
            this.centerText = centerText;
            this.label = label;
            this.arcColor = arcColor;
            this.lightMode = lightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;

            trackP.setStyle(Paint.Style.STROKE);
            trackP.setStrokeCap(Paint.Cap.ROUND);
            trackP.setStrokeWidth(d * 5.5f);
            trackP.setColor(lightMode ? 0x16000000 : 0x1CFFFFFF);

            arcP.setStyle(Paint.Style.STROKE);
            arcP.setStrokeCap(Paint.Cap.ROUND);
            arcP.setStrokeWidth(d * 5.5f);
            arcP.setColor(arcColor);

            glowP.setStyle(Paint.Style.STROKE);
            glowP.setStrokeCap(Paint.Cap.ROUND);
            glowP.setStrokeWidth(d * 11f);
            glowP.setColor((arcColor & 0x00FFFFFF) | (lightMode ? 0x1E000000 : 0x28000000));

            valP.setTextAlign(Paint.Align.CENTER);
            valP.setTypeface(Typeface.DEFAULT_BOLD);
            valP.setTextSize(d * 22f);
            valP.setFontFeatureSettings("tnum");
            valP.setColor(lightMode ? 0xFF09090B : 0xFFFAFAFA);

            lblP.setTextAlign(Paint.Align.CENTER);
            lblP.setTextSize(d * 11f);
            lblP.setColor(lightMode ? 0xFF52525B : 0xFFA1A1AA);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float cx = w * 0.5f;
            float r = Math.min(w * 0.36f, h * 0.38f);
            float cy = h * 0.44f;
            oval.set(cx - r, cy - r, cx + r, cy + r);
            c.drawArc(oval, 150f, 240f, false, trackP);
            if (score > 0) {
                float sweep = 240f * (score / 100f);
                c.drawArc(oval, 150f, sweep, false, glowP);
                c.drawArc(oval, 150f, sweep, false, arcP);
            }
            float valY = cy - (valP.descent() + valP.ascent()) * 0.5f;
            c.drawText(centerText, cx, valY, valP);
            c.drawText(label, cx, cy + r + d * 14f, lblP);
        }
    }

    /**
     * Touch-scrubbable YOE Compensation Progression Ribbon (P25-P75 interquartile band
     * + smooth Median curve + emerald halo highlight on the user's own experience tier).
     */
    static final class YoeCompCurveView extends View {
        private final String[] tierLabels;
        private final int[] p25s, meds, p75s;
        private final int userTierIdx;
        private final boolean lightMode;
        private final float d;
        private int scrubIdx = -1;

        private final Paint gridP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ribbonP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint boundP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint lineP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint nodeP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint haloP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint lblP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint valP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tipBgP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path ribbonPath = new Path();
        private final Path medPath = new Path();
        private final Path p25Path = new Path();
        private final Path p75Path = new Path();

        YoeCompCurveView(Context ctx, String[] tierLabels, int[] p25s, int[] meds, int[] p75s,
                         int userTierIdx, boolean lightMode) {
            super(ctx);
            this.tierLabels = tierLabels;
            this.p25s = p25s;
            this.meds = meds;
            this.p75s = p75s;
            this.userTierIdx = userTierIdx;
            this.lightMode = lightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;

            gridP.setColor(lightMode ? 0x16000000 : 0x18FFFFFF);
            gridP.setStrokeWidth(Math.max(1f, d * 0.65f));

            ribbonP.setStyle(Paint.Style.FILL);

            boundP.setStyle(Paint.Style.STROKE);
            boundP.setStrokeWidth(d * 1.0f);
            boundP.setColor((sPrimary & 0x00FFFFFF) | 0x55000000);

            lineP.setStyle(Paint.Style.STROKE);
            lineP.setStrokeWidth(d * 2.4f);
            lineP.setStrokeCap(Paint.Cap.ROUND);
            lineP.setStrokeJoin(Paint.Join.ROUND);
            lineP.setColor(sPrimary);

            haloP.setStyle(Paint.Style.FILL);
            haloP.setColor(0x3034D399);

            lblP.setTextSize(d * 10.2f);
            lblP.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            lblP.setTextAlign(Paint.Align.CENTER);

            valP.setTextSize(d * 10.5f);
            valP.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            valP.setFontFeatureSettings("tnum");

            tipBgP.setStyle(Paint.Style.FILL);
            tipBgP.setColor(lightMode ? 0xEEFFFFFF : 0xEE18181D);
        }

        private float xFor(int i, int n, float padL, float plotW) {
            if (n <= 1) return padL + plotW * 0.5f;
            return padL + (plotW * i) / (n - 1f);
        }

        private float yFor(int v, int minV, int maxV, float padT, float plotH) {
            if (maxV <= minV) return padT + plotH * 0.5f;
            float f = (v - minV) / (float) (maxV - minV);
            return padT + plotH * (1f - Math.max(0f, Math.min(1f, f)));
        }

        private void smoothCurve(Path p, float[] xs, float[] ys) {
            p.reset();
            if (xs.length == 0) return;
            p.moveTo(xs[0], ys[0]);
            for (int i = 0; i < xs.length - 1; i++) {
                float cx = (xs[i] + xs[i + 1]) * 0.5f;
                p.cubicTo(cx, ys[i], cx, ys[i + 1], xs[i + 1], ys[i + 1]);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            int n = tierLabels != null ? tierLabels.length : 0;
            if (n == 0) return false;
            int act = ev.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            }
            if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE) {
                float padL = d * 24f, padR = d * 24f;
                float plotW = Math.max(1f, getWidth() - padL - padR);
                float rel = (ev.getX() - padL) / plotW;
                int idx = Math.max(0, Math.min(n - 1, Math.round(rel * (n - 1))));
                if (idx != scrubIdx) {
                    scrubIdx = idx;
                    invalidate();
                }
                return true;
            } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                scrubIdx = -1;
                invalidate();
                return true;
            }
            return super.onTouchEvent(ev);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            int n = tierLabels != null ? tierLabels.length : 0;
            if (w <= 0 || h <= 0 || n == 0) return;

            int minV = Integer.MAX_VALUE, maxV = 0;
            for (int i = 0; i < n; i++) {
                if (p25s[i] > 0 && p25s[i] < minV) minV = p25s[i];
                if (meds[i] > 0 && meds[i] < minV) minV = meds[i];
                if (p75s[i] > maxV) maxV = p75s[i];
                if (meds[i] > maxV) maxV = meds[i];
            }
            if (maxV <= 0) return;
            if (minV == Integer.MAX_VALUE || minV >= maxV) minV = Math.max(0, maxV - 60000);
            int span = Math.max(40000, maxV - minV);
            minV = Math.max(0, minV - Math.round(span * 0.14f));
            maxV = maxV + Math.round(span * 0.18f);

            float padL = d * 24f, padR = d * 24f;
            float padT = d * 34f, padB = d * 24f;
            float plotW = Math.max(1f, w - padL - padR);
            float plotH = Math.max(1f, h - padT - padB);

            // Grid lines
            for (int g = 0; g <= 2; g++) {
                float gy = padT + (plotH * g) / 2f;
                c.drawLine(padL, gy, padL + plotW, gy, gridP);
            }

            float[] xs = new float[n];
            float[] y25 = new float[n];
            float[] yMed = new float[n];
            float[] y75 = new float[n];
            for (int i = 0; i < n; i++) {
                xs[i] = xFor(i, n, padL, plotW);
                int m = meds[i] > 0 ? meds[i] : minV;
                int lo = p25s[i] > 0 ? p25s[i] : m;
                int hi = p75s[i] > 0 ? p75s[i] : m;
                y25[i] = yFor(lo, minV, maxV, padT, plotH);
                yMed[i] = yFor(m, minV, maxV, padT, plotH);
                y75[i] = yFor(hi, minV, maxV, padT, plotH);
            }

            // Shaded P25-P75 interquartile ribbon
            ribbonPath.reset();
            ribbonPath.moveTo(xs[0], y75[0]);
            for (int i = 0; i < n - 1; i++) {
                float cx = (xs[i] + xs[i + 1]) * 0.5f;
                ribbonPath.cubicTo(cx, y75[i], cx, y75[i + 1], xs[i + 1], y75[i + 1]);
            }
            for (int i = n - 1; i > 0; i--) {
                float cx = (xs[i] + xs[i - 1]) * 0.5f;
                if (i == n - 1) ribbonPath.lineTo(xs[n - 1], y25[n - 1]);
                ribbonPath.cubicTo(cx, y25[i], cx, y25[i - 1], xs[i - 1], y25[i - 1]);
            }
            ribbonPath.close();

            ribbonP.setShader(new LinearGradient(0, padT, 0, padT + plotH,
                (sPrimary & 0x00FFFFFF) | 0x38000000,
                (sSecondary & 0x00FFFFFF) | 0x0E000000,
                Shader.TileMode.CLAMP));
            c.drawPath(ribbonPath, ribbonP);

            smoothCurve(p75Path, xs, y75);
            smoothCurve(p25Path, xs, y25);
            c.drawPath(p75Path, boundP);
            c.drawPath(p25Path, boundP);

            smoothCurve(medPath, xs, yMed);
            c.drawPath(medPath, lineP);

            int activeIdx = scrubIdx >= 0 ? scrubIdx : userTierIdx;
            if (scrubIdx >= 0) {
                Paint scP = new Paint(Paint.ANTI_ALIAS_FLAG);
                scP.setColor(lightMode ? 0x33000000 : 0x44FFFFFF);
                scP.setStrokeWidth(d * 1.1f);
                c.drawLine(xs[scrubIdx], padT, xs[scrubIdx], padT + plotH, scP);
            }

            for (int i = 0; i < n; i++) {
                boolean isUser = (i == userTierIdx);
                boolean isScrub = (i == scrubIdx);
                if (isUser) {
                    c.drawCircle(xs[i], yMed[i], d * 10.5f, haloP);
                }
                nodeP.setStyle(Paint.Style.FILL);
                nodeP.setColor(isUser ? 0xFF34D399 : (isScrub ? (lightMode ? 0xFF0F172A : 0xFFFFFFFF) : sPrimary));
                c.drawCircle(xs[i], yMed[i], d * ((isUser || isScrub) ? 4.4f : 3.2f), nodeP);
                if (isUser || isScrub) {
                    nodeP.setStyle(Paint.Style.STROKE);
                    nodeP.setStrokeWidth(d * 1.5f);
                    nodeP.setColor(lightMode ? 0xFFFFFFFF : 0xFF0A0A0E);
                    c.drawCircle(xs[i], yMed[i], d * 4.4f, nodeP);
                }

                // Median value above node
                valP.setTextAlign(Paint.Align.CENTER);
                valP.setColor(isUser ? (lightMode ? 0xFF047857 : 0xFF34D399) : (lightMode ? 0xFF0F172A : 0xFFF4F4F5));
                String mTxt = meds[i] > 0 ? ("$" + Math.round(meds[i] / 1000f) + "k") : "—";
                c.drawText(mTxt, xs[i], Math.min(y75[i], yMed[i]) - d * 7f, valP);

                // Tier label on X axis
                lblP.setColor(isUser ? (lightMode ? 0xFF047857 : 0xFF34D399) : (lightMode ? 0xFF64748B : 0xFF94A3B8));
                c.drawText(isUser ? (tierLabels[i] + " ★") : tierLabels[i], xs[i], h - d * 6f, lblP);
            }

            // Readout pill at top left
            int ri = (activeIdx >= 0 && activeIdx < n) ? activeIdx : 0;
            String readout = tierLabels[ri] + " · P25 $" + Math.round(p25s[ri] / 1000f)
                + "k · Med $" + Math.round(meds[ri] / 1000f) + "k · P75 $" + Math.round(p75s[ri] / 1000f) + "k";
            valP.setTextAlign(Paint.Align.LEFT);
            valP.setColor(lightMode ? 0xFF0F172A : 0xFFE4E4E7);
            float tw = valP.measureText(readout);
            RectF tip = new RectF(padL - d * 4f, d * 2f, padL + tw + d * 10f, d * 22f);
            c.drawRoundRect(tip, d * 7f, d * 7f, tipBgP);
            c.drawText(readout, padL + d * 3f, d * 15.5f, valP);
        }
    }
}
