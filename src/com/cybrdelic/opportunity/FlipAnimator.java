package com.cybrdelic.opportunity;

import android.animation.ValueAnimator;
import android.graphics.Rect;
import android.os.Build;
import android.transition.ChangeBounds;
import android.transition.ChangeClipBounds;
import android.transition.ChangeTransform;
import android.transition.Fade;
import android.transition.TransitionManager;
import android.transition.TransitionSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;
import java.util.HashMap;
import java.util.Map;

/**
 * Dedicated 120Hz FLIP (First -> Last -> Invert -> Play) Layout & Shared-Element Animation Engine.
 * Powers fluid spring-like layout morphing across filter chips, toggles, tabs, accordions,
 * drawers, and card -> full-bleed Detail / Analytics Deep-Dive shared-element transitions.
 */
final class FlipAnimator {
    static final int FLIP_KEY_TAG = 0x7F0A0042;
    private static final int FLIP_CROSS_TAG = 0x7F0A0043;
    private static final PathInterpolator FLUID_CURVE = new PathInterpolator(0.22f, 1f, 0.36f, 1f);
    private static final PathInterpolator EXIT_CURVE = new PathInterpolator(0.4f, 0f, 0.2f, 1f);
    private static final PathInterpolator SPRING_CURVE = new PathInterpolator(0.28f, 1.22f, 0.52f, 1f);

    private FlipAnimator() {}

    /** Assign a stable FLIP identity key to any view (even across ListView recycling or rebuilds). */
    static void setKey(View v, String key) {
        if (v != null) v.setTag(FLIP_KEY_TAG, key);
    }

