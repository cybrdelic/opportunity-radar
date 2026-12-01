package com.cybrdelic.opportunity;

import android.graphics.RenderEffect;
import android.graphics.RuntimeShader;
import android.os.Build;
import android.view.View;

/**
 * Ghost-Free 25-Tap Dense 5x5 Gaussian Crystal Liquid-Glass Optical RenderEffect (API 33+).
 * Eliminates the dotted ring-ghosting artifacts of sparse radial loops over high-contrast text,
 * producing silky, creamy frosted optical glass with curved-bevel Snell refraction,
 * subtle prismatic RGB edge dispersion, and a gossamer 1px Fresnel rim.
 */
final class LiquidGlassEffect {
    private static float[] sGlassTint = {0.055f, 0.055f, 0.060f};
    private static float[] sFresnelTint = {0.82f, 0.82f, 0.85f};
    private static int sThemeGen = 0;

    static void setThemeColors(int bgTop, int primary, boolean neutralMono) {
        if (neutralMono) {
            sGlassTint = new float[]{0.088f, 0.090f, 0.096f};
            sFresnelTint = new float[]{0.86f, 0.86f, 0.90f};
        } else {
            float br = ((bgTop >> 16) & 0xFF) / 255f;
            float bg = ((bgTop >> 8) & 0xFF) / 255f;
            float bb = (bgTop & 0xFF) / 255f;
            sGlassTint = new float[]{0.045f + br * 0.55f, 0.045f + bg * 0.55f, 0.050f + bb * 0.55f};
            float pr = ((primary >> 16) & 0xFF) / 255f;
            float pg = ((primary >> 8) & 0xFF) / 255f;
            float pb = (primary & 0xFF) / 255f;
            sFresnelTint = new float[]{0.35f + pr * 0.65f, 0.35f + pg * 0.65f, 0.35f + pb * 0.65f};
        }
        sThemeGen++;
    }

