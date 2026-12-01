package com.cybrdelic.opportunity;

import android.view.Choreographer;
import android.view.View;
import java.util.WeakHashMap;

/**
 * 120 Hz Choreographer-driven damped harmonic spring animations for cards,
 * swipe snap-back, bottom sheets, and pill pops.
 */
final class RadarSpring {
    private static final WeakHashMap<View, State> STATES = new WeakHashMap<>();

    private static final class State {
        int scaleGen, transGen;
        float scaleVel, txVel, tyVel;
    }

    private RadarSpring() {}

    private static State state(View v) {
        State s = STATES.get(v);
        if (s == null) { s = new State(); STATES.put(v, s); }
        return s;
    }

    static void pop(View v, float startScale) {
        if (v == null) return;
        v.setScaleX(startScale);
        v.setScaleY(startScale);
        springScale(v, 1f, 820f, 30f);
    }

    static void springScale(final View v, final float target, final float stiffness, final float damping) {
        if (v == null) return;
        final State st = state(v);
        final int gen = ++st.scaleGen;
        final long[] last = { System.nanoTime() };
        Choreographer.getInstance().postFrameCallback(new Choreographer.FrameCallback() {
            public void doFrame(long frameTimeNanos) {
                if (st.scaleGen != gen || !v.isAttachedToWindow()) return;
                long now = System.nanoTime();
                float dt = Math.min(0.032f, Math.max(0.001f, (now - last[0]) / 1_000_000_000f));
                last[0] = now;
                float cur = v.getScaleX();
                float a = -stiffness * (cur - target) - damping * st.scaleVel;
                st.scaleVel += a * dt;
                float next = cur + st.scaleVel * dt;
                v.setScaleX(next);
                v.setScaleY(next);
                if (Math.abs(next - target) < 0.002f && Math.abs(st.scaleVel) < 0.02f) {
                    v.setScaleX(target);
                    v.setScaleY(target);
                    st.scaleVel = 0f;
                } else {
                    Choreographer.getInstance().postFrameCallback(this);
                }
            }
        });
    }

    static void springTranslate(final View v, final float targetX, final float targetY,
                                final float stiffness, final float damping) {
        if (v == null) return;
        final State st = state(v);
        final int gen = ++st.transGen;
        final long[] last = { System.nanoTime() };
        Choreographer.getInstance().postFrameCallback(new Choreographer.FrameCallback() {
            public void doFrame(long frameTimeNanos) {
                if (st.transGen != gen || !v.isAttachedToWindow()) return;
                long now = System.nanoTime();
                float dt = Math.min(0.032f, Math.max(0.001f, (now - last[0]) / 1_000_000_000f));
                last[0] = now;
                float cx = v.getTranslationX(), cy = v.getTranslationY();
                float ax = -stiffness * (cx - targetX) - damping * st.txVel;
                float ay = -stiffness * (cy - targetY) - damping * st.tyVel;
                st.txVel += ax * dt;
                st.tyVel += ay * dt;
                float nx = cx + st.txVel * dt;
                float ny = cy + st.tyVel * dt;
                v.setTranslationX(nx);
                v.setTranslationY(ny);
                if (Math.abs(nx - targetX) < 0.4f && Math.abs(ny - targetY) < 0.4f
                        && Math.abs(st.txVel) < 8f && Math.abs(st.tyVel) < 8f) {
                    v.setTranslationX(targetX);
                    v.setTranslationY(targetY);
                    st.txVel = 0f; st.tyVel = 0f;
                } else {
                    Choreographer.getInstance().postFrameCallback(this);
                }
            }
        });
    }
}
