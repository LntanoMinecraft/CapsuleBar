package com.circular.evox;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RecordingCanvas;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.ScrollView;

/**
 * 顶部状态栏与顶栏无硬边渐进式模糊遮罩（零第三方依赖）：
 * - API 33+：AGSL 2-Pass 可分离可变半径模糊（沿 Y 轴从顶部连续衰减至 0）+ cubic ease-out 顶部色罩
 * - API 31–32（或 AGSL 异常降级）：3 层硬件高斯模糊金字塔（6dp / 14dp / 22dp）+ 10-stop cubic ease-out 羽化
 * - 软渲染兜底：10-stop 平滑非线性渐变蒙版
 */
public class TopBarBlurView extends View {

    // AGSL Pass 1：水平 13-tap 可分离高斯模糊，半径随 Y 轴连续平滑衰减至 0
    private static final String AGSL_PROG_BLUR_H =
            "uniform shader content;\n"
                    + "uniform float2 resolution;\n"
                    + "uniform float solidEnd;\n"
                    + "uniform float maxRadius;\n"
                    + "half4 main(float2 fragCoord) {\n"
                    + "  float denom = max(resolution.y - solidEnd, 1.0);\n"
                    + "  float u = clamp((fragCoord.y - solidEnd) / denom, 0.0, 1.0);\n"
                    + "  float s = u * u * (3.0 - 2.0 * u);\n"
                    + "  float r = maxRadius * pow(max(1.0 - s, 0.0001), 1.8);\n"
                    + "  if (r < 0.25) {\n"
                    + "    float2 p0 = clamp(fragCoord, float2(0.5), resolution - float2(0.5));\n"
                    + "    return content.eval(p0);\n"
                    + "  }\n"
                    + "  float sigma = max(r * 0.48, 0.5);\n"
                    + "  float inv2s2 = 1.0 / (2.0 * sigma * sigma);\n"
                    + "  half4 sum = half4(0.0);\n"
                    + "  float wsum = 0.0;\n"
                    + "  float stepPx = r / 6.0;\n"
                    + "  for (int i = -6; i <= 6; i++) {\n"
                    + "    float fi = float(i);\n"
                    + "    float d = fi * stepPx;\n"
                    + "    float w = exp(-(d * d) * inv2s2);\n"
                    + "    float2 p = clamp(fragCoord + float2(d, 0.0), float2(0.5), resolution - float2(0.5));\n"
                    + "    sum += content.eval(p) * half(w);\n"
                    + "    wsum += w;\n"
                    + "  }\n"
                    + "  return sum / half(max(wsum, 0.0001));\n"
                    + "}\n";

    // AGSL Pass 2：垂直 13-tap 可分离高斯模糊 + cubic ease-out 顶部表面色罩 + 底部尾段柔和淡出
    private static final String AGSL_PROG_BLUR_V =
            "uniform shader content;\n"
                    + "uniform float2 resolution;\n"
                    + "uniform float solidEnd;\n"
                    + "uniform float maxRadius;\n"
                    + "uniform half4 tintColor;\n"
                    + "half4 main(float2 fragCoord) {\n"
                    + "  float denom = max(resolution.y - solidEnd, 1.0);\n"
                    + "  float u = clamp((fragCoord.y - solidEnd) / denom, 0.0, 1.0);\n"
                    + "  float s = u * u * (3.0 - 2.0 * u);\n"
                    + "  float r = maxRadius * pow(max(1.0 - s, 0.0001), 1.8);\n"
                    + "  half4 blurred;\n"
                    + "  if (r < 0.25) {\n"
                    + "    float2 p0 = clamp(fragCoord, float2(0.5), resolution - float2(0.5));\n"
                    + "    blurred = content.eval(p0);\n"
                    + "  } else {\n"
                    + "    float sigma = max(r * 0.48, 0.5);\n"
                    + "    float inv2s2 = 1.0 / (2.0 * sigma * sigma);\n"
                    + "    half4 sum = half4(0.0);\n"
                    + "    float wsum = 0.0;\n"
                    + "    float stepPx = r / 6.0;\n"
                    + "    for (int i = -6; i <= 6; i++) {\n"
                    + "      float fi = float(i);\n"
                    + "      float d = fi * stepPx;\n"
                    + "      float w = exp(-(d * d) * inv2s2);\n"
                    + "      float2 p = clamp(fragCoord + float2(0.0, d), float2(0.5), resolution - float2(0.5));\n"
                    + "      sum += content.eval(p) * half(w);\n"
                    + "      wsum += w;\n"
                    + "    }\n"
                    + "    blurred = sum / half(max(wsum, 0.0001));\n"
                    + "  }\n"
                    + "  float t = clamp(fragCoord.y / max(resolution.y, 1.0), 0.0, 1.0);\n"
                    + "  float inv = 1.0 - t;\n"
                    + "  float tintAlpha = 0.85 * inv * inv * inv;\n"
                    + "  half3 rgb = mix(blurred.rgb, tintColor.rgb, half(tintAlpha));\n"
                    + "  float outAlpha = 1.0 - smoothstep(0.84, 1.0, t);\n"
                    + "  return half4(rgb * half(outAlpha), half(outAlpha));\n"
                    + "}\n";