    private static final String LIQUID_GLASS_AGSL =
        "uniform shader content;" +
        "uniform float4 iDockRect;" +
        "uniform float iRadius;" +
        "uniform float iLightMode;" +
        "uniform float iEnabled;" +
        "uniform float3 iGlassTint;" +
        "uniform float3 iFresnelTint;" +
        "float hash(float2 p) { return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453); }" +
        "float ign(float2 p) { return fract(52.9829189 * fract(dot(p, float2(0.06711056, 0.00583715)))); }" +
        "float sdRoundBox(float2 p, float2 b, float r) {" +
        "  float2 q = abs(p) - b + r;" +
        "  return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;" +
        "}" +
        "half4 main(float2 fragCoord) {" +
        "  if (iEnabled < 0.5) return content.eval(fragCoord);" +
        "  float2 center = (iDockRect.xy + iDockRect.zw) * 0.5;" +
        "  float2 halfSize = (iDockRect.zw - iDockRect.xy) * 0.5;" +
        "  if (halfSize.x < 4.0 || halfSize.y < 4.0) return content.eval(fragCoord);" +
        "  float2 p = fragCoord - center;" +
        "  float r = min(iRadius, min(halfSize.x, halfSize.y) - 1.0);" +
        "  float d = sdRoundBox(p, halfSize, r);" +
        "  if (d > 0.0) {" +
        "    half4 base = content.eval(fragCoord);" +
        "    if (d < 44.0) {" +
        "      float2 sp = p - float2(0.0, 12.0);" +
        "      float sd = sdRoundBox(sp, halfSize - 2.0, r);" +
        "      float shadow = exp(-max(0.0, sd) * 0.085) * (iLightMode > 0.5 ? 0.14 : 0.56);" +
        "      return half4(base.rgb * half(1.0 - shadow), base.a);" +
        "    }" +
        "    return base;" +
        "  }" +
        "  float eps = 1.5;" +
        "  float gx = sdRoundBox(p + float2(eps, 0.0), halfSize, r) - sdRoundBox(p - float2(eps, 0.0), halfSize, r);" +
        "  float gy = sdRoundBox(p + float2(0.0, eps), halfSize, r) - sdRoundBox(p - float2(0.0, eps), halfSize, r);" +
        "  float2 grad = normalize(float2(gx, gy) + 1e-5);" +
        "  float edgeDist = clamp(-d, 0.0, 48.0);" +
        "  float bevelWidth = min(halfSize.y * 0.48, 30.0);" +
        "  float bevelT = 1.0 - smoothstep(0.0, bevelWidth, edgeDist);" +
        "  float bevelCurve = pow(bevelT, 1.9);" +
        "  float3 N = normalize(float3(grad * bevelCurve * 0.78, sqrt(max(0.14, 1.0 - bevelCurve * bevelCurve * 0.60))));" +
        "  float3 V = float3(0.0, 0.0, 1.0);" +
        "  float fresnel = pow(1.0 - max(dot(N, V), 0.0), 2.6);" +
        "  float2 uv = (fragCoord - iDockRect.xy) / max(float2(1.0), iDockRect.zw - iDockRect.xy);" +
        "  // Physical convex glass bevel refraction + gentle magnification\n" +
        "  float2 refractVec = -grad * (bevelCurve * 15.0) - (p / max(halfSize.y, 1.0)) * 2.8;" +
        "  float2 baseCoord = fragCoord + refractVec;" +
        "  float2 dispVec = grad * (bevelCurve * 4.2);" +
        "  // Dense jittered 7x7 Gaussian crystal kernel (~42px silky optical frost, ZERO dotted artifacts!)\n" +
        "  float stepPx = mix(6.4, 2.8, bevelCurve);" +
        "  float2 jit = (float2(ign(fragCoord), ign(fragCoord + 17.3)) - 0.5) * stepPx;" +
        "  float3 acc = float3(0.0);" +
        "  float wSum = 0.0;" +
        "  for (int ix = -3; ix <= 3; ix++) {" +
        "    for (int iy = -3; iy <= 3; iy++) {" +
        "      float fx = float(ix); float fy = float(iy);" +
        "      float wt = exp(-(fx * fx + fy * fy) * 0.16);" +
        "      float2 off = float2(fx, fy) * stepPx + jit;" +
        "      if (ix == 0 && iy == 0) {" +
        "        float rC = float(content.eval(baseCoord + jit - dispVec).r);" +
        "        float gC = float(content.eval(baseCoord + jit).g);" +
        "        float bC = float(content.eval(baseCoord + jit + dispVec).b);" +
        "        acc += float3(rC, gC, bC) * wt;" +
        "      } else {" +
        "        acc += float3(content.eval(baseCoord + off).rgb) * wt;" +
        "      }" +
        "      wSum += wt;" +
        "    }" +
        "  }" +
        "  float3 refracted = acc / wSum;" +
        "  // High-transmission sapphire crystal glass tint (lets GI skylight & feed glow through cleanly)\n" +
        "  float3 glassTint = iLightMode > 0.5 ? float3(0.985, 0.988, 0.996) : iGlassTint;" +
        "  float tintMix = iLightMode > 0.5 ? 0.54 : 0.50;" +
        "  float3 col = mix(refracted, glassTint, tintMix);" +
        "  // Crisp hairline studio specular rim & internal caustic glow\n" +
        "  float3 L1 = normalize(float3(-0.22, -0.90, 0.38));" +
        "  float3 H1 = normalize(L1 + V);" +
        "  float specTop = pow(max(dot(N, H1), 0.0), 36.0);" +
        "  float rim = smoothstep(2.2, 0.0, edgeDist);" +
        "  float topRimMask = clamp(0.20 + 0.90 * max(0.0, -grad.y), 0.0, 1.0);" +
        "  float bottomCaustic = smoothstep(0.62, 1.0, uv.y) * smoothstep(14.0, 1.5, edgeDist);" +
        "  float sheen = smoothstep(0.55, 0.0, uv.y) * (iLightMode > 0.5 ? 0.14 : 0.07);" +
        "  col += float3(0.98, 0.99, 1.00) * (sheen + specTop * 0.48 + rim * topRimMask * (iLightMode > 0.5 ? 0.52 : 0.44));" +
        "  col += iFresnelTint * (fresnel * (iLightMode > 0.5 ? 0.08 : 0.18) + bottomCaustic * (iLightMode > 0.5 ? 0.05 : 0.12));" +
        "  col += (hash(fragCoord) - 0.5) * 0.005;" +
        "  float aa = smoothstep(0.0, -1.5, d);" +
        "  half4 orig = content.eval(fragCoord);" +
        "  float3 finalRgb = mix(float3(orig.rgb), clamp(col, 0.0, 1.0), aa);" +
        "  return half4(half3(finalRgb), 1.0);" +
        "}";

