package com.cybrdelic.opportunity;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RecordingCanvas;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

/**
 * Flagship Hardware-Accelerated Volumetric Multi-Bounce GPU Global Illumination Backdrop.
 * Supports 7 curated GI atmospheres (Black GI, Cobalt GI, Emerald GI, Amber GI, Crimson GI,
 * Violet GI, and Light GI) driven by a single uniform-parameterized AGSL RuntimeShader
 * cached in a RenderNode VRAM compositing layer for locked 120Hz scrolling.
 */
final class RadarBackdropView extends View {
    private static final String GI_SHADER_AGSL =
        "uniform float2 iResolution;" +
        "uniform float3 uBase;" +
        "uniform float3 uKey;" +
        "uniform float3 uBounce1;" +
        "uniform float3 uBounce2;" +
        "uniform float uLightMix;" +
        "uniform float uShaftBoost;" +
        "float hash(float2 p) { return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453); }" +
        "half4 main(float2 fragCoord) {" +
        "  float2 uv = fragCoord / iResolution;" +
        "  float aspect = iResolution.x / max(1.0, iResolution.y);" +
        "  float2 p = float2((uv.x - 0.5) * aspect, uv.y);" +
        "  // 1. Diagonal overhead volumetric skylight shaft\n" +
        "  float2 beamDir = normalize(float2(0.40, 0.92));" +
        "  float2 rel = p - float2(-0.24 * aspect, -0.06);" +
        "  float along = max(0.0, dot(rel, beamDir));" +
        "  float across = length(rel - beamDir * along);" +
        "  float spread = 0.11 + along * 0.26;" +
        "  float shaft = exp(-(across * across) / (spread * spread)) * exp(-along * 2.5) * (0.15 * uShaftBoost);" +
        "  // 2. Soft zenith skylight bloom (top-left)\n" +
        "  float2 keyPos = float2(-0.32 * aspect, -0.08);" +
        "  float dKey = length(p - keyPos);" +
        "  float keyBloom = 0.11 / (1.0 + dKey * dKey * 14.0);" +
        "  // 3. Primary colored GI indirect wall bounce (mid-right edge)\n" +
        "  float2 skyPos = float2(0.58 * aspect, 0.36);" +
        "  float dSky = length(p - skyPos);" +
        "  float skyBounce = 0.16 / (1.0 + dSky * dSky * 11.5);" +
        "  // 4. Secondary indirect floor bounce (bottom-left edge)\n" +
        "  float2 floorPos = float2(-0.50 * aspect, 0.94);" +
        "  float dFloor = length(p - floorPos);" +
        "  float floorBounce = 0.12 / (1.0 + dFloor * dFloor * 13.0);" +
        "  float3 col;" +
        "  if (uLightMix > 0.5) {" +
        "    col = mix(uBase, uBounce1, clamp(skyBounce * 0.65, 0.0, 0.44));" +
        "    col = mix(col, uKey, clamp(shaft + keyBloom * 0.55, 0.0, 0.42));" +
        "    col = mix(col, uBounce2, clamp(floorBounce * 0.42, 0.0, 0.22));" +
        "  } else {" +
        "    float vig = 1.0 - smoothstep(0.38, 1.25, length(float2((uv.x - 0.5) * 1.15, (uv.y - 0.48) * 1.05))) * 0.30;" +
        "    col = (uBase + uKey * (shaft + keyBloom * 0.50) + uBounce1 * (skyBounce * 0.85) + uBounce2 * (floorBounce * 0.78)) * vig;" +
        "    col = col / (1.0 + col * 0.25);" +
        "  }" +
        "  float grain = (hash(fragCoord) - 0.5) * (uLightMix > 0.5 ? 0.007 : 0.009);" +
        "  return half4(half3(clamp(col + grain, 0.0, 1.0)), 1.0);" +
        "}";

    private RenderNode giNode;
    private int nodeW, nodeH;
    private String nodeTheme = "";
    private boolean nodeDirty = true;

    private final Paint fallbackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean scanning;
    private boolean lightMode;
    private String themeId = "cobalt_gi";
    private int fallbackBase = 0xFF06080F;
    private int fallbackGlow1 = 0x3EC2D0FF;
    private int fallbackGlow2 = 0x402E64FF;
    private int scanLineColor = 0xFFA5B4FC;
    private long scanStartMs;

