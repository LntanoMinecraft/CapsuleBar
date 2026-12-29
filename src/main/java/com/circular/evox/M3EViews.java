package com.circular.evox;

import android.animation.ArgbEvaluator;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewParent;
import android.view.Window;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * 纯 Android Framework 实现的 Material 3 Expressive 组件与弹簧物理动效库（零第三方依赖）。
 * 包含：
 * 1. Damped harmonic SpringInterpolator（真实欠阻尼弹簧物理曲线）
 * 2. attachSpringPress（全局按压缩放回弹）
 * 3. M3ESwitch（52x32dp 药丸轨道 + 选中大圆球带对勾 ✓ + 弹簧形变）
 * 4. M3ESlider（16dp 粗轨道 + 竖条手柄双侧留白缝隙 + 端点圆点 + 弹簧点按）
 * 5. styleSegmentedButton / styleTonalPillButton（M3E 形态可变分组按钮与去阴影药丸按钮）
 */
public final class M3EViews {

    private M3EViews() {}

    /**
     * 真实欠阻尼简谐弹簧插值器：f(t) = 1 - e^(-ζωt) * (cos(ωd t) + (ζ / sqrt(1-ζ²)) * sin(ωd t))
     * 在 t=1 处平滑归一化到 1.0，保留自然的过冲回弹质感。
     */
    public static final class SpringInterpolator implements TimeInterpolator {
        private final float dampingRatio;
        private final float angularFreq;
        private final float endVal;

        public SpringInterpolator(float dampingRatio, float stiffness) {
            this.dampingRatio = Math.max(0.25f, Math.min(0.95f, dampingRatio));
            // 映射到 [0, 1] 归一化时间域上的自然角频率
            this.angularFreq = (float) Math.sqrt(Math.max(50f, stiffness)) * 0.42f;
            this.endVal = rawEval(1f);
        }

        private float rawEval(float t) {
            double z = dampingRatio;
            double w = angularFreq;
            double wd = w * Math.sqrt(1.0 - z * z);
            double decay = Math.exp(-z * w * t);
            double osc = Math.cos(wd * t) + (z / Math.sqrt(1.0 - z * z)) * Math.sin(wd * t);
            return (float) (1.0 - decay * osc);
        }

        @Override
        public float getInterpolation(float input) {
            if (input <= 0f) return 0f;
            if (input >= 1f) return 1f;
            return endVal > 0.001f ? (rawEval(input) / endVal) : input;
        }
    }

    public static SpringInterpolator springSnappy() {
        return new SpringInterpolator(0.58f, 440f);
    }

    public static SpringInterpolator springGentle() {
        return new SpringInterpolator(0.74f, 300f);
    }

    public static SpringInterpolator springPlayful() {
        return new SpringInterpolator(0.48f, 380f);
    }

    /**
     * 给任意按钮 / 卡片 / 折叠头附加 M3 Expressive 弹簧按压回弹（不拦截 OnClick）。
     */
    public static void attachSpringPress(View v) {
        attachSpringPress(v, 0.96f);
    }

