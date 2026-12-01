package com.cybrdelic.opportunity;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;

/**
 * Apple Liquid Glass optical surface Drawable (upgraded with Antigravity Mobile's AGSL shader).
 * Evaluates exact rounded-rect SDF refraction on Android 13+ (API 33+) with 3D Fresnel dome,
 * studio softbox reflection band, chromatic inner bevel caustic, and thin-film spectral
 * diffraction iridescence (clean gradient multi-pass fallback on API 29-32).
 */
final class GlassSurfaceDrawable extends Drawable {
    private static final String AGSL_LIQUID_GLASS =
        "uniform float2 uSize;\n" +
        "uniform float4 uRadii;\n" +
        "uniform float4 uFill;\n" +
        "uniform float4 uHighlight;\n" +
        "uniform float4 uBounce;\n" +
        "uniform float4 uRimTop;\n" +
        "uniform float4 uRimBot;\n" +
        "uniform float  uDensity;\n" +
        "uniform float  uStrokePx;\n" +
        "uniform float  uPressed;\n" +
        "uniform float  uLightMode;\n" +
        "\n" +
        "float sdRoundBox(float2 p, float2 b, float4 r) {\n" +
        "    float2 rSide = (p.x > 0.0) ? float2(r.y, r.z) : float2(r.x, r.w);\n" +
        "    float rad = (p.y > 0.0) ? rSide.y : rSide.x;\n" +
        "    float2 q = abs(p) - b + rad;\n" +
        "    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;\n" +
        "}\n" +
        "\n" +
        "half4 main(float2 fragCoord) {\n" +
        "    float2 halfSize = max(uSize * 0.5, float2(1.0, 1.0));\n" +
        "    float2 p = fragCoord - halfSize;\n" +
        "    float maxR = min(halfSize.x, halfSize.y);\n" +
        "    float4 rr = clamp(uRadii, 0.0, maxR);\n" +
        "    float d = sdRoundBox(p, halfSize, rr);\n" +
        "\n" +
        "    float aa = smoothstep(0.9, -0.75, d);\n" +
        "    if (aa <= 0.001) return half4(0.0);\n" +
        "\n" +
        "    float2 uv = fragCoord / max(uSize, float2(1.0, 1.0));\n" +
        "    float rimDepth = max(0.0, -d);\n" +
        "    float bevelW = clamp(12.0 * uDensity, 3.0, maxR * 0.5);\n" +
        "    float t = clamp(rimDepth / max(bevelW, 1.0), 0.0, 1.0);\n" +
        "    float edgeFactor = 1.0 - t;\n" +
        "\n" +
        "    float eps = 1.5;\n" +
        "    float dx = sdRoundBox(p + float2(eps, 0.0), halfSize, rr) - sdRoundBox(p - float2(eps, 0.0), halfSize, rr);\n" +
        "    float dy = sdRoundBox(p + float2(0.0, eps), halfSize, rr) - sdRoundBox(p - float2(0.0, eps), halfSize, rr);\n" +
        "    float2 g = float2(dx, dy);\n" +
        "    float2 grad = g / max(length(g), 0.0001);\n" +
        "    float3 N = normalize(float3(grad * pow(edgeFactor, 1.15) * 0.88, mix(1.0, 0.36, pow(edgeFactor, 1.4))));\n" +
        "\n" +
        "    float3 bodyCol = mix(uFill.rgb * (uLightMode > 0.5 ? 1.03 : 1.04),\n" +
        "                         uFill.rgb * (uLightMode > 0.5 ? 0.96 : 0.78),\n" +
        "                         clamp(uv.y, 0.0, 1.0));\n" +
        "    float bodyAlpha = clamp(uFill.a + uPressed * 0.09, 0.0, 0.98);\n" +
        "\n" +
        "    float fresnel = 0.03 + 0.97 * pow(1.0 - clamp(N.z, 0.0, 1.0), 3.0);\n" +
        "    float3 R = reflect(float3(0.0, 0.0, -1.0), N);\n" +
        "    float studioBand = exp(-pow((R.y + 0.36) * 3.5, 2.0)) * clamp(0.72 - abs(R.x) * 0.45, 0.0, 1.0);\n" +
        "    float meniscus = exp(-rimDepth / max(2.0 * uDensity, 1.0))\n" +
        "                   * exp(-pow(uv.y / 0.26, 2.0))\n" +
        "                   * (0.45 + 0.55 * sin(clamp(uv.x, 0.0, 1.0) * 3.14159));\n" +
        "    float sheen = clamp(1.0 - (uv.x * 0.55 + uv.y * 0.92), 0.0, 1.0);\n" +
        "    sheen = pow(sheen, 2.2) * (uLightMode > 0.5 ? 0.16 : 0.06);\n" +
        "\n" +
        "    float phase = dot(grad, float2(1.3, 0.9)) * 4.2 + edgeFactor * 6.0 + (uv.x * 2.2 - uv.y * 1.4);\n" +
        "    float3 spectral = 0.5 + 0.5 * cos(phase + float3(0.0, 2.094, 4.188));\n" +
        "    float bevelBand = exp(-pow((rimDepth - 3.2 * uDensity) / max(3.0 * uDensity, 1.0), 2.0));\n" +
        "    float topLeftDir = clamp(0.68 - uv.x * 0.42 - uv.y * 0.54, 0.0, 1.0);\n" +
        "    float botRightDir = clamp(uv.x * 0.52 + uv.y * 0.48 - 0.36, 0.0, 1.0);\n" +
        "    float3 innerCaustic = (uHighlight.rgb + spectral * 0.12) * bevelBand * topLeftDir * (uLightMode > 0.5 ? 0.26 : 0.14)\n" +
        "                        + (uBounce.rgb + spectral * 0.10) * bevelBand * botRightDir * 0.15;\n" +
        "\n" +
        "    float rimMask = smoothstep(uStrokePx * 0.82 + 0.6, 0.0, rimDepth);\n" +
        "    float rimDir = clamp(1.0 - (uv.x * 0.46 + uv.y * 0.62), 0.12, 1.0);\n" +
        "    float bounceRimDir = clamp((uv.x * 0.58 + uv.y * 0.68) - 0.58, 0.0, 1.0);\n" +
        "    float3 rimRgb = mix(uRimBot.rgb, uRimTop.rgb, rimDir) + uBounce.rgb * (bounceRimDir * 0.18) + spectral * (fresnel * 0.14);\n" +
        "    float rimAlpha = clamp(mix(uRimBot.a, uRimTop.a, rimDir) + bounceRimDir * 0.08, 0.0, 0.55);\n" +
        "\n" +
        "    float3 glassCol = bodyCol\n" +
        "                    + uHighlight.rgb * (sheen + fresnel * (0.10 + 0.24 * studioBand) + meniscus * uHighlight.a * (0.55 + uPressed * 0.28))\n" +
        "                    + innerCaustic\n" +
        "                    + spectral * (pow(edgeFactor, 1.8) * fresnel * 0.12)\n" +
        "                    + uBounce.rgb * (pow(clamp(uv.x * 0.45 + uv.y * 0.55, 0.0, 1.0), 2.2) * uBounce.a * 0.28);\n" +
        "    glassCol = mix(glassCol, rimRgb, rimMask * rimAlpha);\n" +
        "    float finalA = clamp(max(bodyAlpha, rimMask * rimAlpha) * aa, 0.0, 1.0);\n" +
        "    glassCol = clamp(glassCol, 0.0, 1.0);\n" +
        "    return half4(half3(glassCol * finalA), half(finalA));\n" +
        "}\n";

