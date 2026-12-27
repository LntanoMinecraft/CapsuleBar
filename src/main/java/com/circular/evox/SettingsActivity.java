package com.circular.evox;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.animation.DecelerateInterpolator;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
// M3 Expressive native components (M3EViews.M3ESwitch / M3EViews.M3ESlider)
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * CapsuleBar 图形化设置界面（v8.1 · API 101，M3 Expressive 圣诞特别版）。
 */
public class SettingsActivity extends Activity {

    private static final String COOLAPK_HANDLE = "@C_AJMD_W";
    private static final String GITHUB_URL_1 = "https://github.com/MOUAJMD";
    private static final String GITHUB_URL_2 = "https://github.com/uuuddddl";
    private static final String GITHUB_URL_3 = "https://github.com/LntanoMinecraft";
    private static final String GITHUB_URL_4 = "https://github.com/xbebhxx3";
    private static final String FEEDBACK_URL = "https://tally.so/r/9N1BlK";
    private static final int REQ_EXPORT_DIAG_LOG = 4108;

    private static final String KEY_XMAS_SNOW_ENABLED = "xmas_snow_enabled";
    private static final String KEY_XMAS_LIGHTS_ON = "xmas_lights_on";
    private static final String KEY_XMAS_EGG_PREFIX = "xmas_egg_";
    private static final String XMAS_FINAL_EGG_URL = "https://n103.top:84/christmas_awamew/";
    private static final String[] XMAS_BLESSINGS = new String[]{
            "愿你的状态栏永远满格，电量永远够用，平安夜快乐 🎄",
            "愿这个冬天没有烧屏、没有卡顿，只有满屏好运与雪花 ❄️",
            "叮叮当，圣诞老人给你的胶囊里塞了一份满血快充祝福 ⚡",
            "愿你的每一次折腾都能一次过，永远不卡米不翻车 🎅",
            "平安夜快乐！愿温暖和好消息像雪花一样轻轻落在你身边 ✨"
    };

    private static final int[] PRESET_COLORS = new int[]{
            Color.parseColor("#3898C8"), // 冰川青蓝（深浅底高对比）
            Color.parseColor("#3B8CE2"), // 冷调蔚蓝（深浅底高对比）
            Color.parseColor("#8474DC"), // 莫奈薰衣草紫（深浅底高对比）
            Color.parseColor("#18CC47"), // Pixel 充电绿
            Color.parseColor("#34D399"),
            Color.parseColor("#F472B6"),
            Color.parseColor("#EF4444"),
            Color.parseColor("#FFC917"), // Pixel 省电黄
            Color.parseColor("#F59E0B"),
            Color.parseColor("#FFFFFF")
    };

    private static final int[] PRESET_FILL_COLORS = new int[]{
            Color.parseColor("#55000000"),
            Color.parseColor("#88000000"),
            Color.parseColor("#CC000000"),
            Color.parseColor("#40FFFFFF"),
            Color.parseColor("#80FFFFFF"),
            Color.parseColor("#5560A5FA"),
            Color.parseColor("#5534D399"),
            Color.parseColor("#55A78BFA"),
            Color.parseColor("#55F59E0B"),
            Color.parseColor("#55EF4444")
    };

    private SharedPreferences prefs;
    private final GestureConfig config = new GestureConfig();

    private final List<String> liveTileSpecs = new ArrayList<>();
    private final List<String> liveTileLabels = new ArrayList<>();
    private boolean tilesLoaded = false;

    // UI 引用
    private TextView statusBanner;
    private Button styleCapsuleBtn;
    private Button styleRingBtn;
    private LinearLayout ringShapeRow;
    private Button ringShapeOpenBtn;
    private Button ringShapeRoundBtn;
    private TextView scaleValue;
    private M3EViews.M3ESlider scaleSeekBar;
    private TextView contentScaleValue;
    private M3EViews.M3ESlider contentScaleSeekBar;
    private TextView fontWeightValue;
    private M3EViews.M3ESlider fontWeightSeekBar;
    private TextView offsetXValue;
    private M3EViews.M3ESlider offsetXSeekBar;
    private TextView offsetYValue;
    private M3EViews.M3ESlider offsetYSeekBar;
    private TextView innerGapValue;
    private M3EViews.M3ESlider innerGapSeekBar;
    private Button cellModeIconBtn;
    private Button cellModeGenBtn;

    private M3EViews.M3ESwitch lockscreenSwitch;
    private M3EViews.M3ESwitch qsHeaderSwitch;
    private M3EViews.M3ESwitch shadeGlideSwitch;

    private TextView colorModeValue;
    private LinearLayout customColorBox;
    private View chargeSwatch;
    private View fastChargeSwatch;
    private View lowBattSwatch;
    private View powerSaveSwatch;
    private View vpnSwatch;
    private M3EViews.M3ESwitch capsuleFillSwitch;
    private LinearLayout capsuleFillColorBox;
    private View capsuleFillSwatch;
    private TextView fillAlphaValue;
    private M3EViews.M3ESlider fillAlphaSeekBar;

    private static final int GESTURE_TAP = 0;
    private static final int GESTURE_DOUBLE_TAP = 1;
    private static final int GESTURE_LONG_PRESS = 2;

    private TextView tapActionValue;
    private LinearLayout tapTileContainer;
    private TextView tapTileValue;

    private TextView doubleTapActionValue;
    private LinearLayout doubleTapTileContainer;
    private TextView doubleTapTileValue;

    private TextView longActionValue;
    private LinearLayout longTileContainer;
    private TextView longTileValue;

    private TextView lowBattValue;
    private M3EViews.M3ESlider lowBattSeekBar;

    private M3EViews.M3ESwitch adaptiveWidthSwitch;
    private TextView capsuleMaxItemsValue;
    private M3EViews.M3ESlider capsuleMaxItemsSeekBar;
    private TextView capsuleItemsValue;
    private TextView ringCenterItemValue;
    private M3EViews.M3ESwitch antiBurnInSwitch;
    private M3EViews.M3ESwitch wavyChargeSwitch;
    private M3EViews.M3ESwitch separatorDotSwitch;
    private M3EViews.M3ESwitch dualCellSwitch;
    private M3EViews.M3ESwitch singleDataSimSwitch;
    private M3EViews.M3ESwitch showWifiIconSwitch;
    private M3EViews.M3ESwitch showSignalDotsSwitch;
    private M3EViews.M3ESwitch noSimBottomBatterySwitch;
    private M3EViews.M3ESwitch christmasSnowBadgeSwitch;
    private M3EViews.M3ESwitch hideLauncherIconSwitch;

