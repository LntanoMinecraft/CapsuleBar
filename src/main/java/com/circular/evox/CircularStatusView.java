package com.circular.evox;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.*;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import android.view.animation.DecelerateInterpolator;

public class CircularStatusView extends View {
    private static boolean sAliveLogged = false;

    public int batteryLevel = 91;
    public boolean isCharging = false;

    public boolean wifiConnected = false;
    public int wifiLevel = 0;
    public boolean cellularDataActive = false;

    public int sim1Level = -1;
    public int sim2Level = -1;
    public boolean sim1Is5G = false;
    public boolean sim2Is5G = false;
    public boolean sim1Roam = false;
    public boolean sim2Roam = false;
    public String sim1NetGen = "4G";
    public String sim2NetGen = "4G";
    public int dataSlot = -1;

    public boolean isPowerSaveMode = false;
    public int lowBattThreshold = GestureConfig.DEFAULT_LOW_BATT_THRESHOLD;

    public boolean vpnOnWifi = false;
    public int vpnCellularSlot = -1;

    public boolean btOn = false;
    public boolean btConnected = false;
    public boolean nfcOn = false;
    public int ringerMode = android.media.AudioManager.RINGER_MODE_NORMAL;
    public float powerWatts = 0f;
    public boolean alarmOn = false;
    public boolean locationOn = false;
    public boolean dndOn = false;
    public boolean hotspotOn = false;
    public float batteryTempC = 0f;
    public boolean airplaneOn = false;
    public long rxBps = 0L;
    public long txBps = 0L;

    // 外观、缩放与颜色配置（支持热更新）
    public String style = GestureConfig.STYLE_CAPSULE;
    public int scalePercent = 100;
    public int offsetXdp = 0;
    public int offsetYdp = 0;
    public String colorMode = GestureConfig.COLOR_MODE_MONET;
    public int customChargeColor = GestureConfig.DEFAULT_CUSTOM_CHARGE_COLOR;
    public int customFastChargeColor = GestureConfig.DEFAULT_CUSTOM_FAST_CHARGE_COLOR;
    public int customLowBattColor = GestureConfig.DEFAULT_CUSTOM_LOW_BATT_COLOR;
    public int customPowerSaveColor = GestureConfig.DEFAULT_CUSTOM_POWER_SAVE_COLOR;
    public int customVpnColor = GestureConfig.DEFAULT_CUSTOM_VPN_COLOR;
    public int innerGapDp = 0;
    public String cellDisplayMode = GestureConfig.CELL_DISPLAY_ICON;
    public boolean capsuleFillEnabled = false;
    public int capsuleFillColor = GestureConfig.DEFAULT_CAPSULE_FILL_COLOR;
    public int capsuleFillAlpha = GestureConfig.DEFAULT_CAPSULE_FILL_ALPHA;
    public boolean adaptiveWidth = true;
    public String capsuleItems = GestureConfig.DEFAULT_CAPSULE_ITEMS;
    public int capsuleMaxItems = GestureConfig.DEFAULT_CAPSULE_MAX_ITEMS;
    public String ringCenterItem = GestureConfig.DEFAULT_RING_CENTER_ITEM;
    public boolean antiBurnIn = true;
    public boolean chargingWavyProgress = false;
    public boolean capsuleSeparatorDot = true;

    // 防烧屏微移周期（12 步轨道错开 + 轻微宽高形变，不动 LayoutParams）
    private static final float[][] BURN_IN_ORBIT = new float[][]{
            {0f, 0f, 0f, 0f},
            {1.1f, -0.7f, -0.6f, -0.5f},
            {-1.0f, 0.8f, 0.6f, -0.4f},
            {0.8f, 0.9f, -0.5f, 0.5f},
            {-1.1f, -0.8f, 0.5f, 0.4f},
            {1.3f, 0.0f, -0.7f, 0.0f},
            {-0.6f, 1.0f, 0.4f, -0.6f},
            {0.6f, -1.0f, -0.4f, 0.6f},
            {-1.3f, 0.2f, 0.7f, -0.2f},
            {0.9f, -0.5f, -0.5f, 0.5f},
            {-0.7f, -0.9f, 0.4f, 0.5f},
            {0.4f, 0.8f, -0.3f, -0.5f}
    };
    public float baseVisualScale = 1f;
    public float restingTranslationX = 0f;
    public boolean isTransitionOverlay = false;
    public boolean suppressDrawForGlide = false;
    private int burnInStepOffset = 0;
    private int lastVisibleCapsuleCount = -1;

    public boolean hapticEnabled = true;
    public boolean hasGestureActive = true;

    public float baseCapsuleWidthDp = 50f;
    public float baseRingWidthDp = 28f;
    public float baseRingHeightDp = 26f;
    public float baseHeightDp = 22.5f;
    public int tintColor = Color.WHITE;

    private float chargeAnimFraction = 1f;
    private ValueAnimator chargeAnimator;
    private float wavePhase = 0f;
    private ValueAnimator waveAnimator;
    private final Path wavePath = new Path();
    private final float[] wavePos = new float[2];
    private final float[] waveTan = new float[2];

    // 触摸防劫持下拉状态栏：记录按下坐标，一旦检测纵向/大幅滑动即立刻交还状态栏
    private float downRawX = 0f;
    private float downRawY = 0f;
    private boolean passedToShade = false;
    private final int touchSlop;

    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private Typeface cachedCellularGenTypeface = null;
    private int cachedCellularGenWeightAdj = Integer.MIN_VALUE;

    private final Path ccwPath = new Path();
    private final Path progressPath = new Path();
    private final PathMeasure pathMeasure = new PathMeasure();

    public CircularStatusView(Context context) {
        super(context);
        touchSlop = Math.max(8, ViewConfiguration.get(context).getScaledTouchSlop());

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);