    private static final String HEADER_GLASS_AGSL =
        "uniform shader content;" +
        "uniform float iHeaderBottom;" +
        "uniform float iLightMode;" +
        "float hash(float2 p) { return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453); }" +
        "float ign(float2 p) { return fract(52.9829189 * fract(dot(p, float2(0.06711056, 0.00583715)))); }" +
        "half4 main(float2 fragCoord) {" +
        "  if (iHeaderBottom <= 4.0) return content.eval(fragCoord);" +
        "  if (fragCoord.y <= iHeaderBottom) {" +
        "    float3 acc = float3(0.0);" +
        "    float wSum = 0.0;" +
        "    float stepPx = 6.8;" +
        "    float2 jit = (float2(hash(fragCoord), hash(fragCoord + 19.7)) - 0.5) * stepPx;" +
        "    for (int ix = -3; ix <= 3; ix++) {" +
        "      for (int iy = -3; iy <= 3; iy++) {" +
        "        float fx = float(ix); float fy = float(iy);" +
        "        float wt = exp(-(fx * fx + fy * fy) * 0.16);" +
        "        float2 sc = float2(fragCoord.x + fx * stepPx + jit.x, clamp(fragCoord.y + fy * stepPx + jit.y, 0.0, iHeaderBottom + 48.0));" +
        "        acc += float3(content.eval(sc).rgb) * wt;" +
        "        wSum += wt;" +
        "      }" +
        "    }" +
        "    float3 blurred = acc / wSum;" +
        "    float3 tint = iLightMode > 0.5 ? float3(0.975, 0.975, 0.985) : float3(0.048, 0.050, 0.060);" +
        "    float tMix = iLightMode > 0.5 ? 0.85 : 0.81;" +
        "    float3 col = mix(blurred, tint, tMix);" +
        "    float vNorm = clamp(fragCoord.y / max(iHeaderBottom, 1.0), 0.0, 1.0);" +
        "    float sheen = smoothstep(0.65, 0.0, vNorm) * (iLightMode > 0.5 ? 0.08 : 0.035);" +
        "    col += float3(1.0) * sheen + (hash(fragCoord) - 0.5) * 0.004;" +
        "    if (fragCoord.y >= iHeaderBottom - 1.2) {" +
        "      col = mix(col, iLightMode > 0.5 ? float3(0.0, 0.0, 0.0) : float3(1.0, 1.0, 1.0), iLightMode > 0.5 ? 0.08 : 0.14);" +
        "    }" +
        "    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);" +
        "  }" +
        "  half4 base = content.eval(fragCoord);" +
        "  float dist = fragCoord.y - iHeaderBottom;" +
        "  if (dist < 28.0) {" +
        "    float shadow = exp(-dist * 0.14) * (iLightMode > 0.5 ? 0.09 : 0.34);" +
        "    return half4(base.rgb * half(1.0 - shadow), base.a);" +
        "  }" +
        "  return base;" +
        "}";

    private static final java.util.WeakHashMap<View, Boolean> SPATIAL_BLUR_ACTIVE = new java.util.WeakHashMap<>();
    private static final java.util.WeakHashMap<View, Runnable> DOCK_UPDATER = new java.util.WeakHashMap<>();
    private static final java.util.WeakHashMap<View, boolean[]> DOCK_ACTIVE = new java.util.WeakHashMap<>();
    private static RenderEffect cachedDepthBlur;