    /** FIRST: Snapshot direct children's bounds keyed by FLIP_KEY_TAG before mutating data/views. */
    static Map<String, Rect> captureKeyedBounds(ViewGroup container) {
        Map<String, Rect> out = new HashMap<>();
        if (container == null) return out;
        int n = container.getChildCount();
        for (int i = 0; i < n; i++) {
            View c = container.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) continue;
            Object k = c.getTag(FLIP_KEY_TAG);
            if (k instanceof String) {
                int tx = Math.round(c.getTranslationX());
                int ty = Math.round(c.getTranslationY());
                out.put((String) k, new Rect(c.getLeft() + tx, c.getTop() + ty, c.getRight() + tx, c.getBottom() + ty));
            }
        }
        return out;
    }

    /** FIRST (deep): Snapshot keyed descendants relative to container (e.g. wrapped skill chips across rows). */
    static Map<String, Rect> captureKeyedBoundsDeep(ViewGroup container) {
        Map<String, Rect> out = new HashMap<>();
        if (container == null) return out;
        int[] rootLoc = new int[2];
        container.getLocationInWindow(rootLoc);
        collectDeepBounds(container, rootLoc, out);
        return out;
    }

    private static void collectDeepBounds(ViewGroup vg, int[] rootLoc, Map<String, Rect> out) {
        int n = vg.getChildCount();
        int[] cLoc = new int[2];
        for (int i = 0; i < n; i++) {
            View c = vg.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) continue;
            Object k = c.getTag(FLIP_KEY_TAG);
            if (k instanceof String) {
                c.getLocationInWindow(cLoc);
                int l = cLoc[0] - rootLoc[0];
                int t = cLoc[1] - rootLoc[1];
                out.put((String) k, new Rect(l, t, l + c.getWidth(), t + c.getHeight()));
            } else if (c instanceof ViewGroup) {
                collectDeepBounds((ViewGroup) c, rootLoc, out);
            }
        }
    }

    /** LAST -> INVERT -> PLAY for direct children inside any ViewGroup or recycled ListView. */
    static void playKeyedFlip(final ViewGroup container, final Map<String, Rect> firstBounds, final long durationMs) {
        if (container == null || firstBounds == null || firstBounds.isEmpty()) return;
        container.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                container.getViewTreeObserver().removeOnPreDrawListener(this);
                int n = container.getChildCount();
                long enterDur = Math.min(220L, durationMs);
                for (int i = 0; i < n; i++) {
                    View c = container.getChildAt(i);
                    if (c == null || c.getVisibility() != View.VISIBLE) continue;
                    Object k = c.getTag(FLIP_KEY_TAG);
                    if (!(k instanceof String)) continue;
                    Rect old = firstBounds.get((String) k);
                    c.animate().cancel();
                    if (old != null) {
                        float dx = old.left - c.getLeft();
                        float dy = old.top - c.getTop();
                        if (Math.abs(dx) > 1f || Math.abs(dy) > 1f) {
                            c.setTranslationX(dx);
                            c.setTranslationY(dy);
                            c.animate()
                                .translationX(0f).translationY(0f)
                                .setDuration(durationMs)
                                .setInterpolator(FLUID_CURVE)
                                .start();
                        }
                    } else {
                        c.setAlpha(0f);
                        c.setTranslationY(14f);
                        c.setScaleX(0.97f);
                        c.setScaleY(0.97f);
                        c.animate()
                            .alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
                            .setDuration(enterDur)
                            .setInterpolator(FLUID_CURVE)
                            .start();
                    }
                }
                return true;
            }
        });
    }

    /** LAST -> INVERT -> PLAY for nested keyed views (e.g. chips gliding diagonally between rows). */
    static void playKeyedFlipDeep(final ViewGroup container, final Map<String, Rect> firstBounds, final long durationMs) {
        if (container == null || firstBounds == null || firstBounds.isEmpty()) return;
        container.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                container.getViewTreeObserver().removeOnPreDrawListener(this);
                int[] rootLoc = new int[2];
                container.getLocationInWindow(rootLoc);
                applyDeepFlip(container, rootLoc, firstBounds, durationMs);
                return true;
            }
        });
    }

    private static void applyDeepFlip(ViewGroup vg, int[] rootLoc, Map<String, Rect> firstBounds, long durationMs) {
        int n = vg.getChildCount();
        int[] cLoc = new int[2];
        long enterDur = Math.min(220L, durationMs);
        for (int i = 0; i < n; i++) {
            View c = vg.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) continue;
            Object k = c.getTag(FLIP_KEY_TAG);
            if (k instanceof String) {
                Rect old = firstBounds.get((String) k);
                c.animate().cancel();
                if (old != null) {
                    c.getLocationInWindow(cLoc);
                    int curL = cLoc[0] - rootLoc[0];
                    int curT = cLoc[1] - rootLoc[1];
                    float dx = old.left - curL;
                    float dy = old.top - curT;
                    if (Math.abs(dx) > 1f || Math.abs(dy) > 1f) {
                        c.setTranslationX(c.getTranslationX() + dx);
                        c.setTranslationY(c.getTranslationY() + dy);
                        c.animate()
                            .translationX(0f).translationY(0f)
                            .setDuration(durationMs)
                            .setInterpolator(FLUID_CURVE)
                            .start();
                    }
                } else {
                    c.setAlpha(0f);
                    c.setTranslationY(10f);
                    c.setScaleX(0.92f);
                    c.setScaleY(0.92f);
                    c.animate()
                        .alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
                        .setDuration(enterDur)
                        .setInterpolator(SPRING_CURVE)
                        .start();
                }
            } else if (c instanceof ViewGroup) {
                applyDeepFlip((ViewGroup) c, rootLoc, firstBounds, durationMs);
            }
        }
    }

    /** Glide any segmented thumb/underline to a target tab with smooth width morphing + 120Hz spring X. */
    static void slideThumb(final View thumb, final View target, final int leftOffsetPx, final boolean animate) {
        if (thumb == null || target == null) return;
        final int targetW = target.getWidth();
        if (targetW <= 0) return;
        final float targetX = target.getLeft() - leftOffsetPx;
        final ViewGroup.LayoutParams lp = thumb.getLayoutParams();
        if (!animate || !thumb.isAttachedToWindow()) {
            if (lp != null && lp.width != targetW) {
                lp.width = targetW;
                thumb.setLayoutParams(lp);
            }
            thumb.setTranslationX(targetX);
            return;
        }
        if (lp != null) {
            final int startW = lp.width > 0 ? lp.width : targetW;
            if (Math.abs(startW - targetW) > 1) {
                Object oldVa = thumb.getTag(FLIP_KEY_TAG);
                if (oldVa instanceof ValueAnimator) ((ValueAnimator) oldVa).cancel();
                ValueAnimator va = ValueAnimator.ofInt(startW, targetW);
                va.setDuration(220L);
                va.setInterpolator(FLUID_CURVE);
                va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override public void onAnimationUpdate(ValueAnimator anim) {
                        lp.width = (Integer) anim.getAnimatedValue();
                        thumb.requestLayout();
                    }
                });
                thumb.setTag(FLIP_KEY_TAG, va);
                va.start();
            } else if (lp.width != targetW) {
                lp.width = targetW;
                thumb.requestLayout();
            }
        }
        thumb.animate().cancel();
        RadarSpring.springTranslate(thumb, targetX, 0f, 540f, 35f);
    }

    /** Paired directional horizontal cross-slide between outgoing & incoming primary tabs. */
    static void crossSlideTabs(final View outgoing, final View incoming, final int dir, final float distPx) {
        if (outgoing != null && outgoing != incoming) {
            outgoing.animate().cancel();
            outgoing.setTag(FLIP_CROSS_TAG, Boolean.FALSE);
            outgoing.setVisibility(View.VISIBLE);
            outgoing.animate()
                .translationX(-dir * distPx * 0.45f)
                .alpha(0f)
                .setDuration(170L)
                .setInterpolator(EXIT_CURVE)
                .withLayer()
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        if (!Boolean.TRUE.equals(outgoing.getTag(FLIP_CROSS_TAG))) {
                            outgoing.setVisibility(View.GONE);
                        }
                        outgoing.setAlpha(1f);
                        outgoing.setTranslationX(0f);
                    }
                })
                .start();
        }
        if (incoming != null) {
            incoming.animate().cancel();
            incoming.setTag(FLIP_CROSS_TAG, Boolean.TRUE);
            incoming.setVisibility(View.VISIBLE);
            incoming.setTranslationX(dir * distPx);
            incoming.setScaleX(1f);
            incoming.setScaleY(1f);
            incoming.setAlpha(0f);
            incoming.animate()
                .translationX(0f)
                .alpha(1f)
                .setDuration(230L)
                .setInterpolator(FLUID_CURVE)
                .withLayer()
                .start();
        }
    }

    /** Crisp directional content slide for horizontal sub-tabs, lenses, and detail prev/next navigation. */
    static void directionalSlide(final View v, final int dir, final float distPx, final long durationMs) {
        if (v == null) return;
        v.animate().cancel();
        v.setTranslationX(dir * distPx);
        v.setAlpha(0.25f);
        v.animate()
            .translationX(0f)
            .alpha(1f)
            .setDuration(durationMs)
            .setInterpolator(FLUID_CURVE)
            .withLayer()
            .start();
    }

    /** Begin a native ChangeBounds + ChangeTransform + Fade FLIP layout transition on any container. */
    static void begin(ViewGroup container, long durationMs) {
        if (container == null || Build.VERSION.SDK_INT < 21) return;
        try {
            TransitionSet ts = new TransitionSet()
                .setOrdering(TransitionSet.ORDERING_TOGETHER)
                .addTransition(new ChangeBounds())
                .addTransition(new ChangeTransform())
                .addTransition(new ChangeClipBounds())
                .addTransition(new Fade(Fade.IN | Fade.OUT))
                .setDuration(durationMs)
                .setInterpolator(FLUID_CURVE);
            TransitionManager.beginDelayedTransition(container, ts);
        } catch (Throwable ignored) {}
    }

    static void begin(ViewGroup container) {
        begin(container, 240L);
    }

    /** Capture screen bounds of a tapped card/view for shared-element FLIP morphing. */
    static Rect captureRect(View v) {
        Rect r = new Rect();
        if (v == null) return r;
        int[] loc = new int[2];
        v.getLocationOnScreen(loc);
        r.set(loc[0], loc[1], loc[0] + v.getWidth(), loc[1] + v.getHeight());
        return r;
    }

    /** Smooth native bottom-sheet entrance transition rising cleanly from the bottom edge. */
    static void sheetIn(final View sheet, final float slideDpPx, final long durationMs) {
        if (sheet == null) return;
        sheet.animate().cancel();
        sheet.setTranslationY(slideDpPx);
        sheet.setScaleX(1f);
        sheet.setScaleY(1f);
        sheet.setAlpha(0.25f);
        sheet.animate()
            .translationY(0f)
            .alpha(1f)
            .setDuration(durationMs)
            .setInterpolator(FLUID_CURVE)
            .withLayer()
            .start();
    }

    /** Smooth native bottom-sheet dismissal transition sliding down gracefully. */
    static void sheetOut(final View sheet, final float slideDpPx, final long durationMs, final Runnable onEnd) {
        if (sheet == null) {
            if (onEnd != null) onEnd.run();
            return;
        }
        sheet.animate().cancel();
        sheet.animate()
            .translationY(slideDpPx)
            .alpha(0f)
            .setDuration(durationMs)
            .setInterpolator(EXIT_CURVE)
            .withLayer()
            .withEndAction(onEnd)
            .start();
    }

    /**
     * Play a true First-Last-Invert-Play shared-element morph from a tapped source card rect
     * into a full-bleed target sheet/page.
     */
    static void morphInFromRect(final View target, final Rect sourceRect, final long durationMs) {
        if (target == null) return;
        final long dur = Math.max(220L, Math.min(310L, durationMs));
        target.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                target.getViewTreeObserver().removeOnPreDrawListener(this);
                int tw = target.getWidth();
                int th = target.getHeight();
                if (sourceRect != null && !sourceRect.isEmpty() && tw > 0 && th > 0) {
                    int[] tLoc = new int[2];
                    target.getLocationOnScreen(tLoc);
                    float dx = sourceRect.centerX() - (tLoc[0] + tw * 0.5f);
                    float dy = sourceRect.centerY() - (tLoc[1] + th * 0.5f);
                    float sx = Math.max(0.92f, Math.min(0.99f, (float) sourceRect.width() / (float) tw));
                    float sy = Math.max(0.24f, Math.min(0.90f, (float) sourceRect.height() / (float) th));
                    target.setPivotX(tw * 0.5f);
                    target.setPivotY(th * 0.5f);
                    target.setTranslationX(dx * 0.35f);
                    target.setTranslationY(dy);
                    target.setScaleX(sx);
                    target.setScaleY(sy);
                    target.setAlpha(0.45f);
                } else {
                    target.setTranslationY(110f);
                    target.setScaleX(0.95f);
                    target.setScaleY(0.95f);
                    target.setAlpha(0.45f);
                }
                target.animate()
                    .translationX(0f).translationY(0f)
                    .scaleX(1f).scaleY(1f)
                    .alpha(1f)
                    .setDuration(dur)
                    .setInterpolator(FLUID_CURVE)
                    .withLayer()
                    .start();
                return true;
            }
        });
    }

    /** Reverse FLIP morph from full-bleed page back into its origin card rect. */
    static void morphOutToRect(final View target, final Rect sourceRect, final long durationMs, final Runnable onEnd) {
        if (target == null) {
            if (onEnd != null) onEnd.run();
            return;
        }
        final long dur = Math.max(170L, Math.min(230L, durationMs));
        int tw = target.getWidth();
        int th = target.getHeight();
        if (sourceRect != null && !sourceRect.isEmpty() && tw > 0 && th > 0) {
            int[] tLoc = new int[2];
            target.getLocationOnScreen(tLoc);
            float dx = (sourceRect.centerX() - (tLoc[0] + tw * 0.5f)) * 0.35f;
            float dy = sourceRect.centerY() - (tLoc[1] + th * 0.5f);
            float sx = Math.max(0.92f, Math.min(0.99f, (float) sourceRect.width() / (float) tw));
            float sy = Math.max(0.24f, Math.min(0.90f, (float) sourceRect.height() / (float) th));
            target.animate()
                .translationX(dx).translationY(dy)
                .scaleX(sx).scaleY(sy)
                .alpha(0f)
                .setDuration(dur)
                .setInterpolator(EXIT_CURVE)
                .withLayer()
                .withEndAction(onEnd)
                .start();
        } else {
            target.animate()
                .translationY(110f).scaleX(0.95f).scaleY(0.95f).alpha(0f)
                .setDuration(dur)
                .setInterpolator(EXIT_CURVE)
                .withLayer()
                .withEndAction(onEnd)
                .start();
        }
    }

    /** Crisp directional slide + fade reveal when switching between primary tabs or lenses. */
    static void revealTab(View tabView, int dir) {
        if (tabView == null) return;
        tabView.animate().cancel();
        tabView.setTranslationX(dir * 42f);
        tabView.setScaleX(1f);
        tabView.setScaleY(1f);
        tabView.setAlpha(0f);
        tabView.animate()
            .translationX(0f).alpha(1f)
            .setDuration(220L)
            .setInterpolator(FLUID_CURVE)
            .withLayer()
            .start();
    }

    /** Subtle stagger reveal for editorial non-ListView containers without excessive FBO allocations. */
    static void staggerChildren(ViewGroup container, long stepDelayMs, float slidePx) {
        if (container == null || container instanceof android.widget.AbsListView) return;
        int n = Math.min(container.getChildCount(), 6);
        long step = 14L;
        for (int i = 0; i < n; i++) {
            View child = container.getChildAt(i);
            if (child == null || child.getVisibility() != View.VISIBLE) continue;
            child.animate().cancel();
            child.setAlpha(0.40f);
            child.setTranslationY(slidePx);
            child.setScaleX(1f);
            child.setScaleY(1f);
            child.animate()
                .alpha(1f).translationY(0f)
                .setStartDelay(i * step)
                .setDuration(200L)
                .setInterpolator(FLUID_CURVE)
                .start();
        }
    }

    /** Subtle tactile spring settle on swatch/pill/chip/CTA interaction. */
    static void pop(View v) {
        if (v == null) return;
        v.animate().cancel();
        v.setScaleX(0.94f);
        v.setScaleY(0.94f);
        v.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(170L)
            .setInterpolator(SPRING_CURVE)
            .start();
    }
}