    RadarBackdropView(Context ctx) {
        super(ctx);
        linePaint.setColor(0xFFA5B4FC);
    }

    void setTheme(String id, boolean light) {
        String safe = (id == null || id.isEmpty()) ? (light ? "light_gi" : "cobalt_gi") : id;
        if (safe.equals(themeId) && lightMode == light) return;
        themeId = safe;
        lightMode = light;
        float[][] p = themeUniforms(safe);
        fallbackBase = Math.round(p[4][0]) != 0 ? 0xFFEEEDE9 : rgbToInt(p[0]);
        fallbackGlow1 = rgbToAlphaInt(p[1], light ? 0x5A : 0x3A);
        fallbackGlow2 = rgbToAlphaInt(p[2], light ? 0x3C : 0x42);
        scanLineColor = light ? 0xFF18181B : rgbToInt(p[2]);
        linePaint.setColor(scanLineColor);
        nodeDirty = true;
        invalidate();
    }

    void setLightMode(boolean light) {
        setTheme(light ? "light_gi" : ("light_gi".equals(themeId) ? "cobalt_gi" : themeId), light);
    }

    private static float[][] themeUniforms(String id) {
        // [0]=base, [1]=key, [2]=bounce1, [3]=bounce2, [4]={lightMix, shaftBoost, 0}
        if ("abyss_gi".equals(id)) {
            return new float[][]{
                {0.000f, 0.000f, 0.000f},
                {0.50f, 0.50f, 0.50f},
                {0.05f, 0.05f, 0.05f},
                {0.04f, 0.04f, 0.04f},
                {0f, 0.55f, 0f}
            };
        } else if ("black_gi".equals(id)) {
            return new float[][]{
                {0.052f, 0.053f, 0.058f},
                {0.92f, 0.92f, 0.94f},
                {0.24f, 0.24f, 0.27f},
                {0.16f, 0.16f, 0.18f},
                {0f, 1.15f, 0f}
            };
        } else if ("emerald_gi".equals(id)) {
            return new float[][]{
                {0.001f, 0.004f, 0.003f},
                {0.72f, 0.98f, 0.88f},
                {0.08f, 0.78f, 0.56f},
                {0.10f, 0.52f, 0.68f},
                {0f, 0.95f, 0f}
            };
        } else if ("amber_gi".equals(id)) {
            return new float[][]{
                {0.005f, 0.003f, 0.001f},
                {1.00f, 0.88f, 0.66f},
                {0.92f, 0.58f, 0.16f},
                {0.68f, 0.30f, 0.22f},
                {0f, 0.98f, 0f}
            };
        } else if ("crimson_gi".equals(id)) {
            return new float[][]{
                {0.005f, 0.002f, 0.003f},
                {1.00f, 0.80f, 0.86f},
                {0.88f, 0.20f, 0.38f},
                {0.54f, 0.18f, 0.62f},
                {0f, 0.95f, 0f}
            };
        } else if ("violet_gi".equals(id)) {
            return new float[][]{
                {0.004f, 0.002f, 0.005f},
                {0.88f, 0.84f, 1.00f},
                {0.58f, 0.28f, 0.96f},
                {0.22f, 0.56f, 0.96f},
                {0f, 0.98f, 0f}
            };
        } else if ("light_gi".equals(id)) {
            return new float[][]{
                {0.940f, 0.936f, 0.926f},
                {1.00f, 0.96f, 0.88f},
                {0.80f, 0.87f, 0.98f},
                {0.90f, 0.86f, 0.96f},
                {1f, 1.00f, 0f}
            };
        }
        // Default: cobalt_gi
        return new float[][]{
            {0.003f, 0.004f, 0.008f},
            {0.76f, 0.82f, 1.00f},
            {0.20f, 0.44f, 1.00f},
            {0.56f, 0.30f, 0.88f},
            {0f, 0.95f, 0f}
        };
    }