    static void attachTopHeader(final View scrollScene, final View headerOverlay, final boolean lightMode) {
        if (Build.VERSION.SDK_INT < 33 || scrollScene == null || headerOverlay == null) return;
        final RuntimeShader[] cachedHdrShader = new RuntimeShader[1];
        final float[] lastH = {-1f, -1f};
        final boolean[] active = {false};
        final Runnable update = new Runnable() {
            @Override public void run() {
                if (headerOverlay.getVisibility() != View.VISIBLE || headerOverlay.getHeight() <= 0) {
                    if (active[0]) { scrollScene.setRenderEffect(null); active[0] = false; }
                    lastH[0] = -1f;
                    return;
                }
                try {
                    float hBot = headerOverlay.getBottom() - scrollScene.getTop();
                    float lm = lightMode ? 1f : 0f;
                    if (hBot <= 4f) return;
                    if (active[0] && hBot == lastH[0] && lm == lastH[1]) return;
                    lastH[0] = hBot; lastH[1] = lm;
                    if (cachedHdrShader[0] == null) cachedHdrShader[0] = new RuntimeShader(HEADER_GLASS_AGSL);
                    cachedHdrShader[0].setFloatUniform("iHeaderBottom", hBot);
                    cachedHdrShader[0].setFloatUniform("iLightMode", lm);
                    scrollScene.setRenderEffect(RenderEffect.createRuntimeShaderEffect(cachedHdrShader[0], "content"));
                    active[0] = true;
                } catch (Throwable ignored) {}
            }
        };
        View.OnLayoutChangeListener lcl = new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                if (l != ol || t != ot || r != or || b != ob) update.run();
            }
        };
        headerOverlay.addOnLayoutChangeListener(lcl);
        scrollScene.addOnLayoutChangeListener(lcl);
        headerOverlay.post(update);
    }

    static void attach(final View sceneRoot, final View dockView, final float radiusPx, final boolean lightMode) {
        if (Build.VERSION.SDK_INT < 33 || sceneRoot == null || dockView == null) return;
        final RuntimeShader[] cachedShader = new RuntimeShader[1];
        final int[] lastBounds = {Integer.MIN_VALUE, 0, 0, 0, -1, -1};
        final boolean[] active = {false};
        final Runnable update = new Runnable() {
            @Override public void run() {
                if (Boolean.TRUE.equals(SPATIAL_BLUR_ACTIVE.get(sceneRoot))) {
                    active[0] = false;
                    return;
                }
                if (dockView.getVisibility() != View.VISIBLE || dockView.getWidth() <= 0 || dockView.getHeight() <= 0) {
                    if (active[0]) { sceneRoot.setRenderEffect(null); active[0] = false; }
                    lastBounds[0] = Integer.MIN_VALUE;
                    return;
                }
                try {
                    int left = dockView.getLeft() - sceneRoot.getLeft();
                    int top = dockView.getTop() - sceneRoot.getTop();
                    int right = left + dockView.getWidth();
                    int bottom = top + dockView.getHeight();
                    int lmInt = lightMode ? 1 : 0;
                    if (active[0] && left == lastBounds[0] && top == lastBounds[1] && right == lastBounds[2]
                            && bottom == lastBounds[3] && lmInt == lastBounds[4] && sThemeGen == lastBounds[5]) {
                        return;
                    }
                    lastBounds[0] = left; lastBounds[1] = top; lastBounds[2] = right;
                    lastBounds[3] = bottom; lastBounds[4] = lmInt; lastBounds[5] = sThemeGen;
                    if (cachedShader[0] == null) cachedShader[0] = new RuntimeShader(LIQUID_GLASS_AGSL);
                    RuntimeShader rs = cachedShader[0];
                    rs.setFloatUniform("iDockRect", (float) left, (float) top, (float) right, (float) bottom);
                    rs.setFloatUniform("iRadius", radiusPx);
                    rs.setFloatUniform("iLightMode", (float) lmInt);
                    rs.setFloatUniform("iEnabled", 1f);
                    rs.setFloatUniform("iGlassTint", sGlassTint[0], sGlassTint[1], sGlassTint[2]);
                    rs.setFloatUniform("iFresnelTint", sFresnelTint[0], sFresnelTint[1], sFresnelTint[2]);
                    sceneRoot.setRenderEffect(RenderEffect.createRuntimeShaderEffect(rs, "content"));
                    active[0] = true;
                } catch (Throwable ignored) {}
            }
        };
        DOCK_UPDATER.put(sceneRoot, update);
        DOCK_ACTIVE.put(sceneRoot, active);
        View.OnLayoutChangeListener lcl = new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                if (l != ol || t != ot || r != or || b != ob) update.run();
            }
        };
        dockView.addOnLayoutChangeListener(lcl);
        sceneRoot.addOnLayoutChangeListener(lcl);
        dockView.post(update);
    }

    private static final android.view.animation.PathInterpolator DEPTH_CURVE =
        new android.view.animation.PathInterpolator(0.22f, 1f, 0.36f, 1f);

    static void applySpatialDepth(final View sceneRoot, final float depth01, final View fallbackDock, final float dockRadiusPx, final boolean lightMode) {
        if (sceneRoot == null) return;
        sceneRoot.animate().cancel();
        float d = Math.max(0f, Math.min(1f, depth01));
        float scale = 1f - d * 0.045f;
        sceneRoot.setScaleX(scale);
        sceneRoot.setScaleY(scale);
        sceneRoot.setAlpha(1f - d * 0.10f);
        syncDepthEffect(sceneRoot, d > 0.02f, fallbackDock, dockRadiusPx, lightMode);
    }

    static void animateSpatialDepth(final View sceneRoot, final float targetDepth01, final long durationMs,
                                    final View fallbackDock, final float dockRadiusPx, final boolean lightMode) {
        if (sceneRoot == null) return;
        float d = Math.max(0f, Math.min(1f, targetDepth01));
        float targetScale = 1f - d * 0.045f;
        float targetAlpha = 1f - d * 0.10f;
        sceneRoot.animate().cancel();
        syncDepthEffect(sceneRoot, d > 0.02f, fallbackDock, dockRadiusPx, lightMode);
        sceneRoot.animate()
            .scaleX(targetScale)
            .scaleY(targetScale)
            .alpha(targetAlpha)
            .setDuration(durationMs)
            .setInterpolator(DEPTH_CURVE)
            .start();
    }

    private static void syncDepthEffect(final View sceneRoot, boolean blurOn, final View fallbackDock, final float dockRadiusPx, final boolean lightMode) {
        if (Build.VERSION.SDK_INT < 31) return;
        if (blurOn) {
            if (!Boolean.TRUE.equals(SPATIAL_BLUR_ACTIVE.get(sceneRoot))) {
                SPATIAL_BLUR_ACTIVE.put(sceneRoot, Boolean.TRUE);
                boolean[] act = DOCK_ACTIVE.get(sceneRoot);
                if (act != null) act[0] = false;
                try {
                    if (cachedDepthBlur == null) {
                        RenderEffect b1 = RenderEffect.createBlurEffect(56f, 56f, android.graphics.Shader.TileMode.CLAMP);
                        RenderEffect b2 = RenderEffect.createBlurEffect(48f, 48f, android.graphics.Shader.TileMode.CLAMP);
                        cachedDepthBlur = RenderEffect.createChainEffect(b2, b1);
                    }
                    sceneRoot.setRenderEffect(cachedDepthBlur);
                } catch (Throwable ignored) {}
            }
        } else {
            if (Boolean.TRUE.equals(SPATIAL_BLUR_ACTIVE.get(sceneRoot))) {
                SPATIAL_BLUR_ACTIVE.put(sceneRoot, Boolean.FALSE);
                sceneRoot.setRenderEffect(null);
                boolean[] act = DOCK_ACTIVE.get(sceneRoot);
                if (act != null) act[0] = false;
                Runnable reapply = DOCK_UPDATER.get(sceneRoot);
                if (reapply != null) {
                    reapply.run();
                } else if (fallbackDock != null && fallbackDock.getVisibility() == View.VISIBLE) {
                    attach(sceneRoot, fallbackDock, dockRadiusPx, lightMode);
                }
            }
        }
    }
}
