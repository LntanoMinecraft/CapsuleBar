package com.circular.evox;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RecordingCanvas;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.ScrollView;

/**
 * 顶部状态栏实时高斯模糊遮罩（API 31+ GPU RenderNode + RenderEffect 硬件加速，零位图拷贝；
 * 底部柔和羽化过渡，消除顶栏硬切色块感，同时保持状态栏与胶囊清晰可读）。
 */
public class TopBarBlurView extends View {

    private final ScrollView targetScroll;
    private final int statusBarHeightPx;
    private final int bgColor;
    private final float blurRadiusPx;

    private RenderNode blurNode;
    private boolean isCapturing = false;

    private final Paint maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fallbackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int lastGradHeight = -1;

    private final ViewTreeObserver.OnScrollChangedListener scrollListener = this::invalidate;

    public TopBarBlurView(Context context, ScrollView targetScroll, int statusBarHeightPx, int bgColor) {
        super(context);
        this.targetScroll = targetScroll;
        this.statusBarHeightPx = Math.max(1, statusBarHeightPx);
        this.bgColor = bgColor;
        float density = context.getResources().getDisplayMetrics().density;
        this.blurRadiusPx = 18f * density;

        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);

        maskPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));

        if (Build.VERSION.SDK_INT >= 31) {
            try {
                blurNode = new RenderNode("TopBarBlur");
                blurNode.setRenderEffect(RenderEffect.createBlurEffect(
                        blurRadiusPx, blurRadiusPx, Shader.TileMode.CLAMP));
            } catch (Throwable ignored) {
                blurNode = null;
            }
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (targetScroll != null) {
            try {
                targetScroll.getViewTreeObserver().addOnScrollChangedListener(scrollListener);
            } catch (Throwable ignored) {}
        }
        post(this::invalidate);
    }

    @Override
    protected void onDetachedFromWindow() {
        if (targetScroll != null) {
            try {
                targetScroll.getViewTreeObserver().removeOnScrollChangedListener(scrollListener);
            } catch (Throwable ignored) {}
        }
        super.onDetachedFromWindow();
    }

    private void ensureShaders(int h) {
        if (h <= 0 || h == lastGradHeight) return;
        lastGradHeight = h;

        float fadeStart = Math.min(0.92f, Math.max(0.55f, (float) statusBarHeightPx / (float) h));
        int rgb = bgColor & 0x00FFFFFF;

        // 模糊层底部羽化蒙版：状态栏区域 100% 保留，底部羽化区平滑过渡到透明
        maskPaint.setShader(new LinearGradient(
                0f, 0f, 0f, h,
                new int[]{0xFFFFFFFF, 0xFFFFFFFF, 0x00FFFFFF},
                new float[]{0f, fadeStart, 1f},
                Shader.TileMode.CLAMP));

        // 轻量磨砂叠色层：保证状态栏图标与胶囊在亮/暗卡片上始终清晰可读
        tintPaint.setShader(new LinearGradient(
                0f, 0f, 0f, h,
                new int[]{
                        (0x9E << 24) | rgb,
                        (0x7A << 24) | rgb,
                        rgb
                },
                new float[]{0f, fadeStart, 1f},
                Shader.TileMode.CLAMP));

        // 软渲染 / 低版本渐变兜底
        fallbackPaint.setShader(new LinearGradient(
                0f, 0f, 0f, h,
                new int[]{
                        (0xF0 << 24) | rgb,
                        (0xD0 << 24) | rgb,
                        rgb
                },
                new float[]{0f, fadeStart, 1f},
                Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || isCapturing) return;

        ensureShaders(h);

        if (Build.VERSION.SDK_INT >= 31 && blurNode != null && canvas.isHardwareAccelerated() && targetScroll != null) {
            View content = targetScroll.getChildAt(0);
            if (content != null) {
                isCapturing = true;
                boolean recorded = false;
                try {
                    blurNode.setPosition(0, 0, w, h);
                    RecordingCanvas rc = blurNode.beginRecording(w, h);
                    try {
                        rc.drawColor(bgColor);
                        rc.save();
                        rc.translate(
                                targetScroll.getPaddingLeft() - targetScroll.getScrollX(),
                                targetScroll.getPaddingTop() - targetScroll.getScrollY());
                        content.draw(rc);
                        rc.restore();
                        recorded = true;
                    } finally {
                        blurNode.endRecording();
                    }
                } catch (Throwable ignored) {
                    recorded = false;
                } finally {
                    isCapturing = false;
                }

                if (recorded) {
                    int layer = canvas.saveLayer(0f, 0f, w, h, null);
                    canvas.drawRenderNode(blurNode);
                    canvas.drawRect(0f, 0f, w, h, maskPaint);
                    canvas.restoreToCount(layer);
                    canvas.drawRect(0f, 0f, w, h, tintPaint);
                    return;
                }
            }
        }

        // 兜底：柔和顶部渐变遮罩
        canvas.drawRect(0f, 0f, w, h, fallbackPaint);
    }
}