        fillPaint.setStyle(Paint.Style.FILL);

        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTypeface(resolveCellularGenTypeface());
        textPaint.setFakeBoldText(false);
    }

    public void applyVisualConfig(GestureConfig cfg) {
        if (cfg == null) return;
        boolean layoutChanged = !cfg.style.equals(this.style)
                || this.scalePercent != cfg.scalePercent
                || this.adaptiveWidth != cfg.adaptiveWidth
                || this.capsuleMaxItems != cfg.capsuleMaxItems
                || !cfg.capsuleItems.equals(this.capsuleItems);
        this.style = cfg.style;
        this.scalePercent = GestureConfig.clampScale(cfg.scalePercent);
        this.offsetXdp = GestureConfig.clampOffsetX(cfg.offsetXdp);
        this.offsetYdp = GestureConfig.clampOffsetY(cfg.offsetYdp);
        this.lowBattThreshold = cfg.lowBattThreshold;
        this.colorMode = cfg.colorMode;
        this.customChargeColor = cfg.customChargeColor;
        this.customFastChargeColor = cfg.customFastChargeColor;
        this.customLowBattColor = cfg.customLowBattColor;
        this.customPowerSaveColor = cfg.customPowerSaveColor;
        this.customVpnColor = cfg.customVpnColor;
        this.innerGapDp = GestureConfig.clampInnerGap(cfg.innerGapDp);
        this.cellDisplayMode = cfg.cellDisplayMode != null ? cfg.cellDisplayMode : GestureConfig.CELL_DISPLAY_ICON;
        this.capsuleFillEnabled = cfg.capsuleFillEnabled;
        this.capsuleFillColor = cfg.capsuleFillColor;
        this.capsuleFillAlpha = GestureConfig.clampFillAlpha(cfg.capsuleFillAlpha);
        this.adaptiveWidth = cfg.adaptiveWidth;
        this.capsuleMaxItems = GestureConfig.clampMaxItems(cfg.capsuleMaxItems);
        this.capsuleItems = GestureConfig.joinCapsuleItems(GestureConfig.parseCapsuleItems(cfg.capsuleItems, this.capsuleMaxItems));
        this.ringCenterItem = cfg.ringCenterItem != null ? cfg.ringCenterItem : GestureConfig.DEFAULT_RING_CENTER_ITEM;
        this.antiBurnIn = cfg.antiBurnIn;
        this.chargingWavyProgress = cfg.chargingWavyProgress;
        this.capsuleSeparatorDot = cfg.capsuleSeparatorDot;
        syncWaveAnimator();
        this.hapticEnabled = cfg.hapticEnabled;
        this.hasGestureActive = cfg.hasAnyGesture();

        syncOffsetXLayout();
        setTranslationY(dp2px(this.offsetYdp));
        if (layoutChanged) {
            requestLayout();
        }
        invalidate();
    }

    /**
     * 将水平偏移 (offsetXdp) 转换为真实布局占位（负偏移增加右侧 margin 或自身右侧占位宽度，
     * 推动左侧勿扰/静音/蓝牙/网速图标同步左移，绝不重叠；正偏移不增大 leftMargin，
     * 先消耗 baseEndMargin 再用 translationX 真正右移胶囊，避免反推左侧图标产生空隙）。
     */
    public void syncOffsetXLayout() {
        if (isTransitionOverlay) return;
        android.view.ViewParent parent = getParent();
        android.view.ViewGroup.LayoutParams rawLp = getLayoutParams();
        if (parent instanceof android.widget.FrameLayout
                && "capsulebar_compose_wrapper".equals(((android.widget.FrameLayout) parent).getTag())
                && rawLp instanceof android.widget.FrameLayout.LayoutParams) {
            setLayoutRightPadPx(0);
            android.widget.FrameLayout.LayoutParams flp = (android.widget.FrameLayout.LayoutParams) rawLp;
            int rightM = (this.offsetXdp < 0) ? Math.round(dp2px(-this.offsetXdp)) : 0;
            float tx = ((this.offsetXdp > 0) ? dp2px(this.offsetXdp) : 0f) + edgeClampOffsetPx;
            this.restingTranslationX = tx;
            if (getTranslationX() != tx) setTranslationX(tx);
            if (flp.leftMargin != 0 || flp.rightMargin != rightM) {
                flp.leftMargin = 0;
                flp.rightMargin = rightM;
                setLayoutParams(flp);
                ((android.view.View) parent).requestLayout();
            }
            post(this::clampToScreenRightEdge);
            return;
        }
        if (parent instanceof android.widget.LinearLayout
                && rawLp instanceof android.widget.LinearLayout.LayoutParams) {
            setLayoutRightPadPx(0);
            android.widget.LinearLayout.LayoutParams llp = (android.widget.LinearLayout.LayoutParams) rawLp;
            int baseStartM = Math.round(dp2px(2f));
            int baseEndM = Math.round(dp2px(Math.max(2, this.baseEndMarginDp)));
            int rightM;
            float tx;
            if (this.offsetXdp <= 0) {
                rightM = baseEndM + Math.round(dp2px(-this.offsetXdp)) + edgeClampRightMarginPx;
                tx = 0f;
            } else {
                int posPx = Math.round(dp2px(this.offsetXdp));
                int usedMargin = Math.min(baseEndM, posPx);
                rightM = Math.max(0, baseEndM - usedMargin) + edgeClampRightMarginPx;
                tx = (posPx - usedMargin) + edgeClampOffsetPx;
            }
            this.restingTranslationX = tx;
            if (getTranslationX() != tx) setTranslationX(tx);
            if (llp.leftMargin != baseStartM || llp.rightMargin != rightM) {
                llp.leftMargin = baseStartM;
                llp.rightMargin = rightM;
                setLayoutParams(llp);
                ((android.view.View) parent).requestLayout();
            }
            post(this::clampToScreenRightEdge);
            return;
        }
        // 非 LinearLayout 容器（如 HyperOS 4 MiuiStatusBatteryContainer / RelativeLayout / ConstraintLayout / FrameLayout）：
        // 负偏移通过自身右侧占位宽度 (layoutRightPadPx) 让父布局自然将左侧勿扰/静音/蓝牙/网速图标同步左推，避免 translationX 覆盖左侧图标
        if (this.offsetXdp < 0) {
            int padPx = Math.round(dp2px(-this.offsetXdp));
            setLayoutRightPadPx(padPx);
            this.restingTranslationX = edgeClampOffsetPx;
            if (getTranslationX() != edgeClampOffsetPx) setTranslationX(edgeClampOffsetPx);
        } else {
            setLayoutRightPadPx(0);
            float tx = dp2px(this.offsetXdp) + edgeClampOffsetPx;
            this.restingTranslationX = tx;
            if (getTranslationX() != tx) setTranslationX(tx);
        }
        post(this::clampToScreenRightEdge);
    }

    private void setLayoutRightPadPx(int padPx) {
        int clamped = Math.max(0, padPx);
        if (this.layoutRightPadPx != clamped) {
            this.layoutRightPadPx = clamped;
            requestLayout();
            android.view.ViewParent p = getParent();
            if (p instanceof android.view.View) {
                ((android.view.View) p).requestLayout();
            }
        }
    }

    private float edgeClampOffsetPx = 0f;
    public int baseEndMarginDp = 2;
    private int edgeClampRightMarginPx = 0;
    private int layoutRightPadPx = 0;
    private int lastClampedScreenW = 0;
    private final int[] screenLocBuf = new int[2];

    @Override
    protected void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        cachedCellularGenTypeface = null;
        cachedCellularGenWeightAdj = Integer.MIN_VALUE;
        // 横竖屏切换或锁屏旋转切回竖屏时立即复位右缘防溢出补偿，防止旧方向补偿残留导致偏左不贴边
        if (edgeClampRightMarginPx != 0 || edgeClampOffsetPx != 0f) {
            edgeClampRightMarginPx = 0;
            edgeClampOffsetPx = 0f;
            syncOffsetXLayout();
        }
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        post(this::clampToScreenRightEdge);
    }

    private void clampToScreenRightEdge() {
        if (isTransitionOverlay) return;
        int w = getWidth();
        if (w <= 0 || !isAttachedToWindow() || !isShown()) return;
        int screenW = getResources().getDisplayMetrics().widthPixels;
        if (screenW <= 0) return;
        // 屏幕宽度变化（横竖屏切换 / 横屏锁屏后亮屏转竖屏）：先清零补偿，等待新方向稳定布局后再判定
        if (lastClampedScreenW != 0 && lastClampedScreenW != screenW) {
            lastClampedScreenW = screenW;
            if (edgeClampRightMarginPx != 0 || edgeClampOffsetPx != 0f) {
                edgeClampRightMarginPx = 0;
                edgeClampOffsetPx = 0f;
                syncOffsetXLayout();
            }
            return;
        }
        lastClampedScreenW = screenW;
        // 旋转过渡帧拦截：StatusBar 根容器尚未完成新方向布局时（rootW != screenW），绝不根据旧坐标累加补偿
        android.view.View root = getRootView();
        int rootW = root != null ? root.getWidth() : 0;
        if (rootW > 0 && Math.abs(rootW - screenW) > 4) return;

        getLocationOnScreen(screenLocBuf);
        if (screenLocBuf[0] < 0 || screenLocBuf[0] >= screenW) return;
        // 仅在真正超出物理屏幕右缘（保留 2dp 安全边）时介入，不覆盖系统自身的圆角/状态栏 paddingEnd
        int contentW = Math.max(1, w - Math.max(0, layoutRightPadPx));
        float safeRight = screenW - dp2px(2f);
        float visualExtraRight = Math.max(0f, (baseVisualScale - 1f) * contentW * 0.5f);
        float currentRight = screenLocBuf[0] + contentW + visualExtraRight;
        float overflow = currentRight - safeRight;
        android.view.ViewParent parent = getParent();
        if (parent instanceof android.widget.LinearLayout
                && getLayoutParams() instanceof android.widget.LinearLayout.LayoutParams
                && this.offsetXdp <= 0) {
            // 在 LinearLayout 中通过调整 rightMargin 回拉/恢复，推动左侧兄弟视图同步移动且避免永久残留偏左
            if (overflow > 1.5f) {
                int add = Math.min(Math.round(dp2px(36f)) - edgeClampRightMarginPx, Math.round(overflow));
                if (add > 0) {
                    edgeClampRightMarginPx += add;
                    syncOffsetXLayout();
                }
            } else if (edgeClampRightMarginPx > 0 && overflow < -1.5f) {
                int sub = Math.min(edgeClampRightMarginPx, Math.round(-overflow));
                if (sub > 0) {
                    edgeClampRightMarginPx -= sub;
                    syncOffsetXLayout();
                }
            }
            return;
        }
        if (overflow > 1.5f) {
            edgeClampOffsetPx -= overflow;
            restingTranslationX -= overflow;
            setTranslationX(restingTranslationX);
        } else if (edgeClampOffsetPx < 0f && overflow < -4f) {
            float recover = Math.min(-edgeClampOffsetPx, -overflow - 2f);
            if (recover > 1f) {
                edgeClampOffsetPx += recover;
                restingTranslationX += recover;
                setTranslationX(restingTranslationX);
            }
        }
    }

    private float dp2px(float dp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    public void setChargingState(boolean charging) {
        if (this.isCharging == charging) return;
        this.isCharging = charging;
        if (charging) {
            startChargeAnimationOnce();
        } else {
            stopChargeAnimation();
        }
        syncWaveAnimator();
        invalidate();
    }

    private void startChargeAnimationOnce() {
        stopChargeAnimation();
        chargeAnimFraction = 0f;
        chargeAnimator = ValueAnimator.ofFloat(0f, 1f);
        chargeAnimator.setDuration(1100);
        chargeAnimator.setRepeatCount(0);
        chargeAnimator.setInterpolator(new DecelerateInterpolator(1.6f));
        chargeAnimator.addUpdateListener(anim -> {
            chargeAnimFraction = (float) anim.getAnimatedValue();
            invalidate();
        });
        chargeAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                chargeAnimFraction = 1f;
                chargeAnimator = null;
                invalidate();
            }
        });
        chargeAnimator.start();
    }


    private void syncWaveAnimator() {
        if (isCharging && chargingWavyProgress && isAttachedToWindow()) {
            if (waveAnimator == null) {
                waveAnimator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2.0));
                waveAnimator.setDuration(1600);
                waveAnimator.setRepeatCount(ValueAnimator.INFINITE);
                waveAnimator.setInterpolator(new android.view.animation.LinearInterpolator());
                waveAnimator.addUpdateListener(anim -> {
                    wavePhase = (float) anim.getAnimatedValue();
                    invalidate();
                });
                waveAnimator.start();
            }
        } else {
            stopWaveAnimator();
        }
    }

    private void stopWaveAnimator() {
        if (waveAnimator != null) {
            waveAnimator.cancel();
            waveAnimator = null;
        }
        wavePhase = 0f;
    }

    /**
     * MD3E 风格波浪进度条：沿 PathMeasure 的切线法向叠加平滑正弦波。
     */
    private void drawWavySegment(Canvas canvas, PathMeasure pm, float startDist, float drawLen, float strokeW) {
        if (drawLen <= 1f) return;
        wavePath.reset();
        float step = Math.max(1.8f, strokeW * 0.65f);
        float amp = strokeW * 0.52f;
        float freq = (float) (Math.PI * 2.0 / Math.max(10f, strokeW * 3.8f));
        boolean first = true;
        for (float d = 0f; d <= drawLen; d += step) {
            float sample = Math.min(startDist + d, startDist + drawLen);
            if (!pm.getPosTan(sample, wavePos, waveTan)) continue;
            float nx = -waveTan[1];
            float ny = waveTan[0];
            float off = (float) Math.sin(d * freq - wavePhase) * amp;
            float px = wavePos[0] + nx * off;
            float py = wavePos[1] + ny * off;
            if (first) {
                wavePath.moveTo(px, py);
                first = false;
            } else {
                wavePath.lineTo(px, py);
            }
        }
        if (pm.getPosTan(startDist + drawLen, wavePos, waveTan)) {
            float nx = -waveTan[1];
            float ny = waveTan[0];
            float off = (float) Math.sin(drawLen * freq - wavePhase) * amp;
            wavePath.lineTo(wavePos[0] + nx * off, wavePos[1] + ny * off);
        }
        canvas.drawPath(wavePath, strokePaint);
    }

    private void stopChargeAnimation() {
        if (chargeAnimator != null) {
            chargeAnimator.cancel();
            chargeAnimator = null;
        }
        chargeAnimFraction = 1f;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        disableParentClipping(8);
        syncOffsetXLayout();
        setTranslationY(dp2px(offsetYdp));
        burnInStepOffset = (burnInStepOffset + 1) % BURN_IN_ORBIT.length;
        if (isCharging && chargeAnimFraction < 1f && chargeAnimator == null) {
            startChargeAnimationOnce();
        }
        syncWaveAnimator();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (chargeAnimator != null) {
            chargeAnimator.cancel();
            chargeAnimator = null;
        }
        stopWaveAnimator();
        super.onDetachedFromWindow();
    }

    private boolean isCustomColorMode() {
        return GestureConfig.COLOR_MODE_CUSTOM.equals(colorMode);
    }

    private boolean isAccentDisabled() {
        return GestureConfig.COLOR_MODE_OFF.equals(colorMode);
    }

    private int resolveChargeBarColor() {
        if (isAccentDisabled()) return tintColor;
        if (isCustomColorMode()) return customChargeColor;
        int col = lookupSystemColor(new String[]{
                "system_accent1_200",
                "system_accent1_300",
                "system_accent1_100"
        });
        if (col != 0) return col;
        Context ctx = getContext();
        TypedValue tv = new TypedValue();
        if (ctx.getTheme().resolveAttribute(android.R.attr.colorAccent, tv, true)) {
            return tv.data;
        }
        return Color.parseColor("#60A5FA");
    }


    private int resolveFastChargeBarColor() {
        if (isAccentDisabled()) return tintColor;
        if (isCustomColorMode()) return customFastChargeColor;
        // 莫奈快充取色比普通充电更深一档（system_accent1_400/500/600 vs 200/300/100）
        int col = lookupSystemColor(new String[]{
                "system_accent1_500",
                "system_accent1_400",
                "system_accent1_600"
        });
        if (col != 0) return col;
        int base = resolveChargeBarColor();
        float[] hsv = new float[3];
        Color.colorToHSV(base, hsv);
        hsv[1] = Math.min(1f, hsv[1] * 1.18f);
        hsv[2] = Math.max(0.28f, hsv[2] * 0.72f);
        return Color.HSVToColor(hsv);
    }

    private int resolveVpnAccentColor() {
        if (isAccentDisabled()) return tintColor;
        if (isCustomColorMode()) return customVpnColor;
        boolean isDarkIcons = isDarkColor(tintColor);
        String[] resNames = isDarkIcons
                ? new String[]{"system_accent1_500", "system_accent1_400", "system_accent1_600"}
                : new String[]{"system_accent1_300", "system_accent1_400", "system_accent1_200"};
        int col = lookupSystemColor(resNames);
        if (col != 0) return col;

        int base = resolveChargeBarColor();
        float[] hsv = new float[3];
        Color.colorToHSV(base, hsv);
        hsv[1] = Math.min(1f, hsv[1] * 1.15f);
        hsv[2] = Math.max(0.40f, hsv[2] * (isDarkIcons ? 0.78f : 0.88f));
        return Color.HSVToColor(hsv);
    }

    private int resolveLowBattColor() {
        if (isAccentDisabled()) return tintColor;
        if (isCustomColorMode()) return customLowBattColor;
        boolean isDarkIcons = isDarkColor(tintColor);
        String[] resNames = isDarkIcons
                ? new String[]{"system_error_600", "system_error_500"}
                : new String[]{"system_error_300", "system_error_200"};
        int col = lookupSystemColor(resNames);
        if (col != 0) return col;
        return isDarkIcons ? Color.parseColor("#BA1A1A") : Color.parseColor("#FF897D");
    }

    private int resolvePowerSaveColor() {
        if (isAccentDisabled()) return tintColor;
        if (isCustomColorMode()) return customPowerSaveColor;
        boolean isDarkIcons = isDarkColor(tintColor);
        return isDarkIcons ? Color.parseColor("#B87D00") : Color.parseColor("#FDD663");
    }

    private int lookupSystemColor(String[] names) {
        Context ctx = getContext();
        Resources res = ctx.getResources();
        for (String name : names) {
            int id = res.getIdentifier(name, "color", "android");
            if (id != 0) {
                try {
                    return res.getColor(id, ctx.getTheme());
                } catch (Throwable ignored) {}
            }
        }
        return 0;
    }

    private boolean isDarkColor(int color) {
        double lum = 0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color);
        return lum < 128.0;
    }

    /**
     * 修复填充深色时内部图标/数字不反色：启用背景填充且不透明度 >= 15% 时，
     * 按填充色与底色合成后的真实亮度计算前景反色，而不是单纯跟随系统状态栏 tintColor。
     */
    private int resolveInnerForegroundColor() {
        if (capsuleFillEnabled && capsuleFillAlpha >= 15) {
            int bgBase = isDarkColor(tintColor) ? Color.WHITE : Color.BLACK;
            float a = Math.max(0f, Math.min(1f, capsuleFillAlpha / 100f));
            int r = Math.round(Color.red(capsuleFillColor) * a + Color.red(bgBase) * (1f - a));
            int g = Math.round(Color.green(capsuleFillColor) * a + Color.green(bgBase) * (1f - a));
            int b = Math.round(Color.blue(capsuleFillColor) * a + Color.blue(bgBase) * (1f - a));
            int composited = Color.rgb(r, g, b);
            return isDarkColor(composited) ? Color.WHITE : Color.parseColor("#1C1B1F");
        }
        return tintColor;
    }

    private float[] getBurnInShiftPx() {
        if (!antiBurnIn) return new float[]{0f, 0f, 0f, 0f};
        int step = (int) (((System.currentTimeMillis() / 60_000L) + burnInStepOffset) % BURN_IN_ORBIT.length);
        float[] raw = BURN_IN_ORBIT[step];
        float d = getResources().getDisplayMetrics().density;
        float unit = Math.max(1f, d * 0.85f);
        return new float[]{raw[0] * unit, raw[1] * unit, raw[2] * unit, raw[3] * unit};
    }

    private boolean isSlotActive(String itemId) {
        if (GestureConfig.SLOT_BLUETOOTH.equals(itemId)) return btOn;
        if (GestureConfig.SLOT_NFC.equals(itemId)) return nfcOn;
        if (GestureConfig.SLOT_WATTAGE.equals(itemId)) return isCharging || powerWatts >= 0.05f;
        if (GestureConfig.SLOT_RINGER.equals(itemId)) return ringerMode != android.media.AudioManager.RINGER_MODE_NORMAL;
        if (GestureConfig.SLOT_ALARM.equals(itemId)) return alarmOn;
        if (GestureConfig.SLOT_LOCATION.equals(itemId)) return locationOn;
        if (GestureConfig.SLOT_DND.equals(itemId)) return dndOn;
        if (GestureConfig.SLOT_HOTSPOT.equals(itemId)) return hotspotOn;
        if (GestureConfig.SLOT_AIRPLANE.equals(itemId)) return airplaneOn;
        return true;
    }

    private java.util.List<String> resolveVisibleCapsuleItems() {
        java.util.List<String> configured = GestureConfig.parseCapsuleItems(capsuleItems, capsuleMaxItems);
        if (configured.size() <= 2) {
            return configured;
        }
        java.util.List<String> visible = new java.util.ArrayList<>(configured.size());
        for (String id : configured) {
            if (isSlotActive(id)) {
                visible.add(id);
            }
        }
        if (visible.size() < 2) {
            for (String id : configured) {
                if (!visible.contains(id)) {
                    visible.add(id);
                    if (visible.size() >= 2) break;
                }
            }
        }
        java.util.List<String> ordered = new java.util.ArrayList<>(visible.size());
        for (String id : configured) {
            if (visible.contains(id)) {
                ordered.add(id);
            }
        }
        return ordered;
    }

    private float computeEffectiveCapsuleWidthDp() {
        if (!adaptiveWidth) return baseCapsuleWidthDp;
        java.util.List<String> items = resolveVisibleCapsuleItems();
        int count = items.size();
        if (count <= 2 && !items.contains(GestureConfig.SLOT_NET_SPEED)) return baseCapsuleWidthDp;
        float perExtra = capsuleSeparatorDot ? 21.0f : 19.5f;
        float extra = Math.max(0, count - 2) * perExtra;
        if (items.contains(GestureConfig.SLOT_NET_SPEED)) extra += 6.5f;
        return baseCapsuleWidthDp + extra;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float scale = scalePercent / 100f;
        boolean isRing = GestureConfig.STYLE_RING.equals(style);
        float baseW = isRing ? baseRingWidthDp : computeEffectiveCapsuleWidthDp();
        float baseH = isRing ? baseRingHeightDp : baseHeightDp;
        int desiredW = Math.max(1, Math.round(dp2px(baseW * scale)));
        int desiredH = Math.max(1, Math.round(dp2px(baseH * scale)));

        int hMode = MeasureSpec.getMode(heightMeasureSpec);
        int hLimit = MeasureSpec.getSize(heightMeasureSpec);
        int measuredW = desiredW;
        int measuredH = desiredH;
        float visualScale = 1f;
        if ((hMode == MeasureSpec.AT_MOST || hMode == MeasureSpec.EXACTLY) && hLimit > 0 && desiredH > hLimit) {
            // 父容器（如 MIUI 14 状态栏行）锁死行高时，保持胶囊严格等比测量，超出部分用等比 scaleX/scaleY 视觉放大，避免压扁拉长
            measuredH = hLimit;
            measuredW = Math.max(1, Math.round(measuredH * (baseW / baseH)));
            visualScale = Math.min(1.6f, (float) desiredH / Math.max(1, measuredH));
        }
        this.baseVisualScale = visualScale;
        if (Math.abs(getScaleX() - visualScale) > 0.005f || Math.abs(getScaleY() - visualScale) > 0.005f) {
            setScaleX(visualScale);
            setScaleY(visualScale);
        }
        if (visualScale > 1.005f) {
            disableParentClipping(8);
        }
        setPivotX(measuredW / 2f);
        setPivotY(measuredH / 2f);
        setMeasuredDimension(measuredW + Math.max(0, layoutRightPadPx), measuredH);
    }

    public void disableParentClipping(int levels) {
        try {
            ViewParent p = getParent();
            int depth = 0;
            while (p instanceof android.view.ViewGroup && depth < levels) {
                android.view.ViewGroup vg = (android.view.ViewGroup) p;
                if (vg.getClipChildren()) vg.setClipChildren(false);
                if (vg.getClipToPadding()) vg.setClipToPadding(false);
                if (vg.getBackground() == null && vg.getClipToOutline()) vg.setClipToOutline(false);
                p = vg.getParent();
                depth++;
            }
        } catch (Throwable ignored) {}
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (suppressDrawForGlide) return;
        super.onDraw(canvas);
        float w = Math.max(1f, getWidth() - Math.max(0, layoutRightPadPx));
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;

        if (!sAliveLogged) {
            sAliveLogged = true;
            HookBridge.log("CapsuleBar ALIVE v74 (v6.0 · API 101) style=" + style + " w=" + (int) w + " h=" + (int) h);
        }

        try {
            if (GestureConfig.STYLE_RING.equals(style)) {
                drawRingStyle(canvas, w, h);
            } else {
                drawCapsuleStyle(canvas, w, h);
            }
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar onDraw err: " + t);
        }
    }

    private int resolveActiveBatteryBarColor() {
        boolean isLowBattRed = (lowBattThreshold > 0 && batteryLevel <= lowBattThreshold);
        return isCharging
                ? (powerWatts > 10f ? resolveFastChargeBarColor() : resolveChargeBarColor())
                : (isLowBattRed
                        ? resolveLowBattColor()
                        : (isPowerSaveMode ? resolvePowerSaveColor() : tintColor));
    }

    /**
     * 新增环形样式：上方开放底口圆环电量进度 + 中央 Wi-Fi/流量图标 + 底部开口单卡单行/双卡双行点阵（上 SIM1 下 SIM2）。
     */
    private void drawRingStyle(Canvas canvas, float w, float h) {
        float minDim = Math.min(w, h);
        float strokeW = minDim * 0.072f;
        float pad = strokeW * 0.85f;
        float[] bi = getBurnInShiftPx();
        float cx = w / 2f + bi[0] * 0.55f;
        float radius = Math.max(4f, (minDim - pad * 2f) / 2f - Math.abs(bi[2]) * 0.35f);
        float cy = pad + radius + bi[1] * 0.45f;

        RectF arcRect = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);
        if (capsuleFillEnabled) {
            drawInteriorFill(canvas, arcRect, radius, true);
        }
        // 开放底口圆弧：左下 148° 顺时针扫过顶部到右下 32°（总扫角 244°，底部留出宽敞 116° 开口）
        float startAngle = 148f;
        float totalSweep = 244f;

        strokePaint.setStrokeWidth(strokeW);
        strokePaint.setColor(adjustAlpha(tintColor, 0.25f));
        canvas.drawArc(arcRect, startAngle, totalSweep, false, strokePaint);

        float clampedPct = Math.max(0f, Math.min(1f, batteryLevel / 100f));
        float sweep = totalSweep * clampedPct * (isCharging ? chargeAnimFraction : 1f);
        if (sweep > 0f) {
            strokePaint.setColor(resolveActiveBatteryBarColor());
            if (isCharging && chargingWavyProgress) {
                progressPath.reset();
                progressPath.addArc(arcRect, startAngle, sweep);
                pathMeasure.setPath(progressPath, false);
                drawWavySegment(canvas, pathMeasure, 0f, pathMeasure.getLength(), strokeW);
            } else {
                canvas.drawArc(arcRect, startAngle, sweep, false, strokePaint);
            }
        }

        int innerFg = resolveInnerForegroundColor();
        int vpnAccentColor = (vpnOnWifi || vpnCellularSlot >= 0) ? resolveVpnAccentColor() : innerFg;

        // 中央显示项（最多 1 项，支持与胶囊模式相同的自定义种类）
        float iconSize = radius * 0.78f;
        float iconCy = cy - radius * 0.16f;
        String centerId = (ringCenterItem != null && !ringCenterItem.isEmpty())
                ? ringCenterItem : GestureConfig.SLOT_NET;
        if (!GestureConfig.SLOT_NONE.equals(centerId)) {
            drawSlotItem(canvas, centerId, cx, iconCy, radius * 1.45f, iconSize, strokeW, innerFg, vpnAccentColor);
        }

        // 底部开口信号点阵：更大更清晰，单卡单行、双卡双行（上 SIM1 下 SIM2）、无卡单行 4 暗点
        boolean hasSim1 = (sim1Level >= 0);
        boolean hasSim2 = (sim2Level >= 0);
        boolean dualSim = hasSim1 && hasSim2;

        float dotRadius = Math.max(1.2f, minDim * 0.040f);
        float maxSpanW = radius * 1.34f;

        if (dualSim) {
            boolean distinguishDataSim = !wifiConnected && cellularDataActive && (dataSlot == 0 || dataSlot == 1);
            float topDotR = dotRadius;
            float botDotR = dotRadius;
            float topSpanW = maxSpanW;
            float botSpanW = maxSpanW;
            if (distinguishDataSim) {
                float activeR = dotRadius * 1.04f;
                float idleR = Math.max(1.1f, dotRadius * 0.86f);
                if (dataSlot == 0) {
                    topDotR = activeR;
                    botDotR = idleR;
                    botSpanW = maxSpanW * 0.74f;
                } else {
                    topDotR = idleR;
                    topSpanW = maxSpanW * 0.74f;
                    botDotR = activeR;
                }
            }
            float topRowY = cy + radius * 0.46f;
            float botRowY = Math.min(h - Math.max(topDotR, botDotR) * 1.3f, topRowY + dotRadius * 3.0f);
            drawCenteredRingDots(canvas, cx, topRowY, topSpanW, sim1Level, sim1Is5G ? 5 : 4,
                    vpnCellularSlot == 0 && !vpnOnWifi, vpnAccentColor, topDotR);
            drawCenteredRingDots(canvas, cx, botRowY, botSpanW, sim2Level, sim2Is5G ? 5 : 4,
                    vpnCellularSlot == 1 && !vpnOnWifi, vpnAccentColor, botDotR);
        } else {
            float singleRowY = Math.min(h - dotRadius * 1.3f, cy + radius * 0.62f);
            int lvl = hasSim1 ? sim1Level : (hasSim2 ? sim2Level : 0);
            int cnt = hasSim1 ? (sim1Is5G ? 5 : 4) : (hasSim2 ? (sim2Is5G ? 5 : 4) : 4);
            boolean vpn = (hasSim1 && vpnCellularSlot == 0 && !vpnOnWifi)
                    || (hasSim2 && vpnCellularSlot == 1 && !vpnOnWifi);
            drawCenteredRingDots(canvas, cx, singleRowY, maxSpanW, lvl, cnt, vpn, vpnAccentColor, dotRadius);
        }
    }

    private void drawCenteredRingDots(Canvas canvas, float cx, float rowY, float maxSpanW,
                                      int level, int dotCount, boolean vpnActive, int vpnAccentColor, float dotRadius) {
        float spacing = (dotCount > 1) ? Math.min(dotRadius * 4.2f, maxSpanW / (dotCount - 1)) : 0f;
        float totalSpan = (dotCount - 1) * spacing;
        float startX = cx - totalSpan / 2f;
        int litColor = vpnActive ? vpnAccentColor : tintColor;
        int litCount = (dotCount == 5)
                ? Math.round(Math.max(0, Math.min(4, level)) * 5f / 4f)
                : Math.max(0, Math.min(4, level));

        for (int i = 0; i < dotCount; i++) {
            fillPaint.setColor(i < litCount ? litColor : adjustAlpha(tintColor, 0.25f));
            canvas.drawCircle(startX + i * spacing, rowY, dotRadius, fillPaint);
        }
    }

    /**
     * 经典三合一胶囊样式。
     */
    private void drawCapsuleStyle(Canvas canvas, float w, float h) {
        float strokeW = h * 0.085f;
        float pad = strokeW * 0.78f;
        float[] bi = getBurnInShiftPx();
        float safeMaxShiftX = Math.max(0f, Math.min(pad * 0.75f, 2.5f));
        float safeMaxShiftY = Math.max(0f, Math.min(pad * 0.65f, 2.0f));
        float sx = Math.max(-safeMaxShiftX, Math.min(safeMaxShiftX, bi[0]));
        float sy = Math.max(-safeMaxShiftY, Math.min(safeMaxShiftY, bi[1]));
        float sw = Math.max(-safeMaxShiftX * 0.6f, Math.min(safeMaxShiftX * 0.6f, bi[2]));
        float sh = Math.max(-safeMaxShiftY * 0.5f, Math.min(safeMaxShiftY * 0.5f, bi[3]));
        float dotRadius = Math.max(1.5f, strokeW * 0.70f);
        float safeEdgeX = Math.max(strokeW * 1.15f, dotRadius * 1.35f);
        float safeEdgeY = Math.max(strokeW * 0.92f, dotRadius * 1.32f)
                + ((isCharging && chargingWavyProgress) ? Math.max(dp2px(1.1f), strokeW * 0.55f) : 0f);
        float left = Math.max(safeEdgeX, pad + sx - sw * 0.5f);
        float top = Math.max(safeEdgeY, pad + sy - sh * 0.5f);
        float right = Math.min(w - safeEdgeX, w - pad + sx + sw * 0.5f);
        float bottom = Math.min(h - safeEdgeY, h - pad + sy + sh * 0.5f);
        float radius = (bottom - top) / 2f;
        float cx = (left + right) / 2f;
        float cy = (top + bottom) / 2f;

        if (capsuleFillEnabled) {
            drawInteriorFill(canvas, new RectF(left, top, right, bottom), radius, false);
        }
        float dotSpacing = h * 0.205f;
        float metaTextSize = h * 0.24f;
        float straightLeft = left + radius;
        float straightRight = right - radius;

        boolean hasSim1 = (sim1Level >= 0);
        boolean hasSim2 = (sim2Level >= 0);
        boolean dualSim = hasSim1 && hasSim2;

        boolean hasTopDots = dualSim;

        int topLevel = sim1Level;
        int topDotCount = sim1Is5G ? 5 : 4;
        boolean topRoam = sim1Roam;
        boolean topVpn = dualSim && (vpnCellularSlot == 0 && !vpnOnWifi);

        int botLevel;
        int botDotCount;
        boolean botRoam;
        boolean botVpn;
        if (dualSim) {
            botLevel = sim2Level;
            botDotCount = sim2Is5G ? 5 : 4;
            botRoam = sim2Roam;
            botVpn = (vpnCellularSlot == 1 && !vpnOnWifi);
        } else if (hasSim1) {
            botLevel = sim1Level;
            botDotCount = sim1Is5G ? 5 : 4;
            botRoam = sim1Roam;
            botVpn = (vpnCellularSlot == 0 && !vpnOnWifi);
        } else if (hasSim2) {
            botLevel = sim2Level;
            botDotCount = sim2Is5G ? 5 : 4;
            botRoam = sim2Roam;
            botVpn = (vpnCellularSlot == 1 && !vpnOnWifi);
        } else {
            botLevel = 0;
            botDotCount = 4;
            botRoam = false;
            botVpn = false;
        }

        boolean distinguishDataSim = dualSim && !wifiConnected && cellularDataActive && (dataSlot == 0 || dataSlot == 1);
        float topDotRadius = dotRadius;
        float topDotSpacing = dotSpacing;
        float botDotRadius = dotRadius;
        float botDotSpacing = dotSpacing;
        if (distinguishDataSim) {
            float activeR = dotRadius * 1.04f;
            float activeSp = dotSpacing * 1.04f;
            float idleR = Math.max(1.25f, dotRadius * 0.86f);
            float idleSp = dotSpacing * 0.72f;
            if (dataSlot == 0) {
                topDotRadius = activeR;
                topDotSpacing = activeSp;
                botDotRadius = idleR;
                botDotSpacing = idleSp;
            } else {
                topDotRadius = idleR;
                topDotSpacing = idleSp;
                botDotRadius = activeR;
                botDotSpacing = activeSp;
            }
        }

        float[] topGroup = hasTopDots
                ? rowGroup(straightLeft, straightRight, topDotCount, topRoam, topDotSpacing, topDotRadius, metaTextSize)
                : null;
        float[] botGroup = rowGroup(straightLeft, straightRight, botDotCount, botRoam, botDotSpacing, botDotRadius, metaTextSize);

        float botGapLeft = botGroup[0];
        float botGapRight = botGroup[1];
        float topGapLeft = hasTopDots ? topGroup[0] : straightLeft;
        float topGapRight = hasTopDots ? topGroup[1] : straightRight;

        ccwPath.reset();
        ccwPath.moveTo(botGapLeft, bottom);
        if (botGapLeft > left + radius) {
            ccwPath.lineTo(left + radius, bottom);
        }
        ccwPath.arcTo(new RectF(left, top, left + 2f * radius, bottom), 90f, 180f, false);

        if (hasTopDots) {
            if (topGapLeft > left + radius) {
                ccwPath.lineTo(topGapLeft, top);
            }
            ccwPath.moveTo(topGapRight, top);
        }
        if (right - radius > (hasTopDots ? topGapRight : left + radius)) {
            ccwPath.lineTo(right - radius, top);
        }
        ccwPath.arcTo(new RectF(right - 2f * radius, top, right, bottom), -90f, 180f, false);

        if (right - radius > botGapRight) {
            ccwPath.lineTo(botGapRight, bottom);
        }

        strokePaint.setStrokeWidth(strokeW);
        strokePaint.setColor(adjustAlpha(tintColor, 0.25f));
        canvas.drawPath(ccwPath, strokePaint);

        pathMeasure.setPath(ccwPath, false);
        float seg1Len = pathMeasure.getLength();
        float seg2Len = 0f;
        if (pathMeasure.nextContour()) {
            seg2Len = pathMeasure.getLength();
        }
        float totalLen = seg1Len + seg2Len;

        float clampedPct = Math.max(0f, Math.min(1f, batteryLevel / 100f));
        float targetLen = totalLen * clampedPct;
        int activeBarColor = resolveActiveBatteryBarColor();
        float drawLen = isCharging ? (targetLen * chargeAnimFraction) : targetLen;

        if (drawLen > 0f) {
            strokePaint.setColor(activeBarColor);
            pathMeasure.setPath(ccwPath, false);
            progressPath.reset();
            float firstDraw = Math.min(drawLen, seg1Len);
            if (firstDraw > 0f) {
                if (isCharging && chargingWavyProgress) {
                    drawWavySegment(canvas, pathMeasure, 0f, firstDraw, strokeW);
                } else {
                    pathMeasure.getSegment(0f, firstDraw, progressPath, true);
                    canvas.drawPath(progressPath, strokePaint);
                }
            }
            if (drawLen > seg1Len && pathMeasure.nextContour()) {
                progressPath.reset();
                float secondDraw = Math.min(drawLen - seg1Len, seg2Len);
                if (secondDraw > 0f) {
                    if (isCharging && chargingWavyProgress) {
                        drawWavySegment(canvas, pathMeasure, 0f, secondDraw, strokeW);
                    } else {
                        pathMeasure.getSegment(0f, secondDraw, progressPath, true);
                        canvas.drawPath(progressPath, strokePaint);
                    }
                }
            }
        }

        int vpnAccentColor = (vpnOnWifi || vpnCellularSlot >= 0) ? resolveVpnAccentColor() : tintColor;

        if (hasTopDots) {
            drawSignalDots(canvas, top, topGroup, topLevel, topDotCount,
                    topVpn, vpnAccentColor, topRoam, topDotSpacing, topDotRadius, metaTextSize);
        }
        drawSignalDots(canvas, bottom, botGroup, botLevel, botDotCount,
                botVpn, vpnAccentColor, botRoam, botDotSpacing, botDotRadius, metaTextSize);

        int innerFg = resolveInnerForegroundColor();
        int innerVpnCol = (vpnOnWifi || vpnCellularSlot >= 0) ? resolveVpnAccentColor() : innerFg;
        java.util.List<String> items = resolveVisibleCapsuleItems();
        int count = items.size();
        if (adaptiveWidth && lastVisibleCapsuleCount != count) {
            lastVisibleCapsuleCount = count;
            post(this::requestLayout);
        }
        if (count == 2) {
            String leftId = items.get(0);
            String rightId = items.get(1);
            float baseHalfDist = (right - left) * 0.235f;
            float deltaHalf = dp2px(innerGapDp * (scalePercent / 100f)) * 0.5f;
            float maxElemHalf = h * 0.28f;
            float minHalfDist = maxElemHalf + dp2px(0.6f);
            float maxHalfDist = Math.max(minHalfDist, (right - left) * 0.5f - maxElemHalf - strokeW * 1.15f);
            float halfDist = Math.max(minHalfDist, Math.min(maxHalfDist, baseHalfDist + deltaHalf));
            drawSlotItem(canvas, leftId, cx - halfDist, cy, h, h * 0.48f, strokeW, innerFg, innerVpnCol);
            drawSlotItem(canvas, rightId, cx + halfDist, cy, h, h * 0.48f, strokeW, innerFg, innerVpnCol);
            if (capsuleSeparatorDot) {
                drawSeparatorDot(canvas, cx, cy, h, innerFg);
            }
        } else if (count >= 3) {
            float usableW = Math.max(h * 0.5f, (right - left) - strokeW * 2.4f - radius * 0.42f);
            float iconSize = Math.min(h * 0.44f, (usableW / count) * 0.92f);
            float[] itemW = new float[count];
            float sumW = 0f;
            for (int i = 0; i < count; i++) {
                itemW[i] = measureSlotItemWidth(items.get(i), h, iconSize);
                sumW += itemW[i];
            }
            float baseGap = h * 0.14f + dp2px(innerGapDp * (scalePercent / 100f)) * 0.25f;
            if (baseGap < h * 0.06f) baseGap = h * 0.06f;
            float[] gaps = new float[count - 1];
            boolean[] showDot = new boolean[count - 1];
            float sumGap = 0f;
            for (int i = 0; i < count - 1; i++) {
                boolean bothText = isTextLikeSlot(items.get(i)) && isTextLikeSlot(items.get(i + 1));
                showDot[i] = capsuleSeparatorDot;
                float g = baseGap + (showDot[i] ? h * 0.24f : (bothText ? h * 0.12f : 0f));
                gaps[i] = g;
                sumGap += g;
            }
            float totalW = sumW + sumGap;
            if (totalW > usableW && sumGap > 0f) {
                float availGap = Math.max(0f, usableW - sumW);
                float gapScale = Math.max(0.28f, Math.min(1f, availGap / sumGap));
                sumGap = 0f;
                for (int i = 0; i < gaps.length; i++) {
                    gaps[i] *= gapScale;
                    sumGap += gaps[i];
                }
                totalW = sumW + sumGap;
            }
            float compressScale = (totalW > usableW && totalW > 0f) ? (usableW / totalW) : 1f;
            float cursorX = cx - (totalW * compressScale) * 0.5f;
            for (int i = 0; i < count; i++) {
                float iw = itemW[i] * compressScale;
                float itemCx = cursorX + iw * 0.5f;
                drawSlotItem(canvas, items.get(i), itemCx, cy, h, iconSize * compressScale, strokeW, innerFg, innerVpnCol);
                cursorX += iw;
                if (i < count - 1) {
                    float g = gaps[i] * compressScale;
                    if (showDot[i] && g >= dp2px(2.4f)) {
                        drawSeparatorDot(canvas, cursorX + g * 0.5f, cy, h, innerFg);
                    }
                    cursorX += g;
                }
            }
        }
    }

    private boolean isTextLikeSlot(String itemId) {
        if (GestureConfig.SLOT_BATTERY.equals(itemId)
                || GestureConfig.SLOT_WATTAGE.equals(itemId)
                || GestureConfig.SLOT_TEMP.equals(itemId)
                || GestureConfig.SLOT_NET_SPEED.equals(itemId)) {
            return true;
        }
        if (GestureConfig.SLOT_NET.equals(itemId)
                && !wifiConnected
                && cellularDataActive
                && GestureConfig.CELL_DISPLAY_GEN.equals(cellDisplayMode)) {
            return true;
        }
        return false;
    }

    private void drawSeparatorDot(Canvas canvas, float cx, float cy, float h, int fgColor) {
        float dotR = Math.max(dp2px(0.95f), h * 0.055f);
        fillPaint.setColor(adjustAlpha(fgColor, 0.46f));
        canvas.drawCircle(cx, cy, dotR, fillPaint);
    }

    private float measureSlotItemWidth(String itemId, float h, float iconSize) {
        if (GestureConfig.SLOT_BATTERY.equals(itemId)) {
            String batText = String.valueOf(batteryLevel);
            return measureTextSlotWidth(batText, batteryLevel >= 100 ? h * 0.39f : h * 0.42f);
        } else if (GestureConfig.SLOT_WATTAGE.equals(itemId)) {
            float w = Math.max(0f, powerWatts);
            String label = (w >= 10f) ? (Math.round(w) + "W") : String.format(java.util.Locale.US, "%.1fW", w);
            return measureTextSlotWidth(label, label.length() >= 5 ? h * 0.37f : h * 0.42f);
        } else if (GestureConfig.SLOT_TEMP.equals(itemId)) {
            String label = (batteryTempC > 0f) ? (Math.round(batteryTempC) + "°") : "--°";
            return measureTextSlotWidth(label, h * 0.42f);
        } else if (GestureConfig.SLOT_NET_SPEED.equals(itemId)) {
            String upTxt = "↑" + formatCompactSpeed(txBps);
            String dnTxt = "↓" + formatCompactSpeed(rxBps);
            return Math.max(measureTextSlotWidth(upTxt, h * 0.27f), measureTextSlotWidth(dnTxt, h * 0.27f));
        } else if (GestureConfig.SLOT_NET.equals(itemId)) {
            if (!wifiConnected && cellularDataActive) {
                if (GestureConfig.CELL_DISPLAY_GEN.equals(cellDisplayMode)) {
                    String gen = resolveActiveCellularGen();
                    return measureTextSlotWidth(gen, gen.length() >= 3 ? h * 0.37f : h * 0.42f);
                }
                boolean is5GA = "5GA".equals(resolveActiveCellularGen());
                return iconSize * (is5GA ? 1.14f : 1.06f);
            }
            // WiFi 外弧半宽 = 0.74*cos45° + 0.0825 ≈ 0.606*size，真实可视宽度约 1.22*size
            return iconSize * 1.22f;
        } else if (GestureConfig.SLOT_RINGER.equals(itemId)
                || GestureConfig.SLOT_HOTSPOT.equals(itemId)) {
            return iconSize * 0.96f;
        } else if (GestureConfig.SLOT_AIRPLANE.equals(itemId)) {
            return iconSize * 0.94f;
        } else if (GestureConfig.SLOT_BLUETOOTH.equals(itemId)) {
            return iconSize * 0.84f;
        } else if (GestureConfig.SLOT_LOCATION.equals(itemId)) {
            return iconSize * 0.88f;
        }
        return iconSize * 0.92f;
    }

    private float measureTextSlotWidth(String text, float textSize) {
        Typeface prevTf = textPaint.getTypeface();
        boolean prevFb = textPaint.isFakeBoldText();
        float prevSize = textPaint.getTextSize();
        textPaint.setTypeface(resolveCellularGenTypeface());
        textPaint.setFakeBoldText(false);
        textPaint.setTextSize(textSize);
        float w = textPaint.measureText(text);
        textPaint.setTypeface(prevTf);
        textPaint.setFakeBoldText(prevFb);
        textPaint.setTextSize(prevSize);
        return Math.max(w, textSize * 0.45f);
    }

    private String resolveActiveCellularGen() {
        String g = null;
        if (dataSlot == 0) {
            g = (sim1NetGen != null && !sim1NetGen.isEmpty()) ? sim1NetGen : (sim1Is5G ? "5G" : "4G");
        } else if (dataSlot == 1) {
            g = (sim2NetGen != null && !sim2NetGen.isEmpty()) ? sim2NetGen : (sim2Is5G ? "5G" : "4G");
        } else if (sim1Level >= 0) {
            g = (sim1NetGen != null && !sim1NetGen.isEmpty()) ? sim1NetGen : (sim1Is5G ? "5G" : "4G");
        } else if (sim2Level >= 0) {
            g = (sim2NetGen != null && !sim2NetGen.isEmpty()) ? sim2NetGen : (sim2Is5G ? "5G" : "4G");
        }
        return (g != null && !g.isEmpty()) ? g : "4G";
    }

    private Typeface resolveCellularGenTypeface() {
        int weightAdj = 0;
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            try {
                android.content.res.Configuration cfg = getResources().getConfiguration();
                if (cfg != null && cfg.fontWeightAdjustment != android.content.res.Configuration.FONT_WEIGHT_ADJUSTMENT_UNDEFINED) {
                    weightAdj = cfg.fontWeightAdjustment;
                }
            } catch (Throwable ignored) {}
        }
        if (cachedCellularGenTypeface != null && cachedCellularGenWeightAdj == weightAdj) {
            return cachedCellularGenTypeface;
        }
        Typeface tf;
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            int weight = Math.max(100, Math.min(1000, 600 + weightAdj));
            tf = Typeface.create(Typeface.DEFAULT, weight, false);
        } else {
            tf = Typeface.DEFAULT_BOLD;
        }
        cachedCellularGenTypeface = tf;
        cachedCellularGenWeightAdj = weightAdj;
        return tf;
    }

    private void drawCellularGenText(Canvas canvas, float cx, float cy, float textSize, String genText, int color) {
        if (genText == null || genText.isEmpty()) genText = "4G";
        Typeface prevTypeface = textPaint.getTypeface();
        boolean prevFakeBold = textPaint.isFakeBoldText();
        textPaint.setTypeface(resolveCellularGenTypeface());
        textPaint.setFakeBoldText(false);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setColor(color);
        textPaint.setTextSize(textSize);
        textPaint.setStyle(Paint.Style.FILL);
        textPaint.setStrokeWidth(0f);
        Rect r = new Rect();
        try { textPaint.getTextBounds(genText, 0, genText.length(), r); }
        catch (Throwable ignored) { r.set(0, 0, 0, 0); }
        float tw = textPaint.measureText(genText);
        float x = (r.width() > 0) ? (cx - (r.left + r.right) * 0.5f) : (cx - tw * 0.5f);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float baseline = cy - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(genText, x, baseline, textPaint);
        textPaint.setTypeface(prevTypeface);
        textPaint.setFakeBoldText(prevFakeBold);
    }

    private void drawSlotItem(Canvas canvas, String itemId, float cx, float cy,
                              float h, float iconSize, float strokeW, int fgColor, int vpnAccentColor) {
        if (GestureConfig.SLOT_NET.equals(itemId)) {
            if (wifiConnected) {
                drawWifiIcon(canvas, cx, cy, iconSize, true, wifiLevel, vpnAccentColor, fgColor, strokeW);
            } else if (cellularDataActive) {
                boolean vpnOnData = (vpnCellularSlot >= 0 && !vpnOnWifi);
                int cellCol = vpnOnData ? vpnAccentColor : fgColor;
                if (GestureConfig.CELL_DISPLAY_GEN.equals(cellDisplayMode)) {
                    String gen = resolveActiveCellularGen();
                    drawCellularGenText(canvas, cx, cy, gen.length() >= 3 ? h * 0.37f : h * 0.42f, gen, cellCol);
                } else {
                    boolean is5GA = "5GA".equals(resolveActiveCellularGen());
                    drawCellularDataIcon(canvas, cx, cy, iconSize * 0.90f, cellCol, strokeW, is5GA);
                }
            } else {
                drawWifiIcon(canvas, cx, cy, iconSize, false, 0, vpnAccentColor, fgColor, strokeW);
            }
        } else if (GestureConfig.SLOT_BATTERY.equals(itemId)) {
            String batText = String.valueOf(batteryLevel);
            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.setColor(fgColor);
            textPaint.setTypeface(resolveCellularGenTypeface());
            textPaint.setFakeBoldText(false);
            textPaint.setTextSize(batteryLevel >= 100 ? h * 0.39f : h * 0.42f);
            Rect inkR = new Rect();
            try { textPaint.getTextBounds(batText, 0, batText.length(), inkR); }
            catch (Throwable ignored) { inkR.set(0, 0, 0, 0); }
            float batW = textPaint.measureText(batText);
            float batX = (inkR.width() > 0) ? (cx - (inkR.left + inkR.right) * 0.5f) : (cx - batW * 0.5f);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float textBaseline = cy - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(batText, batX, textBaseline, textPaint);
        } else if (GestureConfig.SLOT_BLUETOOTH.equals(itemId)) {
            drawBluetoothIcon(canvas, cx, cy, iconSize * 0.90f, fgColor, strokeW);
        } else if (GestureConfig.SLOT_NFC.equals(itemId)) {
            drawNfcIcon(canvas, cx, cy, iconSize * 0.88f, fgColor, strokeW);
        } else if (GestureConfig.SLOT_WATTAGE.equals(itemId)) {
            drawWattageText(canvas, cx, cy, h, fgColor);
        } else if (GestureConfig.SLOT_RINGER.equals(itemId)) {
            drawRingerIcon(canvas, cx, cy, iconSize * 0.90f, fgColor, strokeW);
        } else if (GestureConfig.SLOT_ALARM.equals(itemId)) {
            drawAlarmIcon(canvas, cx, cy, iconSize * 0.90f, fgColor, strokeW);
        } else if (GestureConfig.SLOT_LOCATION.equals(itemId)) {
            drawLocationIcon(canvas, cx, cy, iconSize * 0.92f, fgColor, strokeW);
        } else if (GestureConfig.SLOT_DND.equals(itemId)) {
            drawDndIcon(canvas, cx, cy, iconSize * 0.86f, fgColor, strokeW);
        } else if (GestureConfig.SLOT_HOTSPOT.equals(itemId)) {
            drawHotspotIcon(canvas, cx, cy, iconSize * 0.90f, fgColor, strokeW);
        } else if (GestureConfig.SLOT_TEMP.equals(itemId)) {
            drawTempText(canvas, cx, cy, h, fgColor);
        } else if (GestureConfig.SLOT_AIRPLANE.equals(itemId)) {
            drawAirplaneIcon(canvas, cx, cy, iconSize * 0.92f, fgColor, strokeW);
        } else if (GestureConfig.SLOT_NET_SPEED.equals(itemId)) {
            drawNetSpeedStacked(canvas, cx, cy, h, fgColor);
        }
    }

    private void drawBluetoothIcon(Canvas canvas, float cx, float cy, float size, int fgColor, float restoreStrokeW) {
        int col = btConnected ? fgColor : (btOn ? adjustAlpha(fgColor, 0.80f) : adjustAlpha(fgColor, 0.32f));
        float sw = Math.max(1.55f, size * 0.15f);
        strokePaint.setStrokeWidth(sw);
        strokePaint.setColor(col);
        float hh = size * 0.44f;
        float ww = size * 0.28f;
        Path path = new Path();
        path.moveTo(cx - ww * 0.8f, cy - hh * 0.45f);
        path.lineTo(cx + ww, cy + hh * 0.45f);
        path.lineTo(cx, cy + hh);
        path.lineTo(cx, cy - hh);
        path.lineTo(cx + ww, cy - hh * 0.45f);
        path.lineTo(cx - ww * 0.8f, cy + hh * 0.45f);
        canvas.drawPath(path, strokePaint);
        strokePaint.setStrokeWidth(restoreStrokeW);
    }

    private void drawNfcIcon(Canvas canvas, float cx, float cy, float size, int fgColor, float restoreStrokeW) {
        int col = nfcOn ? fgColor : adjustAlpha(fgColor, 0.32f);
        float sw = Math.max(1.55f, size * 0.155f);
        strokePaint.setStrokeWidth(sw);
        strokePaint.setColor(col);
        float r = size * 0.44f;
        RectF box = new RectF(cx - r, cy - r, cx + r, cy + r);
        canvas.drawRoundRect(box, size * 0.14f, size * 0.14f, strokePaint);
        float nx = size * 0.18f;
        float ny = size * 0.21f;
        canvas.drawLine(cx - nx, cy + ny, cx - nx, cy - ny, strokePaint);
        canvas.drawLine(cx - nx, cy - ny, cx + nx, cy + ny, strokePaint);
        canvas.drawLine(cx + nx, cy + ny, cx + nx, cy - ny, strokePaint);
        strokePaint.setStrokeWidth(restoreStrokeW);
    }

    private void drawWattageText(Canvas canvas, float cx, float cy, float h, int fgColor) {
        float w = Math.max(0f, powerWatts);
        String label = (w >= 10f) ? (Math.round(w) + "W") : String.format(java.util.Locale.US, "%.1fW", w);
        int col = isCharging ? (powerWatts > 10f ? resolveFastChargeBarColor() : resolveChargeBarColor()) : fgColor;
        Typeface prevTf = textPaint.getTypeface();
        boolean prevFb = textPaint.isFakeBoldText();
        textPaint.setTypeface(resolveCellularGenTypeface());
        textPaint.setFakeBoldText(false);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setColor(col);
        textPaint.setTextSize(label.length() >= 5 ? h * 0.37f : h * 0.42f);
        Rect r = new Rect();
        try { textPaint.getTextBounds(label, 0, label.length(), r); }
        catch (Throwable ignored) { r.set(0, 0, 0, 0); }
        float tw = textPaint.measureText(label);
        float x = (r.width() > 0) ? (cx - (r.left + r.right) * 0.5f) : (cx - tw * 0.5f);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float baseline = cy - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(label, x, baseline, textPaint);
        textPaint.setTypeface(prevTf);
        textPaint.setFakeBoldText(prevFb);
    }

    private void drawRingerIcon(Canvas canvas, float cx, float cy, float size, int fgColor, float restoreStrokeW) {
        float sw = Math.max(1.6f, size * 0.155f);
        strokePaint.setStrokeWidth(sw);
        int col = fgColor;
        strokePaint.setColor(col);
        fillPaint.setColor(col);

        float r = size * 0.34f;
        RectF bell = new RectF(cx - r, cy - r * 1.05f, cx + r, cy + r * 0.75f);
        canvas.drawArc(bell, 180f, 180f, false, strokePaint);
        canvas.drawLine(cx - r, cy - r * 0.15f, cx - r * 1.22f, cy + r * 0.88f, strokePaint);
        canvas.drawLine(cx + r, cy - r * 0.15f, cx + r * 1.22f, cy + r * 0.88f, strokePaint);
        canvas.drawLine(cx - r * 1.32f, cy + r * 0.88f, cx + r * 1.32f, cy + r * 0.88f, strokePaint);
        canvas.drawCircle(cx, cy + r * 1.22f, sw * 0.62f, fillPaint);

        if (ringerMode == android.media.AudioManager.RINGER_MODE_SILENT) {
            canvas.drawLine(cx - r * 1.38f, cy - r * 1.18f, cx + r * 1.38f, cy + r * 1.28f, strokePaint);
        } else if (ringerMode == android.media.AudioManager.RINGER_MODE_VIBRATE) {
            canvas.drawLine(cx - r * 1.62f, cy - r * 0.45f, cx - r * 1.62f, cy + r * 0.55f, strokePaint);
            canvas.drawLine(cx + r * 1.62f, cy - r * 0.45f, cx + r * 1.62f, cy + r * 0.55f, strokePaint);
        }
        strokePaint.setStrokeWidth(restoreStrokeW);
    }


    private void drawAlarmIcon(Canvas canvas, float cx, float cy, float size, int fgColor, float restoreStrokeW) {
        int col = alarmOn ? fgColor : adjustAlpha(fgColor, 0.30f);
        float sw = Math.max(1.55f, size * 0.155f);
        strokePaint.setStrokeWidth(sw);
        strokePaint.setColor(col);
        float r = size * 0.40f;
        canvas.drawCircle(cx, cy + size * 0.04f, r, strokePaint);
        canvas.drawLine(cx, cy + size * 0.04f, cx, cy - r * 0.45f, strokePaint);
        canvas.drawLine(cx, cy + size * 0.04f, cx + r * 0.45f, cy + size * 0.16f, strokePaint);
        canvas.drawLine(cx - r * 0.95f, cy - r * 0.85f, cx - r * 0.45f, cy - r * 1.15f, strokePaint);
        canvas.drawLine(cx + r * 0.45f, cy - r * 1.15f, cx + r * 0.95f, cy - r * 0.85f, strokePaint);
        strokePaint.setStrokeWidth(restoreStrokeW);
    }

    private void drawLocationIcon(Canvas canvas, float cx, float cy, float size, int fgColor, float restoreStrokeW) {
        int col = locationOn ? fgColor : adjustAlpha(fgColor, 0.30f);
        float sw = Math.max(1.55f, size * 0.155f);
        strokePaint.setStrokeWidth(sw);
        strokePaint.setColor(col);
        fillPaint.setColor(col);
        float r = size * 0.30f;
        float topCy = cy - size * 0.10f;
        canvas.drawCircle(cx, topCy, r, strokePaint);
        canvas.drawLine(cx - r * 0.78f, topCy + r * 0.62f, cx, cy + size * 0.46f, strokePaint);
        canvas.drawLine(cx + r * 0.78f, topCy + r * 0.62f, cx, cy + size * 0.46f, strokePaint);
        canvas.drawCircle(cx, topCy, r * 0.34f, fillPaint);
        strokePaint.setStrokeWidth(restoreStrokeW);
    }

    private void drawDndIcon(Canvas canvas, float cx, float cy, float size, int fgColor, float restoreStrokeW) {
        int col = dndOn ? fgColor : adjustAlpha(fgColor, 0.30f);
        float sw = Math.max(1.6f, size * 0.16f);
        strokePaint.setStrokeWidth(sw);
        strokePaint.setColor(col);
        float r = size * 0.44f;
        canvas.drawCircle(cx, cy, r, strokePaint);
        canvas.drawLine(cx - r * 0.54f, cy, cx + r * 0.54f, cy, strokePaint);
        strokePaint.setStrokeWidth(restoreStrokeW);
    }

    private void drawHotspotIcon(Canvas canvas, float cx, float cy, float size, int fgColor, float restoreStrokeW) {
        int col = hotspotOn ? fgColor : adjustAlpha(fgColor, 0.30f);
        float sw = Math.max(1.5f, size * 0.145f);
        strokePaint.setStrokeWidth(sw);
        strokePaint.setColor(col);
        fillPaint.setColor(col);
        canvas.drawCircle(cx, cy, size * 0.11f, fillPaint);
        float r1 = size * 0.28f;
        RectF a1 = new RectF(cx - r1, cy - r1, cx + r1, cy + r1);
        canvas.drawArc(a1, 130f, 100f, false, strokePaint);
        canvas.drawArc(a1, -50f, 100f, false, strokePaint);
        float r2 = size * 0.44f;
        RectF a2 = new RectF(cx - r2, cy - r2, cx + r2, cy + r2);
        canvas.drawArc(a2, 135f, 90f, false, strokePaint);
        canvas.drawArc(a2, -45f, 90f, false, strokePaint);
        strokePaint.setStrokeWidth(restoreStrokeW);
    }

    private void drawTempText(Canvas canvas, float cx, float cy, float h, int fgColor) {
        String label = (batteryTempC > 0f) ? (Math.round(batteryTempC) + "°") : "--°";
        Typeface prevTf = textPaint.getTypeface();
        boolean prevFb = textPaint.isFakeBoldText();
        textPaint.setTypeface(resolveCellularGenTypeface());
        textPaint.setFakeBoldText(false);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setColor(fgColor);
        textPaint.setTextSize(h * 0.42f);
        Rect r = new Rect();
        try { textPaint.getTextBounds(label, 0, label.length(), r); }
        catch (Throwable ignored) { r.set(0, 0, 0, 0); }
        float tw = textPaint.measureText(label);
        float x = (r.width() > 0) ? (cx - (r.left + r.right) * 0.5f) : (cx - tw * 0.5f);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float baseline = cy - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(label, x, baseline, textPaint);
        textPaint.setTypeface(prevTf);
        textPaint.setFakeBoldText(prevFb);
    }

    private void drawAirplaneIcon(Canvas canvas, float cx, float cy, float size, int fgColor, float restoreStrokeW) {
        int col = airplaneOn ? fgColor : adjustAlpha(fgColor, 0.30f);
        float sw = Math.max(1.55f, size * 0.155f);
        strokePaint.setStrokeWidth(sw);
        strokePaint.setColor(col);
        // Fuselage
        canvas.drawLine(cx, cy - size * 0.44f, cx, cy + size * 0.42f, strokePaint);
        // Main wings
        canvas.drawLine(cx - size * 0.42f, cy + size * 0.08f, cx, cy - size * 0.16f, strokePaint);
        canvas.drawLine(cx + size * 0.42f, cy + size * 0.08f, cx, cy - size * 0.16f, strokePaint);
        // Tail
        canvas.drawLine(cx - size * 0.20f, cy + size * 0.40f, cx, cy + size * 0.26f, strokePaint);
        canvas.drawLine(cx + size * 0.20f, cy + size * 0.40f, cx, cy + size * 0.26f, strokePaint);
        strokePaint.setStrokeWidth(restoreStrokeW);
    }


    private static String formatCompactSpeed(long bytesPerSec) {
        if (bytesPerSec < 1024L) {
            return "0K";
        } else if (bytesPerSec < 1024L * 1024L) {
            long kb = Math.round(bytesPerSec / 1024.0);
            return Math.min(999L, Math.max(1L, kb)) + "K";
        } else {
            double mb = bytesPerSec / (1024.0 * 1024.0);
            if (mb >= 10.0) return Math.round(mb) + "M";
            return String.format(java.util.Locale.US, "%.1fM", mb);
        }
    }

    private void drawNetSpeedStacked(Canvas canvas, float cx, float cy, float h, int fgColor) {
        String upTxt = "↑" + formatCompactSpeed(txBps);
        String dnTxt = "↓" + formatCompactSpeed(rxBps);
        Typeface prevTf = textPaint.getTypeface();
        boolean prevFb = textPaint.isFakeBoldText();
        textPaint.setTypeface(resolveCellularGenTypeface());
        textPaint.setFakeBoldText(false);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(fgColor);
        textPaint.setTextSize(h * 0.27f);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float lineOffset = h * 0.175f;
        float baseShift = -(fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(upTxt, cx, cy - lineOffset + baseShift, textPaint);
        canvas.drawText(dnTxt, cx, cy + lineOffset + baseShift, textPaint);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTypeface(prevTf);
        textPaint.setFakeBoldText(prevFb);
    }

    private void drawWifiIcon(Canvas canvas, float cx, float cy, float size,
                              boolean connected, int level, int vpnAccentColor, int fgColor, float restoreStrokeW) {
        int activeCol = connected ? (vpnOnWifi ? vpnAccentColor : fgColor)
                : adjustAlpha(fgColor, 0.38f);
        int dimCol = adjustAlpha(fgColor, 0.38f);

        float dotY = cy + size * 0.34f;
        fillPaint.setColor((connected && level >= 1) ? activeCol : dimCol);
        canvas.drawCircle(cx, dotY, size * 0.145f, fillPaint);

        strokePaint.setStrokeWidth(Math.max(1.8f, size * 0.165f));
        float[] radii = new float[]{size * 0.43f, size * 0.74f};
        int[] reqLevel = new int[]{2, 4};
        for (int i = 0; i < radii.length; i++) {
            float r = radii[i];
            RectF arc = new RectF(cx - r, dotY - r, cx + r, dotY + r);
            strokePaint.setColor((connected && level >= reqLevel[i]) ? activeCol : dimCol);
            canvas.drawArc(arc, -135f, 90f, false, strokePaint);
        }
        strokePaint.setStrokeWidth(restoreStrokeW);
    }

    private void drawCellularDataIcon(Canvas canvas, float cx, float cy, float size,
                                      int color, float restoreStrokeW, boolean is5GA) {
        float sw = Math.max(1.8f, size * 0.165f);
        strokePaint.setStrokeWidth(sw);
        strokePaint.setColor(color);

        float shiftX = is5GA ? -size * 0.08f : 0f;
        float dx = is5GA ? size * 0.24f : size * 0.28f;
        float topY = cy - size * 0.38f;
        float botY = cy + size * 0.38f;
        float head = size * 0.22f;

        float lx = cx + shiftX - dx;
        canvas.drawLine(lx, botY, lx, topY, strokePaint);
        canvas.drawLine(lx - head, topY + head, lx, topY, strokePaint);
        canvas.drawLine(lx + head, topY + head, lx, topY, strokePaint);

        float rx = cx + shiftX + dx;
        canvas.drawLine(rx, topY, rx, botY, strokePaint);
        canvas.drawLine(rx - head, botY - head, rx, botY, strokePaint);
        canvas.drawLine(rx + head, botY - head, rx, botY, strokePaint);

        if (is5GA) {
            float pSw = Math.max(1.25f, size * 0.125f);
            float halfW = size * 0.145f;
            float halfH = size * 0.18f;
            float px = cx + size * 0.42f;
            float py = cy - size * 0.30f;
            strokePaint.setStrokeWidth(pSw);
            canvas.drawLine(px - halfW, py + halfH, px, py - halfH, strokePaint);
            canvas.drawLine(px, py - halfH, px + halfW, py + halfH, strokePaint);
            canvas.drawLine(px - halfW * 0.62f, py + halfH * 0.25f,
                    px + halfW * 0.62f, py + halfH * 0.25f, strokePaint);
        }

        strokePaint.setStrokeWidth(restoreStrokeW);
    }

    private float[] rowGroup(float straightLeft, float straightRight, int dotCount, boolean roam,
                             float spacing, float dotRadius, float metaTextSize) {
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTextSize(metaTextSize);
        float rW = roam ? textPaint.measureText("R") : 0f;
        float rGapMin = dotRadius * 1.8f;
        float edgePad = dotRadius * 1.9f;
        float dotsSpan = (dotCount - 1) * spacing;
        float availW = straightRight - straightLeft;

        float totalNeed = dotsSpan + dotRadius * 2f + (roam ? (rGapMin + rW) : 0f) + edgePad * 2f;
        float effSpacing = spacing;
        if (totalNeed > availW && dotCount > 1) {
            float maxSpan = Math.max(dotRadius * 2f, availW - dotRadius * 2f - (roam ? (rGapMin + rW) : 0f) - edgePad * 2f);
            effSpacing = maxSpan / (dotCount - 1);
            dotsSpan = (dotCount - 1) * effSpacing;
        }

        float center = (straightLeft + straightRight) / 2f;
        float groupW = dotsSpan + dotRadius * 2f + (roam ? (rGapMin + rW) : 0f);
        float startX = center - groupW / 2f;
        float dotsStart = startX + dotRadius;
        float rLeftX = roam ? (dotsStart + dotsSpan + dotRadius + rGapMin) : -1f;

        float gapLeft = Math.max(straightLeft, startX - edgePad);
        float gapRight = Math.min(straightRight, startX + groupW + edgePad);
        return new float[]{gapLeft, gapRight, dotsStart, rLeftX, effSpacing};
    }

    private void drawSignalDots(Canvas canvas, float rowY, float[] group, int level, int dotCount,
                                boolean vpnActive, int vpnAccentColor,
                                boolean roam, float fallbackSpacing, float dotRadius, float metaTextSize) {
        int litColor = vpnActive ? vpnAccentColor : tintColor;
        float dotsStartX = group[2];
        float spacing = (group.length > 4) ? group[4] : fallbackSpacing;

        int litCount = (dotCount == 5)
                ? Math.round(Math.max(0, Math.min(4, level)) * 5f / 4f)
                : Math.max(0, Math.min(4, level));

        for (int i = 0; i < dotCount; i++) {
            fillPaint.setColor(i < litCount ? litColor : adjustAlpha(tintColor, 0.25f));
            canvas.drawCircle(dotsStartX + i * spacing, rowY, dotRadius, fillPaint);
        }
        if (roam && group[3] >= 0f) {
            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.setTextSize(metaTextSize);
            Paint.FontMetrics mfm = textPaint.getFontMetrics();
            float metaBaseline = rowY - (mfm.ascent + mfm.descent) / 2f;
            textPaint.setColor(adjustAlpha(tintColor, 0.75f));
            canvas.drawText("R", group[3], metaBaseline, textPaint);
        }
    }

    /**
     * 修复部分机型在胶囊处无法下拉状态栏：
     * - 无手势时直接穿透；
     * - 有手势时，一旦检测到纵向或超过阈值的滑动，立即取消点击/长按并返回 false 交还状态栏下拉。
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (!hasGestureActive) return false;
        int act = ev.getActionMasked();
        if (act == MotionEvent.ACTION_DOWN) {
            downRawX = ev.getRawX();
            downRawY = ev.getRawY();
            passedToShade = false;
            releaseParentTouchIntercept();
        } else if (act == MotionEvent.ACTION_MOVE && !passedToShade) {
            releaseParentTouchIntercept();
            float dx = Math.abs(ev.getRawX() - downRawX);
            float dy = Math.abs(ev.getRawY() - downRawY);
            if (dy > touchSlop * 0.35f || dx > touchSlop * 0.85f) {
                passedToShade = true;
                cancelLongPress();
                setPressed(false);
                MotionEvent cancel = MotionEvent.obtain(ev);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();
                releaseParentTouchIntercept();
                return false;
            }
        } else if (passedToShade) {
            return false;
        }
        return super.dispatchTouchEvent(ev);
    }


    private void releaseParentTouchIntercept() {
        ViewParent p = getParent();
        int depth = 0;
        while (p != null && depth < 4) {
            try { p.requestDisallowInterceptTouchEvent(false); } catch (Throwable ignored) {}
            p = p.getParent();
            depth++;
        }
    }

    private void triggerHaptic(boolean isLongPress) {
        if (!hapticEnabled) return;
        try {
            int code = isLongPress
                    ? HapticFeedbackConstants.LONG_PRESS
                    : HapticFeedbackConstants.CLOCK_TICK;
            if (!performHapticFeedback(code)) {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            }
        } catch (Throwable ignored) {}
    }

    @Override
    public boolean performClick() {
        if (passedToShade) return false;
        triggerHaptic(false);
        return super.performClick();
    }

    @Override
    public boolean performLongClick() {
        if (passedToShade) return false;
        triggerHaptic(true);
        return super.performLongClick();
    }

    private void drawInteriorFill(Canvas canvas, RectF rect, float radius, boolean isCircle) {
        int baseAlpha = Math.max(0, Math.min(255, Math.round(255f * (capsuleFillAlpha / 100f))));
        if (baseAlpha <= 0) return;
        fillPaint.setColor(Color.argb(
                baseAlpha,
                Color.red(capsuleFillColor),
                Color.green(capsuleFillColor),
                Color.blue(capsuleFillColor)));
        if (isCircle) {
            canvas.drawCircle(rect.centerX(), rect.centerY(), radius, fillPaint);
        } else {
            canvas.drawRoundRect(rect, radius, radius, fillPaint);
        }
    }

    private int adjustAlpha(int color, float factor) {
        int alpha = Math.max(0, Math.min(255, (int) (Color.alpha(color) * factor)));
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }
}