    private static int sTintTop = 0x5217171A;
    private static int sTintBot = 0x420A0A0C;
    private static int sRimTop = 0x3CFFFFFF;
    private static int sCardTop = 0x6A19191E;
    private static int sCardMid = 0x56101014;
    private static int sCardBot = 0x6E08080A;
    private static int sActiveTop = 0xF5F4F4F6;
    private static int sActiveBot = 0xEEE4E4E7;
    private static int sBounceAccent = 0x4894A3B8;
    private static int sThemeGen = 0;

    static void setThemeSurface(int bgTop, int primary, boolean neutralMono) {
        if (neutralMono) {
            sTintTop = 0x72222229;
            sTintBot = 0x5C15151B;
            sRimTop = 0x42FFFFFF;
            sCardTop = 0x8C202026;
            sCardMid = 0x7A16161B;
            sCardBot = 0x8E0C0C10;
            sActiveTop = 0xF5F4F4F6;
            sActiveBot = 0xEEE4E4E7;
            sBounceAccent = 0x38D4D4D8;
        } else {
            sTintTop = Art.alpha(Art.mix(0xFF16161C, bgTop, 0.45f), 0x58);
            sTintBot = Art.alpha(Art.mix(0xFF0A0A0F, bgTop, 0.45f), 0x46);
            sRimTop = Art.alpha(primary, 0x48);
            sCardTop = Art.alpha(Art.mix(0xFF181820, bgTop, 0.50f), 0x86);
            sCardMid = Art.alpha(Art.mix(0xFF101016, bgTop, 0.50f), 0x74);
            sCardBot = Art.alpha(Art.mix(0xFF08080C, bgTop, 0.50f), 0x8A);
            sActiveTop = 0xF5F4F4F8;
            sActiveBot = Art.mix(0xFFECEEF6, primary, 0.14f);
            sBounceAccent = Art.alpha(primary, 0x42);
        }
        sThemeGen++;
    }

