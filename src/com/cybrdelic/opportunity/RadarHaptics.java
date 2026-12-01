package com.cybrdelic.opportunity;

import android.content.Context;
import android.os.Build;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.HapticFeedbackConstants;
import android.view.View;

/**
 * Composed linear-actuator haptic signatures tuned for Opportunity Radar:
 * card triage swipes, pull-to-refresh ratchets, tab snaps, and radar scan completion.
 */
final class RadarHaptics {
    private final Vibrator vibrator;
    private final boolean hasPrimitives;
    private long lastTickMs;

    RadarHaptics(Context ctx) {
        Vibrator v = null;
        if (Build.VERSION.SDK_INT >= 31) {
            VibratorManager vm = (VibratorManager) ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            if (vm != null) v = vm.getDefaultVibrator();
        } else {
            v = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
        }
        vibrator = (v != null && v.hasVibrator()) ? v : null;
        boolean prims = false;
        if (vibrator != null && Build.VERSION.SDK_INT >= 30) {
            try {
                boolean[] sup = vibrator.arePrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_CLICK,
                    VibrationEffect.Composition.PRIMITIVE_TICK);
                prims = sup != null && sup.length >= 2 && (sup[0] || sup[1]);
            } catch (Exception ignored) {}
        }
        hasPrimitives = prims;
    }

    void touchDown(View v) {
        if (!playPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.34f)) {
            fallback(v, HapticFeedbackConstants.CLOCK_TICK);
        }
    }

    void tick(View v) {
        if (!playPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.56f)) {
            fallback(v, HapticFeedbackConstants.VIRTUAL_KEY);
        }
    }

    void swipeArm(View v) {
        if (!playPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f)) {
            fallback(v, HapticFeedbackConstants.CONFIRM);
        }
    }

    void pullRatchet(View v, float tension01) {
        long now = System.currentTimeMillis();
        if (now - lastTickMs < 38) return;
        lastTickMs = now;
        float s = 0.28f + 0.52f * Math.max(0f, Math.min(1f, tension01));
        if (!playPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, s)) {
            fallback(v, HapticFeedbackConstants.CLOCK_TICK);
        }
    }

    void saveChime(View v, boolean saved) {
        if (vibrator != null && hasPrimitives && Build.VERSION.SDK_INT >= 30) {
            try {
                VibrationEffect.Composition c = VibrationEffect.startComposition();
                if (saved) {
                    c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.45f, 0);
                    c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.65f, 18);
                } else {
                    c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, 0.45f, 0);
                }
                vibrate(c.compose());
                return;
            } catch (Exception ignored) {}
        }
        fallback(v, HapticFeedbackConstants.CONFIRM);
    }

    void dismissThud(View v) {
        if (vibrator != null && hasPrimitives && Build.VERSION.SDK_INT >= 30) {
            try {
                VibrationEffect.Composition c = VibrationEffect.startComposition();
                c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, 0.52f, 0);
                c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.36f, 14);
                vibrate(c.compose());
                return;
            } catch (Exception ignored) {}
        }
        fallback(v, HapticFeedbackConstants.VIRTUAL_KEY);
    }

    void scanComplete(View v) {
        if (vibrator != null && hasPrimitives && Build.VERSION.SDK_INT >= 30) {
            try {
                VibrationEffect.Composition c = VibrationEffect.startComposition();
                c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.35f, 0);
                c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.62f, 24);
                vibrate(c.compose());
                return;
            } catch (Exception ignored) {}
        }
        fallback(v, HapticFeedbackConstants.CONFIRM);
    }

    void launch(View v) {
        if (vibrator != null && hasPrimitives && Build.VERSION.SDK_INT >= 30) {
            try {
                VibrationEffect.Composition c = VibrationEffect.startComposition();
                c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.48f, 0);
                c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.66f, 16);
                vibrate(c.compose());
                return;
            } catch (Exception ignored) {}
        }
        fallback(v, HapticFeedbackConstants.VIRTUAL_KEY);
    }

    private boolean playPrimitive(int primitive, float scale) {
        if (vibrator == null || !hasPrimitives || Build.VERSION.SDK_INT < 30) return false;
        try {
            VibrationEffect fx = VibrationEffect.startComposition()
                .addPrimitive(primitive, Math.max(0.1f, Math.min(1f, scale)), 0)
                .compose();
            vibrate(fx);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void vibrate(VibrationEffect fx) {
        if (vibrator == null) return;
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                vibrator.vibrate(fx, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH));
            } else {
                vibrator.vibrate(fx);
            }
        } catch (Exception ignored) {}
    }

    private void fallback(View v, int code) {
        if (v != null) {
            v.performHapticFeedback(code, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
        }
    }
}