    private static final int GRAD_STOPS = 10;

    private ScrollView targetScroll;
    private int statusBarHeightPx;
    private final int bgColor;
    private final float density;
    private final float agslMaxRadiusPx;

    // API 33+ AGSL 管线
    private RenderNode agslNode;
    private RuntimeShader agslShaderH;
    private RuntimeShader agslShaderV;
    private boolean agslAvailable = false;
    private int lastAgslW = -1;
    private int lastAgslH = -1;
    private int lastAgslSolid = -1;

    // API 31–32（及 AGSL 降级）3 层模糊金字塔
    private final RenderNode[] pyramidNodes = new RenderNode[3];
    private final Paint[] pyramidMaskPaints = new Paint[3];
    private final float[] pyramidCoverage = new float[]{1.00f, 0.82f, 0.62f};
    private boolean pyramidReady = false;

    private final Paint tintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fallbackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int lastGradHeight = -1;
    private int lastSolidHeight = -1;

    private boolean isCapturing = false;
    private boolean isAttached = false;

    private final ViewTreeObserver.OnScrollChangedListener scrollListener = this::invalidate;

    public TopBarBlurView(Context context, ScrollView targetScroll, int statusBarHeightPx, int bgColor) {
        super(context);
        this.targetScroll = targetScroll;
        this.statusBarHeightPx = Math.max(1, statusBarHeightPx);
        this.bgColor = bgColor;
        this.density = context.getResources().getDisplayMetrics().density;
        this.agslMaxRadiusPx = 16f * density;

        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);

        for (int i = 0; i < 3; i++) {
            Paint mp = new Paint(Paint.ANTI_ALIAS_FLAG);
            mp.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            pyramidMaskPaints[i] = mp;
        }