    public static void attachSpringPress(View v, float pressedScale) {
        if (v == null) return;
        v.setOnTouchListener((view, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                view.animate().cancel();
                view.animate()
                        .scaleX(pressedScale)
                        .scaleY(pressedScale)
                        .setDuration(90L)
                        .setInterpolator(springGentle())
                        .start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                view.animate().cancel();
                view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(280L)
                        .setInterpolator(springSnappy())
                        .start();
            }
            return false;
        });
    }

    /**
     * M3 Expressive 药丸按钮：无 Material 2 阴影，全圆角，带弹簧按压反馈。
     */
    public static void styleTonalPillButton(Button btn, int bgColor, int textColor, float radiusPx) {
        btn.setAllCaps(false);
        btn.setTextColor(textColor);
        btn.setStateListAnimator(null);
        btn.setElevation(0f);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(radiusPx);
        btn.setBackground(bg);
        attachSpringPress(btn, 0.95f);
    }

    /**
     * M3 Expressive 分段连接按钮（选中态变为全圆角主色胶囊，未选中态为中性色阶 + 内侧小圆角）。
     */
    public static void styleSegmentedButton(Button btn, boolean selected, boolean isLeft,
                                            int accent, int onAccent, int surfaceHigh, int textPrimary,
                                            float outerR, float innerR) {
        btn.setAllCaps(false);
        btn.setStateListAnimator(null);
        btn.setElevation(0f);
        btn.setAlpha(1f);

        GradientDrawable bg = new GradientDrawable();
        if (selected) {
            bg.setColor(accent);
            bg.setCornerRadius(outerR);
            btn.setTextColor(onAccent);
        } else {
            bg.setColor(surfaceHigh);
            float[] radii = isLeft
                    ? new float[]{outerR, outerR, innerR, innerR, innerR, innerR, outerR, outerR}
                    : new float[]{innerR, innerR, outerR, outerR, outerR, outerR, innerR, innerR};
            bg.setCornerRadii(radii);
            btn.setTextColor(textPrimary);
        }
        btn.setBackground(bg);
    }

    /**
     * Material 3 Expressive 开关：
     * - 52dp x 32dp 药丸轨道
     * - 关闭态：surfaceHigh 底色 + 2dp outline 描边 + 16dp 圆形滑块
     * - 开启态：accent 实心轨道 + 24dp 亮色大滑块 + 内嵌 accent 色圆头对勾 ✓
     * - 按压态：滑块弹簧膨胀形变；切换态：带过冲回弹的弹簧物理动画
     */
    public static final class M3ESwitch extends View {

        public interface OnCheckedChangeListener {
            void onCheckedChanged(M3ESwitch view, boolean isChecked);
        }

        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF trackRect = new RectF();
        private final Path checkPath = new Path();
        private final ArgbEvaluator colorEval = new ArgbEvaluator();

        private int colorAccent;
        private int colorOnAccent;
        private int colorTrackOff;
        private int colorOutline;

        private boolean checked = false;
        private float animProgress = 0f; // 0 = off, 1 = on (may slightly overshoot)
        private float pressExpand = 0f;  // 0 = idle, 1 = pressed
        private ValueAnimator toggleAnim;
        private ValueAnimator pressAnim;
        private OnCheckedChangeListener listener;
        private final float touchSlop;
        private float downX;
        private float downY;
        private boolean movedOut;

        public M3ESwitch(Context context, int accent, int onAccent, int trackOff, int outline) {
            super(context);
            this.colorAccent = accent;
            this.colorOnAccent = onAccent;
            this.colorTrackOff = trackOff;
            this.colorOutline = outline;
            this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();

            trackPaint.setStyle(Paint.Style.FILL);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dpf(2f));
            thumbPaint.setStyle(Paint.Style.FILL);

            checkPaint.setStyle(Paint.Style.STROKE);
            checkPaint.setStrokeWidth(dpf(2.2f));
            checkPaint.setStrokeCap(Paint.Cap.ROUND);
            checkPaint.setStrokeJoin(Paint.Join.ROUND);

            setClickable(true);
            setFocusable(true);
        }

        public boolean isChecked() {
            return checked;
        }

        public void setOnCheckedChangeListener(OnCheckedChangeListener l) {
            this.listener = l;
        }

        /** 静默设置状态（用于初始化/refreshUi，不触发回调） */
        public void setChecked(boolean isChecked) {
            setChecked(isChecked, false, false);
        }

        /** 带弹簧动画切换状态，可选是否通知监听器 */
        public void setChecked(boolean isChecked, boolean animate, boolean notifyListener) {
            boolean changed = (this.checked != isChecked);
            this.checked = isChecked;
            if (toggleAnim != null) {
                toggleAnim.cancel();
            }
            float target = isChecked ? 1f : 0f;
            if (animate) {
                toggleAnim = ValueAnimator.ofFloat(animProgress, target);
                toggleAnim.setDuration(320L);
                toggleAnim.setInterpolator(springSnappy());
                toggleAnim.addUpdateListener(a -> {
                    animProgress = (Float) a.getAnimatedValue();
                    invalidate();
                });
                toggleAnim.start();
            } else {
                animProgress = target;
                invalidate();
            }
            if (changed && notifyListener && listener != null) {
                listener.onCheckedChanged(this, isChecked);
            }
        }

        public void toggleAnimated() {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            setChecked(!checked, true, true);
        }

        private void animatePress(float target) {
            if (pressAnim != null) pressAnim.cancel();
            pressAnim = ValueAnimator.ofFloat(pressExpand, target);
            pressAnim.setDuration(target > 0.5f ? 100L : 240L);
            pressAnim.setInterpolator(target > 0.5f ? springGentle() : springPlayful());
            pressAnim.addUpdateListener(a -> {
                pressExpand = (Float) a.getAnimatedValue();
                invalidate();
            });
            pressAnim.start();
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!isEnabled()) return false;
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                downX = event.getX();
                downY = event.getY();
                movedOut = false;
                animatePress(1f);
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (Math.abs(event.getY() - downY) > touchSlop) {
                    movedOut = true;
                    animatePress(0f);
                }
                return true;
            } else if (action == MotionEvent.ACTION_UP) {
                animatePress(0f);
                if (!movedOut
                        && Math.abs(event.getX() - downX) <= touchSlop * 2f
                        && Math.abs(event.getY() - downY) <= touchSlop
                        && event.getX() >= -dpf(8) && event.getX() <= getWidth() + dpf(8)
                        && event.getY() >= -dpf(8) && event.getY() <= getHeight() + dpf(8)) {
                    toggleAnimated();
                }
                return true;
            } else if (action == MotionEvent.ACTION_CANCEL) {
                movedOut = true;
                animatePress(0f);
                return true;
            }
            return super.onTouchEvent(event);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(Math.round(dpf(52f)), Math.round(dpf(32f)));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float r = h * 0.5f;
            float clampedP = Math.max(0f, Math.min(1f, animProgress));

            // 1. 轨道背景（从 surfaceHigh 平滑过渡到 accent）
            int trackCol = (Integer) colorEval.evaluate(clampedP, colorTrackOff, colorAccent);
            trackPaint.setColor(trackCol);
            trackRect.set(0f, 0f, w, h);
            canvas.drawRoundRect(trackRect, r, r, trackPaint);

            // 2. 关闭态 2dp 轮廓描边（开启时渐隐消失）
            if (clampedP < 0.99f) {
                float halfStroke = borderPaint.getStrokeWidth() * 0.5f;
                int borderAlpha = Math.round(255f * (1f - clampedP));
                borderPaint.setColor((colorOutline & 0x00FFFFFF) | (borderAlpha << 24));
                trackRect.set(halfStroke, halfStroke, w - halfStroke, h - halfStroke);
                canvas.drawRoundRect(trackRect, r - halfStroke, r - halfStroke, borderPaint);
            }

            // 3. 滑块（M3E 双图标开关：开启/关闭均为 24dp 饱满大圆球，按压时再弹簧膨胀）
            float baseThumbR = dpf(11.5f) + dpf(0.5f) * clampedP;
            float thumbR = baseThumbR + dpf(1.6f) * Math.max(0f, pressExpand);
            float startCx = r;
            float endCx = w - r;
            // 允许轻微弹簧过冲但限制不冲出轨道边缘
            float rawCx = startCx + (endCx - startCx) * animProgress;
            float cx = Math.max(thumbR + dpf(2f), Math.min(w - thumbR - dpf(2f), rawCx));
            float cy = h * 0.5f;

            int thumbCol = (Integer) colorEval.evaluate(clampedP, colorOutline, colorOnAccent);
            thumbPaint.setColor(thumbCol);
            canvas.drawCircle(cx, cy, thumbR, thumbPaint);

            // 4a. 关闭态滑块内嵌 ×（参考 M3E / KernelSU 设置页开关）
            if (clampedP < 0.60f) {
                float crossFrac = Math.max(0f, Math.min(1f, (0.60f - clampedP) / 0.60f));
                int crossAlpha = Math.round(255f * crossFrac);
                checkPaint.setColor((colorTrackOff & 0x00FFFFFF) | (crossAlpha << 24));
                float s = dpf(4.0f) * (0.65f + 0.35f * crossFrac);
                canvas.drawLine(cx - s, cy - s, cx + s, cy + s, checkPaint);
                canvas.drawLine(cx + s, cy - s, cx - s, cy + s, checkPaint);
            }

            // 4b. 开启态滑块内嵌对勾 ✓（随进度缩放渐显）
            if (clampedP > 0.38f) {
                float checkFrac = Math.max(0f, Math.min(1f, (clampedP - 0.38f) / 0.62f));
                int checkAlpha = Math.round(255f * checkFrac);
                checkPaint.setColor((colorAccent & 0x00FFFFFF) | (checkAlpha << 24));
                float s = dpf(5.0f) * (0.65f + 0.35f * checkFrac);
                checkPath.reset();
                checkPath.moveTo(cx - s * 0.85f, cy + s * 0.05f);
                checkPath.lineTo(cx - s * 0.18f, cy + s * 0.72f);
                checkPath.lineTo(cx + s * 0.92f, cy - s * 0.62f);
                canvas.drawPath(checkPath, checkPaint);
            }
        }

        private float dpf(float dp) {
            return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                    getResources().getDisplayMetrics());
        }
    }

    /**
     * Material 3 Expressive 粗轨分段滑块：
     * - 16dp 高度粗药丸轨道（左侧 accent 激活轨 + 右侧 accentContainer 未激活轨）
     * - 竖直药丸手柄（4dp x 30dp，拖动时弹簧变细拉长至 2.6dp x 34dp），两侧各留 6dp 呼吸缝隙
     * - 右侧轨道末端带 4dp 小圆点指示器
     */
    public static final class M3ESlider extends View {

        public interface OnChangeListener {
            void onProgressChanged(M3ESlider slider, int progress, boolean fromUser);
            void onStopTrackingTouch(M3ESlider slider);
        }

        private final Paint activePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint inactivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        private int max = 100;
        private int progress = 0;
        private float visualFrac = 0f;
        private float dragAnim = 0f;
        private boolean isDragging = false;
        private boolean scrollRejected = false;
        private float downX = 0f;
        private float downY = 0f;
        private final float touchSlop;
        private ValueAnimator fracAnimator;
        private ValueAnimator dragAnimator;
        private OnChangeListener listener;

        public M3ESlider(Context context, int accent, int inactiveTrack) {
            super(context);
            this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
            activePaint.setStyle(Paint.Style.FILL);
            activePaint.setColor(accent);
            inactivePaint.setStyle(Paint.Style.FILL);
            inactivePaint.setColor(inactiveTrack);
            handlePaint.setStyle(Paint.Style.FILL);
            handlePaint.setColor(accent);
        }

        public void setMax(int max) {
            this.max = Math.max(1, max);
            if (this.progress > this.max) this.progress = this.max;
            this.visualFrac = (float) this.progress / this.max;
            invalidate();
        }

        public int getMax() {
            return max;
        }

        public int getProgress() {
            return progress;
        }

        public void setProgress(int value) {
            int clamped = Math.max(0, Math.min(max, value));
            this.progress = clamped;
            if (fracAnimator != null) fracAnimator.cancel();
            this.visualFrac = (float) clamped / max;
            invalidate();
        }

        public void setOnChangeListener(OnChangeListener l) {
            this.listener = l;
        }

        private void animateDragState(float target) {
            if (dragAnimator != null) dragAnimator.cancel();
            dragAnimator = ValueAnimator.ofFloat(dragAnim, target);
            dragAnimator.setDuration(target > 0.5f ? 110L : 260L);
            dragAnimator.setInterpolator(target > 0.5f ? springGentle() : springSnappy());
            dragAnimator.addUpdateListener(a -> {
                dragAnim = (Float) a.getAnimatedValue();
                invalidate();
            });
            dragAnimator.start();
        }

        private void animateVisualTo(float targetFrac) {
            if (fracAnimator != null) fracAnimator.cancel();
            fracAnimator = ValueAnimator.ofFloat(visualFrac, targetFrac);
            fracAnimator.setDuration(240L);
            fracAnimator.setInterpolator(springSnappy());
            fracAnimator.addUpdateListener(a -> {
                visualFrac = Math.max(0f, Math.min(1f, (Float) a.getAnimatedValue()));
                invalidate();
            });
            fracAnimator.start();
        }

        private void updateFromTouchX(float x, boolean animateJump) {
            float pad = dpf(8f);
            float usable = Math.max(1f, getWidth() - pad * 2f);
            float frac = Math.max(0f, Math.min(1f, (x - pad) / usable));
            int next = Math.round(frac * max);
            float snappedFrac = (float) next / max;
            if (animateJump) {
                animateVisualTo(snappedFrac);
            } else {
                if (fracAnimator != null) fracAnimator.cancel();
                visualFrac = frac;
                invalidate();
            }
            if (next != progress) {
                progress = next;
                if (listener != null) listener.onProgressChanged(this, progress, true);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!isEnabled()) return false;
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                downX = event.getX();
                downY = event.getY();
                isDragging = false;
                scrollRejected = false;
                // 不在 DOWN 时立刻抢占父级 ScrollView，也不立刻改动数值，防止上下滑动误触
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (scrollRejected) return false;
                float dx = Math.abs(event.getX() - downX);
                float dy = Math.abs(event.getY() - downY);
                if (!isDragging) {
                    if (dy > touchSlop && dy > dx * 1.05f) {
                        // 明确判定为上下滑动页面，立刻放行给 ScrollView
                        scrollRejected = true;
                        ViewParent p = getParent();
                        if (p != null) p.requestDisallowInterceptTouchEvent(false);
                        return false;
                    }
                    if (dx > touchSlop && dx > dy * 1.25f) {
                        // 明确判定为横向拖动滑块，再锁定父级滚动
                        isDragging = true;
                        ViewParent p = getParent();
                        if (p != null) p.requestDisallowInterceptTouchEvent(true);
                        animateDragState(1f);
                        updateFromTouchX(event.getX(), false);
                    }
                } else {
                    updateFromTouchX(event.getX(), false);
                }
                return true;
            } else if (action == MotionEvent.ACTION_UP) {
                ViewParent p = getParent();
                if (p != null) p.requestDisallowInterceptTouchEvent(false);
                if (isDragging) {
                    isDragging = false;
                    animateDragState(0f);
                    animateVisualTo((float) progress / max);
                    if (listener != null) listener.onStopTrackingTouch(this);
                } else if (!scrollRejected) {
                    float dx = Math.abs(event.getX() - downX);
                    float dy = Math.abs(event.getY() - downY);
                    // 仅在原地轻点轨道时才执行点按跳转
                    if (dx <= touchSlop && dy <= touchSlop) {
                        updateFromTouchX(event.getX(), true);
                        if (listener != null) listener.onStopTrackingTouch(this);
                    }
                }
                scrollRejected = false;
                return true;
            } else if (action == MotionEvent.ACTION_CANCEL) {
                if (isDragging) {
                    isDragging = false;
                    animateDragState(0f);
                    animateVisualTo((float) progress / max);
                    if (listener != null) listener.onStopTrackingTouch(this);
                }
                scrollRejected = false;
                ViewParent p = getParent();
                if (p != null) p.requestDisallowInterceptTouchEvent(false);
                return true;
            }
            return super.onTouchEvent(event);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int w = MeasureSpec.getSize(widthMeasureSpec);
            setMeasuredDimension(w, Math.round(dpf(36f)));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float cy = h * 0.5f;
            float pad = dpf(8f);
            float trackH = dpf(14f);
            float trackR = trackH * 0.5f;
            float innerR = dpf(2.5f);
            float gap = dpf(5.5f);

            float handleW = dpf(4f) - dpf(1.4f) * Math.max(0f, dragAnim);
            float handleH = dpf(28f) + dpf(5f) * Math.max(0f, dragAnim);
            float handleX = pad + (w - pad * 2f) * Math.max(0f, Math.min(1f, visualFrac));

            // 1. 左侧激活轨道（外侧大圆角，靠近手柄处小圆角）
            float leftEnd = handleX - handleW * 0.5f - gap;
            if (leftEnd > pad + dpf(2f)) {
                rect.set(pad, cy - trackR, leftEnd, cy + trackR);
                canvas.drawRoundRect(rect, trackR, trackR, activePaint);
                // 靠近手柄一侧微微收平
                if (leftEnd - pad > trackR * 1.5f) {
                    rect.set(leftEnd - trackR, cy - trackR, leftEnd, cy + trackR);
                    canvas.drawRoundRect(rect, innerR, innerR, activePaint);
                }
            }

            // 2. 右侧未激活轨道
            float rightStart = handleX + handleW * 0.5f + gap;
            float rightEnd = w - pad;
            if (rightEnd > rightStart + dpf(2f)) {
                rect.set(rightStart, cy - trackR, rightEnd, cy + trackR);
                canvas.drawRoundRect(rect, trackR, trackR, inactivePaint);
                if (rightEnd - rightStart > trackR * 1.5f) {
                    rect.set(rightStart, cy - trackR, rightStart + trackR, cy + trackR);
                    canvas.drawRoundRect(rect, innerR, innerR, inactivePaint);
                }
                // M3E 末端止点小圆点
                if (rightEnd - rightStart > dpf(14f)) {
                    canvas.drawCircle(rightEnd - dpf(7f), cy, dpf(2f), activePaint);
                }
            }

            // 3. 中间竖条药丸手柄
            rect.set(handleX - handleW * 0.5f, cy - handleH * 0.5f,
                    handleX + handleW * 0.5f, cy + handleH * 0.5f);
            canvas.drawRoundRect(rect, handleW * 0.5f, handleW * 0.5f, handlePaint);
        }

        private float dpf(float dp) {
            return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                    getResources().getDisplayMetrics());
        }
    }

    /**
     * 统一 Material 3 Expressive 动态主题色阶、Edge-to-Edge 与 Google Sans Flex 排版工具。
     */
    public static final class M3ETheme {
        public final boolean isDark;
        public final int surface;
        public final int surfaceContainer;
        public final int surfaceContainerHigh;
        public final int primary;
        public final int onPrimary;
        public final int secondaryContainer;
        public final int onSecondaryContainer;
        public final int warnContainer;
        public final int onWarnContainer;
        public final int onSurface;
        public final int onSurfaceVariant;
        public final int outline;
        public final int divider;

        private static volatile Typeface cachedGoogleSansFlex = null;
        private static volatile boolean googleSansProbed = false;

        private M3ETheme(Context ctx) {
            int uiMode = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            this.isDark = (uiMode == Configuration.UI_MODE_NIGHT_YES);
            if (isDark) {
                surface = lookupColor(ctx, "system_neutral1_900", Color.parseColor("#111318"));
                surfaceContainer = lookupColor(ctx, "system_neutral1_800", Color.parseColor("#1C1F26"));
                surfaceContainerHigh = lookupColor(ctx, "system_neutral1_700", Color.parseColor("#262A33"));
                primary = lookupColor(ctx, "system_accent1_200", Color.parseColor("#A8C7FA"));
                onPrimary = lookupColor(ctx, "system_accent1_800", Color.parseColor("#062E6F"));
                secondaryContainer = lookupColor(ctx, "system_accent2_700",
                        lookupColor(ctx, "system_accent1_700", Color.parseColor("#2B3B52")));
                onSecondaryContainer = lookupColor(ctx, "system_accent2_100",
                        lookupColor(ctx, "system_accent1_100", Color.parseColor("#D3E3FD")));
                warnContainer = Color.parseColor("#4A2522");
                onWarnContainer = Color.parseColor("#FFDAD6");
                onSurface = Color.parseColor("#F1F3F4");
                onSurfaceVariant = Color.parseColor("#9AA0A6");
                outline = Color.parseColor("#8E9199");
                divider = Color.parseColor("#282C34");
            } else {
                surface = lookupColor(ctx, "system_neutral1_10",
                        lookupColor(ctx, "system_neutral1_50", Color.parseColor("#F7F6FC")));
                surfaceContainer = Color.WHITE;
                surfaceContainerHigh = lookupColor(ctx, "system_neutral1_100", Color.parseColor("#ECEAF4"));
                primary = lookupColor(ctx, "system_accent1_600", Color.parseColor("#4C568C"));
                onPrimary = Color.WHITE;
                secondaryContainer = lookupColor(ctx, "system_accent2_100",
                        lookupColor(ctx, "system_accent1_100", Color.parseColor("#DFE2F7")));
                onSecondaryContainer = lookupColor(ctx, "system_accent2_900",
                        lookupColor(ctx, "system_accent1_900", Color.parseColor("#182147")));
                warnContainer = Color.parseColor("#FFEDEA");
                onWarnContainer = Color.parseColor("#7A1F18");
                onSurface = Color.parseColor("#1A1C1E");
                onSurfaceVariant = Color.parseColor("#5F6368");
                outline = Color.parseColor("#757780");
                divider = Color.parseColor("#ECEAF3");
            }
        }

        public static M3ETheme resolve(Context ctx) {
            return new M3ETheme(ctx);
        }

        private static int lookupColor(Context ctx, String name, int fallback) {
            try {
                Resources res = ctx.getResources();
                int id = res.getIdentifier(name, "color", "android");
                if (id != 0) return res.getColor(id, ctx.getTheme());
            } catch (Throwable ignored) {}
            return fallback;
        }

        /** 开启全屏沉浸式 Edge-to-Edge 并按深浅色同步透明系统栏图标明暗。 */
        public static void applyEdgeToEdge(Activity activity, boolean dark) {
            try {
                Window w = activity.getWindow();
                w.setDecorFitsSystemWindows(false);
                w.setStatusBarColor(Color.TRANSPARENT);
                w.setNavigationBarColor(Color.TRANSPARENT);
                if (Build.VERSION.SDK_INT >= 29) {
                    w.setNavigationBarContrastEnforced(false);
                    w.setStatusBarContrastEnforced(false);
                }
                WindowInsetsController ctrl = w.getInsetsController();
                if (ctrl != null) {
                    int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    ctrl.setSystemBarsAppearance(dark ? 0 : mask, mask);
                }
            } catch (Throwable ignored) {}
        }

        private static Typeface resolveBaseTypeface() {
            if (!googleSansProbed) {
                googleSansProbed = true;
                try {
                    Typeface gsf = Typeface.create("google-sans-flex", Typeface.NORMAL);
                    if (gsf != null && !gsf.equals(Typeface.DEFAULT)) {
                        cachedGoogleSansFlex = gsf;
                    }
                } catch (Throwable ignored) {
                    cachedGoogleSansFlex = null;
                }
            }
            return cachedGoogleSansFlex != null ? cachedGoogleSansFlex : Typeface.DEFAULT;
        }

        /**
         * 应用 Google Sans Flex 圆角排版：
         * - 仅开启 'ROND' 100 可变轴，绝不硬编码 wght 轴，避免中文 CJK 伪粗体发糊
         * - 通过 Typeface.create(base, weight, false) 对齐系统字重
         */
        public static void applyExpressiveTypeface(TextView tv, int weight, boolean roundedAxis, boolean tabularNums) {
            if (tv == null) return;
            Typeface base = resolveBaseTypeface();
            int safeWeight = Math.max(400, Math.min(700, weight));
            if (Build.VERSION.SDK_INT >= 28) {
                tv.setTypeface(Typeface.create(base, safeWeight, false));
            } else {
                tv.setTypeface(Typeface.create(base, safeWeight >= 600 ? Typeface.BOLD : Typeface.NORMAL));
            }
            tv.getPaint().setFakeBoldText(false);
            if (roundedAxis && Build.VERSION.SDK_INT >= 26 && cachedGoogleSansFlex != null) {
                try {
                    tv.setFontVariationSettings("'ROND' 100");
                } catch (Throwable ignored) {}
            }
            if (tabularNums) {
                tv.setFontFeatureSettings("tnum");
            }
        }

        /** 创建全局无描边大圆角卡片背景。 */
        public static GradientDrawable createNoStrokeCardBg(int color, float radiusPx) {
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.RECTANGLE);
            gd.setColor(color);
            gd.setCornerRadius(radiusPx);
            return gd;
        }

        /** 为 AlertDialog 应用 28dp 无描边 M3E 圆角容器样式。 */
        public static void styleDialog(AlertDialog dialog, M3ETheme theme, float density) {
            if (dialog == null || theme == null) return;
            Window w = dialog.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(createNoStrokeCardBg(theme.surfaceContainer, 28f * density));
            }
        }

        /** 无边框 16dp 圆角填充输入框样式（替代 OutlinedTextField 线框感）。 */
        public static void styleFilledInput(EditText input, M3ETheme theme, float density) {
            input.setBackground(createNoStrokeCardBg(theme.surfaceContainerHigh, 16f * density));
            input.setTextColor(theme.onSurface);
            input.setHintTextColor(theme.onSurfaceVariant);
            input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            input.setFontFeatureSettings("tnum");
            int hp = Math.round(14f * density);
            int vp = Math.round(12f * density);
            input.setPadding(hp, vp, hp, vp);
        }
    }

    /**
     * 纯 Canvas 抗锯齿矢量图标组件，零外部 drawable/图片依赖。
     */
    public static final class VectorIconView extends View {
        public static final int ICON_APPEARANCE = 1;
        public static final int ICON_CONTENT = 2;
        public static final int ICON_MORE = 3;
        public static final int ICON_REFRESH = 4;
        public static final int ICON_BACK = 5;
        public static final int ICON_CHEVRON = 6;

        private final int iconType;
        private int tintColor;
        private boolean filled;
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();

        public VectorIconView(Context context, int iconType, int tintColor) {
            super(context);
            this.iconType = iconType;
            this.tintColor = tintColor;
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeCap(Paint.Cap.ROUND);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);
            fillPaint.setStyle(Paint.Style.FILL);
        }

        public void setTint(int color) {
            if (this.tintColor == color) return;
            this.tintColor = color;
            invalidate();
        }

        public void setFilled(boolean filled) {
            if (this.filled == filled) return;
            this.filled = filled;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            float s = Math.min(w, h);
            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float sw = Math.max(1.5f, s * 0.088f);
            strokePaint.setStrokeWidth(sw);
            strokePaint.setColor(tintColor);
            fillPaint.setColor(tintColor);

            switch (iconType) {
                case ICON_APPEARANCE: {
                    // 胶囊外观图标：圆角胶囊轮廓 + 内部左侧高亮圆点与右侧短条
                    float hw = s * 0.42f;
                    float hh = s * 0.25f;
                    rect.set(cx - hw, cy - hh, cx + hw, cy + hh);
                    if (filled) {
                        fillPaint.setAlpha(48);
                        canvas.drawRoundRect(rect, hh, hh, fillPaint);
                        fillPaint.setAlpha(255);
                    }
                    canvas.drawRoundRect(rect, hh, hh, strokePaint);
                    canvas.drawCircle(cx - s * 0.16f, cy, s * 0.09f, fillPaint);
                    canvas.drawLine(cx + s * 0.03f, cy, cx + s * 0.22f, cy, strokePaint);
                    break;
                }
                case ICON_CONTENT: {
                    // 2x2 圆角卡片模块图标
                    float box = s * 0.30f;
                    float gap = s * 0.06f;
                    float r = s * 0.08f;
                    rect.set(cx - gap - box, cy - gap - box, cx - gap, cy - gap);
                    if (filled) canvas.drawRoundRect(rect, r, r, fillPaint);
                    else canvas.drawRoundRect(rect, r, r, strokePaint);

                    rect.set(cx + gap, cy - gap - box, cx + gap + box, cy - gap);
                    canvas.drawRoundRect(rect, r, r, strokePaint);

                    rect.set(cx - gap - box, cy + gap, cx - gap, cy + gap + box);
                    canvas.drawRoundRect(rect, r, r, strokePaint);

                    rect.set(cx + gap, cy + gap, cx + gap + box, cy + gap + box);
                    if (filled) canvas.drawRoundRect(rect, r, r, fillPaint);
                    else canvas.drawRoundRect(rect, r, r, strokePaint);
                    break;
                }
                case ICON_MORE: {
                    // 交互与更多：三组横向滑块调节线 + 圆点
                    float x1 = cx - s * 0.34f;
                    float x2 = cx + s * 0.34f;
                    float dy = s * 0.24f;
                    float dr = s * 0.095f;
                    float[] ys = new float[]{cy - dy, cy, cy + dy};
                    float[] knobs = new float[]{cx - s * 0.12f, cx + s * 0.14f, cx - s * 0.04f};
                    for (int i = 0; i < 3; i++) {
                        canvas.drawLine(x1, ys[i], x2, ys[i], strokePaint);
                        canvas.drawCircle(knobs[i], ys[i], dr, filled ? fillPaint : fillPaint);
                    }
                    break;
                }
                case ICON_REFRESH: {
                    // 环形刷新箭头
                    float r = s * 0.34f;
                    rect.set(cx - r, cy - r, cx + r, cy + r);
                    canvas.drawArc(rect, -35f, 290f, false, strokePaint);
                    double rad = Math.toRadians(-35f);
                    float ax = cx + (float) (r * Math.cos(rad));
                    float ay = cy + (float) (r * Math.sin(rad));
                    float ah = s * 0.14f;
                    path.reset();
                    path.moveTo(ax - ah * 0.15f, ay - ah * 0.95f);
                    path.lineTo(ax + ah * 0.05f, ay + ah * 0.10f);
                    path.lineTo(ax - ah * 0.95f, ay + ah * 0.08f);
                    canvas.drawPath(path, strokePaint);
                    break;
                }
                case ICON_BACK: {
                    // 左返回箭头
                    float hw = s * 0.26f;
                    float hh = s * 0.26f;
                    canvas.drawLine(cx - hw, cy, cx + hw, cy, strokePaint);
                    path.reset();
                    path.moveTo(cx - hw + hh * 0.85f, cy - hh);
                    path.lineTo(cx - hw, cy);
                    path.lineTo(cx - hw + hh * 0.85f, cy + hh);
                    canvas.drawPath(path, strokePaint);
                    break;
                }
                case ICON_CHEVRON: {
                    // 右箭头 ›
                    float hw = s * 0.12f;
                    float hh = s * 0.22f;
                    path.reset();
                    path.moveTo(cx - hw, cy - hh);
                    path.lineTo(cx + hw, cy);
                    path.lineTo(cx - hw, cy + hh);
                    canvas.drawPath(path, strokePaint);
                    break;
                }
                default:
                    break;
            }
        }
    }

    /**
     * 标志性底部悬浮胶囊导航栏（Floating Pill Navigation Bar）：
     * - 宽幅 CircleShape 胶囊容器（surfaceContainerHigh，无描边，极淡柔和投影）
     * - 未选中项仅显示居中图标，选中项弹簧横向展开为「图标 + 短标签」secondaryContainer 胶囊
     */
    public static final class FloatingPillNavBar extends LinearLayout {

        public interface OnTabSelectedListener {
            void onTabSelected(int index);
        }

        private static final class TabItemHolder {
            final LinearLayout pill;
            final GradientDrawable pillBg;
            final VectorIconView icon;
            final TextView label;
            final float expandedExtraW;
            float progress;
            ValueAnimator animator;

            TabItemHolder(LinearLayout pill, GradientDrawable pillBg, VectorIconView icon,
                          TextView label, float expandedExtraW, float initialProgress) {
                this.pill = pill;
                this.pillBg = pillBg;
                this.icon = icon;
                this.label = label;
                this.expandedExtraW = expandedExtraW;
                this.progress = initialProgress;
            }
        }

        private final M3ETheme theme;
        private final ArgbEvaluator colorEval = new ArgbEvaluator();
        private final List<TabItemHolder> holders = new ArrayList<>();
        private int selectedIndex = 0;
        private OnTabSelectedListener listener;

        public FloatingPillNavBar(Context context, M3ETheme theme, String[] labels, int[] iconTypes) {
            super(context);
            this.theme = theme;
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setClipChildren(false);
            setClipToPadding(false);

            int padH = dp(6);
            int padV = dp(6);
            setPadding(padH, padV, padH, padV);

            GradientDrawable containerBg = M3ETheme.createNoStrokeCardBg(theme.surfaceContainerHigh, dp(999));
            setBackground(containerBg);
            setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    int w = view.getWidth();
                    int h = view.getHeight();
                    if (w > 0 && h > 0) {
                        outline.setRoundRect(0, 0, w, h, h * 0.5f);
                    }
                }
            });
            setClipToOutline(false);
            setElevation(dp(6));
            if (Build.VERSION.SDK_INT >= 28) {
                setOutlineAmbientShadowColor(Color.argb(15, 0, 0, 0));
                setOutlineSpotShadowColor(Color.argb(31, 0, 0, 0));
            }

            int count = Math.min(labels.length, iconTypes.length);
            for (int i = 0; i < count; i++) {
                final int idx = i;
                boolean isSel = (i == 0);

                LinearLayout pill = new LinearLayout(context);
                pill.setOrientation(HORIZONTAL);
                pill.setGravity(Gravity.CENTER);
                pill.setClickable(true);
                pill.setFocusable(true);
                pill.setContentDescription(labels[i]);

                GradientDrawable pillBg = M3ETheme.createNoStrokeCardBg(
                        isSel ? theme.secondaryContainer : Color.TRANSPARENT, dp(999));
                pill.setBackground(pillBg);

                VectorIconView icon = new VectorIconView(context, iconTypes[i],
                        isSel ? theme.onSecondaryContainer : theme.onSurfaceVariant);
                icon.setFilled(isSel);
                LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(20), dp(20));
                pill.addView(icon, iconLp);

                TextView label = new TextView(context);
                label.setText(labels[i]);
                label.setSingleLine(true);
                label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                label.setTextColor(theme.onSecondaryContainer);
                M3ETheme.applyExpressiveTypeface(label, 500, true, false);
                label.setAlpha(isSel ? 1f : 0f);
                float measuredTextW = label.getPaint().measureText(labels[i]);
                // 图标与文字间距 6dp + 选中胶囊两侧额外呼吸留白 16dp，严格防止任何截断
                float extraLabelW = measuredTextW + dp(6);

                LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(
                        isSel ? Math.round(measuredTextW) : 0, ViewGroup.LayoutParams.WRAP_CONTENT);
                lblLp.leftMargin = isSel ? dp(6) : 0;
                pill.addView(label, lblLp);

                TabItemHolder holder = new TabItemHolder(pill, pillBg, icon, label, extraLabelW, isSel ? 1f : 0f);
                holders.add(holder);

                int pillH = dp(48);
                LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
                        computePillWidth(holder, isSel ? 1f : 0f), pillH);
                if (i > 0) pillLp.leftMargin = dp(4);
                addView(pill, pillLp);

                pill.setOnClickListener(v -> {
                    if (selectedIndex == idx) return;
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    setSelectedIndex(idx, true);
                    if (listener != null) listener.onTabSelected(idx);
                });
                attachSpringPress(pill, 0.94f);
                applyHolderState(holder, isSel ? 1f : 0f);
            }
        }

        public void setOnTabSelectedListener(OnTabSelectedListener l) {
            this.listener = l;
        }

        public int getSelectedIndex() {
            return selectedIndex;
        }

        public void setSelectedIndex(int index, boolean animate) {
            if (index < 0 || index >= holders.size()) return;
            this.selectedIndex = index;
            for (int i = 0; i < holders.size(); i++) {
                TabItemHolder h = holders.get(i);
                float target = (i == index) ? 1f : 0f;
                if (h.animator != null) {
                    h.animator.cancel();
                    h.animator = null;
                }
                if (animate) {
                    final float start = h.progress;
                    h.animator = ValueAnimator.ofFloat(start, target);
                    h.animator.setDuration(360L);
                    h.animator.setInterpolator(new SpringInterpolator(0.62f, 380f));
                    h.animator.addUpdateListener(anim -> {
                        float val = (Float) anim.getAnimatedValue();
                        h.progress = val;
                        applyHolderState(h, val);
                    });
                    h.animator.start();
                    if (target > 0.5f) {
                        h.icon.animate().cancel();
                        h.icon.setScaleX(0.88f);
                        h.icon.setScaleY(0.88f);
                        h.icon.animate().scaleX(1f).scaleY(1f)
                                .setDuration(280L)
                                .setInterpolator(springSnappy())
                                .start();
                    }
                } else {
                    h.progress = target;
                    applyHolderState(h, target);
                }
            }
        }

        private int computePillWidth(TabItemHolder h, float rawProgress) {
            float p = Math.max(0f, rawProgress);
            float baseW = dp(48);
            float expandedPad = dp(18);
            return Math.round(baseW + (expandedPad + h.expandedExtraW) * p);
        }

        private void applyHolderState(TabItemHolder h, float rawProgress) {
            float clamped = Math.max(0f, Math.min(1f, rawProgress));
            int pillBgColor = (Integer) colorEval.evaluate(clamped, Color.TRANSPARENT, theme.secondaryContainer);
            h.pillBg.setColor(pillBgColor);
            int iconCol = (Integer) colorEval.evaluate(clamped, theme.onSurfaceVariant, theme.onSecondaryContainer);
            h.icon.setTint(iconCol);
            h.icon.setFilled(clamped >= 0.5f);

            ViewGroup.LayoutParams rawLp = h.pill.getLayoutParams();
            if (rawLp instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) rawLp;
                int targetW = computePillWidth(h, rawProgress);
                if (lp.width != targetW) {
                    lp.width = targetW;
                    h.pill.setLayoutParams(lp);
                }
            }

            ViewGroup.LayoutParams rawLblLp = h.label.getLayoutParams();
            if (rawLblLp instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams lblLp = (LinearLayout.LayoutParams) rawLblLp;
                float textOnlyW = Math.max(0f, h.expandedExtraW - dp(6));
                int w = Math.round(textOnlyW * clamped);
                int lm = Math.round(dp(6) * clamped);
                if (lblLp.width != w || lblLp.leftMargin != lm) {
                    lblLp.width = w;
                    lblLp.leftMargin = lm;
                    h.label.setLayoutParams(lblLp);
                }
            }
            h.label.setAlpha(Math.max(0f, Math.min(1f, (clamped - 0.18f) / 0.82f)));
            h.pill.invalidate();
        }

        private int dp(int v) {
            return Math.round(TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
        }
    }
}
