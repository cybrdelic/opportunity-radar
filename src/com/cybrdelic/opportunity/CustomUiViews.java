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
import android.view.ViewParent;
import java.util.function.Consumer;

/**
 * Custom Canvas UI components tailored specifically to Career Profile, Theme Previews,
 * and Document Thumbnails (replacing generic repeated pills and segmented grids).
 */
final class CustomUiViews {

    private CustomUiViews() {}

    /** Interactive touch-scrubbable horizontal career timeline ruler (startYear..maxYear). */
    static final class ExperienceTimelineView extends View {
        private final int minYear, maxYear;
        private int selectedYear;
        private final int accentColor;
        private final boolean lightMode;
        private final float d;
        private final Consumer<Integer> onYearChanged;

        private final Paint trackP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tickP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint haloP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint lblP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint titleP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();
        private boolean dragging = false;

        ExperienceTimelineView(Context ctx, int startYear, int minYear, int maxYear,
                               int accentColor, boolean lightMode, Consumer<Integer> onYearChanged) {
            super(ctx);
            this.minYear = minYear;
            this.maxYear = Math.max(minYear + 1, maxYear);
            this.selectedYear = Math.max(minYear, Math.min(maxYear, startYear));
            this.accentColor = accentColor;
            this.lightMode = lightMode;
            this.onYearChanged = onYearChanged;
            this.d = ctx.getResources().getDisplayMetrics().density;

            trackP.setColor(lightMode ? 0x1A0F172A : 0x22FFFFFF);
            fillP.setColor(accentColor);
            tickP.setColor(lightMode ? 0x300F172A : 0x38FFFFFF);
            tickP.setStrokeWidth(Math.max(1f, d * 1.1f));
            lblP.setTextAlign(Paint.Align.CENTER);
            lblP.setFontFeatureSettings("tnum");
            titleP.setFontFeatureSettings("tnum");
            titleP.setTypeface(Typeface.DEFAULT_BOLD);
        }

        private String tierTag(int yoe) {
            if (yoe <= 2) return "Junior / Early";
            if (yoe <= 4) return "Mid-Level";
            if (yoe <= 7) return "Senior Tier";
            if (yoe <= 10) return "Staff Tier";
            return "Principal Tier";
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            int w = getWidth();
            if (w <= 0) return false;
            float padL = d * 14f, padR = d * 14f;
            float usable = Math.max(1f, w - padL - padR);
            int span = Math.max(1, maxYear - minYear);
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragging = true;
                    ViewParent p = getParent();
                    if (p != null) p.requestDisallowInterceptTouchEvent(true);
                    updateFromX(ev.getX(), padL, usable, span, false);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    updateFromX(ev.getX(), padL, usable, span, false);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    updateFromX(ev.getX(), padL, usable, span, true);
                    ViewParent p2 = getParent();
                    if (p2 != null) p2.requestDisallowInterceptTouchEvent(false);
                    return true;
            }
            return super.onTouchEvent(ev);
        }

