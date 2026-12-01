package com.cybrdelic.opportunity;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RecordingCanvas;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.os.Build;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;

/**
 * Photorealistic Liquid-Glass Optical Lens Container (AGSL RuntimeShader + RenderNode VRAM cache).
 * Renders physical rounded-capsule SDF bevel normals, Fresnel grazing reflections,
 * directional overhead specular rim highlight, subtle prismatic edge dispersion,
 * and bottom internal refracted caustic glow at locked 120Hz.
 */
final class GlassDockView extends FrameLayout {
    private static final String GLASS_DARK_AGSL =
        "uniform float2 iResolution;" +
        "uniform float iRadius;" +
        "float hash(float2 p) { return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453); }" +
        "float sdRoundBox(float2 p, float2 b, float r) {" +
        "  float2 q = abs(p) - b + r;" +
        "  return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;" +
        "}" +
        "half4 main(float2 fragCoord) {" +
        "  float2 halfSize = iResolution * 0.5;" +
        "  float2 p = fragCoord - halfSize;" +
        "  float r = min(iRadius, min(halfSize.x, halfSize.y) - 1.0);" +
        "  float d = sdRoundBox(p, halfSize - 1.0, r);" +
        "  if (d > 1.0) return half4(0.0);" +
        "  float2 uv = fragCoord / iResolution;" +
        "  // Analytical SDF gradient for curved glass bevel normal\n" +
        "  float eps = 1.5;" +
        "  float gx = sdRoundBox(p + float2(eps, 0.0), halfSize - 1.0, r) - sdRoundBox(p - float2(eps, 0.0), halfSize - 1.0, r);" +
        "  float gy = sdRoundBox(p + float2(0.0, eps), halfSize - 1.0, r) - sdRoundBox(p - float2(0.0, eps), halfSize - 1.0, r);" +
        "  float2 grad = normalize(float2(gx, gy) + 1e-5);" +
        "  float edgeDist = clamp(-d, 0.0, 26.0);" +
        "  float bevelT = 1.0 - smoothstep(0.0, 18.0, edgeDist);" +
        "  float3 N = normalize(float3(grad * bevelT * 0.92, sqrt(max(0.05, 1.0 - bevelT * bevelT * 0.85))));" +
        "  float3 V = float3(0.0, 0.0, 1.0);" +
        "  float fresnel = pow(1.0 - max(dot(N, V), 0.0), 2.4);" +
        "  // Primary overhead skylight direction (top-left)\n" +
        "  float3 L1 = normalize(float3(-0.32, -0.82, 0.48));" +
        "  float3 H1 = normalize(L1 + V);" +
        "  float specTop = pow(max(dot(N, H1), 0.0), 22.0) * (0.45 + 0.55 * (1.0 - uv.y));" +
        "  // Secondary cool-sapphire grazing light (right)\n" +
        "  float3 L2 = normalize(float3(0.65, -0.30, 0.68));" +
        "  float3 H2 = normalize(L2 + V);" +
        "  float specRight = pow(max(dot(N, H2), 0.0), 16.0);" +
        "  // Internal bottom refracted caustic bounce (light exiting lower glass bevel)\n" +
        "  float bottomCaustic = smoothstep(0.55, 1.0, uv.y) * smoothstep(14.0, 1.5, edgeDist) * (0.35 + 0.65 * (1.0 - abs(uv.x - 0.5) * 1.4));" +
        "  // Sharp 1.5px optical specular rim\n" +
        "  float rim = smoothstep(3.2, 0.0, edgeDist);" +
        "  float topRimMask = clamp(0.28 + 0.95 * max(0.0, -grad.y), 0.0, 1.0);" +
        "  // Subtle chromatic dispersion along beveled perimeter\n" +
        "  float3 prism = float3(" +
        "    smoothstep(5.0, 0.8, edgeDist) * max(0.0, -grad.x * 0.5 - grad.y * 0.7)," +
        "    smoothstep(4.5, 0.5, edgeDist) * 0.45," +
        "    smoothstep(5.5, 0.6, edgeDist) * max(0.0, grad.x * 0.6 - grad.y * 0.5 + 0.25)" +
        "  );" +
        "  // Smoked sapphire-obsidian optical glass body\n" +
        "  float3 body = mix(float3(0.11, 0.14, 0.22), float3(0.045, 0.055, 0.095), uv.y);" +
        "  // Subtle overhead studio reflection sheet across upper 42% of glass\n" +
        "  float sheen = smoothstep(0.46, 0.0, uv.y) * 0.13 * (1.0 - abs(uv.x - 0.36) * 0.7);" +
        "  float3 col = body" +
        "    + float3(0.92, 0.95, 1.00) * (sheen + specTop * 0.75 + rim * topRimMask * 0.52)" +
        "    + float3(0.38, 0.62, 1.00) * (fresnel * 0.28 + specRight * 0.32)" +
        "    + float3(0.64, 0.52, 0.98) * (bottomCaustic * 0.30)" +
        "    + prism * 0.22;" +
        "  float grain = (hash(fragCoord) - 0.5) * 0.012;" +
        "  col = clamp(col + grain, 0.0, 1.0);" +
        "  float aa = 1.0 - smoothstep(-0.75, 0.75, d);" +
        "  float alpha = clamp((0.86 + fresnel * 0.12 + rim * 0.12) * aa, 0.0, 1.0);" +
        "  return half4(half3(col * alpha), half(alpha));" +
        "}";

