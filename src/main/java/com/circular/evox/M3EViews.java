package com.circular.evox;

import android.animation.ArgbEvaluator;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import android.widget.Button;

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
}
