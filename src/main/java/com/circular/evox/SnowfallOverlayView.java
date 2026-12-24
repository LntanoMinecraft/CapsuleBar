package com.circular.evox;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.Random;

/**
 * 圣诞特别版轻量飘雪覆盖层（纯 Android Framework View，零权限、不拦截任何触摸事件）。
 * 支持摇一摇触发 5 秒暴风雪加速特效。
 */
public final class SnowfallOverlayView extends View {

    private static final int FLAKE_COUNT = 42;

    private static final class Flake {
        float x;
        float y;
        float radius;
        float speedY;
        float driftAmp;
        float phase;
        float vx;
        float vy;
        int alpha;
    }

    private final Flake[] flakes = new Flake[FLAKE_COUNT];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();

    private boolean snowEnabled = true;
    private boolean darkTheme = false;
    private long blizzardUntilMs = 0L;
    private long lastFrameMs = 0L;
    private final int[] screenLoc = new int[2];
    private float lastTouchX = Float.NaN;
    private float lastTouchY = Float.NaN;

    public SnowfallOverlayView(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < FLAKE_COUNT; i++) {
            flakes[i] = new Flake();
        }
    }

    public void setDarkTheme(boolean dark) {
        this.darkTheme = dark;
        invalidate();
    }

    public void setSnowEnabled(boolean enabled) {
        this.snowEnabled = enabled;
        setVisibility(enabled ? View.VISIBLE : View.GONE);
        if (enabled) {
            lastFrameMs = SystemClock.uptimeMillis();
            postInvalidateOnAnimation();
        }
    }

    public boolean isSnowEnabled() {
        return snowEnabled;
    }

    public void triggerBlizzard(long durationMs) {
        this.blizzardUntilMs = SystemClock.uptimeMillis() + Math.max(1500L, durationMs);
        if (!snowEnabled) {
            setSnowEnabled(true);
        } else {
            postInvalidateOnAnimation();
        }
    }

    /**
     * 触摸扫雪：由 Activity.dispatchTouchEvent 旁路通知，绝不拦截任何点击、滑动或滑块事件。
     * 手指轻点会向四周吹散雪花，滑动时会顺着指尖方向柔和扫开附近雪花。
     */
    public void onUserTouch(MotionEvent ev) {
        if (!snowEnabled || ev == null || getWidth() <= 0 || getHeight() <= 0) return;
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            lastTouchX = Float.NaN;
            lastTouchY = Float.NaN;
            return;
        }
        getLocationOnScreen(screenLoc);
        float tx = ev.getRawX() - screenLoc[0];
        float ty = ev.getRawY() - screenLoc[1];
        float d = getResources().getDisplayMetrics().density;
        float radius = (action == MotionEvent.ACTION_DOWN ? 72f : 84f) * d;
        float radiusSq = radius * radius;
        float maxVel = 420f * d;

        float sweepDx = 0f;
        float sweepDy = 0f;
        if (action == MotionEvent.ACTION_MOVE && !Float.isNaN(lastTouchX)) {
            sweepDx = Math.max(-48f * d, Math.min(48f * d, tx - lastTouchX));
            sweepDy = Math.max(-48f * d, Math.min(48f * d, ty - lastTouchY));
        }
        lastTouchX = tx;
        lastTouchY = ty;

        for (Flake f : flakes) {
            float dx = f.x - tx;
            float dy = f.y - ty;
            float distSq = dx * dx + dy * dy;
            if (distSq >= radiusSq) continue;
            float dist = (float) Math.sqrt(Math.max(1f, distSq));
            float factor = 1f - (dist / radius);
            float nx = dx / dist;
            float ny = dy / dist;
            float radialImpulse = (action == MotionEvent.ACTION_DOWN ? 185f : 115f) * d * factor;
            f.vx += nx * radialImpulse + sweepDx * 9.5f * factor;
            f.vy += ny * radialImpulse + sweepDy * 9.5f * factor;
            f.vx = Math.max(-maxVel, Math.min(maxVel, f.vx));
            f.vy = Math.max(-maxVel, Math.min(maxVel, f.vy));
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        return false;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        float d = getResources().getDisplayMetrics().density;
        for (Flake f : flakes) {
            resetFlake(f, w, h, d, true);
        }
        lastFrameMs = SystemClock.uptimeMillis();
    }

    private void resetFlake(Flake f, int w, int h, float d, boolean randomY) {
        f.x = rnd.nextFloat() * w;
        f.y = randomY ? (rnd.nextFloat() * h) : (-rnd.nextFloat() * 24f * d);
        f.radius = (1.6f + rnd.nextFloat() * 2.8f) * d;
        f.speedY = (24f + rnd.nextFloat() * 44f) * d;
        f.driftAmp = (8f + rnd.nextFloat() * 18f) * d;
        f.phase = rnd.nextFloat() * (float) (Math.PI * 2.0);
        f.vx = 0f;
        f.vy = 0f;
        f.alpha = 90 + rnd.nextInt(130);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!snowEnabled) return;
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        long now = SystemClock.uptimeMillis();
        float dt = (lastFrameMs > 0L) ? Math.min(0.05f, (now - lastFrameMs) / 1000f) : 0.016f;
        lastFrameMs = now;

        boolean blizzard = now < blizzardUntilMs;
        float speedMul = blizzard ? 3.2f : 1.0f;
        float windX = blizzard ? (95f * getResources().getDisplayMetrics().density) : 0f;
        float d = getResources().getDisplayMetrics().density;

        int baseRgb = darkTheme ? Color.rgb(235, 244, 255) : Color.rgb(165, 198, 238);
        int r = Color.red(baseRgb);
        int g = Color.green(baseRgb);
        int b = Color.blue(baseRgb);

        float drag = Math.max(0f, 1f - 3.4f * dt);
        for (Flake f : flakes) {
            f.y += (f.speedY * speedMul + f.vy) * dt;
            f.phase += (blizzard ? 3.2f : 1.15f) * dt;
            f.x += ((float) Math.sin(f.phase) * f.driftAmp + windX + f.vx) * dt;
            f.vx *= drag;
            f.vy *= drag;

            if (f.y > h + f.radius * 2f) {
                resetFlake(f, w, h, d, false);
            }
            if (f.x > w + f.radius * 2f) {
                f.x = -f.radius;
            } else if (f.x < -f.radius * 2f) {
                f.x = w + f.radius;
            }

            int a = blizzard ? Math.min(245, (int) (f.alpha * 1.25f)) : f.alpha;
            paint.setColor(Color.argb(a, r, g, b));
            canvas.drawCircle(f.x, f.y, f.radius, paint);
        }

        postInvalidateOnAnimation();
    }

    /**
     * 卡片顶部圆润积雪装饰 Drawable（纯 Framework 绘制，零图片资源）。
     * 在浅色/深色主题下均保留柔和冰蓝底影，确保在白色或深色卡片顶部都清晰可见。
     */
    public static final class SnowCapDrawable extends Drawable {

        private final Paint snowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path snowPath = new Path();
        private final Path shadePath = new Path();
        private final float cornerRadiusPx;
        private final float density;
        private boolean darkTheme;
        private boolean visible;
        private final int seedOffset;

        public SnowCapDrawable(float cornerRadiusPx, float density, boolean darkTheme, boolean visible, int seedOffset) {
            this.cornerRadiusPx = cornerRadiusPx;
            this.density = density;
            this.darkTheme = darkTheme;
            this.visible = visible;
            this.seedOffset = seedOffset;
            snowPaint.setStyle(Paint.Style.FILL);
            shadePaint.setStyle(Paint.Style.FILL);
        }

        public void setSnowVisible(boolean visible) {
            if (this.visible != visible) {
                this.visible = visible;
                invalidateSelf();
            }
        }

        public void setDarkTheme(boolean darkTheme) {
            if (this.darkTheme != darkTheme) {
                this.darkTheme = darkTheme;
                invalidateSelf();
            }
        }

        @Override
        public void draw(Canvas canvas) {
            if (!visible) return;
            Rect b = getBounds();
            float w = b.width();
            if (w <= cornerRadiusPx * 2f) return;

            float d = density;
            float left = b.left;
            float top = b.top;
            float right = b.right;
            float r = Math.min(cornerRadiusPx, w * 0.25f);

            // 沿着卡片顶部圆角铺开两段柔和起伏的积雪曲线
            float wave1 = ((seedOffset % 3) - 1) * 1.1f * d;
            float baseH = 7.5f * d;
            float lipOffset = 2.0f * d;

            snowPath.reset();
            snowPath.moveTo(left, top + r * 0.85f);
            snowPath.quadTo(left + r * 0.08f, top + 0.5f * d, left + r * 0.92f, top);
            snowPath.lineTo(right - r * 0.92f, top);
            snowPath.quadTo(right - r * 0.08f, top + 0.5f * d, right, top + r * 0.85f);

            // 积雪下缘起伏（中间厚、两侧自然垂落，避免呆板直线）
            snowPath.cubicTo(
                    right - w * 0.09f, top + baseH + 2.8f * d,
                    right - w * 0.20f, top + baseH - 2.6f * d + wave1,
                    right - w * 0.34f, top + baseH + 1.8f * d
            );
            snowPath.cubicTo(
                    right - w * 0.46f, top + baseH + 4.2f * d - wave1,
                    left + w * 0.40f, top + baseH - 2.8f * d,
                    left + w * 0.26f, top + baseH + 2.2f * d + wave1
            );
            snowPath.cubicTo(
                    left + w * 0.14f, top + baseH + 4.4f * d,
                    left + w * 0.05f, top + baseH - 0.8f * d,
                    left, top + r * 0.85f
            );
            snowPath.close();

            // 下缘浅冰蓝阴影，让白色积雪在浅色卡片上也有层次感
            shadePath.reset();
            shadePath.set(snowPath);
            shadePath.offset(0f, lipOffset);

            canvas.save();
            // 裁剪到卡片圆角顶部，防止积雪溢出边框
            Path clip = new Path();
            clip.addRoundRect(left, top, right, b.bottom,
                    new float[]{r, r, r, r, r, r, r, r}, Path.Direction.CW);
            canvas.clipPath(clip);

            shadePaint.setColor(darkTheme ? 0x557CA7D6 : 0x669EC5EC);
            snowPaint.setColor(darkTheme ? 0xE6EEF6FF : 0xFAFFFFFF);
            canvas.drawPath(shadePath, shadePaint);
            canvas.drawPath(snowPath, snowPaint);
            canvas.restore();
        }

        @Override
        public void setAlpha(int alpha) {
            snowPaint.setAlpha(alpha);
            shadePaint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            snowPaint.setColorFilter(colorFilter);
            shadePaint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /**
     * 顶部垂落暖黄呼吸闪烁圣诞小彩灯视图（纯 Framework View，不拦截触摸）。
     */
    public static final class ChristmasLightsView extends View {

        private static final int BULB_COUNT = 11;
        private static final int[] BULB_COLORS = new int[]{
                0xFFFFD166, // 暖金黄
                0xFFFFF1A8, // 暖奶黄
                0xFFFFB703, // 琥珀黄
                0xFFFF758F, // 点缀暖红
                0xFFFFD166, // 暖金黄
                0xFFFFF3B0, // 柔光白黄
                0xFFFFB703, // 琥珀黄
                0xFFFFD166, // 暖金黄
                0xFFFF758F, // 点缀暖红
                0xFFFFF1A8, // 暖奶黄
                0xFFFFD166  // 暖金黄
        };

        private final Paint wirePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint capPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bulbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path wirePath = new Path();
        private boolean lightsOn = false;
        private boolean darkTheme = false;

        public ChristmasLightsView(Context context) {
            super(context);
            setClickable(false);
            setFocusable(false);
            wirePaint.setStyle(Paint.Style.STROKE);
            wirePaint.setStrokeCap(Paint.Cap.ROUND);
            capPaint.setStyle(Paint.Style.FILL);
            glowPaint.setStyle(Paint.Style.FILL);
            bulbPaint.setStyle(Paint.Style.FILL);
            setVisibility(View.GONE);
        }

        public void setDarkTheme(boolean dark) {
            this.darkTheme = dark;
            invalidate();
        }

        public boolean isLightsOn() {
            return lightsOn;
        }

        public void setLightsOn(boolean on, boolean animate) {
            this.lightsOn = on;
            float d = getResources().getDisplayMetrics().density;
            float hideY = -56f * d;
            animate().cancel();
            if (on) {
                setVisibility(View.VISIBLE);
                if (animate) {
                    setTranslationY(hideY);
                    setAlpha(0f);
                    animate()
                            .translationY(0f)
                            .alpha(1f)
                            .setDuration(420L)
                            .setInterpolator(M3EViews.springGentle())
                            .start();
                } else {
                    setTranslationY(0f);
                    setAlpha(1f);
                }
                postInvalidateOnAnimation();
            } else {
                if (animate && getVisibility() == View.VISIBLE) {
                    animate()
                            .translationY(hideY)
                            .alpha(0f)
                            .setDuration(260L)
                            .withEndAction(() -> {
                                if (!lightsOn) setVisibility(View.GONE);
                            })
                            .start();
                } else {
                    setTranslationY(hideY);
                    setAlpha(0f);
                    setVisibility(View.GONE);
                }
            }
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent event) {
            return false;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (!lightsOn && getAlpha() <= 0.01f) return;
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            float d = getResources().getDisplayMetrics().density;
            float topY = 2f * d;
            float sagY = 18f * d;

            // 绘制两段自然垂落的灯串电线
            wirePath.reset();
            wirePath.moveTo(-4f * d, topY);
            wirePath.quadTo(w * 0.25f, sagY, w * 0.50f, topY + 4f * d);
            wirePath.quadTo(w * 0.75f, sagY, w + 4f * d, topY);

            wirePaint.setStrokeWidth(1.5f * d);
            wirePaint.setColor(darkTheme ? 0xCC3A4A3E : 0xAA2F3E34);
            canvas.drawPath(wirePath, wirePaint);

            capPaint.setColor(darkTheme ? 0xFF4B5B50 : 0xFF334137);
            float tSec = SystemClock.uptimeMillis() / 1000f;

            for (int i = 0; i < BULB_COUNT; i++) {
                float frac = (i + 0.5f) / BULB_COUNT;
                float x = frac * w;
                // 计算二次贝塞尔曲线上对应 x 的垂落高度
                float localT = (frac < 0.5f) ? (frac * 2f) : ((frac - 0.5f) * 2f);
                float p0y = (frac < 0.5f) ? topY : (topY + 4f * d);
                float p1y = sagY;
                float p2y = (frac < 0.5f) ? (topY + 4f * d) : topY;
                float inv = 1f - localT;
                float wireY = inv * inv * p0y + 2f * inv * localT * p1y + localT * localT * p2y;

                // 呼吸闪烁脉冲（每个灯泡错峰相位）
                float wave = 0.5f + 0.5f * (float) Math.sin(tSec * 2.6f + i * 0.85f);
                float twinkle = 0.55f + 0.45f * wave;

                int baseColor = BULB_COLORS[i % BULB_COLORS.length];
                int r = Color.red(baseColor);
                int g = Color.green(baseColor);
                int b = Color.blue(baseColor);

                // 灯座小帽
                canvas.drawRoundRect(
                        x - 2.0f * d, wireY - 0.5f * d,
                        x + 2.0f * d, wireY + 3.2f * d,
                        1.0f * d, 1.0f * d, capPaint
                );

                float bulbCy = wireY + 7.2f * d;
                // 外层暖光晕
                int outerAlpha = Math.round((darkTheme ? 78f : 62f) * twinkle);
                glowPaint.setColor(Color.argb(outerAlpha, r, g, b));
                canvas.drawCircle(x, bulbCy, (9.5f + 2.5f * wave) * d, glowPaint);

                int innerAlpha = Math.round((darkTheme ? 140f : 115f) * twinkle);
                glowPaint.setColor(Color.argb(innerAlpha, r, g, b));
                canvas.drawCircle(x, bulbCy, 5.8f * d, glowPaint);

                // 灯泡本体 + 亮芯
                bulbPaint.setColor(Color.argb(Math.round(215 + 40 * wave), r, g, b));
                canvas.drawOval(
                        x - 3.2f * d, wireY + 2.8f * d,
                        x + 3.2f * d, wireY + 11.4f * d,
                        bulbPaint
                );
                bulbPaint.setColor(Color.argb(Math.round(160 + 85 * wave), 255, 253, 240));
                canvas.drawCircle(x - 0.7f * d, bulbCy - 0.8f * d, 1.3f * d, bulbPaint);
            }

            if (lightsOn) {
                postInvalidateOnAnimation();
            }
        }
    }
}