        private void updateFromX(float x, float padL, float usable, int span, boolean commit) {
            float f = Math.max(0f, Math.min(1f, (x - padL) / usable));
            int yr = Math.round(minYear + f * span);
            if (yr != selectedYear) {
                selectedYear = yr;
                invalidate();
                if (onYearChanged != null) onYearChanged.accept(yr);
            } else if (commit) {
                invalidate();
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            int nowYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
            int yoe = Math.max(1, nowYear - selectedYear);

            titleP.setTextSize(d * 13f);
            titleP.setColor(lightMode ? 0xFF09090B : 0xFFF8F6F2);
            titleP.setTextAlign(Paint.Align.LEFT);
            c.drawText("Started " + selectedYear + " · " + yoe + "y SWE (" + tierTag(yoe) + ")", 0f, d * 15f, titleP);

            titleP.setTextSize(d * 11f);
            titleP.setColor(lightMode ? 0xFF52525B : 0xFF8A93A5);
            titleP.setTextAlign(Paint.Align.RIGHT);
            c.drawText("Drag ruler", w, d * 15f, titleP);

            float padL = d * 14f, padR = d * 14f;
            float usable = Math.max(1f, w - padL - padR);
            float cy = d * 39f;
            float railH = d * 4f;
            int span = Math.max(1, maxYear - minYear);
            float selX = padL + usable * ((selectedYear - minYear) / (float) span);

            // Base rail + active tenure fill (selectedYear -> present)
            rf.set(padL, cy - railH * 0.5f, w - padR, cy + railH * 0.5f);
            c.drawRoundRect(rf, railH * 0.5f, railH * 0.5f, trackP);
            rf.set(selX, cy - railH * 0.5f, w - padR, cy + railH * 0.5f);
            c.drawRoundRect(rf, railH * 0.5f, railH * 0.5f, fillP);

            // Calibrated year ticks + labels
            for (int yr = minYear; yr <= maxYear; yr++) {
                float tx = padL + usable * ((yr - minYear) / (float) span);
                boolean isSel = yr == selectedYear;
                c.drawLine(tx, cy - d * (isSel ? 8f : 5f), tx, cy + d * (isSel ? 8f : 5f), tickP);
                lblP.setTextSize(d * (isSel ? 11f : 10f));
                lblP.setTypeface(isSel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                lblP.setColor(isSel ? (lightMode ? 0xFF09090B : 0xFFFFFFFF) : (lightMode ? 0xFF71717A : 0xFF788296));
                c.drawText(String.valueOf(yr), tx, h - d * 4f, lblP);
            }

            // Draggable beacon thumb
            haloP.setColor(Art.alpha(accentColor, dragging ? 0x44 : 0x2A));
            c.drawCircle(selX, cy, d * (dragging ? 12f : 9.5f), haloP);
            thumbP.setColor(lightMode ? 0xFF09090B : 0xFFFFFFFF);
            c.drawCircle(selX, cy, d * 5.2f, thumbP);
            haloP.setColor(accentColor);
            c.drawCircle(selX, cy, d * 2.5f, haloP);
        }
    }

    /** Custom miniature app wireframe card for Settings GI Atmosphere selection (replaces flat circles). */
    static final class ThemePreviewCardView extends View {
        private final String label;
        private final int bgCol, glowCol, accentCol, lineCol;
        private final boolean isLightTheme;
        private final boolean selected;
        private final boolean appLightMode;
        private final float d;

        private final Paint bgP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint lineP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txtP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF cardR = new RectF();
        private final RectF tmpR = new RectF();

        ThemePreviewCardView(Context ctx, String themeKey, String label, int[] cols,
                             boolean selected, boolean appLightMode) {
            super(ctx);
            this.label = label;
            this.bgCol = cols[0];
            this.glowCol = cols[1];
            this.accentCol = cols[2];
            this.isLightTheme = "light_gi".equals(themeKey);
            this.lineCol = isLightTheme ? 0xFF1E293B : 0xFFE2E8F0;
            this.selected = selected;
            this.appLightMode = appLightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;

            borderP.setStyle(Paint.Style.STROKE);
            txtP.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            float labelH = d * 18f;
            float pad = d * 1.5f;
            cardR.set(pad, pad, w - pad, h - labelH - d * 4f);
            float rad = d * 9f;

            bgP.setShader(new LinearGradient(cardR.left, cardR.top, cardR.right, cardR.bottom,
                new int[]{bgCol, Art.mix(bgCol, glowCol, 0.28f)}, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(cardR, rad, rad, bgP);
            bgP.setShader(null);

            // Mini Search Bar skeleton
            float cw = cardR.width();
            lineP.setColor(Art.alpha(lineCol, isLightTheme ? 0x16 : 0x1E));
            tmpR.set(cardR.left + d * 7f, cardR.top + d * 8f, cardR.right - d * 7f, cardR.top + d * 15f);
            c.drawRoundRect(tmpR, d * 3f, d * 3f, lineP);

            // Mini Feed item skeletons
            float y0 = cardR.top + d * 21f;
            for (int r = 0; r < 2; r++) {
                lineP.setColor(Art.alpha(accentCol, 0xCC));
                tmpR.set(cardR.left + d * 7f, y0, cardR.left + d * 13f, y0 + d * 6f);
                c.drawRoundRect(tmpR, d * 2f, d * 2f, lineP);

                lineP.setColor(Art.alpha(lineCol, 0x90));
                tmpR.set(cardR.left + d * 16f, y0 + d * 1f, cardR.right - d * (r == 0 ? 10f : 18f), y0 + d * 4.5f);
                c.drawRoundRect(tmpR, d * 1.5f, d * 1.5f, lineP);

                lineP.setColor(Art.alpha(lineCol, 0x44));
                tmpR.set(cardR.left + d * 7f, y0 + d * 9f, cardR.right - d * (r == 0 ? 16f : 12f), y0 + d * 12f);
                c.drawRoundRect(tmpR, d * 1.5f, d * 1.5f, lineP);
                y0 += d * 16f;
            }

            // Mini Liquid-Glass dock silhouette at bottom
            lineP.setColor(Art.alpha(accentCol, 0x45));
            tmpR.set(cardR.left + d * 8f, cardR.bottom - d * 12f, cardR.right - d * 8f, cardR.bottom - d * 5f);
            c.drawRoundRect(tmpR, d * 3.5f, d * 3.5f, lineP);

            // Border & Selection accent indicator dot
            borderP.setStrokeWidth(d * (selected ? 1.8f : 0.9f));
            borderP.setColor(selected ? accentCol : (appLightMode ? 0x260F172A : 0x2AFFFFFF));
            c.drawRoundRect(cardR, rad, rad, borderP);
            if (selected) {
                lineP.setColor(accentCol);
                c.drawCircle(cardR.right - d * 8f, cardR.top + d * 9f, d * 3f, lineP);
            }

            txtP.setTextSize(d * 11f);
            txtP.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            txtP.setColor(selected ? (appLightMode ? 0xFF09090B : 0xFFF8F6F2) : (appLightMode ? 0xFF52525B : 0xFF9CA3AF));
            c.drawText(label, w * 0.5f, h - d * 4f, txtP);
        }
    }

    /** Crisp 46x60dp miniature A4 resume document wireframe thumbnail. */
    static final class ResumeMiniThumbView extends View {
        private final boolean hasContent, hasPdf, lightMode;
        private final int accentColor, metricPct;
        private final float d;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tagP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();

        ResumeMiniThumbView(Context ctx, boolean hasContent, int metricPct, boolean hasPdf, int accentColor, boolean lightMode) {
            super(ctx);
            this.hasContent = hasContent;
            this.metricPct = metricPct;
            this.hasPdf = hasPdf;
            this.accentColor = accentColor;
            this.lightMode = lightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;
            bP.setStyle(Paint.Style.STROKE);
            bP.setStrokeWidth(Math.max(1f, d * 0.9f));
            tagP.setTextSize(d * 7.5f);
            tagP.setTypeface(Typeface.DEFAULT_BOLD);
            tagP.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            rf.set(d, d, w - d, h - d);
            p.setColor(lightMode ? 0xFFFFFFFF : 0xFF15161B);
            c.drawRoundRect(rf, d * 5f, d * 5f, p);
            bP.setColor(hasContent ? Art.alpha(accentColor, 0x80) : (lightMode ? 0x22000000 : 0x28FFFFFF));
            c.drawRoundRect(rf, d * 5f, d * 5f, bP);

            float mx = d * 7f, rX = w - d * 7f;
            if (hasContent) {
                p.setColor(lightMode ? 0xFF0F172A : 0xFFE2E8F0);
                c.drawRoundRect(mx, d * 8f, rX - d * 6f, d * 11f, d, d, p);
                p.setColor(accentColor);
                c.drawRoundRect(mx, d * 14f, mx + d * 14f, d * 15.8f, d, d, p);
                float y = d * 21f;
                int lineCol = lightMode ? 0x440F172A : 0x44FFFFFF;
                for (int i = 0; i < 4; i++) {
                    p.setColor(lineCol);
                    float end = rX - (i % 2 == 0 ? 0f : d * 6f);
                    c.drawRoundRect(mx, y, end, y + d * 2f, d, d, p);
                    if (metricPct >= 40 && i == 1) {
                        p.setColor(lightMode ? 0xFF059669 : 0xFF34D399);
                        c.drawRoundRect(mx, y, mx + d * 9f, y + d * 2f, d, d, p);
                    }
                    y += d * 5.2f;
                }
                p.setColor(Art.alpha(accentColor, 0x24));
                c.drawRoundRect(mx, h - d * 14f, rX, h - d * 5f, d * 2.5f, d * 2.5f, p);
                tagP.setColor(accentColor);
                c.drawText(hasPdf ? "PDF" : "CV", w * 0.5f, h - d * 7.2f, tagP);
            } else {
                p.setColor(lightMode ? 0x330F172A : 0x33FFFFFF);
                tagP.setColor(lightMode ? 0xFF71717A : 0xFF8A93A5);
                tagP.setTextSize(d * 13f);
                c.drawText("+", w * 0.5f, h * 0.56f, tagP);
            }
        }
    }

    /** Crisp 38x38dp vector link badge (GitHub / LinkedIn / Web / Email) replacing generic pills. */
    static final class LinkIconTileView extends View {
        private final String kind;
        private final boolean active, lightMode;
        private final int accentColor;
        private final float d;
        private final Paint bgP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bdP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fgP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();

        LinkIconTileView(Context ctx, String kind, boolean active, int accentColor, boolean lightMode) {
            super(ctx);
            this.kind = kind;
            this.active = active;
            this.accentColor = accentColor;
            this.lightMode = lightMode;
            this.d = ctx.getResources().getDisplayMetrics().density;
            bdP.setStyle(Paint.Style.STROKE);
            bdP.setStrokeWidth(Math.max(1f, d * 0.9f));
            fgP.setStyle(Paint.Style.STROKE);
            fgP.setStrokeWidth(Math.max(1.2f, d * 1.4f));
            fgP.setStrokeCap(Paint.Cap.ROUND);
            fgP.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float rad = d * 8f;
            rf.set(d * 0.8f, d * 0.8f, w - d * 0.8f, h - d * 0.8f);
            bgP.setColor(active ? (lightMode ? 0xFFEFF6FF : 0xFF1E222B) : (lightMode ? 0xFFF4F4F5 : 0xFF16171B));
            c.drawRoundRect(rf, rad, rad, bgP);
            bdP.setColor(active ? Art.alpha(accentColor, 0x99) : (lightMode ? 0xFFE4E4E7 : 0xFF26272C));
            c.drawRoundRect(rf, rad, rad, bdP);

            float cx = w * 0.5f, cy = h * 0.5f;
            int ink = active ? (lightMode ? 0xFF09090B : 0xFFF8FAFC) : (lightMode ? 0xFF71717A : 0xFF788296);
            fgP.setColor(ink);
            if ("github".equals(kind)) {
                // Clean </> code brackets glyph
                Path p = new Path();
                p.moveTo(cx - d * 3.8f, cy - d * 3f);
                p.lineTo(cx - d * 7.2f, cy);
                p.lineTo(cx - d * 3.8f, cy + d * 3f);
                p.moveTo(cx + d * 3.8f, cy - d * 3f);
                p.lineTo(cx + d * 7.2f, cy);
                p.lineTo(cx + d * 3.8f, cy + d * 3f);
                p.moveTo(cx + d * 1.4f, cy - d * 4.5f);
                p.lineTo(cx - d * 1.4f, cy + d * 4.5f);
                c.drawPath(p, fgP);
            } else if ("linkedin".equals(kind)) {
                Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
                tp.setColor(ink);
                tp.setTextSize(d * 13f);
                tp.setTypeface(Typeface.DEFAULT_BOLD);
                tp.setTextAlign(Paint.Align.CENTER);
                float ty = cy - (tp.descent() + tp.ascent()) * 0.5f;
                c.drawText("in", cx, ty, tp);
            } else if ("web".equals(kind)) {
                c.drawCircle(cx, cy, d * 6.8f, fgP);
                c.drawLine(cx - d * 6.8f, cy, cx + d * 6.8f, cy, fgP);
                RectF ov = new RectF(cx - d * 3.2f, cy - d * 6.8f, cx + d * 3.2f, cy + d * 6.8f);
                c.drawOval(ov, fgP);
            } else {
                // Email envelope
                RectF er = new RectF(cx - d * 7.5f, cy - d * 5.2f, cx + d * 7.5f, cy + d * 5.2f);
                c.drawRoundRect(er, d * 1.5f, d * 1.5f, fgP);
                Path p = new Path();
                p.moveTo(er.left + d, er.top + d);
                p.lineTo(cx, cy + d * 1.2f);
                p.lineTo(er.right - d, er.top + d);
                c.drawPath(p, fgP);
            }

            if (active) {
                dotP.setColor(lightMode ? 0xFF059669 : 0xFF34D399);
                c.drawCircle(w - d * 5f, d * 5f, d * 2.3f, dotP);
            }
        }
    }
}