    private static final String GLASS_LIGHT_AGSL =
        "uniform float2 iResolution;" +
        "uniform float iRadius;" +
        "float hash(float2 p) { return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453); }" +
        "float sdRoundBox(float2 p, float2 b, float r) {" +
        "  float2 q = abs(p) - b + r;" +
        "  return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;" +
        "}" +
        "half4 main(float2 fragCoord) {" +
        "  float2 halfSize = iResolution * 0.5;" +
        "  float2 p = fragCoord - halfSize;" +
        "  float r = min(iRadius, min(halfSize.x, halfSize.y) - 1.0);" +
        "  float d = sdRoundBox(p, halfSize - 1.0, r);" +
        "  if (d > 1.0) return half4(0.0);" +
        "  float2 uv = fragCoord / iResolution;" +
        "  float eps = 1.5;" +
        "  float gx = sdRoundBox(p + float2(eps, 0.0), halfSize - 1.0, r) - sdRoundBox(p - float2(eps, 0.0), halfSize - 1.0, r);" +
        "  float gy = sdRoundBox(p + float2(0.0, eps), halfSize - 1.0, r) - sdRoundBox(p - float2(0.0, eps), halfSize - 1.0, r);" +
        "  float2 grad = normalize(float2(gx, gy) + 1e-5);" +
        "  float edgeDist = clamp(-d, 0.0, 24.0);" +
        "  float bevelT = 1.0 - smoothstep(0.0, 16.0, edgeDist);" +
        "  float3 N = normalize(float3(grad * bevelT * 0.9, sqrt(max(0.06, 1.0 - bevelT * bevelT * 0.82))));" +
        "  float3 V = float3(0.0, 0.0, 1.0);" +
        "  float fresnel = pow(1.0 - max(dot(N, V), 0.0), 2.2);" +
        "  float rim = smoothstep(3.0, 0.0, edgeDist);" +
        "  float topRim = clamp(0.35 + 0.85 * max(0.0, -grad.y), 0.0, 1.0);" +
        "  float sheen = smoothstep(0.45, 0.0, uv.y) * 0.22;" +
        "  float3 body = mix(float3(0.99, 0.985, 0.975), float3(0.92, 0.93, 0.96), uv.y);" +
        "  float3 col = body + float3(1.0) * (sheen + rim * topRim * 0.35) - float3(0.14, 0.16, 0.22) * (fresnel * 0.22 * max(0.0, grad.y));" +
        "  col = clamp(col + (hash(fragCoord) - 0.5) * 0.006, 0.0, 1.0);" +
        "  float aa = 1.0 - smoothstep(-0.75, 0.75, d);" +
        "  float alpha = clamp((0.82 + rim * 0.12) * aa, 0.0, 1.0);" +
        "  return half4(half3(col * alpha), half(alpha));" +
        "}";

    private RenderNode glassNode;
    private int nodeW, nodeH;
    private boolean nodeLight;
    private boolean lightMode;
    private float cornerRadiusPx;
    private final Paint fallbackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    GlassDockView(Context ctx, boolean light, final float radiusPx) {
        super(ctx);
        this.lightMode = light;
        this.cornerRadiusPx = radiusPx;
        setWillNotDraw(false);
        setBackgroundColor(Color.TRANSPARENT);
        setElevation(ctx.getResources().getDisplayMetrics().density * 14f);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), cornerRadiusPx);
            }
        });
        setClipToOutline(true);
    }

    void setLightMode(boolean light) {
        if (this.lightMode == light) return;
        this.lightMode = light;
        glassNode = null;
        invalidate();
    }

    private void ensureGlassNode(int w, int h) {
        if (Build.VERSION.SDK_INT < 33) return;
        if (glassNode != null && nodeW == w && nodeH == h && nodeLight == lightMode) return;
        try {
            if (glassNode == null) glassNode = new RenderNode("liquidGlassDock");
            glassNode.setPosition(0, 0, w, h);
            RecordingCanvas rc = glassNode.beginRecording(w, h);
            RuntimeShader rs = new RuntimeShader(lightMode ? GLASS_LIGHT_AGSL : GLASS_DARK_AGSL);
            rs.setFloatUniform("iResolution", (float) w, (float) h);
            rs.setFloatUniform("iRadius", cornerRadiusPx);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(rs);
            rc.drawRect(0, 0, w, h, p);
            glassNode.endRecording();
            glassNode.setUseCompositingLayer(true, null);
            nodeW = w;
            nodeH = h;
            nodeLight = lightMode;
        } catch (Throwable t) {
            glassNode = null;
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (Build.VERSION.SDK_INT >= 33 && c.isHardwareAccelerated()) {
            ensureGlassNode(w, h);
            if (glassNode != null && glassNode.hasDisplayList()) {
                c.drawRenderNode(glassNode);
                return;
            }
        }
        fallbackPaint.setColor(lightMode ? 0xD8FAF9F6 : 0xCC121726);
        c.drawRoundRect(0, 0, w, h, cornerRadiusPx, cornerRadiusPx, fallbackPaint);
    }
}