        // 优先尝试 API 33+ AGSL 可分离渐进模糊
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                agslShaderH = new RuntimeShader(AGSL_PROG_BLUR_H);
                agslShaderV = new RuntimeShader(AGSL_PROG_BLUR_V);
                agslNode = new RenderNode("TopBarProgBlurAGSL");
                agslAvailable = true;
            } catch (Throwable ignored) {
                agslAvailable = false;
                agslShaderH = null;
                agslShaderV = null;
                agslNode = null;
            }
        }

        // 准备 API 31+ 三层硬件模糊金字塔（兼作 AGSL 异常回退）
        if (Build.VERSION.SDK_INT >= 31) {
            float[] radiiDp = new float[]{6f, 14f, 22f};
            boolean allOk = true;
            for (int i = 0; i < 3; i++) {
                try {
                    RenderNode rn = new RenderNode("TopBarBlurPyr" + i);
                    float rPx = radiiDp[i] * density;
                    rn.setRenderEffect(RenderEffect.createBlurEffect(rPx, rPx, Shader.TileMode.CLAMP));
                    pyramidNodes[i] = rn;
                } catch (Throwable ignored) {
                    pyramidNodes[i] = null;
                    allOk = false;
                }
            }
            pyramidReady = allOk;
        }
    }

    /** 切换 Tab 时动态绑定当前可见的 ScrollView。 */
    public void setTargetScroll(ScrollView newScroll) {
        if (this.targetScroll == newScroll) return;
        if (isAttached && this.targetScroll != null) {
            try {
                this.targetScroll.getViewTreeObserver().removeOnScrollChangedListener(scrollListener);
            } catch (Throwable ignored) {}
        }
        this.targetScroll = newScroll;
        if (isAttached && this.targetScroll != null) {
            try {
                this.targetScroll.getViewTreeObserver().addOnScrollChangedListener(scrollListener);
            } catch (Throwable ignored) {}
        }
        invalidate();
    }

    /** 动态更新实心顶栏高度，使模糊衰减与羽化起点精确匹配顶栏高度。 */
    public void updateHeaderHeight(int solidHeightPx) {
        int clamped = Math.max(1, solidHeightPx);
        if (this.statusBarHeightPx == clamped) return;
        this.statusBarHeightPx = clamped;
        this.lastSolidHeight = -1;
        this.lastAgslSolid = -1;
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        isAttached = true;
        if (targetScroll != null) {
            try {
                targetScroll.getViewTreeObserver().addOnScrollChangedListener(scrollListener);
            } catch (Throwable ignored) {}
        }
        post(this::invalidate);
    }

    @Override
    protected void onDetachedFromWindow() {
        isAttached = false;
        if (targetScroll != null) {
            try {
                targetScroll.getViewTreeObserver().removeOnScrollChangedListener(scrollListener);
            } catch (Throwable ignored) {}
        }
        super.onDetachedFromWindow();
    }

    private void ensureAgslEffect(int w, int h) {
        if (!agslAvailable || Build.VERSION.SDK_INT < 33) return;
        if (w == lastAgslW && h == lastAgslH && statusBarHeightPx == lastAgslSolid) return;
        lastAgslW = w;
        lastAgslH = h;
        lastAgslSolid = statusBarHeightPx;

        float solidEnd = Math.min(h * 0.60f, statusBarHeightPx * 0.62f);
        try {
            agslShaderH.setFloatUniform("resolution", (float) w, (float) h);
            agslShaderH.setFloatUniform("solidEnd", solidEnd);
            agslShaderH.setFloatUniform("maxRadius", agslMaxRadiusPx);

            agslShaderV.setFloatUniform("resolution", (float) w, (float) h);
            agslShaderV.setFloatUniform("solidEnd", solidEnd);
            agslShaderV.setFloatUniform("maxRadius", agslMaxRadiusPx);
            agslShaderV.setColorUniform("tintColor", bgColor);

            RenderEffect hEffect = RenderEffect.createRuntimeShaderEffect(agslShaderH, "content");
            RenderEffect vEffect = RenderEffect.createRuntimeShaderEffect(agslShaderV, "content");
            RenderEffect chain = RenderEffect.createChainEffect(vEffect, hEffect);
            agslNode.setRenderEffect(chain);
        } catch (Throwable ignored) {
            agslAvailable = false;
        }
    }

    private void ensureGradientShaders(int h) {
        if (h <= 0 || (h == lastGradHeight && statusBarHeightPx == lastSolidHeight)) return;
        lastGradHeight = h;
        lastSolidHeight = statusBarHeightPx;

        int rgb = bgColor & 0x00FFFFFF;

        // 10-stop cubic ease-out 渐变蒙版：为 3 层模糊金字塔提供连续平滑衰减
        for (int layer = 0; layer < 3; layer++) {
            float layerH = Math.max(1f, h * pyramidCoverage[layer]);
            int[] colors = new int[GRAD_STOPS];
            float[] positions = new float[GRAD_STOPS];
            for (int i = 0; i < GRAD_STOPS; i++) {
                float t = (float) i / (GRAD_STOPS - 1);
                float inv = 1f - t;
                float alpha = inv * inv * inv;
                if (i == GRAD_STOPS - 1) alpha = 0f;
                colors[i] = (Math.round(255f * alpha) << 24) | 0x00FFFFFF;
                positions[i] = t;
            }
            pyramidMaskPaints[layer].setShader(new LinearGradient(
                    0f, 0f, 0f, layerH, colors, positions, Shader.TileMode.CLAMP));
        }

        // 10-stop cubic ease-out 顶部表面色罩（顶部 85% → 底部 0%）
        int[] tintCols = new int[GRAD_STOPS];
        int[] fbCols = new int[GRAD_STOPS];
        float[] pos = new float[GRAD_STOPS];
        for (int i = 0; i < GRAD_STOPS; i++) {
            float t = (float) i / (GRAD_STOPS - 1);
            float inv = 1f - t;
            float ease = inv * inv * inv;
            int tintA = (i == GRAD_STOPS - 1) ? 0 : Math.round(255f * 0.85f * ease);
            int fbA = (i == GRAD_STOPS - 1) ? 0 : Math.round(255f * 0.94f * ease);
            tintCols[i] = (tintA << 24) | rgb;
            fbCols[i] = (fbA << 24) | rgb;
            pos[i] = t;
        }
        tintPaint.setShader(new LinearGradient(0f, 0f, 0f, h, tintCols, pos, Shader.TileMode.CLAMP));
        fallbackPaint.setShader(new LinearGradient(0f, 0f, 0f, h, fbCols, pos, Shader.TileMode.CLAMP));
    }

    private void recordScrollContent(RenderNode node, int w, int h, View content) {
        node.setPosition(0, 0, w, h);
        RecordingCanvas rc = node.beginRecording(w, h);
        try {
            rc.drawColor(bgColor);
            rc.save();
            rc.translate(
                    targetScroll.getPaddingLeft() - targetScroll.getScrollX() + targetScroll.getTranslationX(),
                    targetScroll.getPaddingTop() - targetScroll.getScrollY() + targetScroll.getTranslationY());
            content.draw(rc);
            rc.restore();
        } finally {
            node.endRecording();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || isCapturing) return;

        ensureGradientShaders(h);

        if (Build.VERSION.SDK_INT >= 31 && canvas.isHardwareAccelerated() && targetScroll != null) {
            View content = targetScroll.getChildAt(0);
            if (content != null) {
                // 1. 优先走 API 33+ AGSL 连续可变半径渐进模糊
                if (agslAvailable && Build.VERSION.SDK_INT >= 33 && agslNode != null) {
                    ensureAgslEffect(w, h);
                    if (agslAvailable) {
                        isCapturing = true;
                        boolean ok = false;
                        try {
                            recordScrollContent(agslNode, w, h, content);
                            ok = true;
                        } catch (Throwable ignored) {
                            ok = false;
                            agslAvailable = false;
                        } finally {
                            isCapturing = false;
                        }
                        if (ok) {
                            canvas.drawRenderNode(agslNode);
                            return;
                        }
                    }
                }

                // 2. API 31–32（或 AGSL 降级）：3 层硬件高斯模糊金字塔 + 拉长 cubic ease-out 羽化
                if (pyramidReady) {
                    isCapturing = true;
                    boolean ok = false;
                    try {
                        for (int i = 0; i < 3; i++) {
                            recordScrollContent(pyramidNodes[i], w, h, content);
                        }
                        ok = true;
                    } catch (Throwable ignored) {
                        ok = false;
                    } finally {
                        isCapturing = false;
                    }
                    if (ok) {
                        for (int i = 0; i < 3; i++) {
                            float layerH = h * pyramidCoverage[i];
                            int save = canvas.saveLayer(0f, 0f, w, layerH, null);
                            canvas.drawRenderNode(pyramidNodes[i]);
                            canvas.drawRect(0f, 0f, w, layerH, pyramidMaskPaints[i]);
                            canvas.restoreToCount(save);
                        }
                        canvas.drawRect(0f, 0f, w, h, tintPaint);
                        return;
                    }
                }
            }
        }

        // 3. 软渲染 / 兜底：10-stop 非线性渐变遮罩
        canvas.drawRect(0f, 0f, w, h, fallbackPaint);
    }
}