    private static int rgbToInt(float[] c) {
        int r = Math.max(0, Math.min(255, Math.round(c[0] * 255f)));
        int g = Math.max(0, Math.min(255, Math.round(c[1] * 255f)));
        int b = Math.max(0, Math.min(255, Math.round(c[2] * 255f)));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int rgbToAlphaInt(float[] c, int a) {
        return (a << 24) | (rgbToInt(c) & 0x00FFFFFF);
    }

    void setLightFocus(float nx, float ny) {}

    void setScanning(boolean on) {
        if (scanning == on) return;
        scanning = on;
        if (on) {
            scanStartMs = SystemClock.uptimeMillis();
            postInvalidateOnAnimation();
        } else {
            invalidate();
        }
    }

    private void ensureGiNode(int w, int h) {
        if (Build.VERSION.SDK_INT < 33) return;
        if (giNode != null && !nodeDirty && nodeW == w && nodeH == h && themeId.equals(nodeTheme)) {
            return;
        }
        try {
            if (giNode == null) giNode = new RenderNode("giBackdrop");
            int rw = Math.max(64, w / 2);
            int rh = Math.max(64, h / 2);
            giNode.setPosition(0, 0, rw, rh);
            giNode.setPivotX(0f);
            giNode.setPivotY(0f);
            giNode.setScaleX((float) w / (float) rw);
            giNode.setScaleY((float) h / (float) rh);
            RecordingCanvas rc = giNode.beginRecording(rw, rh);
            float[][] u = themeUniforms(themeId);
            RuntimeShader rs = new RuntimeShader(GI_SHADER_AGSL);
            rs.setFloatUniform("iResolution", (float) rw, (float) rh);
            rs.setFloatUniform("uBase", u[0][0], u[0][1], u[0][2]);
            rs.setFloatUniform("uKey", u[1][0], u[1][1], u[1][2]);
            rs.setFloatUniform("uBounce1", u[2][0], u[2][1], u[2][2]);
            rs.setFloatUniform("uBounce2", u[3][0], u[3][1], u[3][2]);
            rs.setFloatUniform("uLightMix", u[4][0]);
            rs.setFloatUniform("uShaftBoost", u[4][1]);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(rs);
            rc.drawRect(0, 0, rw, rh, p);
            giNode.endRecording();
            giNode.setUseCompositingLayer(true, null);
            nodeW = w;
            nodeH = h;
            nodeTheme = themeId;
            nodeDirty = false;
        } catch (Throwable t) {
            giNode = null;
        }
    }

    void drawStaticInto(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (Build.VERSION.SDK_INT >= 33 && c.isHardwareAccelerated()) {
            ensureGiNode(w, h);
            if (giNode != null && giNode.hasDisplayList()) {
                c.drawRenderNode(giNode);
                return;
            }
        }
        drawFallbackGi(c, w, h);
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        if (Build.VERSION.SDK_INT >= 33 && c.isHardwareAccelerated()) {
            ensureGiNode(w, h);
            if (giNode != null && giNode.hasDisplayList()) {
                c.drawRenderNode(giNode);
            } else {
                drawFallbackGi(c, w, h);
            }
        } else {
            drawFallbackGi(c, w, h);
        }

        if (scanning) {
            float phase = ((SystemClock.uptimeMillis() - scanStartMs) % 1400L) / 1400f;
            float segW = w * 0.30f;
            float x0 = -segW + (w + segW) * phase;
            float barH = getResources().getDisplayMetrics().density * 1.6f;
            int transCol = scanLineColor & 0x00FFFFFF;
            linePaint.setShader(new LinearGradient(x0, 0, x0 + segW, 0,
                new int[]{transCol, scanLineColor, transCol},
                null, Shader.TileMode.CLAMP));
            c.drawRect(x0, 0, x0 + segW, barH, linePaint);
            if (isAttachedToWindow()) postInvalidateOnAnimation();
        }
    }

    private void drawFallbackGi(Canvas c, int w, int h) {
        c.drawColor(fallbackBase);
        float r = Math.max(w, h) * 0.72f;
        fallbackPaint.setShader(new RadialGradient(
            w * 0.16f, h * 0.04f, r,
            fallbackGlow1, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, fallbackPaint);
        fallbackPaint.setShader(new RadialGradient(
            w * 0.92f, h * 0.45f, r * 0.72f,
            fallbackGlow2, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, fallbackPaint);
    }
}