    // 圣诞特别版飘雪与 5 个彩蛋状态（零权限加速度计监听）
    private boolean isDarkTheme;
    private boolean xmasSnowEnabled = true;
    private boolean xmasLightsOn = false;
    private SnowfallOverlayView snowfallOverlay;
    private SnowfallOverlayView.ChristmasLightsView christmasLightsView;
    private final List<SnowfallOverlayView.SnowCapDrawable> snowCapDrawables = new ArrayList<>();
    private int snowCapSeed = 0;
    private TextView xmasCornerPill;
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private long lastShakeMs = 0L;
    private int verTapCount = 0;
    private long lastVerTapMs = 0L;
    private int savedNormalOffsetX = 0;
    private int savedNormalOffsetY = 0;
    private CountDownTimer finalEggCountdownTimer;
    private volatile boolean awaitingDiagLog = false;
    private String lastDiagLogText = "";
    private final android.os.Handler diagHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable diagTimeoutTask = () -> {
        if (!awaitingDiagLog) return;
        awaitingDiagLog = false;
        showDiagLogDialog(buildLocalFallbackDiagLog());
    };
    private final BroadcastReceiver diagLogReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || !GestureConfig.ACTION_DIAG_LOG_RESULT.equals(intent.getAction())) return;
            if (!awaitingDiagLog) return;
            awaitingDiagLog = false;
            diagHandler.removeCallbacks(diagTimeoutTask);
            String txt = intent.getStringExtra(GestureConfig.EXTRA_DIAG_LOG_TEXT);
            if (TextUtils.isEmpty(txt)) {
                txt = buildLocalFallbackDiagLog();
            }
            showDiagLogDialog(txt);
        }
    };

    private final SensorEventListener shakeListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event == null || event.values == null || event.values.length < 3) return;
            float gx = event.values[0] / SensorManager.GRAVITY_EARTH;
            float gy = event.values[1] / SensorManager.GRAVITY_EARTH;
            float gz = event.values[2] / SensorManager.GRAVITY_EARTH;
            double gForce = Math.sqrt(gx * gx + gy * gy + gz * gz);
            long now = SystemClock.uptimeMillis();
            if (gForce > 2.35 && now - lastShakeMs > 2200L) {
                lastShakeMs = now;
                onChristmasShakeDetected();
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    private M3EViews.M3ESwitch hapticSwitch;
    private M3EViews.M3ESwitch toastSwitch;

    private int colorBg;
    private int colorCard;
    private int colorSurfaceHigh;
    private int colorTextPrimary;
    private int colorTextSecondary;
    private int colorAccent;
    private int colorOnAccent;
    private int colorAccentContainer;
    private int colorOnAccentContainer;
    private int colorOutline;
    private int colorDivider;

    private final BroadcastReceiver tilesReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (!GestureConfig.ACTION_TILES_RESULT.equals(intent.getAction())) return;
            ArrayList<String> specs = intent.getStringArrayListExtra(GestureConfig.EXTRA_TILE_SPECS);
            ArrayList<String> labels = intent.getStringArrayListExtra(GestureConfig.EXTRA_TILE_LABELS);
            liveTileSpecs.clear();
            liveTileLabels.clear();
            if (specs != null) {
                for (int i = 0; i < specs.size(); i++) {
                    String s = specs.get(i);
                    String l = (labels != null && i < labels.size()) ? labels.get(i) : s;
                    if (!TextUtils.isEmpty(s)) {
                        liveTileSpecs.add(s);
                        liveTileLabels.add(TextUtils.isEmpty(l) ? s : l);
                    }
                }
            }
            tilesLoaded = true;
            updateStatusBanner();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        initThemePalette();
        prefs = getSharedPreferences(GestureConfig.PREFS_NAME, Context.MODE_PRIVATE);
        xmasSnowEnabled = prefs.getBoolean(KEY_XMAS_SNOW_ENABLED, true);
        xmasLightsOn = prefs.getBoolean(KEY_XMAS_LIGHTS_ON, false);
        loadConfig();
        savedNormalOffsetX = config.offsetXdp;
        savedNormalOffsetY = config.offsetYdp;
        try {
            sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
            if (sensorManager != null) {
                accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            }
        } catch (Throwable ignored) {}
        setContentView(buildContentView());
        refreshUi();

        registerTilesReceiver();
        requestLiveTiles();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null && accelerometer != null && canTriggerEgg(2)) {
            try {
                sensorManager.registerListener(shakeListener, accelerometer, SensorManager.SENSOR_DELAY_UI);
            } catch (Throwable ignored) {}
        }
    }

    @Override
    protected void onPause() {
        if (sensorManager != null) {
            try {
                sensorManager.unregisterListener(shakeListener);
            } catch (Throwable ignored) {}
        }
        super.onPause();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (snowfallOverlay != null && isSnowEffective() && ev != null) {
            snowfallOverlay.onUserTouch(ev);
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    protected void onDestroy() {
        if (finalEggCountdownTimer != null) {
            finalEggCountdownTimer.cancel();
            finalEggCountdownTimer = null;
        }
        diagHandler.removeCallbacks(diagTimeoutTask);
        try {
            unregisterReceiver(tilesReceiver);
        } catch (Throwable ignored) {}
        try {
            unregisterReceiver(diagLogReceiver);
        } catch (Throwable ignored) {}
        super.onDestroy();
    }

    private void initThemePalette() {
        int uiMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean dark = (uiMode == Configuration.UI_MODE_NIGHT_YES);
        isDarkTheme = dark;

        if (dark) {
            colorBg = lookupColor("system_neutral1_900", Color.parseColor("#121316"));
            colorCard = lookupColor("system_neutral1_800", Color.parseColor("#1E2025"));
            colorSurfaceHigh = lookupColor("system_neutral1_700", Color.parseColor("#282B32"));
            colorTextPrimary = Color.parseColor("#F1F3F4");
            colorTextSecondary = Color.parseColor("#9AA0A6");
            colorAccent = lookupColor("system_accent1_200", Color.parseColor("#A8C7FA"));
            colorOnAccent = lookupColor("system_accent1_800", Color.parseColor("#062E6F"));
            colorAccentContainer = lookupColor("system_accent1_700", Color.parseColor("#2A3B54"));
            colorOnAccentContainer = lookupColor("system_accent1_100", Color.parseColor("#D3E3FD"));
            colorOutline = Color.parseColor("#8E9199");
            colorDivider = Color.parseColor("#262930");
        } else {
            colorBg = lookupColor("system_neutral1_50", Color.parseColor("#F2F1F7"));
            colorCard = Color.WHITE;
            colorSurfaceHigh = lookupColor("system_neutral1_100", Color.parseColor("#E9E7F2"));
            colorTextPrimary = Color.parseColor("#1A1C1E");
            colorTextSecondary = Color.parseColor("#5F6368");
            colorAccent = lookupColor("system_accent1_600", Color.parseColor("#4C568C"));
            colorOnAccent = Color.WHITE;
            colorAccentContainer = lookupColor("system_accent1_100", Color.parseColor("#DFE2F7"));
            colorOnAccentContainer = lookupColor("system_accent1_900", Color.parseColor("#182147"));
            colorOutline = Color.parseColor("#757780");
            colorDivider = Color.parseColor("#E8E7F0");
        }

        try {
            Window w = getWindow();
            w.setStatusBarColor(colorBg);
            w.setNavigationBarColor(colorBg);
            if (!dark && Build.VERSION.SDK_INT >= 23) {
                View decor = w.getDecorView();
                int flags = decor.getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 26) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
                decor.setSystemUiVisibility(flags);
            }
        } catch (Throwable ignored) {}
    }

    private int lookupColor(String name, int fallback) {
        try {
            Resources res = getResources();
            int id = res.getIdentifier(name, "color", "android");
            if (id != 0) return res.getColor(id, getTheme());
        } catch (Throwable ignored) {}
        return fallback;
    }

    private int getStatusBarHeightPx() {
        int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return resId > 0 ? getResources().getDimensionPixelSize(resId) : dp(28);
    }

    private void loadConfig() {
        config.tapAction = prefs.getString(GestureConfig.KEY_TAP_ACTION, GestureConfig.DEFAULT_TAP_ACTION);
        config.tapTileSpec = prefs.getString(GestureConfig.KEY_TAP_TILE_SPEC, "");
        config.tapTileLabel = prefs.getString(GestureConfig.KEY_TAP_TILE_LABEL, "");
        config.doubleTapAction = prefs.getString(GestureConfig.KEY_DOUBLE_TAP_ACTION, GestureConfig.DEFAULT_DOUBLE_TAP_ACTION);
        config.doubleTapTileSpec = prefs.getString(GestureConfig.KEY_DOUBLE_TAP_TILE_SPEC, "");
        config.doubleTapTileLabel = prefs.getString(GestureConfig.KEY_DOUBLE_TAP_TILE_LABEL, "");
        config.longAction = prefs.getString(GestureConfig.KEY_LONG_ACTION, GestureConfig.DEFAULT_LONG_ACTION);
        config.longTileSpec = prefs.getString(GestureConfig.KEY_LONG_TILE_SPEC, "");
        config.longTileLabel = prefs.getString(GestureConfig.KEY_LONG_TILE_LABEL, "");
        config.hapticEnabled = prefs.getBoolean(GestureConfig.KEY_HAPTIC_ENABLED, true);
        config.toastEnabled = prefs.getBoolean(GestureConfig.KEY_TOAST_ENABLED, true);
        config.lowBattThreshold = GestureConfig.clampThreshold(
                prefs.getInt(GestureConfig.KEY_LOW_BATT_THRESHOLD, GestureConfig.DEFAULT_LOW_BATT_THRESHOLD));

        config.style = prefs.getString(GestureConfig.KEY_STYLE, GestureConfig.STYLE_CAPSULE);
        config.offsetXdp = GestureConfig.clampOffsetX(prefs.getInt(GestureConfig.KEY_OFFSET_X, 0));
        config.offsetYdp = GestureConfig.clampOffsetY(prefs.getInt(GestureConfig.KEY_OFFSET_Y, 0));
        config.scalePercent = GestureConfig.clampScale(prefs.getInt(GestureConfig.KEY_SCALE_PCT, 100));
        config.showOnLockscreen = prefs.getBoolean(GestureConfig.KEY_SHOW_LOCKSCREEN, false);
        config.showOnQsHeader = prefs.getBoolean(GestureConfig.KEY_SHOW_QS_HEADER, false);
        config.colorMode = prefs.getString(GestureConfig.KEY_COLOR_MODE, GestureConfig.COLOR_MODE_MONET);
        config.customChargeColor = prefs.getInt(GestureConfig.KEY_CUSTOM_CHARGE_COLOR, GestureConfig.DEFAULT_CUSTOM_CHARGE_COLOR);
        config.customFastChargeColor = prefs.getInt(GestureConfig.KEY_CUSTOM_FAST_CHARGE_COLOR, GestureConfig.DEFAULT_CUSTOM_FAST_CHARGE_COLOR);
        config.customLowBattColor = prefs.getInt(GestureConfig.KEY_CUSTOM_LOW_BATT_COLOR, GestureConfig.DEFAULT_CUSTOM_LOW_BATT_COLOR);
        config.customPowerSaveColor = prefs.getInt(GestureConfig.KEY_CUSTOM_POWER_SAVE_COLOR, GestureConfig.DEFAULT_CUSTOM_POWER_SAVE_COLOR);
        config.customVpnColor = prefs.getInt(GestureConfig.KEY_CUSTOM_VPN_COLOR, GestureConfig.DEFAULT_CUSTOM_VPN_COLOR);
        config.innerGapDp = GestureConfig.clampInnerGap(prefs.getInt(GestureConfig.KEY_INNER_GAP_DP, 0));
        config.cellDisplayMode = prefs.getString(GestureConfig.KEY_CELL_DISPLAY_MODE, GestureConfig.CELL_DISPLAY_ICON);
        config.capsuleFillEnabled = prefs.getBoolean(GestureConfig.KEY_CAPSULE_FILL_ENABLED, false);
        config.capsuleFillColor = prefs.getInt(GestureConfig.KEY_CAPSULE_FILL_COLOR, GestureConfig.DEFAULT_CAPSULE_FILL_COLOR);
        config.capsuleFillAlpha = GestureConfig.clampFillAlpha(prefs.getInt(GestureConfig.KEY_CAPSULE_FILL_ALPHA, GestureConfig.DEFAULT_CAPSULE_FILL_ALPHA));
        config.adaptiveWidth = prefs.getBoolean(GestureConfig.KEY_ADAPTIVE_WIDTH, true);
        config.capsuleMaxItems = GestureConfig.clampMaxItems(
                prefs.getInt(GestureConfig.KEY_CAPSULE_MAX_ITEMS, GestureConfig.DEFAULT_CAPSULE_MAX_ITEMS));
        config.capsuleItems = GestureConfig.joinCapsuleItems(GestureConfig.parseCapsuleItems(
                prefs.getString(GestureConfig.KEY_CAPSULE_ITEMS, GestureConfig.DEFAULT_CAPSULE_ITEMS),
                config.capsuleMaxItems));
        config.ringCenterItem = prefs.getString(GestureConfig.KEY_RING_CENTER_ITEM, GestureConfig.DEFAULT_RING_CENTER_ITEM);
        config.antiBurnIn = prefs.getBoolean(GestureConfig.KEY_ANTI_BURN_IN, true);
        config.chargingWavyProgress = prefs.getBoolean(GestureConfig.KEY_CHARGING_WAVY_PROGRESS, false);
        config.capsuleSeparatorDot = prefs.getBoolean(GestureConfig.KEY_CAPSULE_SEPARATOR_DOT, true);
        config.shadeGlideAnim = prefs.getBoolean(GestureConfig.KEY_SHADE_GLIDE_ANIM, true);
        config.dualCellBattery = prefs.getBoolean(GestureConfig.KEY_DUAL_CELL_BATTERY, false);
        config.singleDataSim = prefs.getBoolean(GestureConfig.KEY_SINGLE_DATA_SIM, false);
        config.contentScalePercent = GestureConfig.clampContentScale(prefs.getInt(GestureConfig.KEY_CONTENT_SCALE_PCT, 100));
        config.fontWeight = GestureConfig.clampFontWeight(prefs.getInt(GestureConfig.KEY_FONT_WEIGHT, GestureConfig.DEFAULT_FONT_WEIGHT));
        config.ringShapeMode = prefs.getString(GestureConfig.KEY_RING_SHAPE_MODE, GestureConfig.RING_SHAPE_OPEN);
        config.showWifiIcon = prefs.getBoolean(GestureConfig.KEY_SHOW_WIFI_ICON, true);
        config.showSignalDots = prefs.getBoolean(GestureConfig.KEY_SHOW_SIGNAL_DOTS, true);
        config.noSimBottomBattery = prefs.getBoolean(GestureConfig.KEY_NO_SIM_BOTTOM_BATTERY, false);
        config.christmasSnowBadge = prefs.getBoolean(GestureConfig.KEY_CHRISTMAS_SNOW_BADGE, false);
    }

    private void saveAndBroadcast() {
        prefs.edit()
                .putString(GestureConfig.KEY_TAP_ACTION, config.tapAction)
                .putString(GestureConfig.KEY_TAP_TILE_SPEC, config.tapTileSpec)
                .putString(GestureConfig.KEY_TAP_TILE_LABEL, config.tapTileLabel)
                .putString(GestureConfig.KEY_DOUBLE_TAP_ACTION, config.doubleTapAction)
                .putString(GestureConfig.KEY_DOUBLE_TAP_TILE_SPEC, config.doubleTapTileSpec)
                .putString(GestureConfig.KEY_DOUBLE_TAP_TILE_LABEL, config.doubleTapTileLabel)
                .putString(GestureConfig.KEY_LONG_ACTION, config.longAction)
                .putString(GestureConfig.KEY_LONG_TILE_SPEC, config.longTileSpec)
                .putString(GestureConfig.KEY_LONG_TILE_LABEL, config.longTileLabel)
                .putBoolean(GestureConfig.KEY_HAPTIC_ENABLED, config.hapticEnabled)
                .putBoolean(GestureConfig.KEY_TOAST_ENABLED, config.toastEnabled)
                .putInt(GestureConfig.KEY_LOW_BATT_THRESHOLD, config.lowBattThreshold)
                .putString(GestureConfig.KEY_STYLE, config.style)
                .putInt(GestureConfig.KEY_OFFSET_X, config.offsetXdp)
                .putInt(GestureConfig.KEY_OFFSET_Y, config.offsetYdp)
                .putInt(GestureConfig.KEY_SCALE_PCT, config.scalePercent)
                .putBoolean(GestureConfig.KEY_SHOW_LOCKSCREEN, config.showOnLockscreen)
                .putBoolean(GestureConfig.KEY_SHOW_QS_HEADER, config.showOnQsHeader)
                .putString(GestureConfig.KEY_COLOR_MODE, config.colorMode)
                .putInt(GestureConfig.KEY_CUSTOM_CHARGE_COLOR, config.customChargeColor)
                .putInt(GestureConfig.KEY_CUSTOM_FAST_CHARGE_COLOR, config.customFastChargeColor)
                .putInt(GestureConfig.KEY_CUSTOM_LOW_BATT_COLOR, config.customLowBattColor)
                .putInt(GestureConfig.KEY_CUSTOM_POWER_SAVE_COLOR, config.customPowerSaveColor)
                .putInt(GestureConfig.KEY_CUSTOM_VPN_COLOR, config.customVpnColor)
                .putInt(GestureConfig.KEY_INNER_GAP_DP, config.innerGapDp)
                .putString(GestureConfig.KEY_CELL_DISPLAY_MODE, config.cellDisplayMode)
                .putBoolean(GestureConfig.KEY_CAPSULE_FILL_ENABLED, config.capsuleFillEnabled)
                .putInt(GestureConfig.KEY_CAPSULE_FILL_COLOR, config.capsuleFillColor)
                .putInt(GestureConfig.KEY_CAPSULE_FILL_ALPHA, config.capsuleFillAlpha)
                .putBoolean(GestureConfig.KEY_ADAPTIVE_WIDTH, config.adaptiveWidth)
                .putInt(GestureConfig.KEY_CAPSULE_MAX_ITEMS, config.capsuleMaxItems)
                .putString(GestureConfig.KEY_CAPSULE_ITEMS, config.capsuleItems)
                .putString(GestureConfig.KEY_RING_CENTER_ITEM, config.ringCenterItem)
                .putBoolean(GestureConfig.KEY_ANTI_BURN_IN, config.antiBurnIn)
                .putBoolean(GestureConfig.KEY_CHARGING_WAVY_PROGRESS, config.chargingWavyProgress)
                .putBoolean(GestureConfig.KEY_CAPSULE_SEPARATOR_DOT, config.capsuleSeparatorDot)
                .putBoolean(GestureConfig.KEY_SHADE_GLIDE_ANIM, config.shadeGlideAnim)
                .putBoolean(GestureConfig.KEY_DUAL_CELL_BATTERY, config.dualCellBattery)
                .putBoolean(GestureConfig.KEY_SINGLE_DATA_SIM, config.singleDataSim)
                .putInt(GestureConfig.KEY_CONTENT_SCALE_PCT, config.contentScalePercent)
                .putInt(GestureConfig.KEY_FONT_WEIGHT, config.fontWeight)
                .putString(GestureConfig.KEY_RING_SHAPE_MODE, config.ringShapeMode)
                .putBoolean(GestureConfig.KEY_SHOW_WIFI_ICON, config.showWifiIcon)
                .putBoolean(GestureConfig.KEY_SHOW_SIGNAL_DOTS, config.showSignalDots)
                .putBoolean(GestureConfig.KEY_NO_SIM_BOTTOM_BATTERY, config.noSimBottomBattery)
                .putBoolean(GestureConfig.KEY_CHRISTMAS_SNOW_BADGE, config.christmasSnowBadge)
                .apply();

        Intent intent = new Intent(GestureConfig.ACTION_CONFIG_CHANGED);
        intent.setPackage("com.android.systemui");
        config.writeToIntent(intent);
        try {
            sendBroadcast(intent);
        } catch (Throwable ignored) {}
        refreshUi();
    }

    /**
     * 右上角「重启 SystemUI」：尝试通过 su 重启系统界面，无 Root 权限时弹窗提醒。
     */
    private void restartSystemUiWithRootCheck() {
        new Thread(() -> {
            boolean ok = false;
            try {
                Process p = Runtime.getRuntime().exec(new String[]{
                        "su", "-c", "pid=$(pidof com.android.systemui); if [ -n \"$pid\" ]; then kill $pid; else killall com.android.systemui; fi"
                });
                int code = p.waitFor();
                ok = (code == 0);
            } catch (Throwable ignored) {
                ok = false;
            }
            final boolean success = ok;
            runOnUiThread(() -> {
                if (success) {
                    Toast.makeText(this, "正在重启 SystemUI...", Toast.LENGTH_SHORT).show();
                } else {
                    new AlertDialog.Builder(this)
                            .setTitle("未获取超级用户权限")
                            .setMessage("重启 SystemUI 需要超级用户（Root）权限。\n\n请在 Magisk / KernelSU / APatch 等 Root 管理器中为 CapsuleBar 授予超级用户权限，或手动重启系统界面 / 重启手机。")
                            .setPositiveButton("知道了", null)
                            .show();
                }
            });
        }).start();
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private void registerTilesReceiver() {
        IntentFilter filter = new IntentFilter(GestureConfig.ACTION_TILES_RESULT);
        IntentFilter diagFilter = new IntentFilter(GestureConfig.ACTION_DIAG_LOG_RESULT);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(tilesReceiver, filter, Context.RECEIVER_EXPORTED);
            registerReceiver(diagLogReceiver, diagFilter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(tilesReceiver, filter);
            registerReceiver(diagLogReceiver, diagFilter);
        }
    }

    private void requestAndShowDiagLog() {
        awaitingDiagLog = true;
        diagHandler.removeCallbacks(diagTimeoutTask);
        diagHandler.postDelayed(diagTimeoutTask, 1500L);
        Toast.makeText(this, "正在获取诊断日志…", Toast.LENGTH_SHORT).show();
        Intent req = new Intent(GestureConfig.ACTION_REQUEST_DIAG_LOG);
        req.setPackage("com.android.systemui");
        try {
            sendBroadcast(req);
        } catch (Throwable ignored) {}
    }

    private String buildLocalFallbackDiagLog() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== CapsuleBar 诊断报告（本地兜底）===\n");
        sb.append("提示: SystemUI 未在 1.5s 内响应诊断请求（可能模块未勾选 SystemUI、未激活或尚未重启系统界面）。\n");
        sb.append("版本: v8.1 (115) · API 101\n");
        sb.append("设备: ").append(Build.BRAND).append(" ").append(Build.MODEL)
                .append(" (").append(Build.DEVICE).append(")\n");
        sb.append("系统: Android ").append(Build.VERSION.RELEASE)
                .append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("构建: ").append(Build.DISPLAY).append("\n");
        sb.append("当前配置: style=").append(config.style)
                .append(" colorMode=").append(config.colorMode)
                .append(" adaptive=").append(config.adaptiveWidth)
                .append(" lockscreen=").append(config.showOnLockscreen)
                .append(" shade=").append(config.showOnQsHeader)
                .append(" liveTiles=").append(liveTileSpecs.size()).append("\n");
        return sb.toString();
    }

    private void showDiagLogDialog(String logText) {
        if (isFinishing() || isDestroyed()) return;
        lastDiagLogText = (logText != null) ? logText : "";

        ScrollView sv = new ScrollView(this);
        TextView tv = new TextView(this);
        tv.setText(lastDiagLogText);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextColor(colorTextPrimary);
        tv.setTextIsSelectable(true);
        int p = dp(16);
        tv.setPadding(p, dp(12), p, dp(12));
        sv.addView(tv, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this)
                .setTitle("诊断日志")
                .setView(sv)
                .setPositiveButton("导出 .txt", (d, w) -> exportDiagLogToFile())
                .setNeutralButton("复制日志", (d, w) -> {
                    try {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("CapsuleBarDiagLog", lastDiagLogText));
                            Toast.makeText(this, "诊断日志已复制到剪贴板", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Throwable ignored) {}
                })
                .setNegativeButton("分享", (d, w) -> {
                    try {
                        Intent share = new Intent(Intent.ACTION_SEND);
                        share.setType("text/plain");
                        share.putExtra(Intent.EXTRA_SUBJECT, "CapsuleBar 诊断日志");
                        share.putExtra(Intent.EXTRA_TEXT, lastDiagLogText);
                        startActivity(Intent.createChooser(share, "分享诊断日志"));
                    } catch (Throwable ignored) {}
                })
                .show();
    }

    private void exportDiagLogToFile() {
        try {
            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TITLE, "CapsuleBar_diag_" + ts + ".txt");
            startActivityForResult(intent, REQ_EXPORT_DIAG_LOG);
        } catch (Throwable t) {
            Toast.makeText(this, "无法打开文件选择器，请使用复制或分享", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_EXPORT_DIAG_LOG && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os != null) {
                    os.write(lastDiagLogText.getBytes(StandardCharsets.UTF_8));
                    os.flush();
                    Toast.makeText(this, "诊断日志已导出保存", Toast.LENGTH_SHORT).show();
                }
            } catch (Throwable t) {
                Toast.makeText(this, "导出失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void requestLiveTiles() {
        Intent req = new Intent(GestureConfig.ACTION_REQUEST_TILES);
        req.setPackage("com.android.systemui");
        try {
            sendBroadcast(req);
        } catch (Throwable ignored) {}
    }

    private View buildContentView() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(colorBg);
        scroll.setFillViewport(true);
        // 保留状态栏初始留白并关闭 clipToPadding，让滚动内容平滑滑入顶部磨砂模糊层下方
        final int statusBarH = getStatusBarHeightPx();
        scroll.setPadding(0, statusBarH, 0, 0);
        scroll.setClipToPadding(false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        root.setPadding(pad, dp(14), pad, dp(76));
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 顶部标题栏（左侧 CapsuleBar + 右上角重启 SystemUI 按钮）
        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);

        LinearLayout titleLine = new LinearLayout(this);
        titleLine.setOrientation(LinearLayout.HORIZONTAL);
        titleLine.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("CapsuleBar");
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        titleLine.addView(title);

        TextView verTag = new TextView(this);
        verTag.setText("v8.1");
        verTag.setTextColor(colorOnAccent);
        verTag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        verTag.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        verTag.setFontFeatureSettings("tnum");
        verTag.setPadding(dp(7), dp(2), dp(7), dp(2));
        GradientDrawable verBg = new GradientDrawable();
        verBg.setColor(colorAccent);
        verBg.setCornerRadius(dp(7));
        verTag.setBackground(verBg);
        LinearLayout.LayoutParams verLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        verLp.leftMargin = dp(8);
        verTag.setOnClickListener(v -> onVersionBadgeTapped(v));
        titleLine.addView(verTag, verLp);

        titleCol.addView(titleLine);

        TextView subtitle = new TextView(this);
        subtitle.setText("状态栏聚合胶囊 · v8.1 (API 101)");
        subtitle.setTextColor(colorTextSecondary);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        LinearLayout.LayoutParams subLp = matchWrap();
        subLp.topMargin = dp(3);
        titleCol.addView(subtitle, subLp);

        headerRow.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button restartBtn = createPillButton("重启 SystemUI");
        restartBtn.setOnClickListener(v -> restartSystemUiWithRootCheck());
        restartBtn.setOnLongClickListener(v -> {
            if (!canTriggerEgg(3)) return false;
            triggerEgg3LongPressRestart(v);
            return true;
        });
        headerRow.addView(restartBtn);

        LinearLayout.LayoutParams headerLp = matchWrap();
        headerLp.bottomMargin = dp(16);
        root.addView(headerRow, headerLp);

        // 状态与未生效提示卡片（参考 KernelSU 柔和主色容器卡片，无描边）
        LinearLayout statusCard = createCard();
        GradientDrawable statusBg = new GradientDrawable();
        statusBg.setColor(colorAccentContainer);
        statusBg.setCornerRadius(dp(22));
        statusCard.setBackground(withSnowCap(statusBg, dp(22)));

        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);

        statusBanner = new TextView(this);
        statusBanner.setTextColor(colorOnAccentContainer);
        statusBanner.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        statusBanner.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams sbTextLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sbTextLp.rightMargin = dp(10);
        statusRow.addView(statusBanner, sbTextLp);

        Button refreshBtn = createPillButton("刷新磁贴");
        M3EViews.styleTonalPillButton(refreshBtn, colorCard, colorAccent, dp(99));
        refreshBtn.setOnClickListener(v -> {
            requestLiveTiles();
            Toast.makeText(this, "正在向系统界面请求快捷磁贴列表...", Toast.LENGTH_SHORT).show();
        });
        statusRow.addView(refreshBtn);
        statusCard.addView(statusRow);
        attachStatusBannerPullGesture(statusCard);
        root.addView(statusCard, cardLp());

        // 外观、样式与位置缩放分组
        // 可折叠分组：样式与位置缩放（默认展开）
        LinearLayout visualCard = createCard();

        TextView stTitle = new TextView(this);
        stTitle.setText("图标显示样式");
        stTitle.setTextColor(colorTextPrimary);
        stTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        stTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        visualCard.addView(stTitle);

        LinearLayout styleBtnRow = new LinearLayout(this);
        styleBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams sbrLp = matchWrap();
        sbrLp.topMargin = dp(8);
        sbrLp.bottomMargin = dp(4);

        styleCapsuleBtn = createPillButton("经典胶囊");
        styleCapsuleBtn.setOnClickListener(v -> {
            config.style = GestureConfig.STYLE_CAPSULE;
            saveAndBroadcast();
        });
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        scLp.rightMargin = dp(4);
        styleBtnRow.addView(styleCapsuleBtn, scLp);

        styleRingBtn = createPillButton("圆环样式");
        styleRingBtn.setOnClickListener(v -> {
            config.style = GestureConfig.STYLE_RING;
            saveAndBroadcast();
        });
        styleBtnRow.addView(styleRingBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        visualCard.addView(styleBtnRow, sbrLp);

        // 圆环造型切换（仅圆环样式下显示）：经典开放圆环 vs 完整正圆（底部弧形信号点）
        ringShapeRow = new LinearLayout(this);
        ringShapeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rsrLp = matchWrap();
        rsrLp.topMargin = dp(6);
        rsrLp.bottomMargin = dp(4);

        ringShapeOpenBtn = createPillButton("经典开放圆环");
        ringShapeOpenBtn.setOnClickListener(v -> {
            config.ringShapeMode = GestureConfig.RING_SHAPE_OPEN;
            saveAndBroadcast();
        });
        LinearLayout.LayoutParams rsoLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rsoLp.rightMargin = dp(4);
        ringShapeRow.addView(ringShapeOpenBtn, rsoLp);

        ringShapeRoundBtn = createPillButton("完整正圆");
        ringShapeRoundBtn.setOnClickListener(v -> {
            config.ringShapeMode = GestureConfig.RING_SHAPE_ROUND;
            saveAndBroadcast();
        });
        ringShapeRow.addView(ringShapeRoundBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        visualCard.addView(ringShapeRow, rsrLp);
        visualCard.addView(createDivider());

        // 大小缩放 60% ~ 150%
        scaleValue = addSliderRow(visualCard, "胶囊整体大小缩放", 90, progress -> {
            config.scalePercent = 60 + progress;
            scaleValue.setText(config.scalePercent + "%");
        }, this::saveAndBroadcast);
        scaleSeekBar = (M3EViews.M3ESlider) visualCard.getChildAt(visualCard.getChildCount() - 1);
        visualCard.addView(createDivider());

        // 胶囊内容统一缩放（图标与文字）70% ~ 130%
        contentScaleValue = addSliderRow(visualCard, "内部图标与文字缩放", 60, progress -> {
            config.contentScalePercent = 70 + progress;
            contentScaleValue.setText(config.contentScalePercent + "%");
        }, this::saveAndBroadcast);
        contentScaleSeekBar = (M3EViews.M3ESlider) visualCard.getChildAt(visualCard.getChildCount() - 1);
        visualCard.addView(createDivider());

        // 文字粗细（字重）400 ~ 900
        fontWeightValue = addSliderRow(visualCard, "文字与图标粗细", 5, progress -> {
            config.fontWeight = 400 + progress * 100;
            fontWeightValue.setText(formatFontWeight(config.fontWeight));
        }, this::saveAndBroadcast);
        fontWeightSeekBar = (M3EViews.M3ESlider) visualCard.getChildAt(visualCard.getChildCount() - 1);
        visualCard.addView(createDivider());

        // 水平位置微调 -36dp ~ +36dp
        offsetXValue = addSliderRow(visualCard, "水平位置微调 (X)", 72, progress -> {
            config.offsetXdp = progress - 36;
            offsetXValue.setText(formatDpOffset(config.offsetXdp));
        }, this::onOffsetSliderReleased);
        offsetXSeekBar = (M3EViews.M3ESlider) visualCard.getChildAt(visualCard.getChildCount() - 1);
        visualCard.addView(createDivider());

        // 垂直位置微调 -12dp ~ +12dp
        offsetYValue = addSliderRow(visualCard, "垂直位置微调 (Y)", 24, progress -> {
            config.offsetYdp = progress - 12;
            offsetYValue.setText(formatDpOffset(config.offsetYdp));
        }, this::onOffsetSliderReleased);
        offsetYSeekBar = (M3EViews.M3ESlider) visualCard.getChildAt(visualCard.getChildCount() - 1);
        visualCard.addView(createDivider());

        // 胶囊内元素对称间距 -8dp ~ +8dp
        innerGapValue = addSliderRow(visualCard, "电量与网络图标间距（相对中心对称）", 16, progress -> {
            config.innerGapDp = progress - 8;
            innerGapValue.setText(formatDpOffset(config.innerGapDp));
        }, this::saveAndBroadcast);
        innerGapSeekBar = (M3EViews.M3ESlider) visualCard.getChildAt(visualCard.getChildCount() - 1);
        visualCard.addView(createDivider());

        // 蜂窝数据显示方式
        TextView cellTitle = new TextView(this);
        cellTitle.setText("移动数据显示样式");
        cellTitle.setTextColor(colorTextPrimary);
        cellTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        cellTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        visualCard.addView(cellTitle);

        TextView cellDesc = new TextView(this);
        cellDesc.setText("使用蜂窝数据时，可选择一律显示流量图标，或显示具体网络制式（4G / 5G）");
        cellDesc.setTextColor(colorTextSecondary);
        cellDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        LinearLayout.LayoutParams cdLp = matchWrap();
        cdLp.topMargin = dp(2);
        visualCard.addView(cellDesc, cdLp);

        LinearLayout cellBtnRow = new LinearLayout(this);
        cellBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams cbrLp = matchWrap();
        cbrLp.topMargin = dp(8);

        cellModeIconBtn = createPillButton("流量图标");
        cellModeIconBtn.setOnClickListener(v -> {
            config.cellDisplayMode = GestureConfig.CELL_DISPLAY_ICON;
            saveAndBroadcast();
        });
        LinearLayout.LayoutParams cmLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cmLp.rightMargin = dp(4);
        cellBtnRow.addView(cellModeIconBtn, cmLp);

        cellModeGenBtn = createPillButton("显示 4G / 5G");
        cellModeGenBtn.setOnClickListener(v -> {
            config.cellDisplayMode = GestureConfig.CELL_DISPLAY_GEN;
            saveAndBroadcast();
        });
        cellBtnRow.addView(cellModeGenBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        visualCard.addView(cellBtnRow, cbrLp);

        addCollapsibleSection(root, "样式与位置缩放", "胶囊 / 圆环 · 宽高缩放 · 坐标微调", visualCard, true);

        // 自定义显示内容、防烧屏与桌面入口分组
        // 可折叠分组：显示内容与防烧屏（默认折叠）
        LinearLayout contentCard = createCard();

        adaptiveWidthSwitch = addSwitchRow(contentCard, "胶囊长度自适应", "根据已启用的显示项目数量自动调整胶囊宽度", checked -> {
            config.adaptiveWidth = checked;
            saveAndBroadcast();
        });
        contentCard.addView(createDivider());

        capsuleMaxItemsValue = addSliderRow(contentCard, "胶囊最大显示上限", 6, progress -> {
            config.capsuleMaxItems = GestureConfig.MIN_CAPSULE_ITEMS + progress;
            capsuleMaxItemsValue.setText(config.capsuleMaxItems + " 项");
        }, () -> {
            config.capsuleItems = GestureConfig.joinCapsuleItems(
                    GestureConfig.parseCapsuleItems(config.capsuleItems, config.capsuleMaxItems));
            saveAndBroadcast();
        });
        capsuleMaxItemsSeekBar = (M3EViews.M3ESlider) contentCard.getChildAt(contentCard.getChildCount() - 1);
        contentCard.addView(createDivider());

        capsuleItemsValue = addGestureRow(contentCard, "胶囊模式显示内容",
                "最少保留 2 项，最多不超过上方上限（点击可勾选）",
                this::showCapsuleItemsPicker);
        contentCard.addView(createDivider());

        addGestureRow(contentCard, "调整胶囊内显示顺序",
                "上下移动已选项目，自定义从左到右排列顺序",
                this::showCapsuleOrderDialog);
        contentCard.addView(createDivider());

        ringCenterItemValue = addGestureRow(contentCard, "圆环模式中心内容",
                "开放圆环中央仅支持显示 1 项内容（可选种类与胶囊模式一致）",
                this::showRingCenterItemPicker);
        contentCard.addView(createDivider());

        antiBurnInSwitch = addSwitchRow(contentCard, "防烧屏（轨道微移）",
                "每分钟及解锁切换时在绘制层轻微错开胶囊/圆环轨道位置与宽高（不影响布局），大幅减少四边常亮线条重叠面积，降低 OLED 烧屏风险",
                checked -> {
                    config.antiBurnIn = checked;
                    saveAndBroadcast();
                });
        contentCard.addView(createDivider());

        wavyChargeSwitch = addSwitchRow(contentCard, "充电波浪进度条（MD3E）",
                "充电时将当前电量进度段渲染为 Material 3 Expressive 动态波浪线条，关闭则保持平直轨道",
                checked -> {
                    config.chargingWavyProgress = checked;
                    saveAndBroadcast();
                });
        contentCard.addView(createDivider());

        separatorDotSwitch = addSwitchRow(contentCard, "项目间分隔点",
                "在胶囊内每两项内容之间显示半透明小圆点分隔，视觉区分更清晰",
                checked -> {
                    config.capsuleSeparatorDot = checked;
                    saveAndBroadcast();
                });
        contentCard.addView(createDivider());

        dualCellSwitch = addSwitchRow(contentCard, "双电芯功率翻倍（×2）",
                "若双电芯机型显示的充放电功率仅为实际一半，开启此项将功率 ×2",
                checked -> {
                    config.dualCellBattery = checked;
                    saveAndBroadcast();
                });
        contentCard.addView(createDivider());

        singleDataSimSwitch = addSwitchRow(contentCard, "仅显示上网卡信号",
                "双卡时仅显示当前上网卡单排信号点，胶囊上边框自动闭合补全电量进度",
                checked -> {
                    config.singleDataSim = checked;
                    saveAndBroadcast();
                });
        contentCard.addView(createDivider());

        showWifiIconSwitch = addSwitchRow(contentCard, "显示 Wi-Fi 图标",
                "关闭后即使连接 Wi-Fi 也不在胶囊内显示 Wi-Fi 图标，胶囊宽度自动收窄",
                checked -> {
                    config.showWifiIcon = checked;
                    saveAndBroadcast();
                });
        contentCard.addView(createDivider());

        showSignalDotsSwitch = addSwitchRow(contentCard, "显示信号点阵",
                "关闭后隐藏胶囊上下边框的蜂窝信号点阵（仅保留完整电量进度条）",
                checked -> {
                    config.showSignalDots = checked;
                    saveAndBroadcast();
                });
        contentCard.addView(createDivider());

        noSimBottomBatterySwitch = addSwitchRow(contentCard, "无 SIM 卡底部显示电量%",
                "仅在未插卡且无信号点阵时，于底部空位显示精简电量百分比",
                checked -> {
                    config.noSimBottomBattery = checked;
                    saveAndBroadcast();
                });
        contentCard.addView(createDivider());

        if (isHatFeatureAvailable()) {
            christmasSnowBadgeSwitch = addSwitchRow(contentCard, "状态栏圣诞小红帽",
                    "开启后在状态栏胶囊/圆环右上角歪戴一顶迷你圣诞小红帽（随时可在此或右下角 🎄 面板开关）",
                    checked -> {
                        config.christmasSnowBadge = checked;
                        saveAndBroadcast();
                    });
            contentCard.addView(createDivider());
        } else {
            christmasSnowBadgeSwitch = null;
        }

        hideLauncherIconSwitch = addSwitchRow(contentCard, "隐藏桌面图标",
                "默认保留桌面图标；开启后将隐藏桌面入口，仍可从 LSPosed 模块列表进入设置页",
                this::setLauncherIconHidden);

        addCollapsibleSection(root, "显示内容与防烧屏", "显示项 · 排序 · 波浪进度 · 分隔点 · 防烧屏", contentCard, false);

        // 覆盖范围分组
        // 可折叠分组：覆盖区域（默认折叠）
        LinearLayout scopeCard = createCard();
        lockscreenSwitch = addSwitchRow(scopeCard, "覆盖锁屏状态栏", "在锁屏显示胶囊并隐藏锁屏原生电池/信号/Wi-Fi 图标", checked -> {
            config.showOnLockscreen = checked;
            saveAndBroadcast();
            Toast.makeText(this, "若锁屏未立即生效，请点击右上角重启 SystemUI", Toast.LENGTH_SHORT).show();
        });
        scopeCard.addView(createDivider());
        qsHeaderSwitch = addSwitchRow(scopeCard, "覆盖下拉状态栏", "在下拉通知栏/快捷设置顶栏显示胶囊并隐藏原生图标（支持 Android 17 与主流系统）", checked -> {
            config.showOnQsHeader = checked;
            saveAndBroadcast();
            Toast.makeText(this, "若下拉顶栏未立即生效，请点击右上角重启 SystemUI", Toast.LENGTH_SHORT).show();
        });
        scopeCard.addView(createDivider());
        shadeGlideSwitch = addSwitchRow(scopeCard, "下拉连贯过渡动画", "下拉或收起控制中心时，胶囊随手势进度在桌面位置与顶栏位置之间平滑滑行", checked -> {
            config.shadeGlideAnim = checked;
            saveAndBroadcast();
        });

        addCollapsibleSection(root, "覆盖区域", "锁屏 · 下拉通知栏 / 快捷设置顶栏", scopeCard, false);

        // 颜色自定义分组
        // 可折叠分组：颜色设置（默认折叠）
        LinearLayout colorCard = createCard();
        colorModeValue = addGestureRow(colorCard, "强调色模式", "可选莫奈取色、自定义颜色，或彻底关闭强调色（纯单色）", this::showColorModePicker);

        customColorBox = new LinearLayout(this);
        customColorBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams ccbLp = matchWrap();
        ccbLp.topMargin = dp(8);
        customColorBox.addView(createDivider());
        chargeSwatch = addColorRow(customColorBox, "充电进度条颜色", () -> showColorPicker("充电进度条颜色", config.customChargeColor, c -> {
            config.customChargeColor = c; saveAndBroadcast();
        }));
        customColorBox.addView(createDivider());
        fastChargeSwatch = addColorRow(customColorBox, "快充进度条颜色（>10W）", () -> showColorPicker("快充进度条颜色（>10W）", config.customFastChargeColor, c -> {
            config.customFastChargeColor = c; saveAndBroadcast();
        }));
        customColorBox.addView(createDivider());
        lowBattSwatch = addColorRow(customColorBox, "低电量警告条颜色", () -> showColorPicker("低电量警告条颜色", config.customLowBattColor, c -> {
            config.customLowBattColor = c; saveAndBroadcast();
        }));
        customColorBox.addView(createDivider());
        powerSaveSwatch = addColorRow(customColorBox, "省电模式进度条颜色", () -> showColorPicker("省电模式进度条颜色", config.customPowerSaveColor, c -> {
            config.customPowerSaveColor = c; saveAndBroadcast();
        }));
        customColorBox.addView(createDivider());
        vpnSwatch = addColorRow(customColorBox, "隧道网络指示颜色", () -> showColorPicker("隧道网络指示颜色", config.customVpnColor, c -> {
            config.customVpnColor = c; saveAndBroadcast();
        }));
        colorCard.addView(customColorBox, ccbLp);

        colorCard.addView(createDivider());
        capsuleFillSwitch = addSwitchRow(colorCard, "胶囊内背景填充", "为胶囊/圆环内部填充自定义颜色，可自由调节不透明度", checked -> {
            config.capsuleFillEnabled = checked;
            saveAndBroadcast();
        });
        capsuleFillColorBox = new LinearLayout(this);
        capsuleFillColorBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams fcbLp = matchWrap();
        fcbLp.topMargin = dp(4);
        capsuleFillColorBox.addView(createDivider());

        fillAlphaValue = addSliderRow(capsuleFillColorBox, "填充不透明度", 100, progress -> {
            config.capsuleFillAlpha = progress;
            fillAlphaValue.setText(progress + "%");
        }, this::saveAndBroadcast);
        fillAlphaSeekBar = (M3EViews.M3ESlider) capsuleFillColorBox.getChildAt(capsuleFillColorBox.getChildCount() - 1);
        capsuleFillColorBox.addView(createDivider());

        capsuleFillSwatch = addColorRow(capsuleFillColorBox, "胶囊填充颜色", () -> showFillColorPicker("胶囊填充颜色", config.capsuleFillColor, c -> {
            config.capsuleFillColor = c;
            saveAndBroadcast();
        }));
        colorCard.addView(capsuleFillColorBox, fcbLp);

        addCollapsibleSection(root, "颜色设置", "莫奈取色 · 自定义快充 / 强调色 / 填充", colorCard, false);

        // 手势设置分组
        // 可折叠分组：胶囊触摸手势（默认折叠）
        LinearLayout gesturesGroup = new LinearLayout(this);
        gesturesGroup.setOrientation(LinearLayout.VERTICAL);

        LinearLayout tapCard = createCard();
        tapActionValue = addGestureRow(tapCard, "单击胶囊", "默认：开关移动数据流量",
                () -> showActionPicker(GESTURE_TAP));
        tapTileContainer = addTileSelectorBlock(tapCard, GESTURE_TAP);
        tapTileValue = (TextView) tapTileContainer.getTag();
        gesturesGroup.addView(tapCard, cardLp());

        LinearLayout doubleCard = createCard();
        doubleTapActionValue = addGestureRow(doubleCard, "双击胶囊", "默认：暂停 / 继续播放",
                () -> showActionPicker(GESTURE_DOUBLE_TAP));
        doubleTapTileContainer = addTileSelectorBlock(doubleCard, GESTURE_DOUBLE_TAP);
        doubleTapTileValue = (TextView) doubleTapTileContainer.getTag();
        gesturesGroup.addView(doubleCard, cardLp());

        LinearLayout longCard = createCard();
        longActionValue = addGestureRow(longCard, "长按胶囊", "默认：开关省电模式",
                () -> showActionPicker(GESTURE_LONG_PRESS));
        longTileContainer = addTileSelectorBlock(longCard, GESTURE_LONG_PRESS);
        longTileValue = (TextView) longTileContainer.getTag();
        gesturesGroup.addView(longCard, cardLp());

        addCollapsibleSection(root, "胶囊触摸手势", "单击 · 双击（默认播放/暂停） · 长按", gesturesGroup, false);

        // 交互与低电阈值分组
        // 可折叠分组：低电阈值与交互反馈（默认折叠）
        LinearLayout prefCard = createCard();

        LinearLayout lowBattHeader = new LinearLayout(this);
        lowBattHeader.setOrientation(LinearLayout.HORIZONTAL);
        lowBattHeader.setGravity(Gravity.CENTER_VERTICAL);

        TextView lbTitle = new TextView(this);
        lbTitle.setText("低电量红条阈值");
        lbTitle.setTextColor(colorTextPrimary);
        lbTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        lowBattHeader.addView(lbTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        lowBattValue = new TextView(this);
        lowBattValue.setTextColor(colorAccent);
        lowBattValue.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        lowBattValue.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        lowBattValue.setFontFeatureSettings("tnum");
        lowBattValue.setOnClickListener(v -> showManualThresholdDialog());
        lowBattHeader.addView(lowBattValue);
        prefCard.addView(lowBattHeader, matchWrap());

        TextView lbDesc = new TextView(this);
        lbDesc.setText("电量低于或等于该值（未充电）时外框变为警告色；设为 0% 可关闭（点击右侧数值可精确输入）");
        lbDesc.setTextColor(colorTextSecondary);
        lbDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        LinearLayout.LayoutParams lbDescLp = matchWrap();
        lbDescLp.topMargin = dp(2);
        lbDescLp.bottomMargin = dp(8);
        prefCard.addView(lbDesc, lbDescLp);

        lowBattSeekBar = new M3EViews.M3ESlider(this, colorAccent, colorAccentContainer);
        lowBattSeekBar.setMax(50);
        lowBattSeekBar.setOnChangeListener(new M3EViews.M3ESlider.OnChangeListener() {
            @Override
            public void onProgressChanged(M3EViews.M3ESlider slider, int progress, boolean fromUser) {
                if (fromUser) {
                    config.lowBattThreshold = progress;
                    lowBattValue.setText(formatThreshold(progress));
                }
            }
            @Override
            public void onStopTrackingTouch(M3EViews.M3ESlider slider) {
                saveAndBroadcast();
            }
        });
        prefCard.addView(lowBattSeekBar, matchWrap());

        prefCard.addView(createDivider());

        hapticSwitch = addSwitchRow(prefCard, "触感反馈", "触发单击或长按时提供轻震动反馈", checked -> {
            config.hapticEnabled = checked;
            saveAndBroadcast();
        });
        prefCard.addView(createDivider());
        toastSwitch = addSwitchRow(prefCard, "操作提示 Toast", "执行手势动作后弹出简短状态提示", checked -> {
            config.toastEnabled = checked;
            saveAndBroadcast();
        });
        addCollapsibleSection(root, "低电阈值与交互反馈", "红条阈值 · 震动与操作提示", prefCard, false);

        // 视觉说明分组
        // 可折叠分组：视觉行为说明（默认折叠）
        LinearLayout infoCard = createCard();
        TextView infoText = new TextView(this);
        infoText.setText("• 样式与点阵：支持经典胶囊与开放圆环两种样式；5G 显示 5 颗点，4G 及其他显示 4 颗点；单卡单行点，双卡双行（上 SIM1 下 SIM2），无卡保留 4 颗暗点。\n"
                + "• 网络图标：使用 Wi-Fi 时显示 Wi-Fi 图标，使用移动数据时切换为流量双箭头，均未连接时显示暗 Wi-Fi。\n"
                + "• 电量条与颜色：支持跟随系统莫奈取色或自定义颜色；电量数字始终随背景黑白反色。\n"
                + "• 隧道网络指示：在线时自动着色对应通道图标与信号点，并隐藏状态栏原生钥匙图标。\n"
                + "• 若修改自定义功能后未立即生效，请点击页面右上角「重启 SystemUI」按钮。");
        infoText.setTextColor(colorTextSecondary);
        infoText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        infoText.setLineSpacing(dp(4), 1f);
        infoCard.addView(infoText);
        addCollapsibleSection(root, "视觉行为说明", "点阵规则 · 网络图标 · 着色说明", infoCard, false);

        // 关于分组（直接展示在主设置页底部，保留 M3E 无描边大圆角卡片）
        root.addView(createSectionHeader("关于"), sectionLp());
        LinearLayout aboutCard = createCard();
        if (aboutCard.getBackground() instanceof GradientDrawable) {
            aboutCard.setBackground(withSnowCap((GradientDrawable) aboutCard.getBackground(), dp(22)));
        }
        addAboutRow(aboutCard, "酷安", COOLAPK_HANDLE, () -> {
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("CoolApk", COOLAPK_HANDLE));
                    Toast.makeText(this, "已复制酷安账号：" + COOLAPK_HANDLE, Toast.LENGTH_SHORT).show();
                }
            } catch (Throwable ignored) {}
        });
        aboutCard.addView(createDivider());
        addAboutRow(aboutCard, "GitHub", GITHUB_URL_1, () -> openUrl(GITHUB_URL_1));
        aboutCard.addView(createDivider());
        addAboutRow(aboutCard, "GitHub", GITHUB_URL_2, () -> openUrl(GITHUB_URL_2));
        aboutCard.addView(createDivider());
        addAboutRow(aboutCard, "GitHub", GITHUB_URL_3, () -> openUrl(GITHUB_URL_3));
        aboutCard.addView(createDivider());
        addAboutRow(aboutCard, "GitHub", GITHUB_URL_4, () -> openUrl(GITHUB_URL_4));
        aboutCard.addView(createDivider());
        addAboutRow(aboutCard, "诊断日志与导出",
                "获取 SystemUI 运行快照与日志，支持一键复制或导出 .txt 附带反馈",
                this::requestAndShowDiagLog);
        aboutCard.addView(createDivider());
        addAboutRow(aboutCard, "反馈 Bug", FEEDBACK_URL, () -> openUrl(FEEDBACK_URL));
        aboutCard.addView(createDivider());
        addAboutRow(aboutCard, "请作者喝杯冰美式",
                "纯自愿赞赏，不解锁任何功能，感谢大家支持开发",
                () -> startActivity(new Intent(this, DonateActivity.class)));
        root.addView(aboutCard, cardLp());

        // 底部恢复默认按钮
        Button resetBtn = createPillButton("恢复默认设置");
        LinearLayout.LayoutParams resetLp = matchWrap();
        resetLp.topMargin = dp(8);
        resetBtn.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("恢复默认设置")
                .setMessage("将重置样式、缩放、微调、颜色与手势为默认值。")
                .setPositiveButton("确定", (d, w) -> {
                    config.tapAction = GestureConfig.DEFAULT_TAP_ACTION;
                    config.tapTileSpec = "";
                    config.tapTileLabel = "";
                    config.doubleTapAction = GestureConfig.DEFAULT_DOUBLE_TAP_ACTION;
                    config.doubleTapTileSpec = "";
                    config.doubleTapTileLabel = "";
                    config.longAction = GestureConfig.DEFAULT_LONG_ACTION;
                    config.longTileSpec = "";
                    config.longTileLabel = "";
                    config.lowBattThreshold = GestureConfig.DEFAULT_LOW_BATT_THRESHOLD;
                    config.hapticEnabled = true;
                    config.toastEnabled = true;
                    config.style = GestureConfig.STYLE_CAPSULE;
                    config.ringShapeMode = GestureConfig.RING_SHAPE_OPEN;
                    config.offsetXdp = 0;
                    config.offsetYdp = 0;
                    config.scalePercent = 100;
                    config.contentScalePercent = 100;
                    config.fontWeight = GestureConfig.DEFAULT_FONT_WEIGHT;
                    config.showOnLockscreen = false;
                    config.showOnQsHeader = false;
                    config.colorMode = GestureConfig.COLOR_MODE_MONET;
                    config.customChargeColor = GestureConfig.DEFAULT_CUSTOM_CHARGE_COLOR;
                    config.customFastChargeColor = GestureConfig.DEFAULT_CUSTOM_FAST_CHARGE_COLOR;
                    config.customLowBattColor = GestureConfig.DEFAULT_CUSTOM_LOW_BATT_COLOR;
                    config.customPowerSaveColor = GestureConfig.DEFAULT_CUSTOM_POWER_SAVE_COLOR;
                    config.customVpnColor = GestureConfig.DEFAULT_CUSTOM_VPN_COLOR;
                    config.innerGapDp = 0;
                    config.cellDisplayMode = GestureConfig.CELL_DISPLAY_ICON;
                    config.capsuleFillEnabled = false;
                    config.capsuleFillColor = GestureConfig.DEFAULT_CAPSULE_FILL_COLOR;
                    config.capsuleFillAlpha = GestureConfig.DEFAULT_CAPSULE_FILL_ALPHA;
                    config.adaptiveWidth = true;
                    config.capsuleMaxItems = GestureConfig.DEFAULT_CAPSULE_MAX_ITEMS;
                    config.capsuleItems = GestureConfig.DEFAULT_CAPSULE_ITEMS;
                    config.ringCenterItem = GestureConfig.DEFAULT_RING_CENTER_ITEM;
                    config.antiBurnIn = true;
                    config.chargingWavyProgress = false;
                    config.capsuleSeparatorDot = true;
                    config.shadeGlideAnim = true;
                    config.dualCellBattery = false;
                    config.singleDataSim = false;
                    config.showWifiIcon = true;
                    config.showSignalDots = true;
                    config.noSimBottomBattery = false;
                    config.christmasSnowBadge = false;
                    savedNormalOffsetX = 0;
                    savedNormalOffsetY = 0;
                    setLauncherIconHidden(false);
                    saveAndBroadcast();
                    Toast.makeText(this, "已恢复默认（如未立即生效请点右上角重启 SystemUI）", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show());
        root.addView(resetBtn, resetLp);

        // 首次打开页面时的 M3 Expressive 错峰弹簧入场动画
        int childCount = root.getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = root.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) continue;
            child.setAlpha(0f);
            child.setTranslationY(dp(18));
            child.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(Math.min(i * 26L, 240L))
                    .setDuration(380L)
                    .setInterpolator(M3EViews.springGentle())
                    .start();
        }

        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(colorBg);
        container.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TopBarBlurView topBarBlur = new TopBarBlurView(this, scroll, statusBarH, colorBg);
        container.addView(topBarBlur, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, statusBarH + dp(14), Gravity.TOP));

        snowfallOverlay = new SnowfallOverlayView(this);
        snowfallOverlay.setDarkTheme(isDarkTheme);
        snowfallOverlay.setSnowEnabled(isSnowEffective());
        container.addView(snowfallOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        christmasLightsView = new SnowfallOverlayView.ChristmasLightsView(this);
        christmasLightsView.setDarkTheme(isDarkTheme);
        christmasLightsView.setElevation(dp(6));
        FrameLayout.LayoutParams lightsLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48), Gravity.TOP);
        lightsLp.topMargin = 0;
        container.addView(christmasLightsView, lightsLp);
        christmasLightsView.setLightsOn(isLightsEffective(), false);

        xmasCornerPill = new TextView(this);
        xmasCornerPill.setTextColor(colorOnAccentContainer);
        xmasCornerPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        xmasCornerPill.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        xmasCornerPill.setFontFeatureSettings("tnum");
        xmasCornerPill.setPadding(dp(13), dp(8), dp(13), dp(8));
        xmasCornerPill.setElevation(dp(4));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(colorAccentContainer);
        pillBg.setCornerRadius(dp(99));
        pillBg.setStroke(Math.max(1, dp(1)), isDarkTheme ? 0x33DCEEFF : 0x404C568C);
        xmasCornerPill.setBackground(pillBg);
        xmasCornerPill.setOnClickListener(v -> showChristmasGuideDialog());
        FrameLayout.LayoutParams pillLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END);
        pillLp.rightMargin = dp(18);
        pillLp.bottomMargin = dp(18);
        container.addView(xmasCornerPill, pillLp);
        updateXmasCornerPill();

        return container;
    }

    private void addCollapsibleSection(LinearLayout root, String title, String subtitle,
                                       View content, boolean expandedByDefault) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(13), dp(16), dp(13));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(colorCard);
        float bigR = dp(22);
        float smallR = dp(6);
        bg.setCornerRadii(expandedByDefault
                ? new float[]{bigR, bigR, bigR, bigR, smallR, smallR, smallR, smallR}
                : new float[]{bigR, bigR, bigR, bigR, bigR, bigR, bigR, bigR});
        header.setBackground(withSnowCap(bg, bigR));
        M3EViews.attachSpringPress(header, 0.975f);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(colorTextPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        textCol.addView(tvTitle);

        if (!TextUtils.isEmpty(subtitle)) {
            TextView tvSub = new TextView(this);
            tvSub.setText(subtitle);
            tvSub.setTextColor(colorTextSecondary);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            LinearLayout.LayoutParams subLp = matchWrap();
            subLp.topMargin = dp(2);
            textCol.addView(tvSub, subLp);
        }
        header.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = new TextView(this);
        chevron.setText("▾");
        chevron.setTextColor(colorTextSecondary);
        chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        chevron.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams chevLp = new LinearLayout.LayoutParams(dp(28), dp(28));
        chevLp.leftMargin = dp(8);
        header.addView(chevron, chevLp);

        // 内容卡片顶部微收圆角，与折叠头形成 M3E 成组卡片视觉
        if (content.getBackground() instanceof GradientDrawable) {
            ((GradientDrawable) content.getBackground()).setCornerRadii(
                    new float[]{smallR, smallR, smallR, smallR, bigR, bigR, bigR, bigR});
        }

        LinearLayout.LayoutParams headerLp = matchWrap();
        headerLp.topMargin = dp(10);
        headerLp.bottomMargin = expandedByDefault ? dp(3) : dp(2);
        root.addView(header, headerLp);

        LinearLayout.LayoutParams contentLp = matchWrap();
        contentLp.bottomMargin = dp(4);
        content.setVisibility(expandedByDefault ? View.VISIBLE : View.GONE);
        chevron.setRotation(expandedByDefault ? 0f : -90f);
        root.addView(content, contentLp);

        final boolean[] expanded = new boolean[]{expandedByDefault};
        final float[] currentBottomR = new float[]{expandedByDefault ? smallR : bigR};
        final ValueAnimator[] cornerAnim = new ValueAnimator[1];
        header.setOnClickListener(v -> {
            expanded[0] = !expanded[0];
            AutoTransition tr = new AutoTransition();
            tr.setDuration(340L);
            tr.setInterpolator(M3EViews.springGentle());
            TransitionManager.beginDelayedTransition(root, tr);

            if (cornerAnim[0] != null) cornerAnim[0].cancel();
            float targetR = expanded[0] ? smallR : bigR;
            cornerAnim[0] = ValueAnimator.ofFloat(currentBottomR[0], targetR);
            cornerAnim[0].setDuration(320L);
            cornerAnim[0].setInterpolator(M3EViews.springGentle());
            cornerAnim[0].addUpdateListener(a -> {
                float r = Math.max(0f, (Float) a.getAnimatedValue());
                currentBottomR[0] = r;
                bg.setCornerRadii(new float[]{bigR, bigR, bigR, bigR, r, r, r, r});
                header.invalidate();
            });
            cornerAnim[0].start();

            headerLp.bottomMargin = expanded[0] ? dp(3) : dp(2);
            header.setLayoutParams(headerLp);

            content.setVisibility(expanded[0] ? View.VISIBLE : View.GONE);
            chevron.animate()
                    .rotation(expanded[0] ? 0f : -90f)
                    .setDuration(320L)
                    .setInterpolator(M3EViews.springSnappy())
                    .start();
            if (expanded[0]) {
                content.setAlpha(0f);
                content.setTranslationY(-dp(8));
                content.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(320L)
                        .setInterpolator(M3EViews.springGentle())
                        .start();
            }
        });
    }

    private interface IntConsumer { void accept(int val); }

    private TextView addSliderRow(LinearLayout parent, String title, int max,
                                  IntConsumer onProgress, Runnable onStop) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(colorTextPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        row.addView(tvTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvVal = new TextView(this);
        tvVal.setTextColor(colorAccent);
        tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        tvVal.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tvVal.setFontFeatureSettings("tnum");
        row.addView(tvVal);
        parent.addView(row, matchWrap());

        M3EViews.M3ESlider sb = new M3EViews.M3ESlider(this, colorAccent, colorAccentContainer);
        sb.setMax(max);
        sb.setOnChangeListener(new M3EViews.M3ESlider.OnChangeListener() {
            @Override
            public void onProgressChanged(M3EViews.M3ESlider slider, int progress, boolean fromUser) {
                if (fromUser) onProgress.accept(progress);
            }
            @Override
            public void onStopTrackingTouch(M3EViews.M3ESlider slider) {
                onStop.run();
            }
        });
        LinearLayout.LayoutParams sbLp = matchWrap();
        sbLp.topMargin = dp(4);
        parent.addView(sb, sbLp);
        return tvVal;
    }

    private View addColorRow(LinearLayout parent, String label, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(4), 0, dp(4));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> onClick.run());
        M3EViews.attachSpringPress(row, 0.985f);

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(colorTextPrimary);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        View swatch = new View(this);
        int sz = dp(24);
        row.addView(swatch, new LinearLayout.LayoutParams(sz, sz));
        parent.addView(row, matchWrap());
        return swatch;
    }

    private void setSwatchColor(View swatch, int color) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(color);
        int subtleRing = (colorTextPrimary & 0x00FFFFFF) | 0x24000000;
        gd.setStroke(dp(1), subtleRing);
        swatch.setBackground(gd);
    }

    private void showStylePicker() {
        String[] labels = new String[]{"经典胶囊（外框电量环 + 居中图标与电量数字）", "开放圆环（上方圆环 + 居中网络图标 + 底部单/双行信号点）"};
        int cur = GestureConfig.STYLE_RING.equals(config.style) ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("选择显示样式")
                .setSingleChoiceItems(labels, cur, (d, w) -> {
                    config.style = (w == 1) ? GestureConfig.STYLE_RING : GestureConfig.STYLE_CAPSULE;
                    saveAndBroadcast();
                    d.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showColorModePicker() {
        String[] labels = new String[]{
                "跟随系统莫奈取色（纯莫奈跨色相分色）",
                "Pixel 原生融合（推荐：原生语义色 + 莫奈快充/VPN）",
                "自定义颜色",
                "关闭强调色（纯单色）"
        };
        int cur = GestureConfig.COLOR_MODE_PIXEL_MONET.equals(config.colorMode) ? 1
                : (GestureConfig.COLOR_MODE_CUSTOM.equals(config.colorMode) ? 2
                : (GestureConfig.COLOR_MODE_OFF.equals(config.colorMode) ? 3 : 0));
        new AlertDialog.Builder(this)
                .setTitle("选择强调色模式")
                .setSingleChoiceItems(labels, cur, (d, w) -> {
                    if (w == 1) config.colorMode = GestureConfig.COLOR_MODE_PIXEL_MONET;
                    else if (w == 2) config.colorMode = GestureConfig.COLOR_MODE_CUSTOM;
                    else if (w == 3) config.colorMode = GestureConfig.COLOR_MODE_OFF;
                    else config.colorMode = GestureConfig.COLOR_MODE_MONET;
                    saveAndBroadcast();
                    d.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showColorPicker(String title, int currentColor, IntConsumer onPicked) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(18), dp(12), dp(18), dp(6));

        // 2 行预设色板
        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams rLp = matchWrap();
            rLp.bottomMargin = dp(10);
            for (int j = 0; j < 5; j++) {
                final int col = PRESET_COLORS[rowIdx * 5 + j];
                View dot = new View(this);
                setSwatchColor(dot, col);
                LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(dp(34), dp(34));
                dLp.leftMargin = dp(6);
                dLp.rightMargin = dp(6);
                row.addView(dot, dLp);
                dot.setTag(col);
            }
            wrap.addView(row, rLp);
        }

        EditText hexInput = new EditText(this);
        styleFilledInput(hexInput);
        hexInput.setHint("#RRGGBB，例如 #4285F4");
        hexInput.setSingleLine(true);
        hexInput.setText(String.format("#%06X", (0xFFFFFF & currentColor)));
        LinearLayout.LayoutParams hexLp = matchWrap();
        hexLp.topMargin = dp(4);
        wrap.addView(hexInput, hexLp);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(wrap)
                .setPositiveButton("确定", (d, w) -> {
                    try {
                        String raw = hexInput.getText().toString().trim();
                        if (!raw.startsWith("#")) raw = "#" + raw;
                        if (raw.length() != 7 && raw.length() != 9) {
                            throw new IllegalArgumentException("hex length");
                        }
                        int parsed = Color.parseColor(raw);
                        onPicked.accept(parsed | 0xFF000000);
                    } catch (Throwable t) {
                        Toast.makeText(this, "颜色格式无效，请输入 6 位 #RRGGBB", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("取消", null)
                .create();

        // 给预设圆点绑点击事件直接选色并关闭
        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = (LinearLayout) wrap.getChildAt(rowIdx);
            for (int j = 0; j < row.getChildCount(); j++) {
                View dot = row.getChildAt(j);
                final int col = (Integer) dot.getTag();
                dot.setOnClickListener(v -> {
                    onPicked.accept(col);
                    dialog.dismiss();
                });
            }
        }
        dialog.show();
    }

    private void showFillColorPicker(String title, int currentColor, IntConsumer onPicked) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(18), dp(12), dp(18), dp(6));

        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams rLp = matchWrap();
            rLp.bottomMargin = dp(10);
            for (int j = 0; j < 5; j++) {
                final int col = PRESET_FILL_COLORS[rowIdx * 5 + j];
                View dot = new View(this);
                setSwatchColor(dot, col);
                LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(dp(34), dp(34));
                dLp.leftMargin = dp(6);
                dLp.rightMargin = dp(6);
                row.addView(dot, dLp);
                dot.setTag(col);
            }
            wrap.addView(row, rLp);
        }

        EditText hexInput = new EditText(this);
        styleFilledInput(hexInput);
        hexInput.setHint("#RRGGBB 或 #AARRGGBB，例如 #000000");
        hexInput.setSingleLine(true);
        hexInput.setText(String.format("#%06X", (0xFFFFFF & currentColor)));
        LinearLayout.LayoutParams hexLp = matchWrap();
        hexLp.topMargin = dp(4);
        wrap.addView(hexInput, hexLp);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(wrap)
                .setPositiveButton("确定", (d, w) -> {
                    try {
                        String raw = hexInput.getText().toString().trim();
                        if (!raw.startsWith("#")) raw = "#" + raw;
                        if (raw.length() != 7 && raw.length() != 9) {
                            throw new IllegalArgumentException("hex length");
                        }
                        int parsed = Color.parseColor(raw);
                        if (raw.length() == 9) {
                            int alphaPct = Math.round(Color.alpha(parsed) * 100f / 255f);
                            config.capsuleFillAlpha = GestureConfig.clampFillAlpha(alphaPct);
                        }
                        onPicked.accept(parsed);
                    } catch (Throwable t) {
                        Toast.makeText(this, "颜色格式无效，请输入 6 位 #RRGGBB 或 8 位 #AARRGGBB", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("取消", null)
                .create();

        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = (LinearLayout) wrap.getChildAt(rowIdx);
            for (int j = 0; j < row.getChildCount(); j++) {
                View dot = row.getChildAt(j);
                final int col = (Integer) dot.getTag();
                dot.setOnClickListener(v -> {
                    onPicked.accept(col);
                    dialog.dismiss();
                });
            }
        }
        dialog.show();
    }

    private String formatDpOffset(int v) {
        return (v > 0 ? "+" : "") + v + " dp";
    }

    private String formatFontWeight(int w) {
        int cw = GestureConfig.clampFontWeight(w);
        if (cw <= 400) return "400 常规";
        if (cw == 500) return "500 中等";
        if (cw == 600) return "600 半粗";
        if (cw == 700) return "700 粗体";
        if (cw == 800) return "800 特粗";
        return "900 极粗";
    }

    private void addAboutRow(LinearLayout parent, String label, String value, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(4), 0, dp(4));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> onClick.run());
        M3EViews.attachSpringPress(row, 0.985f);

        TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTextColor(colorTextPrimary);
        tvLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        tvLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lLp.rightMargin = dp(12);
        row.addView(tvLabel, lLp);

        TextView tvVal = new TextView(this);
        tvVal.setText(value);
        tvVal.setTextColor(colorAccent);
        tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        tvVal.setGravity(Gravity.END);
        row.addView(tvVal, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextColor(colorTextSecondary);
        arrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        aLp.leftMargin = dp(6);
        row.addView(arrow, aLp);

        parent.addView(row, matchWrap());
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable t) {
            Toast.makeText(this, "无法打开链接：" + url, Toast.LENGTH_SHORT).show();
        }
    }

    private void showManualThresholdDialog() {
        EditText input = new EditText(this);
        styleFilledInput(input);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("0 ~ 50（0 表示关闭）");
        input.setText(String.valueOf(config.lowBattThreshold));
        input.setSingleLine(true);

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(20), dp(10), dp(20), dp(4));
        wrap.addView(input, matchWrap());

        new AlertDialog.Builder(this)
                .setTitle("自定义低电量红条阈值 (%)")
                .setView(wrap)
                .setPositiveButton("确定", (d, w) -> {
                    try {
                        int val = Integer.parseInt(input.getText().toString().trim());
                        config.lowBattThreshold = GestureConfig.clampThreshold(val);
                        saveAndBroadcast();
                    } catch (Throwable ignored) {}
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private String formatThreshold(int v) {
        return v <= 0 ? "已关闭" : (v + "%");
    }

    private TextView addGestureRow(LinearLayout parent, String title, String hint, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> onClick.run());
        M3EViews.attachSpringPress(row, 0.985f);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(colorTextPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        row.addView(tvTitle);

        TextView tvValue = new TextView(this);
        tvValue.setTextColor(colorAccent);
        tvValue.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        LinearLayout.LayoutParams valLp = matchWrap();
        valLp.topMargin = dp(4);
        row.addView(tvValue, valLp);

        TextView tvHint = new TextView(this);
        tvHint.setText(hint + "（点击更改）");
        tvHint.setTextColor(colorTextSecondary);
        tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        LinearLayout.LayoutParams hintLp = matchWrap();
        hintLp.topMargin = dp(2);
        row.addView(tvHint, hintLp);

        parent.addView(row, matchWrap());
        return tvValue;
    }

    private LinearLayout addTileSelectorBlock(LinearLayout parent, int gestureType) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams boxLp = matchWrap();
        boxLp.topMargin = dp(12);

        box.addView(createDivider());

        TextView tvTile = new TextView(this);
        tvTile.setTextColor(colorTextSecondary);
        tvTile.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        LinearLayout.LayoutParams tvLp = matchWrap();
        tvLp.topMargin = dp(10);
        tvLp.bottomMargin = dp(8);
        box.addView(tvTile, tvLp);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button pickBtn = createPillButton("从快捷面板选择");
        pickBtn.setOnClickListener(v -> showLiveTilePicker(gestureType));
        LinearLayout.LayoutParams b1Lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b1Lp.rightMargin = dp(8);
        btnRow.addView(pickBtn, b1Lp);

        Button manualBtn = createPillButton("手动填 Spec/类名");
        manualBtn.setOnClickListener(v -> showManualTileDialog(gestureType));
        LinearLayout.LayoutParams b2Lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        btnRow.addView(manualBtn, b2Lp);

        box.addView(btnRow, matchWrap());
        box.setTag(tvTile);
        parent.addView(box, boxLp);
        return box;
    }

    private interface OnSwitchChange { void onChanged(boolean checked); }

    private M3EViews.M3ESwitch addSwitchRow(LinearLayout parent, String title, String desc, OnSwitchChange listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(colorTextPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        textCol.addView(tvTitle);

        TextView tvDesc = new TextView(this);
        tvDesc.setText(desc);
        tvDesc.setTextColor(colorTextSecondary);
        tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        LinearLayout.LayoutParams dLp = matchWrap();
        dLp.topMargin = dp(2);
        textCol.addView(tvDesc, dLp);

        LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tcLp.rightMargin = dp(12);
        row.addView(textCol, tcLp);

        M3EViews.M3ESwitch sw = new M3EViews.M3ESwitch(this, colorAccent, colorOnAccent, colorSurfaceHigh, colorOutline);
        sw.setOnCheckedChangeListener((view, isChecked) -> listener.onChanged(isChecked));
        row.addView(sw);

        row.setOnClickListener(v -> sw.toggleAnimated());
        M3EViews.attachSpringPress(row, 0.985f);
        parent.addView(row, matchWrap());
        return sw;
    }

    private void showActionPicker(int gestureType) {
        String current = gestureType == GESTURE_TAP ? config.tapAction
                : (gestureType == GESTURE_DOUBLE_TAP ? config.doubleTapAction : config.longAction);
        int checked = GestureConfig.getActionIndex(current);
        String title = gestureType == GESTURE_TAP ? "选择单击胶囊动作"
                : (gestureType == GESTURE_DOUBLE_TAP ? "选择双击胶囊动作" : "选择长按胶囊动作");
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setSingleChoiceItems(GestureConfig.ACTION_LABELS, checked, (dialog, which) -> {
                    String selected = GestureConfig.ACTION_VALUES[which];
                    if (gestureType == GESTURE_TAP) {
                        config.tapAction = selected;
                    } else if (gestureType == GESTURE_DOUBLE_TAP) {
                        config.doubleTapAction = selected;
                    } else {
                        config.longAction = selected;
                    }
                    saveAndBroadcast();
                    dialog.dismiss();
                    if (GestureConfig.ACTION_QS_TILE.equals(selected)) {
                        requestLiveTiles();
                        String curSpec = gestureType == GESTURE_TAP ? config.tapTileSpec
                                : (gestureType == GESTURE_DOUBLE_TAP ? config.doubleTapTileSpec : config.longTileSpec);
                        if (TextUtils.isEmpty(curSpec)) {
                            showLiveTilePicker(gestureType);
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showLiveTilePicker(int gestureType) {
        if (liveTileSpecs.isEmpty()) {
            requestLiveTiles();
            new AlertDialog.Builder(this)
                    .setTitle("暂未拉取到快捷磁贴")
                    .setMessage("请确认模块已在 LSPosed 中勾选「系统界面」，点击右上角「重启 SystemUI」并下拉一次控制中心。\n\n你也可以先手动输入磁贴 Spec 或类名。")
                    .setPositiveButton("手动输入", (d, w) -> showManualTileDialog(gestureType))
                    .setNeutralButton("重试拉取", (d, w) -> requestLiveTiles())
                    .setNegativeButton("取消", null)
                    .show();
            return;
        }

        String[] items = new String[liveTileSpecs.size() + 1];
        for (int i = 0; i < liveTileSpecs.size(); i++) {
            items[i] = liveTileLabels.get(i) + "\n(" + liveTileSpecs.get(i) + ")";
        }
        items[liveTileSpecs.size()] = "手动输入磁贴 Spec / 类名...";

        new AlertDialog.Builder(this)
                .setTitle("选择要触发的快捷磁贴（共 " + liveTileSpecs.size() + " 个）")
                .setItems(items, (dialog, which) -> {
                    if (which == liveTileSpecs.size()) {
                        showManualTileDialog(gestureType);
                        return;
                    }
                    String spec = liveTileSpecs.get(which);
                    String label = liveTileLabels.get(which);
                    if (gestureType == GESTURE_TAP) {
                        config.tapTileSpec = spec;
                        config.tapTileLabel = label;
                    } else if (gestureType == GESTURE_DOUBLE_TAP) {
                        config.doubleTapTileSpec = spec;
                        config.doubleTapTileLabel = label;
                    } else {
                        config.longTileSpec = spec;
                        config.longTileLabel = label;
                    }
                    saveAndBroadcast();
                    Toast.makeText(this, "已绑定磁贴：" + label, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showManualTileDialog(int gestureType) {
        EditText input = new EditText(this);
        styleFilledInput(input);
        input.setHint("如 wifi、flashlight 或 custom(包名/.服务名)");
        input.setText(gestureType == GESTURE_TAP ? config.tapTileSpec
                : (gestureType == GESTURE_DOUBLE_TAP ? config.doubleTapTileSpec : config.longTileSpec));
        input.setSingleLine(true);

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(20), dp(10), dp(20), dp(4));
        wrap.addView(input, matchWrap());

        TextView tip = new TextView(this);
        tip.setText("支持填写：系统磁贴 spec（如 wifi / cell / bt / dnd）、第三方磁贴 custom(包名/.TileService)、类名关键字或磁贴显示名称。");
        tip.setTextColor(colorTextSecondary);
        tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        LinearLayout.LayoutParams tLp = matchWrap();
        tLp.topMargin = dp(8);
        wrap.addView(tip, tLp);

        new AlertDialog.Builder(this)
                .setTitle("手动填写磁贴标识")
                .setView(wrap)
                .setPositiveButton("保存", (d, w) -> {
                    String spec = input.getText().toString().trim();
                    if (gestureType == GESTURE_TAP) {
                        config.tapTileSpec = spec;
                        config.tapTileLabel = spec;
                    } else if (gestureType == GESTURE_DOUBLE_TAP) {
                        config.doubleTapTileSpec = spec;
                        config.doubleTapTileLabel = spec;
                    } else {
                        config.longTileSpec = spec;
                        config.longTileLabel = spec;
                    }
                    saveAndBroadcast();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private boolean isLauncherIconHidden() {
        try {
            android.content.ComponentName alias = new android.content.ComponentName(
                    this, GestureConfig.MODULE_PKG + ".LauncherAlias");
            int state = getPackageManager().getComponentEnabledSetting(alias);
            return state == android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void setLauncherIconHidden(boolean hide) {
        try {
            android.content.ComponentName alias = new android.content.ComponentName(
                    this, GestureConfig.MODULE_PKG + ".LauncherAlias");
            int newState = hide
                    ? android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    : android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
            getPackageManager().setComponentEnabledSetting(
                    alias, newState, android.content.pm.PackageManager.DONT_KILL_APP);
            prefs.edit().putBoolean(GestureConfig.KEY_HIDE_LAUNCHER_ICON, hide).apply();
            Toast.makeText(this, hide ? "已隐藏桌面图标（仍可从 LSPosed 进入）" : "已恢复桌面图标", Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Toast.makeText(this, "切换桌面图标失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void showCapsuleOrderDialog() {
        final List<String> order = new ArrayList<>(GestureConfig.parseCapsuleItems(config.capsuleItems, config.capsuleMaxItems));
        final LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(18), dp(12), dp(18), dp(6));

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] = () -> {
            container.removeAllViews();
            for (int i = 0; i < order.size(); i++) {
                final int idx = i;
                String id = order.get(i);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, dp(4), 0, dp(4));

                TextView tv = new TextView(this);
                tv.setText((idx + 1) + ".  " + GestureConfig.getSlotLabel(id));
                tv.setTextColor(colorTextPrimary);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
                row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                Button up = createPillButton("↑");
                up.setEnabled(idx > 0);
                up.setAlpha(idx > 0 ? 1f : 0.35f);
                up.setOnClickListener(v -> {
                    if (idx > 0) {
                        java.util.Collections.swap(order, idx, idx - 1);
                        rebuild[0].run();
                    }
                });
                LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(dp(44), dp(36));
                uLp.rightMargin = dp(6);
                row.addView(up, uLp);

                Button dn = createPillButton("↓");
                dn.setEnabled(idx < order.size() - 1);
                dn.setAlpha(idx < order.size() - 1 ? 1f : 0.35f);
                dn.setOnClickListener(v -> {
                    if (idx < order.size() - 1) {
                        java.util.Collections.swap(order, idx, idx + 1);
                        rebuild[0].run();
                    }
                });
                row.addView(dn, new LinearLayout.LayoutParams(dp(44), dp(36)));

                container.addView(row, matchWrap());
            }
        };
        rebuild[0].run();

        ScrollView sv = new ScrollView(this);
        sv.addView(container);

        new AlertDialog.Builder(this)
                .setTitle("调整胶囊内显示顺序")
                .setView(sv)
                .setPositiveButton("保存", (d, w) -> {
                    config.capsuleItems = GestureConfig.joinCapsuleItems(order);
                    saveAndBroadcast();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showCapsuleItemsPicker() {
        final int maxLimit = GestureConfig.clampMaxItems(config.capsuleMaxItems);
        final List<String> current = GestureConfig.parseCapsuleItems(config.capsuleItems, maxLimit);
        final boolean[] checked = new boolean[GestureConfig.SLOT_VALUES.length];
        for (int i = 0; i < GestureConfig.SLOT_VALUES.length; i++) {
            checked[i] = current.contains(GestureConfig.SLOT_VALUES[i]);
        }
        new AlertDialog.Builder(this)
                .setTitle("选择胶囊显示内容（2 ~ " + maxLimit + " 项）")
                .setMultiChoiceItems(GestureConfig.SLOT_LABELS, checked, (dialog, which, isChecked) -> {
                    checked[which] = isChecked;
                })
                .setPositiveButton("保存", (dialog, which) -> {
                    List<String> selected = new ArrayList<>();
                    // Preserve previous user order first, then append newly enabled items
                    for (String prev : current) {
                        int idx = GestureConfig.getSlotIndex(prev);
                        if (idx >= 0 && checked[idx] && !selected.contains(prev)) {
                            selected.add(prev);
                        }
                    }
                    for (int i = 0; i < GestureConfig.SLOT_VALUES.length; i++) {
                        String id = GestureConfig.SLOT_VALUES[i];
                        if (checked[i] && !selected.contains(id)) selected.add(id);
                    }
                    if (selected.size() < GestureConfig.MIN_CAPSULE_ITEMS) {
                        Toast.makeText(this, "胶囊模式最少需保留 " + GestureConfig.MIN_CAPSULE_ITEMS + " 项", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (selected.size() > maxLimit) {
                        Toast.makeText(this, "最多选择 " + maxLimit + " 项（可在上方调整上限）", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    config.capsuleItems = GestureConfig.joinCapsuleItems(selected);
                    saveAndBroadcast();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showRingCenterItemPicker() {
        int n = GestureConfig.SLOT_VALUES.length;
        String[] labels = new String[n + 1];
        String[] values = new String[n + 1];
        int checked = 0;
        for (int i = 0; i < n; i++) {
            labels[i] = GestureConfig.SLOT_LABELS[i];
            values[i] = GestureConfig.SLOT_VALUES[i];
            if (values[i].equals(config.ringCenterItem)) checked = i;
        }
        labels[n] = "不显示（留空）";
        values[n] = GestureConfig.SLOT_NONE;
        if (GestureConfig.SLOT_NONE.equals(config.ringCenterItem)) checked = n;

        new AlertDialog.Builder(this)
                .setTitle("选择圆环中心显示内容（最多 1 项）")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    config.ringCenterItem = values[which];
                    saveAndBroadcast();
                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void refreshUi() {
        float segOuter = dp(22);
        float segInner = dp(10);
        boolean isRing = GestureConfig.STYLE_RING.equals(config.style);
        styleCapsuleBtn.setText(isRing ? "经典胶囊" : "✓ 经典胶囊");
        styleRingBtn.setText(isRing ? "✓ 圆环样式" : "圆环样式");
        M3EViews.styleSegmentedButton(styleCapsuleBtn, !isRing, true,
                colorAccent, colorOnAccent, colorSurfaceHigh, colorTextPrimary, segOuter, segInner);
        M3EViews.styleSegmentedButton(styleRingBtn, isRing, false,
                colorAccent, colorOnAccent, colorSurfaceHigh, colorTextPrimary, segOuter, segInner);

        ringShapeRow.setVisibility(isRing ? View.VISIBLE : View.GONE);
        boolean isRound = GestureConfig.RING_SHAPE_ROUND.equals(config.ringShapeMode);
        ringShapeOpenBtn.setText(isRound ? "经典开放圆环" : "✓ 经典开放圆环");
        ringShapeRoundBtn.setText(isRound ? "✓ 完整正圆" : "完整正圆");
        M3EViews.styleSegmentedButton(ringShapeOpenBtn, !isRound, true,
                colorAccent, colorOnAccent, colorSurfaceHigh, colorTextPrimary, segOuter, segInner);
        M3EViews.styleSegmentedButton(ringShapeRoundBtn, isRound, false,
                colorAccent, colorOnAccent, colorSurfaceHigh, colorTextPrimary, segOuter, segInner);

        scaleSeekBar.setProgress(config.scalePercent - 60);
        scaleValue.setText(config.scalePercent + "%");
        contentScaleSeekBar.setProgress(GestureConfig.clampContentScale(config.contentScalePercent) - 70);
        contentScaleValue.setText(config.contentScalePercent + "%");
        fontWeightSeekBar.setProgress((GestureConfig.clampFontWeight(config.fontWeight) - 400) / 100);
        fontWeightValue.setText(formatFontWeight(config.fontWeight));
        offsetXSeekBar.setProgress(config.offsetXdp + 36);
        offsetXValue.setText(formatDpOffset(config.offsetXdp));
        offsetYSeekBar.setProgress(config.offsetYdp + 12);
        offsetYValue.setText(formatDpOffset(config.offsetYdp));
        innerGapSeekBar.setProgress(config.innerGapDp + 8);
        innerGapValue.setText(formatDpOffset(config.innerGapDp));

        boolean useGen = GestureConfig.CELL_DISPLAY_GEN.equals(config.cellDisplayMode);
        cellModeIconBtn.setText(useGen ? "流量图标" : "✓ 流量图标");
        cellModeGenBtn.setText(useGen ? "✓ 显示 4G / 5G" : "显示 4G / 5G");
        M3EViews.styleSegmentedButton(cellModeIconBtn, !useGen, true,
                colorAccent, colorOnAccent, colorSurfaceHigh, colorTextPrimary, segOuter, segInner);
        M3EViews.styleSegmentedButton(cellModeGenBtn, useGen, false,
                colorAccent, colorOnAccent, colorSurfaceHigh, colorTextPrimary, segOuter, segInner);

        lockscreenSwitch.setChecked(config.showOnLockscreen);
        qsHeaderSwitch.setChecked(config.showOnQsHeader);

        boolean pixelMonet = GestureConfig.COLOR_MODE_PIXEL_MONET.equals(config.colorMode);
        boolean customCol = GestureConfig.COLOR_MODE_CUSTOM.equals(config.colorMode);
        boolean offCol = GestureConfig.COLOR_MODE_OFF.equals(config.colorMode);
        colorModeValue.setText(pixelMonet ? "Pixel 原生融合"
                : (customCol ? "自定义颜色"
                : (offCol ? "已关闭强调色（纯单色）" : "跟随系统莫奈取色（纯莫奈）")));
        customColorBox.setVisibility(customCol ? View.VISIBLE : View.GONE);
        setSwatchColor(chargeSwatch, config.customChargeColor);
        setSwatchColor(fastChargeSwatch, config.customFastChargeColor);
        capsuleFillSwitch.setChecked(config.capsuleFillEnabled);
        capsuleFillColorBox.setVisibility(config.capsuleFillEnabled ? View.VISIBLE : View.GONE);

        fillAlphaSeekBar.setProgress(config.capsuleFillAlpha);
        fillAlphaValue.setText(config.capsuleFillAlpha + "%");
        int previewFill = Color.argb(
                Math.max(40, Math.round(255f * (config.capsuleFillAlpha / 100f))),
                Color.red(config.capsuleFillColor),
                Color.green(config.capsuleFillColor),
                Color.blue(config.capsuleFillColor)
        );
        setSwatchColor(capsuleFillSwatch, previewFill);
        setSwatchColor(lowBattSwatch, config.customLowBattColor);
        setSwatchColor(powerSaveSwatch, config.customPowerSaveColor);
        setSwatchColor(vpnSwatch, config.customVpnColor);

        tapActionValue.setText(GestureConfig.getActionLabel(config.tapAction));
        boolean tapIsTile = GestureConfig.ACTION_QS_TILE.equals(config.tapAction);
        tapTileContainer.setVisibility(tapIsTile ? View.VISIBLE : View.GONE);
        tapTileValue.setText(formatTileDisplay(config.tapTileLabel, config.tapTileSpec));

        doubleTapActionValue.setText(GestureConfig.getActionLabel(config.doubleTapAction));
        boolean doubleIsTile = GestureConfig.ACTION_QS_TILE.equals(config.doubleTapAction);
        doubleTapTileContainer.setVisibility(doubleIsTile ? View.VISIBLE : View.GONE);
        doubleTapTileValue.setText(formatTileDisplay(config.doubleTapTileLabel, config.doubleTapTileSpec));

        longActionValue.setText(GestureConfig.getActionLabel(config.longAction));
        boolean longIsTile = GestureConfig.ACTION_QS_TILE.equals(config.longAction);
        longTileContainer.setVisibility(longIsTile ? View.VISIBLE : View.GONE);
        longTileValue.setText(formatTileDisplay(config.longTileLabel, config.longTileSpec));

        lowBattSeekBar.setProgress(config.lowBattThreshold);
        lowBattValue.setText(formatThreshold(config.lowBattThreshold));

        adaptiveWidthSwitch.setChecked(config.adaptiveWidth);
        capsuleMaxItemsSeekBar.setProgress(GestureConfig.clampMaxItems(config.capsuleMaxItems) - GestureConfig.MIN_CAPSULE_ITEMS);
        capsuleMaxItemsValue.setText(config.capsuleMaxItems + " 项");
        capsuleItemsValue.setText(GestureConfig.formatCapsuleItemsSummary(config.capsuleItems, config.capsuleMaxItems));
        ringCenterItemValue.setText(GestureConfig.getSlotLabel(config.ringCenterItem));
        antiBurnInSwitch.setChecked(config.antiBurnIn);
        wavyChargeSwitch.setChecked(config.chargingWavyProgress);
        separatorDotSwitch.setChecked(config.capsuleSeparatorDot);
        dualCellSwitch.setChecked(config.dualCellBattery);
        singleDataSimSwitch.setChecked(config.singleDataSim);
        showWifiIconSwitch.setChecked(config.showWifiIcon);
        showSignalDotsSwitch.setChecked(config.showSignalDots);
        noSimBottomBatterySwitch.setChecked(config.noSimBottomBattery);
        if (christmasSnowBadgeSwitch != null) christmasSnowBadgeSwitch.setChecked(config.christmasSnowBadge);
        shadeGlideSwitch.setChecked(config.shadeGlideAnim);
        hideLauncherIconSwitch.setChecked(isLauncherIconHidden());
        updateXmasCornerPill();

        hapticSwitch.setChecked(config.hapticEnabled);
        toastSwitch.setChecked(config.toastEnabled);
        updateStatusBanner();
    }

    private void updateStatusBanner() {
        if (tilesLoaded && !liveTileSpecs.isEmpty()) {
            statusBanner.setText("已连接系统界面 · 获取到 " + liveTileSpecs.size() + " 个磁贴（若自定义项未生效请点右上角重启 SystemUI）");
        } else if (tilesLoaded) {
            statusBanner.setText("已连接系统界面 · 磁贴为空（请下拉一次控制中心，或点右上角重启 SystemUI）");
        } else {
            statusBanner.setText("等待系统界面响应… 若自定义功能未生效，请点右上角重启 SystemUI");
        }
    }

    private String formatTileDisplay(String label, String spec) {
        if (TextUtils.isEmpty(spec)) return "当前磁贴：未设置（请点击下方选择或填写）";
        if (!TextUtils.isEmpty(label) && !label.equals(spec)) return "当前磁贴：" + label + "  [" + spec + "]";
        return "当前磁贴：" + spec;
    }

    private LinearLayout createCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(colorCard);
        bg.setCornerRadius(dp(22));
        if (xmasSnowEnabled) {
            bg.setStroke(Math.max(1, dp(1)), isDarkTheme ? 0x26DCEEFF : 0x3393C5FD);
        }
        card.setBackground(bg);
        int p = dp(16);
        card.setPadding(p, p, p, p);
        return card;
    }

    private void styleFilledInput(EditText input) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(colorSurfaceHigh);
        bg.setCornerRadius(dp(16));
        input.setBackground(bg);
        input.setTextColor(colorTextPrimary);
        input.setHintTextColor(colorTextSecondary);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        input.setFontFeatureSettings("tnum");
        input.setPadding(dp(14), dp(11), dp(14), dp(11));
    }

    private TextView createSectionHeader(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(colorAccent);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        return tv;
    }

    private Button createPillButton(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        btn.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        M3EViews.styleTonalPillButton(btn, colorAccentContainer, colorOnAccentContainer, dp(99));
        btn.setPadding(dp(16), dp(9), dp(16), dp(9));
        btn.setMinHeight(dp(38));
        btn.setMinimumHeight(dp(38));
        return btn;
    }

    private View createDivider() {
        View v = new View(this);
        v.setBackgroundColor(colorDivider);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        lp.topMargin = dp(8);
        lp.bottomMargin = dp(8);
        v.setLayoutParams(lp);
        return v;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = matchWrap();
        lp.bottomMargin = dp(12);
        return lp;
    }

    private LinearLayout.LayoutParams sectionLp() {
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = dp(8);
        lp.bottomMargin = dp(8);
        lp.leftMargin = dp(4);
        return lp;
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    // ==================== 圣诞特别版 · 5 个互动彩蛋与指南 ====================

    /** 仅在平安夜与圣诞节（12 月 24 日、25 日）开放新彩蛋发现与最终彩蛋跳转。 */
    private boolean isChristmasEventActive() {
        Calendar cal = Calendar.getInstance();
        int month = cal.get(Calendar.MONTH);
        int day = cal.get(Calendar.DAY_OF_MONTH);
        return month == Calendar.DECEMBER && (day == 24 || day == 25);
    }

    private boolean isEggDiscovered(int idx) {
        return prefs != null && prefs.getBoolean(KEY_XMAS_EGG_PREFIX + idx, false);
    }

    private boolean canTriggerEgg(int idx) {
        return isChristmasEventActive() || isEggDiscovered(idx);
    }

    private boolean isSnowFeatureAvailable() {
        return isChristmasEventActive() || isEggDiscovered(2);
    }

    private boolean isSnowEffective() {
        return isSnowFeatureAvailable() && xmasSnowEnabled;
    }

    private boolean isLightsFeatureAvailable() {
        return isChristmasEventActive() || isEggDiscovered(5);
    }

    private boolean isLightsEffective() {
        return isLightsFeatureAvailable() && xmasLightsOn;
    }

    private boolean isHatFeatureAvailable() {
        return isChristmasEventActive() || isEggDiscovered(5) || config.christmasSnowBadge;
    }

    private boolean hasAnyUnlockedLocalXmasFeature() {
        return getDiscoveredEggCount() > 0 || config.christmasSnowBadge;
    }

    /**
     * 标记彩蛋已解锁；若在圣诞活动期内刚凑齐 5/5，返回 true 以触发最终彩蛋 3 秒倒计时弹窗。
     */
    private boolean markEggDiscovered(int idx) {
        if (!isChristmasEventActive()) {
            updateXmasCornerPill();
            return false;
        }
        int before = getDiscoveredEggCount();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_XMAS_EGG_PREFIX + idx, true).apply();
        }
        int after = getDiscoveredEggCount();
        updateXmasCornerPill();
        return before < 5 && after >= 5;
    }

    private int getDiscoveredEggCount() {
        int count = 0;
        for (int i = 1; i <= 5; i++) {
            if (isEggDiscovered(i)) count++;
        }
        return count;
    }

    private void updateXmasCornerPill() {
        if (xmasCornerPill == null) return;
        boolean active = isChristmasEventActive();
        int found = getDiscoveredEggCount();
        if (!active && !hasAnyUnlockedLocalXmasFeature()) {
            xmasCornerPill.setVisibility(View.GONE);
            return;
        }
        xmasCornerPill.setVisibility(View.VISIBLE);
        if (active) {
            xmasCornerPill.setText(found >= 5 ? "🎄 5/5 ✨" : ("🎄 " + found + "/5"));
        } else {
            xmasCornerPill.setText("🎄 已留存");
        }
    }

    private void openFinalChristmasEgg() {
        // 圣诞节结束后，任何人都不能再跳转至最终彩蛋网页
        if (!isChristmasEventActive()) {
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(XMAS_FINAL_EGG_URL));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Throwable t) {
            Toast.makeText(this, "无法打开浏览器，请手动访问最终彩蛋链接", Toast.LENGTH_SHORT).show();
        }
    }

    private void showFinalChristmasEggCountdownDialog() {
        if (!isChristmasEventActive() || isFinishing() || isDestroyed()) {
            return;
        }
        if (finalEggCountdownTimer != null) {
            finalEggCountdownTimer.cancel();
            finalEggCountdownTimer = null;
        }
        final boolean[] cancelled = new boolean[]{false};
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("🎄 5/5 全部彩蛋已集齐！")
                .setMessage("恭喜你触发了全部 5 个圣诞彩蛋！\n\n即将跳转浏览器开启最终彩蛋（3 秒后自动跳转）...")
                .setPositiveButton("立即前往", (d, w) -> {
                    cancelled[0] = true;
                    if (finalEggCountdownTimer != null) {
                        finalEggCountdownTimer.cancel();
                        finalEggCountdownTimer = null;
                    }
                    openFinalChristmasEgg();
                })
                .setNegativeButton("暂不跳转", (d, w) -> {
                    cancelled[0] = true;
                    if (finalEggCountdownTimer != null) {
                        finalEggCountdownTimer.cancel();
                        finalEggCountdownTimer = null;
                    }
                })
                .create();

        dialog.setOnDismissListener(d -> {
            cancelled[0] = true;
            if (finalEggCountdownTimer != null) {
                finalEggCountdownTimer.cancel();
                finalEggCountdownTimer = null;
            }
        });
        dialog.show();

        finalEggCountdownTimer = new CountDownTimer(3000L, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (cancelled[0] || !dialog.isShowing()) return;
                long sec = Math.max(1L, (millisUntilFinished + 999L) / 1000L);
                dialog.setMessage("恭喜你触发了全部 5 个圣诞彩蛋！\n\n即将跳转浏览器开启最终彩蛋（" + sec + " 秒后自动跳转）...");
            }

            @Override
            public void onFinish() {
                finalEggCountdownTimer = null;
                if (cancelled[0] || isFinishing() || isDestroyed()) return;
                if (dialog.isShowing()) {
                    try {
                        dialog.dismiss();
                    } catch (Throwable ignored) {}
                }
                openFinalChristmasEgg();
            }
        };
        finalEggCountdownTimer.start();
    }

    private void triggerLightHaptic(View v) {
        try {
            View target = v != null ? v : getWindow().getDecorView();
            if (target != null) {
                target.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            }
        } catch (Throwable ignored) {}
    }

    // 彩蛋 1：连点 7 次版本号徽章 -> 解锁圣诞红绿金配色方案弹窗
    private void onVersionBadgeTapped(View v) {
        if (!canTriggerEgg(1)) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastVerTapMs > 1500L) {
            verTapCount = 0;
        }
        lastVerTapMs = now;
        verTapCount++;
        if (verTapCount >= 7) {
            verTapCount = 0;
            triggerLightHaptic(v);
            boolean reachedAllFive = markEggDiscovered(1);
            AlertDialog dlg = new AlertDialog.Builder(this)
                    .setTitle("🎄 发现圣诞彩蛋 (1/5)")
                    .setMessage("你解锁了「圣诞红绿金」限定自定义配色方案！\n\n是否立即应用这套配色？（不会覆盖其他设置，随时可在「颜色设置」中切回莫奈取色）")
                    .setPositiveButton("应用圣诞配色", (d, w) -> {
                        config.colorMode = GestureConfig.COLOR_MODE_CUSTOM;
                        config.customChargeColor = Color.parseColor("#22C55E");
                        config.customFastChargeColor = Color.parseColor("#F59E0B");
                        config.customLowBattColor = Color.parseColor("#DC2626");
                        config.customPowerSaveColor = Color.parseColor("#EAB308");
                        saveAndBroadcast();
                        Toast.makeText(this, "已应用圣诞红绿金配色 🎄", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("先不了", null)
                    .create();
            if (reachedAllFive) {
                dlg.setOnDismissListener(d -> showFinalChristmasEggCountdownDialog());
            }
            dlg.show();
        }
    }

    // 彩蛋 2：摇一摇手机 -> 5 秒暴风雪 + 解锁冬日波浪充电进度弹窗
    private void onChristmasShakeDetected() {
        if (isFinishing() || isDestroyed() || !canTriggerEgg(2)) return;
        if (snowfallOverlay != null) {
            snowfallOverlay.triggerBlizzard(5000L);
        }
        triggerLightHaptic(null);
        boolean reachedAllFive = markEggDiscovered(2);
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("❄️ 暴风雪来袭！(彩蛋 2/5)")
                .setMessage("你摇出了一场 5 秒冬日暴风雪！\n\n顺便解锁了「冬日动态波浪充电条」推荐，是否立即开启充电波浪进度条？")
                .setPositiveButton("开启波浪进度", (d, w) -> {
                    config.chargingWavyProgress = true;
                    saveAndBroadcast();
                    Toast.makeText(this, "已开启充电波浪进度条 ❄️", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("保持现状", null)
                .create();
        if (reachedAllFive) {
            dlg.setOnDismissListener(d -> showFinalChristmasEggCountdownDialog());
        }
        dlg.show();
    }

    // 彩蛋 3：长按「重启 SystemUI」按钮（拦截不重启）-> 解锁极简圣诞胶囊预设弹窗
    private void triggerEgg3LongPressRestart(View v) {
        if (!canTriggerEgg(3)) return;
        triggerLightHaptic(v);
        boolean reachedAllFive = markEggDiscovered(3);
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("别慌，长按真的不会炸 🎄 (彩蛋 3/5)")
                .setMessage("被你发现了！单击才会重启 SystemUI，长按只是藏了个小彩蛋。\n\n是否切换为「极简圣诞胶囊」预设（开启长度自适应 + 隐藏项目间分隔点）？")
                .setPositiveButton("应用极简预设", (d, w) -> {
                    config.adaptiveWidth = true;
                    config.capsuleSeparatorDot = false;
                    saveAndBroadcast();
                    Toast.makeText(this, "已应用极简圣诞胶囊预设 🎄", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("保持现状", null)
                .create();
        if (reachedAllFive) {
            dlg.setOnDismissListener(d -> showFinalChristmasEggCountdownDialog());
        }
        dlg.show();
    }

    private Drawable withSnowCap(GradientDrawable baseBg, float radiusPx) {
        SnowfallOverlayView.SnowCapDrawable cap = new SnowfallOverlayView.SnowCapDrawable(
                radiusPx,
                getResources().getDisplayMetrics().density,
                isDarkTheme,
                isSnowEffective(),
                snowCapSeed++
        );
        snowCapDrawables.add(cap);
        return new LayerDrawable(new Drawable[]{baseBg, cap});
    }

    // 彩蛋 4：位置微调滑块隐藏密码 Y=+12dp, X=+25dp -> 立即自动回弹原坐标并弹窗
    private void onOffsetSliderReleased() {
        if (canTriggerEgg(4) && config.offsetYdp == 12 && config.offsetXdp == 25) {
            config.offsetXdp = savedNormalOffsetX;
            config.offsetYdp = savedNormalOffsetY;
            saveAndBroadcast();
            if (offsetXSeekBar != null) offsetXSeekBar.setProgress(config.offsetXdp + 36);
            if (offsetYSeekBar != null) offsetYSeekBar.setProgress(config.offsetYdp + 12);
            if (offsetXValue != null) offsetXValue.setText(formatDpOffset(config.offsetXdp));
            if (offsetYValue != null) offsetYValue.setText(formatDpOffset(config.offsetYdp));
            triggerLightHaptic(offsetXSeekBar);
            boolean reachedAllFive = markEggDiscovered(4);
            AlertDialog dlg = new AlertDialog.Builder(this)
                    .setTitle("发现隐藏坐标密码 12·25 🎅 (彩蛋 4/5)")
                    .setMessage("已自动帮你把 X / Y 坐标还原回原来的位置，完全不用担心胶囊跑偏！\n\n要顺便试试「圆环样式」的圣诞雪球造型吗？")
                    .setPositiveButton("切换圆环样式", (d, w) -> {
                        config.style = GestureConfig.STYLE_RING;
                        saveAndBroadcast();
                        Toast.makeText(this, "已切换为圆环样式 🎅", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("先不了", null)
                    .create();
            if (reachedAllFive) {
                dlg.setOnDismissListener(d -> showFinalChristmasEggCountdownDialog());
            }
            dlg.show();
        } else {
            if (config.offsetXdp != 25) {
                savedNormalOffsetX = config.offsetXdp;
            }
            if (config.offsetYdp != 12) {
                savedNormalOffsetY = config.offsetYdp;
            }
            saveAndBroadcast();
        }
    }

    // 彩蛋 5：按住顶部「已连接系统界面」淡紫横幅往下拽一小段松手 -> 阻尼回弹 + 咔哒震动 + 顶部垂落圣诞小彩灯（再拽一次关灯）
    @SuppressLint("ClickableViewAccessibility")
    private void attachStatusBannerPullGesture(View statusCard) {
        statusCard.setClickable(true);
        final float touchSlop = dp(4);
        final float triggerDist = dp(28);
        final float maxPull = dp(40);
        final float[] downY = new float[1];
        final boolean[] pulling = new boolean[1];
        final boolean[] armed = new boolean[1];

        statusCard.setOnTouchListener((v, event) -> {
            if (!canTriggerEgg(5)) {
                return false;
            }
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downY[0] = event.getRawY();
                    pulling[0] = false;
                    armed[0] = false;
                    v.animate().cancel();
                    if (v.getParent() != null) {
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dy = event.getRawY() - downY[0];
                    if (dy < -dp(10) && !pulling[0]) {
                        if (v.getParent() != null) {
                            v.getParent().requestDisallowInterceptTouchEvent(false);
                        }
                        return false;
                    }
                    if (dy > touchSlop) {
                        pulling[0] = true;
                        float damped = (float) (maxPull * (1.0 - Math.exp(-dy / (double) dp(56))));
                        v.setTranslationY(damped);
                        if (dy >= triggerDist && !armed[0]) {
                            armed[0] = true;
                            try {
                                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                            } catch (Throwable ignored) {}
                        } else if (dy < triggerDist * 0.7f && armed[0]) {
                            armed[0] = false;
                        }
                    } else if (pulling[0]) {
                        v.setTranslationY(0f);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    if (v.getParent() != null) {
                        v.getParent().requestDisallowInterceptTouchEvent(false);
                    }
                    boolean shouldTrigger = (event.getActionMasked() == MotionEvent.ACTION_UP) && armed[0];
                    v.animate()
                            .translationY(0f)
                            .setDuration(380L)
                            .setInterpolator(M3EViews.springGentle())
                            .start();
                    if (shouldTrigger) {
                        onChristmasLightsPulled(v);
                    }
                    pulling[0] = false;
                    armed[0] = false;
                    return true;
                }
                default:
                    return false;
            }
        });
    }

    private void onChristmasLightsPulled(View v) {
        if (!canTriggerEgg(5)) return;
        triggerLightHaptic(v);
        xmasLightsOn = !xmasLightsOn;
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_XMAS_LIGHTS_ON, xmasLightsOn).apply();
        }
        if (christmasLightsView != null) {
            christmasLightsView.setLightsOn(xmasLightsOn, true);
        }
        boolean firstUnlock = !isEggDiscovered(5);
        boolean reachedAllFive = markEggDiscovered(5);
        if (firstUnlock && isChristmasEventActive()) {
            int pick = (int) (Math.abs(SystemClock.uptimeMillis()) % XMAS_BLESSINGS.length);
            String blessing = XMAS_BLESSINGS[pick];
            AlertDialog dlg = new AlertDialog.Builder(this)
                    .setTitle("✨ 圣诞小彩灯已点亮！(彩蛋 5/5)")
                    .setMessage(blessing + "\n\n页面最顶部已垂落暖黄呼吸闪烁小彩灯（再往下拽一次横幅即可关灯）。\n\n同时解锁了状态栏「迷你圣诞小红帽」，歪戴在胶囊右上角，随时可在右下角 🎄 面板一键开关，是否立即戴上？")
                    .setPositiveButton("戴上小红帽 🎅", (d, w) -> {
                        config.christmasSnowBadge = true;
                        saveAndBroadcast();
                        Toast.makeText(this, "已给状态栏戴上圣诞小红帽 🎅", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("先不了", null)
                    .create();
            if (reachedAllFive) {
                dlg.setOnDismissListener(d -> showFinalChristmasEggCountdownDialog());
            }
            dlg.show();
        } else {
            Toast.makeText(this, xmasLightsOn ? "✨ 圣诞小彩灯已点亮" : "🌙 圣诞小彩灯已关闭", Toast.LENGTH_SHORT).show();
        }
    }

    private void showChristmasGuideDialog() {
        boolean active = isChristmasEventActive();
        int found = getDiscoveredEggCount();
        if (!active && !hasAnyUnlockedLocalXmasFeature()) {
            return;
        }

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20), dp(12), dp(20), dp(8));

        TextView riddleTv = new TextView(this);
        riddleTv.setTextColor(colorTextSecondary);
        riddleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        riddleTv.setLineSpacing(dp(3), 1f);

        if (active) {
            riddleTv.setText("已发现进度：" + found + " / 5"
                    + (found >= 5 ? "（已解锁最终彩蛋 ✨）" : "（集齐 5 个解锁最终彩蛋）") + "\n\n"
                    + (isEggDiscovered(1) ? "✅" : "🔒") + " 彩蛋 1：版本号那块小徽章，多戳几下试试？\n"
                    + (isEggDiscovered(2) ? "✅" : "🔒") + " 彩蛋 2：晃一晃手机，看看雪会不会下大？\n"
                    + (isEggDiscovered(3) ? "✅" : "🔒") + " 彩蛋 3：那个让人不太敢乱点的按钮，长按一下好像不会炸？\n"
                    + (isEggDiscovered(4) ? "✅" : "🔒") + " 彩蛋 4：位置微调滑块里，藏着圣诞节的日期密码（Y 是月，X 是日）\n"
                    + (isEggDiscovered(5) ? "✅" : "🔒") + " 彩蛋 5：最上面那张淡紫状态横幅，按住往下拽一小段松手试试？\n\n"
                    + "所有彩蛋触发后都会先弹窗征求同意，绝不会偷偷覆盖原配置。");
        } else {
            StringBuilder sb = new StringBuilder();
            sb.append("圣诞节活动已结束，已为你保留当时解锁的本地圣诞功能（未解锁项目与最终彩蛋入口均已关闭）：\n\n");
            if (isEggDiscovered(1)) sb.append("✅ 圣诞红绿金自定义配色\n");
            if (isEggDiscovered(2)) sb.append("✅ 界面飘雪、卡片积雪与摇一摇暴风雪\n");
            if (isEggDiscovered(3)) sb.append("✅ 极简圣诞胶囊预设\n");
            if (isEggDiscovered(4)) sb.append("✅ 隐藏坐标 12·25 彩蛋\n");
            if (isEggDiscovered(5) || config.christmasSnowBadge) sb.append("✅ 顶部圣诞小彩灯 / 状态栏圣诞小红帽\n");
            riddleTv.setText(sb.toString().trim());
        }
        body.addView(riddleTv, matchWrap());

        boolean hasSwitch = false;
        if (isSnowFeatureAvailable()) {
            body.addView(createDivider());
            M3EViews.M3ESwitch snowSw = addSwitchRow(body, "界面飘雪与卡片积雪", "开启/关闭设置页飘雪与卡片顶部积雪装饰", checked -> {
                xmasSnowEnabled = checked;
                prefs.edit().putBoolean(KEY_XMAS_SNOW_ENABLED, xmasSnowEnabled).apply();
                if (snowfallOverlay != null) {
                    snowfallOverlay.setSnowEnabled(isSnowEffective());
                }
                for (SnowfallOverlayView.SnowCapDrawable cap : snowCapDrawables) {
                    cap.setSnowVisible(isSnowEffective());
                }
            });
            snowSw.setChecked(xmasSnowEnabled);
            hasSwitch = true;
        }

        if (isLightsFeatureAvailable()) {
            body.addView(createDivider());
            M3EViews.M3ESwitch lightsSw = addSwitchRow(body, "顶部暖黄小彩灯", "快捷开关页面最顶部的圣诞灯串", checked -> {
                xmasLightsOn = checked;
                prefs.edit().putBoolean(KEY_XMAS_LIGHTS_ON, xmasLightsOn).apply();
                if (christmasLightsView != null) {
                    christmasLightsView.setLightsOn(isLightsEffective(), true);
                }
            });
            lightsSw.setChecked(xmasLightsOn);
            hasSwitch = true;
        }

        if (isHatFeatureAvailable()) {
            body.addView(createDivider());
            M3EViews.M3ESwitch hatSw = addSwitchRow(body, "状态栏圣诞小红帽", "随时给状态栏胶囊右上角戴上或摘下小红帽", checked -> {
                config.christmasSnowBadge = checked;
                saveAndBroadcast();
            });
            hatSw.setChecked(config.christmasSnowBadge);
            hasSwitch = true;
        }

        ScrollView sv = new ScrollView(this);
        sv.addView(body);

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(active ? "🎄 圣诞特别版彩蛋指南" : "🎄 已保留的圣诞本地功能")
                .setView(sv)
                .setPositiveButton("关闭", null);
        if (active) {
            builder.setNegativeButton("查看剧透攻略", (d, w) -> showSpoilerConfirmStep1());
            if (found >= 5) {
                builder.setNeutralButton("前往最终彩蛋 🎄", (d, w) -> showFinalChristmasEggCountdownDialog());
            }
        }
        builder.show();
    }

    private void showSpoilerConfirmStep1() {
        if (!isChristmasEventActive()) return;
        new AlertDialog.Builder(this)
                .setTitle("真的要看剧透吗？（第 1/3 次确认）")
                .setMessage("自己摸索彩蛋更有意思哦，确定要直接看剧透攻略吗？")
                .setPositiveButton("我就要看", (d, w) -> showSpoilerConfirmStep2())
                .setNegativeButton("算了自己找", null)
                .show();
    }

    private void showSpoilerConfirmStep2() {
        if (!isChristmasEventActive()) return;
        new AlertDialog.Builder(this)
                .setTitle("再考虑一下？（第 2/3 次确认）")
                .setMessage("剧透之后就没有发现彩蛋的惊喜感了，真的不再试一试吗？")
                .setPositiveButton("真不试了，给我看", (d, w) -> showSpoilerConfirmStep3())
                .setNegativeButton("好吧再找找", null)
                .show();
    }

    private void showSpoilerConfirmStep3() {
        if (!isChristmasEventActive()) return;
        new AlertDialog.Builder(this)
                .setTitle("最后一次机会！（第 3/3 次确认）")
                .setMessage("点了下面这个按钮，5 个彩蛋的精确触发方式就会全部揭晓，确定继续？")
                .setPositiveButton("确定揭晓全部攻略", (d, w) -> showFullSpoilerDialog())
                .setNegativeButton("悬崖勒马", null)
                .show();
    }

    private void showFullSpoilerDialog() {
        if (!isChristmasEventActive()) return;
        String guide = "1. 连点页面顶部的「v8.1」小徽章 7 次 → 解锁圣诞红绿金自定义配色\n\n"
                + "2. 在设置页摇一摇手机 → 触发 5 秒暴风雪 + 解锁冬日波浪充电进度\n\n"
                + "3. 长按「重启 SystemUI」按钮（不会重启） → 解锁极简圣诞胶囊预设\n\n"
                + "4. 把垂直位置微调 (Y) 拉到 +12dp，再把水平位置微调 (X) 拉到 +25dp 松手（触发后自动还原原坐标） → 解锁圆环雪球样式推荐\n\n"
                + "5. 按住顶部「已连接系统界面」淡紫横幅往下拽一小段松手 → 阻尼回弹并点亮页面顶部暖黄呼吸闪烁圣诞小彩灯（再拽一次关灯），首次触发弹窗解锁状态栏圣诞小红帽\n\n"
                + "集齐以上全部 5 个彩蛋后，将自动倒计时 3 秒跳转浏览器开启圣诞最终彩蛋！";
        new AlertDialog.Builder(this)
                .setTitle("🎄 圣诞彩蛋全攻略（剧透）")
                .setMessage(guide)
                .setPositiveButton("知道了", null)
                .show();
    }
}