    private final boolean lightMode;
    private final boolean active;
    private final boolean frostedCard;
    private final float radiusPx;
    private final float density;

    private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheenP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final RectF sheenR = new RectF();

    private final Paint agslPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private RuntimeShader runtimeShader;
    private boolean useAgsl = false;
    private boolean pressed = false;
    private int lastW = -1;
    private int lastH = -1;
    private int lastGen = -1;
    private boolean lastPressed = false;

    GlassSurfaceDrawable(boolean lightMode, boolean active, float radiusPx, float density) {
        this(lightMode, active, false, radiusPx, density);
    }

    GlassSurfaceDrawable(boolean lightMode, boolean active, boolean frostedCard, float radiusPx, float density) {
        this.lightMode = lightMode;
        this.active = active;
        this.frostedCard = frostedCard;
        this.radiusPx = radiusPx;
        this.density = density;
        rimP.setStyle(Paint.Style.STROKE);
        rimP.setStrokeWidth(Math.max(1f, density * 0.75f));
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                this.runtimeShader = new RuntimeShader(AGSL_LIQUID_GLASS);
                this.agslPaint.setShader(this.runtimeShader);
                this.useAgsl = true;
            } catch (Throwable ignored) {
                this.runtimeShader = null;
                this.useAgsl = false;
            }
        }
    }

    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    protected boolean onStateChange(int[] state) {
        boolean isPressed = false;
        if (state != null) {
            for (int s : state) {
                if (s == android.R.attr.state_pressed) { isPressed = true; break; }
            }
        }
        if (isPressed != pressed) {
            pressed = isPressed;
            invalidateSelf();
            return true;
        }
        return false;
    }

    private static void setRgba(RuntimeShader sh, String name, int color) {
        if (Build.VERSION.SDK_INT >= 33 && sh != null) {
            sh.setFloatUniform(
                name,
                Color.red(color) / 255f,
                Color.green(color) / 255f,
                Color.blue(color) / 255f,
                Color.alpha(color) / 255f
            );
        }
    }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        int w = b.width();
        int h = b.height();
        if (w <= 0 || h <= 0) return;

        if (useAgsl && runtimeShader != null && Build.VERSION.SDK_INT >= 33 && c.isHardwareAccelerated()) {
            try {
                if (w != lastW || h != lastH || sThemeGen != lastGen || pressed != lastPressed) {
                    lastW = w;
                    lastH = h;
                    lastGen = sThemeGen;
                    lastPressed = pressed;

                    int fillC, hiC, bounceC, rimTopC, rimBotC;
                    if (active) {
                        fillC = lightMode ? 0xEE18181B : sActiveTop;
                        hiC = lightMode ? 0x48FFFFFF : 0x80FFFFFF;
                        bounceC = lightMode ? 0x220F172A : sBounceAccent;
                        rimTopC = lightMode ? 0x48FFFFFF : 0xEEFFFFFF;
                        rimBotC = lightMode ? 0x18FFFFFF : 0x44FFFFFF;
                    } else if (frostedCard) {
                        fillC = lightMode ? 0xE6FFFFFF : sCardMid;
                        hiC = lightMode ? 0x60FFFFFF : 0x38FFFFFF;
                        bounceC = sBounceAccent;
                        rimTopC = lightMode ? 0x260F172A : sRimTop;
                        rimBotC = lightMode ? 0x100F172A : 0x18FFFFFF;
                    } else {
                        fillC = lightMode ? 0xBAFFFFFF : sTintTop;
                        hiC = lightMode ? 0x70FFFFFF : 0x3CFFFFFF;
                        bounceC = sBounceAccent;
                        rimTopC = lightMode ? 0xDDFFFFFF : sRimTop;
                        rimBotC = lightMode ? 0x220F172A : 0x16FFFFFF;
                    }

                    float rad = Math.min(radiusPx, Math.min(w, h) * 0.5f);
                    runtimeShader.setFloatUniform("uSize", (float) w, (float) h);
                    runtimeShader.setFloatUniform("uRadii", rad, rad, rad, rad);
                    setRgba(runtimeShader, "uFill", fillC);
                    setRgba(runtimeShader, "uHighlight", hiC);
                    setRgba(runtimeShader, "uBounce", bounceC);
                    setRgba(runtimeShader, "uRimTop", rimTopC);
                    setRgba(runtimeShader, "uRimBot", rimBotC);
                    runtimeShader.setFloatUniform("uDensity", density);
                    runtimeShader.setFloatUniform("uStrokePx", Math.max(1f, density * 0.9f));
                    runtimeShader.setFloatUniform("uPressed", pressed ? 1f : 0f);
                    runtimeShader.setFloatUniform("uLightMode", lightMode ? 1f : 0f);
                }
                c.save();
                c.translate(b.left, b.top);
                c.drawRect(0f, 0f, w, h, agslPaint);
                c.restore();
                return;
            } catch (Throwable ignored) {
                useAgsl = false;
            }
        }

        // Vector fallback on API 29-32 or software canvas
        float pad = Math.max(0.5f, density * 0.4f);
        r.set(b.left + pad, b.top + pad, b.right - pad, b.bottom - pad);
        float rad = Math.min(radiusPx, Math.min(r.width(), r.height()) * 0.5f);

        if (frostedCard && !active) {
            if (lightMode) {
                fillP.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                    new int[]{0xE8FFFFFF, 0xDCF4F4F8}, null, Shader.TileMode.CLAMP));
                c.drawRoundRect(r, rad, rad, fillP);
                rimP.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                    0x20000000, 0x0C000000, Shader.TileMode.CLAMP));
                c.drawRoundRect(r, rad, rad, rimP);
            } else {
                fillP.setShader(new LinearGradient(r.left, r.top, r.right * 0.35f + r.left * 0.65f, r.bottom,
                    new int[]{sCardTop, sCardMid, sCardBot},
                    new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
                c.drawRoundRect(r, rad, rad, fillP);
                float sheenH = Math.min(r.height() * 0.28f, density * 64f);
                sheenR.set(r.left, r.top, r.right, r.top + sheenH);
                sheenP.setShader(new LinearGradient(0, r.top, 0, r.top + sheenH,
                    0x1EFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                c.save();
                c.clipRect(sheenR);
                c.drawRoundRect(r, rad, rad, sheenP);
                c.restore();
                rimP.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                    sRimTop, 0x16FFFFFF, Shader.TileMode.CLAMP));
                c.drawRoundRect(r, rad, rad, rimP);
            }
            return;
        }

        int topCol, botCol, strokeTop, strokeBot;
        if (active) {
            if (lightMode) {
                topCol = 0xF218181B; botCol = 0xF509090B;
                strokeTop = 0x48FFFFFF; strokeBot = 0x10FFFFFF;
            } else {
                topCol = sActiveTop; botCol = sActiveBot;
                strokeTop = 0xFFFFFFFF; strokeBot = 0x44FFFFFF;
            }
        } else {
            if (lightMode) {
                topCol = 0xC8FFFFFF; botCol = 0xA8F1F2F6;
                strokeTop = 0xDDFFFFFF; strokeBot = 0x1C0F172A;
            } else {
                topCol = sTintTop; botCol = sTintBot;
                strokeTop = sRimTop; strokeBot = 0x16FFFFFF;
            }
        }

        fillP.setShader(new LinearGradient(0, r.top, 0, r.bottom, topCol, botCol, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, fillP);
        rimP.setShader(new LinearGradient(0, r.top, 0, r.bottom, strokeTop, strokeBot, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, rimP);
    }

    @Override public void setAlpha(int alpha) { fillP.setAlpha(alpha); rimP.setAlpha(alpha); agslPaint.setAlpha(alpha); }
    @Override public void setColorFilter(ColorFilter cf) { fillP.setColorFilter(cf); agslPaint.setColorFilter(cf); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
