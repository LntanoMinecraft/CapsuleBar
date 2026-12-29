package com.circular.evox;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * CapsuleBar 图形化设置界面（纯原生 Framework Views，M3 Expressive 3-Tab 悬浮胶囊导航架构）。
 */
public class SettingsActivity extends Activity {

    private static final int REQ_EXPORT_DIAG_LOG = 4108;
    private static final String STATE_SELECTED_TAB = "selected_tab";

    private static final int TAB_APPEARANCE = 0;
    private static final int TAB_CONTENT = 1;
    private static final int TAB_MORE = 2;

    private static final int GESTURE_TAP = 0;
    private static final int GESTURE_DOUBLE_TAP = 1;
    private static final int GESTURE_LONG_PRESS = 2;

    private static final int[] PRESET_COLORS = new int[]{
            Color.parseColor("#3898C8"), // 冰川青蓝
            Color.parseColor("#3B8CE2"), // 冷调蔚蓝
            Color.parseColor("#8474DC"), // 莫奈薰衣草紫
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
    private M3EViews.M3ETheme theme;

    private final List<String> liveTileSpecs = new ArrayList<>();
    private final List<String> liveTileLabels = new ArrayList<>();
    private boolean tilesLoaded = false;

    // 导航与框架引用
    private int currentTab = TAB_APPEARANCE;
    private final ScrollView[] tabScrolls = new ScrollView[3];
    private TopBarBlurView topBarBlur;
    private LinearLayout topHeader;
    private M3EViews.FloatingPillNavBar floatingNav;
    private int cachedStatusBarTop = 0;
    private int cachedNavBarBottom = 0;

    // 顶部状态区（正常态单行轻量，异常态高亮 Banner）
    private LinearLayout statusCompactRow;
    private TextView statusCompactText;
    private M3EViews.VectorIconView compactRefreshIcon;
    private LinearLayout statusAlertBanner;
    private TextView statusAlertText;
    private M3EViews.VectorIconView alertRefreshIcon;

    // Tab 1：外观
    private Button styleCapsuleBtn;
    private Button styleRingBtn;
    private LinearLayout ringShapeRow;
    private Button ringShapeOpenBtn;
    private Button ringShapeRoundBtn;
    private M3EViews.M3ESwitch adaptiveWidthSwitch;
    private M3EViews.M3ESwitch separatorDotSwitch;
    private M3EViews.M3ESwitch wavyChargeSwitch;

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
    private TextView lowBattValue;
    private M3EViews.M3ESlider lowBattSeekBar;

    // Tab 2：内容
    private TextView capsuleMaxItemsValue;
    private M3EViews.M3ESlider capsuleMaxItemsSeekBar;
    private TextView capsuleItemsValue;
    private TextView ringCenterItemValue;

    private Button cellModeIconBtn;
    private Button cellModeGenBtn;
    private M3EViews.M3ESwitch showWifiIconSwitch;
    private M3EViews.M3ESwitch showSignalDotsSwitch;
    private M3EViews.M3ESwitch singleDataSimSwitch;
    private M3EViews.M3ESwitch noSimBottomBatterySwitch;

    private M3EViews.M3ESwitch lockscreenSwitch;
    private M3EViews.M3ESwitch qsHeaderSwitch;
    private M3EViews.M3ESwitch shadeGlideSwitch;
    private M3EViews.M3ESwitch antiBurnInSwitch;

    // Tab 3：交互与更多
    private TextView tapActionValue;
    private LinearLayout tapTileContainer;
    private TextView tapTileValue;
    private TextView doubleTapActionValue;
    private LinearLayout doubleTapTileContainer;
    private TextView doubleTapTileValue;
    private TextView longActionValue;
    private LinearLayout longTileContainer;
    private TextView longTileValue;
    private M3EViews.M3ESwitch hapticSwitch;
    private M3EViews.M3ESwitch toastSwitch;

    private M3EViews.M3ESwitch dualCellSwitch;
    private M3EViews.M3ESwitch hideLauncherIconSwitch;
    private M3EViews.M3ESwitch christmasSnowBadgeSwitch;

    // 诊断日志异步通信
    private volatile boolean awaitingDiagLog = false;
    private String lastDiagLogText = "";
    private final Handler diagHandler = new Handler(Looper.getMainLooper());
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

    private final BroadcastReceiver tilesReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || !GestureConfig.ACTION_TILES_RESULT.equals(intent.getAction())) return;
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
            updateStatusArea();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        if (savedInstanceState != null) {
            currentTab = Math.max(0, Math.min(2, savedInstanceState.getInt(STATE_SELECTED_TAB, TAB_APPEARANCE)));
        }

        theme = M3EViews.M3ETheme.resolve(this);
        M3EViews.M3ETheme.applyEdgeToEdge(this, theme.isDark);

        prefs = getSharedPreferences(GestureConfig.PREFS_NAME, Context.MODE_PRIVATE);
        loadConfig();

        cachedStatusBarTop = getStatusBarHeightFallback();
        setContentView(buildContentView());
        refreshUi();
        switchToTab(currentTab, false);

        registerReceivers();
        requestLiveTiles();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED_TAB, currentTab);
    }

    @Override
    protected void onDestroy() {
        diagHandler.removeCallbacks(diagTimeoutTask);
        try {
            unregisterReceiver(tilesReceiver);
        } catch (Throwable ignored) {}
        try {
            unregisterReceiver(diagLogReceiver);
        } catch (Throwable ignored) {}
        super.onDestroy();
    }

    private int getStatusBarHeightFallback() {
        int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return resId > 0 ? getResources().getDimensionPixelSize(resId) : dp(28);
    }

    private String getVersionNameLabel() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (pi.versionName != null && !pi.versionName.isEmpty()) {
                return "v" + pi.versionName;
            }
        } catch (Throwable ignored) {}
        return "v8.1";
    }

    private long getVersionCodeValue() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
        } catch (Throwable ignored) {
            return 115L;
        }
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

    /** 重启 SystemUI（需 Root 权限，无权限时弹窗说明）。 */
    private void restartSystemUiWithRootCheck() {
        new Thread(() -> {
            boolean ok = false;
            try {
                Process p = Runtime.getRuntime().exec(new String[]{
                        "su", "-c", "pid=$(pidof com.android.systemui); if [ -n \"$pid\" ]; then kill $pid; else killall com.android.systemui; fi"
                });
                ok = (p.waitFor() == 0);
            } catch (Throwable ignored) {
                ok = false;
            }
            final boolean success = ok;
            runOnUiThread(() -> {
                if (success) {
                    Toast.makeText(this, "正在重启 SystemUI…", Toast.LENGTH_SHORT).show();
                } else {
                    AlertDialog dialog = new AlertDialog.Builder(this)
                            .setTitle("未获取 Root 权限")
                            .setMessage("重启 SystemUI 需要超级用户权限。请在 Root 管理器中授权 CapsuleBar，或手动重启系统界面。")
                            .setPositiveButton("知道了", null)
                            .create();
                    showStyledDialog(dialog);
                }
            });
        }).start();
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private void registerReceivers() {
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

    private void requestLiveTiles() {
        Intent req = new Intent(GestureConfig.ACTION_REQUEST_TILES);
        req.setPackage("com.android.systemui");
        try {
            sendBroadcast(req);
        } catch (Throwable ignored) {}
    }

    private void triggerRefreshWithSpin(M3EViews.VectorIconView icon, boolean showToast) {
        if (icon != null) {
            icon.animate().cancel();
            icon.setRotation(0f);
            icon.animate().rotation(360f).setDuration(420L)
                    .setInterpolator(M3EViews.springGentle()).start();
        }
        requestLiveTiles();
        if (showToast) {
            Toast.makeText(this, "正在刷新快捷磁贴…", Toast.LENGTH_SHORT).show();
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
        sb.append("提示: SystemUI 未在 1.5s 内响应诊断请求（请确认模块已勾选 SystemUI 并激活）。\n");
        sb.append("版本: ").append(getVersionNameLabel()).append(" (").append(getVersionCodeValue()).append(") · API 101\n");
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
        tv.setTextColor(theme.onSurface);
        tv.setTextIsSelectable(true);
        int p = dp(20);
        tv.setPadding(p, dp(12), p, dp(12));
        sv.addView(tv, matchWrap());

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("诊断日志")
                .setView(sv)
                .setPositiveButton("导出 .txt", (d, w) -> exportDiagLogToFile())
                .setNeutralButton("复制日志", (d, w) -> {
                    try {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("CapsuleBarDiagLog", lastDiagLogText));
                            Toast.makeText(this, "已复制诊断日志", Toast.LENGTH_SHORT).show();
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
                .create();
        showStyledDialog(dialog);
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
            Toast.makeText(this, "无法打开文件选择器", Toast.LENGTH_SHORT).show();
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
                    Toast.makeText(this, "诊断日志已导出", Toast.LENGTH_SHORT).show();
                }
            } catch (Throwable t) {
                Toast.makeText(this, "导出失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    // ==================== 主框架布局：共享透明模糊顶栏 + 3-Tab 容器 + 底部悬浮胶囊 ====================

    private View buildContentView() {
        FrameLayout rootContainer = new FrameLayout(this);
        rootContainer.setBackgroundColor(theme.surface);
        rootContainer.setClipChildren(false);

        // 1. 底层：3 个独立 ScrollView 组成的 Tab 内容区
        FrameLayout tabContainer = new FrameLayout(this);
        tabScrolls[TAB_APPEARANCE] = buildTabScroll(buildAppearanceTabContent());
        tabScrolls[TAB_CONTENT] = buildTabScroll(buildContentTabContent());
        tabScrolls[TAB_MORE] = buildTabScroll(buildMoreTabContent());
        for (int i = 0; i < tabScrolls.length; i++) {
            tabScrolls[i].setVisibility(i == currentTab ? View.VISIBLE : View.GONE);
            tabContainer.addView(tabScrolls[i], new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        rootContainer.addView(tabContainer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 2. 中层：物理顶端 y=0 起铺设的渐进式高斯模糊遮罩
        topBarBlur = new TopBarBlurView(this, tabScrolls[currentTab], cachedStatusBarTop + dp(68), theme.surface);
        rootContainer.addView(topBarBlur, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, cachedStatusBarTop + dp(82), Gravity.TOP));

        // 3. 顶层透明标题栏 + 轻量状态行 / 异常告警 Banner
        topHeader = buildTopHeader();
        rootContainer.addView(topHeader, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        // 动态同步顶栏真实高度至模糊层与 3 个滚动页顶部留白
        topHeader.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int h = bottom - top;
            if (h <= 0) return;
            int blurH = h + dp(14);
            ViewGroup.LayoutParams bLp = topBarBlur.getLayoutParams();
            if (bLp.height != blurH) {
                bLp.height = blurH;
                topBarBlur.setLayoutParams(bLp);
            }
            topBarBlur.updateHeaderHeight(h);
            int topPad = h + dp(6);
            int botPad = dp(104) + cachedNavBarBottom;
            for (ScrollView sv : tabScrolls) {
                if (sv != null && (sv.getPaddingTop() != topPad || sv.getPaddingBottom() != botPad)) {
                    sv.setPadding(0, topPad, 0, botPad);
                }
            }
        });

        // 4. 底部居中悬浮胶囊导航栏（CircleShape，无描边）
        floatingNav = new M3EViews.FloatingPillNavBar(
                this,
                theme,
                new String[]{"外观", "内容", "交互与更多"},
                new int[]{
                        M3EViews.VectorIconView.ICON_APPEARANCE,
                        M3EViews.VectorIconView.ICON_CONTENT,
                        M3EViews.VectorIconView.ICON_MORE
                }
        );
        floatingNav.setSelectedIndex(currentTab, false);
        floatingNav.setOnTabSelectedListener(index -> switchToTab(index, true));
        FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        navLp.bottomMargin = dp(12);
        rootContainer.addView(floatingNav, navLp);

        // 处理系统状态栏与底部手势条安全区 Insets
        rootContainer.setOnApplyWindowInsetsListener((v, insets) -> {
            int topInset = insets.getInsets(WindowInsets.Type.statusBars()).top;
            int bottomInset = insets.getInsets(WindowInsets.Type.navigationBars()).bottom;
            cachedStatusBarTop = topInset;
            cachedNavBarBottom = bottomInset;
            topHeader.setPadding(dp(20), topInset + dp(10), dp(20), dp(8));

            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) floatingNav.getLayoutParams();
            int targetMargin = bottomInset + dp(12);
            if (lp.bottomMargin != targetMargin) {
                lp.bottomMargin = targetMargin;
                floatingNav.setLayoutParams(lp);
            }

            int headerH = topHeader.getHeight();
            int topPad = (headerH > 0 ? headerH : (topInset + dp(72))) + dp(6);
            int botPad = dp(104) + bottomInset;
            for (ScrollView sv : tabScrolls) {
                if (sv != null) {
                    sv.setPadding(0, topPad, 0, botPad);
                }
            }
            return insets;
        });

        return rootContainer;
    }

    private LinearLayout buildTopHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), cachedStatusBarTop + dp(10), dp(20), dp(8));

        // 第 1 行：应用名 + 版本药丸（不与副标题重复）+ 重启 SystemUI 按钮
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout brandGroup = new LinearLayout(this);
        brandGroup.setOrientation(LinearLayout.HORIZONTAL);
        brandGroup.setGravity(Gravity.CENTER_VERTICAL);

        TextView titleTv = new TextView(this);
        titleTv.setText("CapsuleBar");
        titleTv.setTextColor(theme.onSurface);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
        titleTv.setLetterSpacing(-0.02f);
        M3EViews.M3ETheme.applyExpressiveTypeface(titleTv, 600, true, false);
        brandGroup.addView(titleTv);

        TextView verPill = new TextView(this);
        verPill.setText(getVersionNameLabel());
        verPill.setTextColor(theme.onSecondaryContainer);
        verPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        verPill.setPadding(dp(8), dp(2), dp(8), dp(2));
        verPill.setBackground(M3EViews.M3ETheme.createNoStrokeCardBg(theme.secondaryContainer, dp(999)));
        M3EViews.M3ETheme.applyExpressiveTypeface(verPill, 500, true, true);
        LinearLayout.LayoutParams verLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        verLp.leftMargin = dp(8);
        brandGroup.addView(verPill, verLp);

        titleRow.addView(brandGroup, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button restartBtn = createTonalButton("重启 SystemUI");
        restartBtn.setOnClickListener(v -> restartSystemUiWithRootCheck());
        titleRow.addView(restartBtn);
        header.addView(titleRow, matchWrap());

        // 第 2 行（正常已连接时）：极简轻量单行状态 + 图标级刷新按钮
        statusCompactRow = new LinearLayout(this);
        statusCompactRow.setOrientation(LinearLayout.HORIZONTAL);
        statusCompactRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams compactLp = matchWrap();
        compactLp.topMargin = dp(6);

        View greenDot = new View(this);
        greenDot.setBackground(ovalBg(Color.parseColor("#22C55E")));
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(7), dp(7));
        dotLp.rightMargin = dp(6);
        statusCompactRow.addView(greenDot, dotLp);

        statusCompactText = new TextView(this);
        statusCompactText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        statusCompactText.setTextColor(theme.onSurfaceVariant);
        M3EViews.M3ETheme.applyExpressiveTypeface(statusCompactText, 400, false, true);
        statusCompactRow.addView(statusCompactText);

        FrameLayout compactRefreshBtn = createIconButton(
                M3EViews.VectorIconView.ICON_REFRESH, theme.onSurfaceVariant, Color.TRANSPARENT, 28, 15, "刷新磁贴");
        compactRefreshIcon = (M3EViews.VectorIconView) compactRefreshBtn.getChildAt(0);
        compactRefreshBtn.setOnClickListener(v -> triggerRefreshWithSpin(compactRefreshIcon, true));
        LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams(dp(28), dp(28));
        crLp.leftMargin = dp(4);
        statusCompactRow.addView(compactRefreshBtn, crLp);
        header.addView(statusCompactRow, compactLp);

        // 异常态高亮 Banner（仅未激活 / 等待响应 / 磁贴为空时显示）
        statusAlertBanner = new LinearLayout(this);
        statusAlertBanner.setOrientation(LinearLayout.HORIZONTAL);
        statusAlertBanner.setGravity(Gravity.CENTER_VERTICAL);
        statusAlertBanner.setBackground(M3EViews.M3ETheme.createNoStrokeCardBg(theme.warnContainer, dp(18)));
        statusAlertBanner.setPadding(dp(14), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams alertLp = matchWrap();
        alertLp.topMargin = dp(10);

        statusAlertText = new TextView(this);
        statusAlertText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        statusAlertText.setTextColor(theme.onWarnContainer);
        M3EViews.M3ETheme.applyExpressiveTypeface(statusAlertText, 500, false, true);
        statusAlertBanner.addView(statusAlertText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout alertRefreshBtn = createIconButton(
                M3EViews.VectorIconView.ICON_REFRESH, theme.onWarnContainer, Color.TRANSPARENT, 32, 16, "重试刷新磁贴");
        alertRefreshIcon = (M3EViews.VectorIconView) alertRefreshBtn.getChildAt(0);
        alertRefreshBtn.setOnClickListener(v -> triggerRefreshWithSpin(alertRefreshIcon, true));
        LinearLayout.LayoutParams arLp = new LinearLayout.LayoutParams(dp(32), dp(32));
        arLp.leftMargin = dp(6);
        statusAlertBanner.addView(alertRefreshBtn, arLp);
        header.addView(statusAlertBanner, alertLp);

        return header;
    }

    private ScrollView buildTabScroll(LinearLayout inner) {
        ScrollView sv = new ScrollView(this);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.setPadding(0, cachedStatusBarTop + dp(78), 0, dp(104) + cachedNavBarBottom);
        sv.addView(inner, matchWrap());
        return sv;
    }

    private LinearLayout createTabRoot() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(4), dp(20), dp(8));
        return root;
    }

    private void switchToTab(int index, boolean animate) {
        if (index < 0 || index >= tabScrolls.length) return;
        this.currentTab = index;
        for (int i = 0; i < tabScrolls.length; i++) {
            ScrollView sv = tabScrolls[i];
            if (sv == null) continue;
            if (i == index) {
                sv.setVisibility(View.VISIBLE);
                sv.animate().cancel();
                if (animate) {
                    sv.setAlpha(0f);
                    sv.setTranslationY(dp(8));
                    sv.animate().alpha(1f).translationY(0f)
                            .setDuration(240L)
                            .setInterpolator(M3EViews.springGentle())
                            .start();
                } else {
                    sv.setAlpha(1f);
                    sv.setTranslationY(0f);
                }
            } else {
                sv.animate().cancel();
                sv.setVisibility(View.GONE);
            }
        }
        if (topBarBlur != null) {
            topBarBlur.setTargetScroll(tabScrolls[index]);
        }
    }

    // ==================== Tab 1：外观 ====================

    private LinearLayout buildAppearanceTabContent() {
        LinearLayout root = createTabRoot();

        // 分组 1：形态与动效
        root.addView(createSectionHeader("形态与动效"), sectionLp(false));
        LinearLayout shapeCard = createCard();

        TextView styleLabel = createRowTitle("图标显示样式");
        shapeCard.addView(styleLabel);

        LinearLayout styleBtnRow = new LinearLayout(this);
        styleBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams sbrLp = matchWrap();
        sbrLp.topMargin = dp(8);
        styleCapsuleBtn = createSegButton("经典胶囊");
        styleCapsuleBtn.setOnClickListener(v -> {
            config.style = GestureConfig.STYLE_CAPSULE;
            saveAndBroadcast();
        });
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        scLp.rightMargin = dp(4);
        styleBtnRow.addView(styleCapsuleBtn, scLp);

        styleRingBtn = createSegButton("圆环样式");
        styleRingBtn.setOnClickListener(v -> {
            config.style = GestureConfig.STYLE_RING;
            saveAndBroadcast();
        });
        styleBtnRow.addView(styleRingBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        shapeCard.addView(styleBtnRow, sbrLp);

        ringShapeRow = new LinearLayout(this);
        ringShapeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rsrLp = matchWrap();
        rsrLp.topMargin = dp(6);
        ringShapeOpenBtn = createSegButton("开放圆环");
        ringShapeOpenBtn.setOnClickListener(v -> {
            config.ringShapeMode = GestureConfig.RING_SHAPE_OPEN;
            saveAndBroadcast();
        });
        LinearLayout.LayoutParams rsoLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rsoLp.rightMargin = dp(4);
        ringShapeRow.addView(ringShapeOpenBtn, rsoLp);

        ringShapeRoundBtn = createSegButton("完整正圆");
        ringShapeRoundBtn.setOnClickListener(v -> {
            config.ringShapeMode = GestureConfig.RING_SHAPE_ROUND;
            saveAndBroadcast();
        });
        ringShapeRow.addView(ringShapeRoundBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        shapeCard.addView(ringShapeRow, rsrLp);

        shapeCard.addView(createDivider());
        adaptiveWidthSwitch = addSwitchRow(shapeCard, "胶囊长度自适应", "随启用项目数量动态伸缩宽度", checked -> {
            config.adaptiveWidth = checked;
            saveAndBroadcast();
        });
        shapeCard.addView(createDivider());
        separatorDotSwitch = addSwitchRow(shapeCard, "项目间分隔点", "相邻内容间显示圆点分隔", checked -> {
            config.capsuleSeparatorDot = checked;
            saveAndBroadcast();
        });
        shapeCard.addView(createDivider());
        wavyChargeSwitch = addSwitchRow(shapeCard, "充电波浪进度条", "充电进度段显示动态波浪轨迹", checked -> {
            config.chargingWavyProgress = checked;
            saveAndBroadcast();
        });
        root.addView(shapeCard, cardLp());

        // 分组 2：尺寸与位置
        root.addView(createSectionHeader("尺寸与位置"), sectionLp(true));
        LinearLayout sizeCard = createCard();

        SliderHandle scaleH = addSliderRow(sizeCard, "胶囊整体缩放", 90, null, p -> {
            config.scalePercent = 60 + p;
            scaleValue.setText(config.scalePercent + "%");
        }, this::saveAndBroadcast);
        scaleValue = scaleH.valueView;
        scaleSeekBar = scaleH.slider;

        sizeCard.addView(createDivider());
        SliderHandle contentScaleH = addSliderRow(sizeCard, "内部图标与文字缩放", 60, null, p -> {
            config.contentScalePercent = 70 + p;
            contentScaleValue.setText(config.contentScalePercent + "%");
        }, this::saveAndBroadcast);
        contentScaleValue = contentScaleH.valueView;
        contentScaleSeekBar = contentScaleH.slider;

        sizeCard.addView(createDivider());
        SliderHandle weightH = addSliderRow(sizeCard, "文字与图标粗细", 5, null, p -> {
            config.fontWeight = 400 + p * 100;
            fontWeightValue.setText(formatFontWeight(config.fontWeight));
        }, this::saveAndBroadcast);
        fontWeightValue = weightH.valueView;
        fontWeightSeekBar = weightH.slider;

        sizeCard.addView(createDivider());
        SliderHandle offXH = addSliderRow(sizeCard, "水平微调 (X)", 72, null, p -> {
            config.offsetXdp = p - 36;
            offsetXValue.setText(formatDpOffset(config.offsetXdp));
        }, this::saveAndBroadcast);
        offsetXValue = offXH.valueView;
        offsetXSeekBar = offXH.slider;

        sizeCard.addView(createDivider());
        SliderHandle offYH = addSliderRow(sizeCard, "垂直微调 (Y)", 24, null, p -> {
            config.offsetYdp = p - 12;
            offsetYValue.setText(formatDpOffset(config.offsetYdp));
        }, this::saveAndBroadcast);
        offsetYValue = offYH.valueView;
        offsetYSeekBar = offYH.slider;

        sizeCard.addView(createDivider());
        SliderHandle gapH = addSliderRow(sizeCard, "电量与网络图标间距", 16, null, p -> {
            config.innerGapDp = p - 8;
            innerGapValue.setText(formatDpOffset(config.innerGapDp));
        }, this::saveAndBroadcast);
        innerGapValue = gapH.valueView;
        innerGapSeekBar = gapH.slider;

        root.addView(sizeCard, cardLp());

        // 分组 3：色彩与告警
        root.addView(createSectionHeader("色彩与告警"), sectionLp(true));
        LinearLayout colorCard = createCard();

        colorModeValue = addChevronRow(colorCard, "强调色模式", this::showColorModePicker);

        customColorBox = new LinearLayout(this);
        customColorBox.setOrientation(LinearLayout.VERTICAL);
        customColorBox.addView(createDivider());
        chargeSwatch = addColorRow(customColorBox, "充电进度条", () -> showColorPicker("充电进度条颜色", config.customChargeColor, c -> {
            config.customChargeColor = c;
            saveAndBroadcast();
        }));
        customColorBox.addView(createDivider());
        fastChargeSwatch = addColorRow(customColorBox, "快充进度条 (>10W)", () -> showColorPicker("快充进度条颜色", config.customFastChargeColor, c -> {
            config.customFastChargeColor = c;
            saveAndBroadcast();
        }));
        customColorBox.addView(createDivider());
        lowBattSwatch = addColorRow(customColorBox, "低电量警告条", () -> showColorPicker("低电量警告条颜色", config.customLowBattColor, c -> {
            config.customLowBattColor = c;
            saveAndBroadcast();
        }));
        customColorBox.addView(createDivider());
        powerSaveSwatch = addColorRow(customColorBox, "省电模式进度条", () -> showColorPicker("省电模式颜色", config.customPowerSaveColor, c -> {
            config.customPowerSaveColor = c;
            saveAndBroadcast();
        }));
        customColorBox.addView(createDivider());
        vpnSwatch = addColorRow(customColorBox, "隧道网络指示", () -> showColorPicker("隧道网络颜色", config.customVpnColor, c -> {
            config.customVpnColor = c;
            saveAndBroadcast();
        }));
        colorCard.addView(customColorBox, matchWrap());

        colorCard.addView(createDivider());
        capsuleFillSwitch = addSwitchRow(colorCard, "胶囊内背景填充", "自定义内部底色与不透明度", checked -> {
            config.capsuleFillEnabled = checked;
            saveAndBroadcast();
        });

        capsuleFillColorBox = new LinearLayout(this);
        capsuleFillColorBox.setOrientation(LinearLayout.VERTICAL);
        capsuleFillColorBox.addView(createDivider());
        SliderHandle alphaH = addSliderRow(capsuleFillColorBox, "填充不透明度", 100, null, p -> {
            config.capsuleFillAlpha = p;
            fillAlphaValue.setText(p + "%");
        }, this::saveAndBroadcast);
        fillAlphaValue = alphaH.valueView;
        fillAlphaSeekBar = alphaH.slider;
        capsuleFillColorBox.addView(createDivider());
        capsuleFillSwatch = addColorRow(capsuleFillColorBox, "胶囊填充颜色", () -> showFillColorPicker("胶囊填充颜色", config.capsuleFillColor, c -> {
            config.capsuleFillColor = c;
            saveAndBroadcast();
        }));
        colorCard.addView(capsuleFillColorBox, matchWrap());

        colorCard.addView(createDivider());
        SliderHandle lowBattH = addSliderRow(colorCard, "低电量红条阈值", 50, "点按右侧数值精确输入（0% 关闭）", p -> {
            config.lowBattThreshold = p;
            lowBattValue.setText(formatThreshold(p));
        }, this::saveAndBroadcast);
        lowBattValue = lowBattH.valueView;
        lowBattSeekBar = lowBattH.slider;
        lowBattValue.setOnClickListener(v -> showManualThresholdDialog());
        M3EViews.attachSpringPress(lowBattValue, 0.92f);

        root.addView(colorCard, cardLp());
        return root;
    }

    // ==================== Tab 2：内容 ====================

    private LinearLayout buildContentTabContent() {
        LinearLayout root = createTabRoot();

        // 分组 1：胶囊数据项
        root.addView(createSectionHeader("胶囊数据项"), sectionLp(false));
        LinearLayout dataCard = createCard();

        SliderHandle maxH = addSliderRow(dataCard, "胶囊最大显示上限", 6, null, p -> {
            config.capsuleMaxItems = GestureConfig.MIN_CAPSULE_ITEMS + p;
            capsuleMaxItemsValue.setText(config.capsuleMaxItems + " 项");
        }, () -> {
            config.capsuleItems = GestureConfig.joinCapsuleItems(
                    GestureConfig.parseCapsuleItems(config.capsuleItems, config.capsuleMaxItems));
            saveAndBroadcast();
        });
        capsuleMaxItemsValue = maxH.valueView;
        capsuleMaxItemsSeekBar = maxH.slider;

        dataCard.addView(createDivider());
        capsuleItemsValue = addChevronRow(dataCard, "胶囊模式显示内容", this::showCapsuleItemsPicker);

        dataCard.addView(createDivider());
        addChevronRowWithSub(dataCard, "调整胶囊内显示顺序", "自定义从左到右排列", this::showCapsuleOrderDialog);

        dataCard.addView(createDivider());
        ringCenterItemValue = addChevronRow(dataCard, "圆环模式中心内容", this::showRingCenterItemPicker);

        root.addView(dataCard, cardLp());

        // 分组 2：网络与信号
        root.addView(createSectionHeader("网络与信号"), sectionLp(true));
        LinearLayout netCard = createCard();

        TextView cellLabel = createRowTitle("移动数据显示样式");
        netCard.addView(cellLabel);

        LinearLayout cellBtnRow = new LinearLayout(this);
        cellBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams cbrLp = matchWrap();
        cbrLp.topMargin = dp(8);
        cellModeIconBtn = createSegButton("流量图标");
        cellModeIconBtn.setOnClickListener(v -> {
            config.cellDisplayMode = GestureConfig.CELL_DISPLAY_ICON;
            saveAndBroadcast();
        });
        LinearLayout.LayoutParams cmLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cmLp.rightMargin = dp(4);
        cellBtnRow.addView(cellModeIconBtn, cmLp);

        cellModeGenBtn = createSegButton("4G / 5G");
        cellModeGenBtn.setOnClickListener(v -> {
            config.cellDisplayMode = GestureConfig.CELL_DISPLAY_GEN;
            saveAndBroadcast();
        });
        cellBtnRow.addView(cellModeGenBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        netCard.addView(cellBtnRow, cbrLp);

        netCard.addView(createDivider());
        showWifiIconSwitch = addSwitchRow(netCard, "显示 Wi-Fi 图标", "关闭后胶囊宽度自动收窄", checked -> {
            config.showWifiIcon = checked;
            saveAndBroadcast();
        });
        netCard.addView(createDivider());
        showSignalDotsSwitch = addSwitchRow(netCard, "显示信号点阵", "关闭后保留完整电量进度环", checked -> {
            config.showSignalDots = checked;
            saveAndBroadcast();
        });
        netCard.addView(createDivider());
        singleDataSimSwitch = addSwitchRow(netCard, "仅显示上网卡信号", "双卡时仅显示当前上网卡单排", checked -> {
            config.singleDataSim = checked;
            saveAndBroadcast();
        });
        netCard.addView(createDivider());
        noSimBottomBatterySwitch = addSwitchRow(netCard, "无卡底部显示电量%", "无 SIM 卡时在底部空位显示", checked -> {
            config.noSimBottomBattery = checked;
            saveAndBroadcast();
        });
        root.addView(netCard, cardLp());

        // 分组 3：覆盖与防烧屏
        root.addView(createSectionHeader("覆盖与防烧屏"), sectionLp(true));
        LinearLayout scopeCard = createCard();

        lockscreenSwitch = addSwitchRow(scopeCard, "覆盖锁屏状态栏", "隐藏锁屏原生电池与信号图标", checked -> {
            config.showOnLockscreen = checked;
            saveAndBroadcast();
        });
        scopeCard.addView(createDivider());
        qsHeaderSwitch = addSwitchRow(scopeCard, "覆盖下拉状态栏", "在通知与快捷设置顶栏显示胶囊", checked -> {
            config.showOnQsHeader = checked;
            saveAndBroadcast();
        });
        scopeCard.addView(createDivider());
        shadeGlideSwitch = addSwitchRow(scopeCard, "下拉连贯过渡动画", "随手势在桌面与顶栏间滑行", checked -> {
            config.shadeGlideAnim = checked;
            saveAndBroadcast();
        });
        scopeCard.addView(createDivider());
        antiBurnInSwitch = addSwitchRow(scopeCard, "防烧屏（轨道微移）", "定期微移绘制坐标降低 OLED 损耗", checked -> {
            config.antiBurnIn = checked;
            saveAndBroadcast();
        });
        root.addView(scopeCard, cardLp());

        return root;
    }

    // ==================== Tab 3：交互与更多 ====================

    private LinearLayout buildMoreTabContent() {
        LinearLayout root = createTabRoot();

        // 分组 1：触摸手势与反馈
        root.addView(createSectionHeader("触摸手势与反馈"), sectionLp(false));
        LinearLayout gestureCard = createCard();

        tapActionValue = addChevronRow(gestureCard, "单击胶囊", () -> showActionPicker(GESTURE_TAP));
        tapTileContainer = addTileSelectorBlock(gestureCard, GESTURE_TAP);
        tapTileValue = (TextView) tapTileContainer.getTag();

        gestureCard.addView(createDivider());
        doubleTapActionValue = addChevronRow(gestureCard, "双击胶囊", () -> showActionPicker(GESTURE_DOUBLE_TAP));
        doubleTapTileContainer = addTileSelectorBlock(gestureCard, GESTURE_DOUBLE_TAP);
        doubleTapTileValue = (TextView) doubleTapTileContainer.getTag();

        gestureCard.addView(createDivider());
        longActionValue = addChevronRow(gestureCard, "长按胶囊", () -> showActionPicker(GESTURE_LONG_PRESS));
        longTileContainer = addTileSelectorBlock(gestureCard, GESTURE_LONG_PRESS);
        longTileValue = (TextView) longTileContainer.getTag();

        gestureCard.addView(createDivider());
        hapticSwitch = addSwitchRow(gestureCard, "触感反馈", "触发手势时轻震动提示", checked -> {
            config.hapticEnabled = checked;
            saveAndBroadcast();
        });
        gestureCard.addView(createDivider());
        toastSwitch = addSwitchRow(gestureCard, "操作提示 Toast", "执行动作后弹出简短提示", checked -> {
            config.toastEnabled = checked;
            saveAndBroadcast();
        });
        root.addView(gestureCard, cardLp());

        // 分组 2：硬件与偏好
        root.addView(createSectionHeader("硬件与偏好"), sectionLp(true));
        LinearLayout prefCard = createCard();

        dualCellSwitch = addSwitchRow(prefCard, "双电芯功率翻倍（×2）", "双电芯读数减半时开启校正", checked -> {
            config.dualCellBattery = checked;
            saveAndBroadcast();
        });
        prefCard.addView(createDivider());
        hideLauncherIconSwitch = addSwitchRow(prefCard, "隐藏桌面图标", "仍可从 LSPosed 模块列表进入", checked -> setLauncherIconHidden(checked, true));
        prefCard.addView(createDivider());
        christmasSnowBadgeSwitch = addSwitchRow(prefCard, "状态栏圣诞小红帽", "在胶囊右上角装饰迷你小红帽", checked -> {
            config.christmasSnowBadge = checked;
            saveAndBroadcast();
        });
        root.addView(prefCard, cardLp());

        // 分组 3：维护与关于
        root.addView(createSectionHeader("维护与关于"), sectionLp(true));
        LinearLayout maintCard = createCard();

        addChevronRowWithSub(maintCard, "刷新磁贴", "重新向系统界面获取磁贴列表", () -> {
            requestLiveTiles();
            Toast.makeText(this, "正在刷新快捷磁贴…", Toast.LENGTH_SHORT).show();
        });
        maintCard.addView(createDivider());
        addChevronRowWithSub(maintCard, "诊断日志与导出", "查看运行快照，支持复制或导出", this::requestAndShowDiagLog);
        maintCard.addView(createDivider());
        addChevronRowWithSub(maintCard, "视觉行为说明", "点阵规则、网络图标与着色说明", this::showVisualRulesDialog);
        maintCard.addView(createDivider());
        addChevronRowWithSub(maintCard, "恢复默认设置", "重置样式、缩放、颜色与手势", this::showResetConfirmDialog);
        maintCard.addView(createDivider());
        addAboutEntryRow(maintCard, "关于 CapsuleBar", getVersionNameLabel(),
                () -> startActivity(new Intent(this, AboutActivity.class)));

        root.addView(maintCard, cardLp());
        return root;
    }

    // ==================== 通用组件构造（全局无描边 24dp 圆角卡片） ====================

    private LinearLayout createCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(M3EViews.M3ETheme.createNoStrokeCardBg(theme.surfaceContainer, dp(24)));
        int p = dp(16);
        card.setPadding(p, dp(12), p, dp(12));
        return card;
    }

    private TextView createSectionHeader(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(theme.primary);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        M3EViews.M3ETheme.applyExpressiveTypeface(tv, 500, true, false);
        return tv;
    }

    private TextView createRowTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(theme.onSurface);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        M3EViews.M3ETheme.applyExpressiveTypeface(tv, 500, false, false);
        return tv;
    }

    private Button createTonalButton(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        M3EViews.M3ETheme.applyExpressiveTypeface(btn, 500, true, false);
        M3EViews.styleTonalPillButton(btn, theme.secondaryContainer, theme.onSecondaryContainer, dp(999));
        btn.setPadding(dp(14), dp(7), dp(14), dp(7));
        btn.setMinHeight(dp(36));
        btn.setMinimumHeight(dp(36));
        return btn;
    }

    private Button createSegButton(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        M3EViews.M3ETheme.applyExpressiveTypeface(btn, 500, false, false);
        btn.setPadding(dp(12), dp(9), dp(12), dp(9));
        btn.setMinHeight(dp(40));
        btn.setMinimumHeight(dp(40));
        M3EViews.attachSpringPress(btn, 0.96f);
        return btn;
    }

    private FrameLayout createIconButton(int iconType, int iconColor, int bgColor, int sizeDp, int iconDp, String desc) {
        FrameLayout box = new FrameLayout(this);
        box.setClickable(true);
        box.setFocusable(true);
        box.setContentDescription(desc);
        if (bgColor != Color.TRANSPARENT) {
            box.setBackground(M3EViews.M3ETheme.createNoStrokeCardBg(bgColor, dp(999)));
        }
        M3EViews.VectorIconView icon = new M3EViews.VectorIconView(this, iconType, iconColor);
        box.addView(icon, new FrameLayout.LayoutParams(dp(iconDp), dp(iconDp), Gravity.CENTER));
        M3EViews.attachSpringPress(box, 0.88f);
        return box;
    }

    private View createDivider() {
        View v = new View(this);
        v.setBackgroundColor(theme.divider);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        lp.topMargin = dp(10);
        lp.bottomMargin = dp(10);
        v.setLayoutParams(lp);
        return v;
    }

    private interface IntConsumer { void accept(int val); }
    private interface OnSwitchChange { void onChanged(boolean checked); }

    private static final class SliderHandle {
        final TextView valueView;
        final M3EViews.M3ESlider slider;
        SliderHandle(TextView valueView, M3EViews.M3ESlider slider) {
            this.valueView = valueView;
            this.slider = slider;
        }
    }

    private SliderHandle addSliderRow(LinearLayout parent, String title, int max, String subHint,
                                      IntConsumer onProgress, Runnable onStop) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = createRowTitle(title);
        row.addView(tvTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvVal = new TextView(this);
        tvVal.setTextColor(theme.primary);
        tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        M3EViews.M3ETheme.applyExpressiveTypeface(tvVal, 500, true, true);
        row.addView(tvVal);
        parent.addView(row, matchWrap());

        if (!TextUtils.isEmpty(subHint)) {
            TextView tvSub = new TextView(this);
            tvSub.setText(subHint);
            tvSub.setTextColor(theme.onSurfaceVariant);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            tvSub.setSingleLine(true);
            tvSub.setEllipsize(TextUtils.TruncateAt.END);
            M3EViews.M3ETheme.applyExpressiveTypeface(tvSub, 400, false, false);
            LinearLayout.LayoutParams subLp = matchWrap();
            subLp.topMargin = dp(2);
            parent.addView(tvSub, subLp);
        }

        M3EViews.M3ESlider sb = new M3EViews.M3ESlider(this, theme.primary, theme.secondaryContainer);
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
        return new SliderHandle(tvVal, sb);
    }

    private M3EViews.M3ESwitch addSwitchRow(LinearLayout parent, String title, String desc, OnSwitchChange listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(2), 0, dp(2));

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        textCol.addView(createRowTitle(title));

        if (!TextUtils.isEmpty(desc)) {
            TextView tvDesc = new TextView(this);
            tvDesc.setText(desc);
            tvDesc.setTextColor(theme.onSurfaceVariant);
            tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            tvDesc.setSingleLine(true);
            tvDesc.setEllipsize(TextUtils.TruncateAt.END);
            M3EViews.M3ETheme.applyExpressiveTypeface(tvDesc, 400, false, false);
            LinearLayout.LayoutParams dLp = matchWrap();
            dLp.topMargin = dp(2);
            textCol.addView(tvDesc, dLp);
        }

        LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tcLp.rightMargin = dp(12);
        row.addView(textCol, tcLp);

        M3EViews.M3ESwitch sw = new M3EViews.M3ESwitch(
                this, theme.primary, theme.onPrimary, theme.surfaceContainerHigh, theme.outline);
        sw.setOnCheckedChangeListener((view, isChecked) -> listener.onChanged(isChecked));
        row.addView(sw);

        row.setOnClickListener(v -> sw.toggleAnimated());
        M3EViews.attachSpringPress(row, 0.985f);
        parent.addView(row, matchWrap());
        return sw;
    }

    private TextView addChevronRow(LinearLayout parent, String title, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(4), 0, dp(4));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> onClick.run());
        M3EViews.attachSpringPress(row, 0.985f);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.addView(createRowTitle(title));

        TextView tvValue = new TextView(this);
        tvValue.setTextColor(theme.primary);
        tvValue.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tvValue.setSingleLine(true);
        tvValue.setEllipsize(TextUtils.TruncateAt.END);
        M3EViews.M3ETheme.applyExpressiveTypeface(tvValue, 400, false, true);
        LinearLayout.LayoutParams valLp = matchWrap();
        valLp.topMargin = dp(2);
        textCol.addView(tvValue, valLp);

        LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tcLp.rightMargin = dp(10);
        row.addView(textCol, tcLp);

        M3EViews.VectorIconView chevron = new M3EViews.VectorIconView(
                this, M3EViews.VectorIconView.ICON_CHEVRON, theme.onSurfaceVariant);
        row.addView(chevron, new LinearLayout.LayoutParams(dp(16), dp(16)));

        parent.addView(row, matchWrap());
        return tvValue;
    }

    private void addChevronRowWithSub(LinearLayout parent, String title, String subtitle, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(4), 0, dp(4));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> onClick.run());
        M3EViews.attachSpringPress(row, 0.985f);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.addView(createRowTitle(title));

        if (!TextUtils.isEmpty(subtitle)) {
            TextView tvSub = new TextView(this);
            tvSub.setText(subtitle);
            tvSub.setTextColor(theme.onSurfaceVariant);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            tvSub.setSingleLine(true);
            tvSub.setEllipsize(TextUtils.TruncateAt.END);
            M3EViews.M3ETheme.applyExpressiveTypeface(tvSub, 400, false, false);
            LinearLayout.LayoutParams subLp = matchWrap();
            subLp.topMargin = dp(2);
            textCol.addView(tvSub, subLp);
        }

        LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tcLp.rightMargin = dp(10);
        row.addView(textCol, tcLp);

        M3EViews.VectorIconView chevron = new M3EViews.VectorIconView(
                this, M3EViews.VectorIconView.ICON_CHEVRON, theme.onSurfaceVariant);
        row.addView(chevron, new LinearLayout.LayoutParams(dp(16), dp(16)));

        parent.addView(row, matchWrap());
    }

    private void addAboutEntryRow(LinearLayout parent, String title, String versionTag, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> onClick.run());
        M3EViews.attachSpringPress(row, 0.985f);

        TextView tvTitle = createRowTitle(title);
        row.addView(tvTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvVer = new TextView(this);
        tvVer.setText(versionTag);
        tvVer.setTextColor(theme.onSurfaceVariant);
        tvVer.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        M3EViews.M3ETheme.applyExpressiveTypeface(tvVer, 500, true, true);
        LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vLp.rightMargin = dp(6);
        row.addView(tvVer, vLp);

        M3EViews.VectorIconView chevron = new M3EViews.VectorIconView(
                this, M3EViews.VectorIconView.ICON_CHEVRON, theme.onSurfaceVariant);
        row.addView(chevron, new LinearLayout.LayoutParams(dp(16), dp(16)));

        parent.addView(row, matchWrap());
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

        TextView tv = createRowTitle(label);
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
        // 仅在浅/白圆点需要区分底色时使用极淡轮廓，避免白色色点隐身
        int rgb = color & 0x00FFFFFF;
        if (rgb == 0xFFFFFF || Color.luminance(color) > 0.85f) {
            gd.setStroke(Math.max(1, dp(1)), (theme.onSurface & 0x00FFFFFF) | 0x28000000);
        }
        swatch.setBackground(gd);
    }

    private LinearLayout addTileSelectorBlock(LinearLayout parent, int gestureType) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams boxLp = matchWrap();
        boxLp.topMargin = dp(8);

        TextView tvTile = new TextView(this);
        tvTile.setTextColor(theme.onSurfaceVariant);
        tvTile.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        M3EViews.M3ETheme.applyExpressiveTypeface(tvTile, 400, false, false);
        LinearLayout.LayoutParams tvLp = matchWrap();
        tvLp.bottomMargin = dp(8);
        box.addView(tvTile, tvLp);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button pickBtn = createTonalButton("从快捷面板选择");
        pickBtn.setOnClickListener(v -> showLiveTilePicker(gestureType));
        LinearLayout.LayoutParams b1Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b1Lp.rightMargin = dp(8);
        btnRow.addView(pickBtn, b1Lp);

        Button manualBtn = createTonalButton("手动填 Spec");
        manualBtn.setOnClickListener(v -> showManualTileDialog(gestureType));
        btnRow.addView(manualBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        box.addView(btnRow, matchWrap());
        box.setTag(tvTile);
        parent.addView(box, boxLp);
        return box;
    }

    // ==================== 弹窗交互（28dp 无描边 M3E Dialog） ====================

    private void showStyledDialog(AlertDialog dialog) {
        dialog.show();
        M3EViews.M3ETheme.styleDialog(dialog, theme, getResources().getDisplayMetrics().density);
    }

    private void showVisualRulesDialog() {
        TextView tv = new TextView(this);
        tv.setText("• 样式与点阵：支持经典胶囊与圆环样式；5G 显示 5 颗点，4G 及其他显示 4 颗点；双卡双行（上 SIM1 下 SIM2）。\n\n"
                + "• 网络图标：Wi-Fi 在线显示 Wi-Fi 图标，移动数据时切换为双箭头或制式文字，均未连接时显示暗图标。\n\n"
                + "• 电量条与着色：支持跟随系统莫奈取色、Pixel 原生融合或自定义色板；内部文字随背景自动反色。\n\n"
                + "• 隧道网络：在线时着色对应通道与信号点，并隐藏状态栏原生钥匙图标。\n\n"
                + "• 部分开关修改后若未立即生效，可通过右上角重启 SystemUI 应用。");
        tv.setTextColor(theme.onSurfaceVariant);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        tv.setLineSpacing(dp(4), 1f);
        M3EViews.M3ETheme.applyExpressiveTypeface(tv, 400, false, false);
        tv.setPadding(dp(24), dp(14), dp(24), dp(8));

        ScrollView sv = new ScrollView(this);
        sv.addView(tv, matchWrap());

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("视觉行为说明")
                .setView(sv)
                .setPositiveButton("知道了", null)
                .create();
        showStyledDialog(dialog);
    }

    private void showResetConfirmDialog() {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("恢复默认设置")
                .setMessage("将重置样式、缩放、微调、颜色、数据项与手势为默认值。")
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
                    setLauncherIconHidden(false, false);
                    saveAndBroadcast();
                    Toast.makeText(this, "已恢复默认设置", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .create();
        showStyledDialog(dialog);
    }

    private void showColorModePicker() {
        String[] labels = new String[]{
                "跟随系统莫奈取色（纯莫奈跨色相）",
                "Pixel 原生融合（原生语义 + 莫奈快充）",
                "自定义颜色",
                "关闭强调色（纯单色）"
        };
        int cur = GestureConfig.COLOR_MODE_PIXEL_MONET.equals(config.colorMode) ? 1
                : (GestureConfig.COLOR_MODE_CUSTOM.equals(config.colorMode) ? 2
                : (GestureConfig.COLOR_MODE_OFF.equals(config.colorMode) ? 3 : 0));
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("强调色模式")
                .setSingleChoiceItems(labels, cur, (d, w) -> {
                    if (w == 1) config.colorMode = GestureConfig.COLOR_MODE_PIXEL_MONET;
                    else if (w == 2) config.colorMode = GestureConfig.COLOR_MODE_CUSTOM;
                    else if (w == 3) config.colorMode = GestureConfig.COLOR_MODE_OFF;
                    else config.colorMode = GestureConfig.COLOR_MODE_MONET;
                    saveAndBroadcast();
                    d.dismiss();
                })
                .setNegativeButton("取消", null)
                .create();
        showStyledDialog(dialog);
    }

    private void showColorPicker(String title, int currentColor, IntConsumer onPicked) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(20), dp(14), dp(20), dp(6));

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
                M3EViews.attachSpringPress(dot, 0.88f);
            }
            wrap.addView(row, rLp);
        }

        EditText hexInput = new EditText(this);
        M3EViews.M3ETheme.styleFilledInput(hexInput, theme, getResources().getDisplayMetrics().density);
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
                        if (raw.length() != 7 && raw.length() != 9) throw new IllegalArgumentException("hex length");
                        onPicked.accept(Color.parseColor(raw) | 0xFF000000);
                    } catch (Throwable t) {
                        Toast.makeText(this, "颜色格式无效，请输入 #RRGGBB", Toast.LENGTH_SHORT).show();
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
        showStyledDialog(dialog);
    }

    private void showFillColorPicker(String title, int currentColor, IntConsumer onPicked) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(20), dp(14), dp(20), dp(6));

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
                M3EViews.attachSpringPress(dot, 0.88f);
            }
            wrap.addView(row, rLp);
        }

        EditText hexInput = new EditText(this);
        M3EViews.M3ETheme.styleFilledInput(hexInput, theme, getResources().getDisplayMetrics().density);
        hexInput.setHint("#RRGGBB 或 #AARRGGBB");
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
                        if (raw.length() != 7 && raw.length() != 9) throw new IllegalArgumentException("hex length");
                        int parsed = Color.parseColor(raw);
                        if (raw.length() == 9) {
                            config.capsuleFillAlpha = GestureConfig.clampFillAlpha(Math.round(Color.alpha(parsed) * 100f / 255f));
                        }
                        onPicked.accept(parsed);
                    } catch (Throwable t) {
                        Toast.makeText(this, "格式无效，请输入 #RRGGBB 或 #AARRGGBB", Toast.LENGTH_SHORT).show();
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
        showStyledDialog(dialog);
    }

    private void showManualThresholdDialog() {
        EditText input = new EditText(this);
        M3EViews.M3ETheme.styleFilledInput(input, theme, getResources().getDisplayMetrics().density);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("0 ~ 50（0 表示关闭）");
        input.setText(String.valueOf(config.lowBattThreshold));
        input.setSingleLine(true);

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(20), dp(12), dp(20), dp(4));
        wrap.addView(input, matchWrap());

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("低电量红条阈值 (%)")
                .setView(wrap)
                .setPositiveButton("确定", (d, w) -> {
                    try {
                        int val = Integer.parseInt(input.getText().toString().trim());
                        config.lowBattThreshold = GestureConfig.clampThreshold(val);
                        saveAndBroadcast();
                    } catch (Throwable ignored) {}
                })
                .setNegativeButton("取消", null)
                .create();
        showStyledDialog(dialog);
    }

    private void showActionPicker(int gestureType) {
        String current = gestureType == GESTURE_TAP ? config.tapAction
                : (gestureType == GESTURE_DOUBLE_TAP ? config.doubleTapAction : config.longAction);
        int checked = GestureConfig.getActionIndex(current);
        String title = gestureType == GESTURE_TAP ? "单击胶囊动作"
                : (gestureType == GESTURE_DOUBLE_TAP ? "双击胶囊动作" : "长按胶囊动作");
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setSingleChoiceItems(GestureConfig.ACTION_LABELS, checked, (d, which) -> {
                    String selected = GestureConfig.ACTION_VALUES[which];
                    if (gestureType == GESTURE_TAP) config.tapAction = selected;
                    else if (gestureType == GESTURE_DOUBLE_TAP) config.doubleTapAction = selected;
                    else config.longAction = selected;
                    saveAndBroadcast();
                    d.dismiss();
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
                .create();
        showStyledDialog(dialog);
    }

    private void showLiveTilePicker(int gestureType) {
        if (liveTileSpecs.isEmpty()) {
            requestLiveTiles();
            AlertDialog dialog = new AlertDialog.Builder(this)
                    .setTitle("暂未拉取到快捷磁贴")
                    .setMessage("请确认模块已在 LSPosed 勾选「系统界面」并下拉一次控制中心，或先手动填写 Spec。")
                    .setPositiveButton("手动输入", (d, w) -> showManualTileDialog(gestureType))
                    .setNeutralButton("重试拉取", (d, w) -> requestLiveTiles())
                    .setNegativeButton("取消", null)
                    .create();
            showStyledDialog(dialog);
            return;
        }

        String[] items = new String[liveTileSpecs.size() + 1];
        for (int i = 0; i < liveTileSpecs.size(); i++) {
            items[i] = liveTileLabels.get(i) + "\n(" + liveTileSpecs.get(i) + ")";
        }
        items[liveTileSpecs.size()] = "手动输入磁贴 Spec…";

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("选择快捷磁贴（" + liveTileSpecs.size() + "）")
                .setItems(items, (d, which) -> {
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
                    Toast.makeText(this, "已绑定：" + label, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .create();
        showStyledDialog(dialog);
    }

    private void showManualTileDialog(int gestureType) {
        EditText input = new EditText(this);
        M3EViews.M3ETheme.styleFilledInput(input, theme, getResources().getDisplayMetrics().density);
        input.setHint("如 wifi、flashlight 或 custom(包名/.服务名)");
        input.setText(gestureType == GESTURE_TAP ? config.tapTileSpec
                : (gestureType == GESTURE_DOUBLE_TAP ? config.doubleTapTileSpec : config.longTileSpec));
        input.setSingleLine(true);

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(20), dp(12), dp(20), dp(4));
        wrap.addView(input, matchWrap());

        TextView tip = new TextView(this);
        tip.setText("支持系统磁贴 spec、第三方 custom(包名/.TileService)、类名或显示名称。");
        tip.setTextColor(theme.onSurfaceVariant);
        tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        M3EViews.M3ETheme.applyExpressiveTypeface(tip, 400, false, false);
        LinearLayout.LayoutParams tLp = matchWrap();
        tLp.topMargin = dp(8);
        wrap.addView(tip, tLp);

        AlertDialog dialog = new AlertDialog.Builder(this)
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
                .create();
        showStyledDialog(dialog);
    }

    private void showCapsuleOrderDialog() {
        final List<String> order = new ArrayList<>(GestureConfig.parseCapsuleItems(config.capsuleItems, config.capsuleMaxItems));
        final LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(20), dp(12), dp(20), dp(6));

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
                tv.setTextColor(theme.onSurface);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
                M3EViews.M3ETheme.applyExpressiveTypeface(tv, 400, false, true);
                row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                Button up = createTonalButton("↑");
                up.setPadding(0, 0, 0, 0);
                up.setEnabled(idx > 0);
                up.setAlpha(idx > 0 ? 1f : 0.35f);
                up.setOnClickListener(v -> {
                    if (idx > 0) {
                        Collections.swap(order, idx, idx - 1);
                        rebuild[0].run();
                    }
                });
                LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(dp(42), dp(36));
                uLp.rightMargin = dp(6);
                row.addView(up, uLp);

                Button dn = createTonalButton("↓");
                dn.setPadding(0, 0, 0, 0);
                dn.setEnabled(idx < order.size() - 1);
                dn.setAlpha(idx < order.size() - 1 ? 1f : 0.35f);
                dn.setOnClickListener(v -> {
                    if (idx < order.size() - 1) {
                        Collections.swap(order, idx, idx + 1);
                        rebuild[0].run();
                    }
                });
                row.addView(dn, new LinearLayout.LayoutParams(dp(42), dp(36)));

                container.addView(row, matchWrap());
            }
        };
        rebuild[0].run();

        ScrollView sv = new ScrollView(this);
        sv.addView(container);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("调整胶囊内显示顺序")
                .setView(sv)
                .setPositiveButton("保存", (d, w) -> {
                    config.capsuleItems = GestureConfig.joinCapsuleItems(order);
                    saveAndBroadcast();
                })
                .setNegativeButton("取消", null)
                .create();
        showStyledDialog(dialog);
    }

    private void showCapsuleItemsPicker() {
        final int maxLimit = GestureConfig.clampMaxItems(config.capsuleMaxItems);
        final List<String> current = GestureConfig.parseCapsuleItems(config.capsuleItems, maxLimit);
        final boolean[] checked = new boolean[GestureConfig.SLOT_VALUES.length];
        for (int i = 0; i < GestureConfig.SLOT_VALUES.length; i++) {
            checked[i] = current.contains(GestureConfig.SLOT_VALUES[i]);
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("选择显示内容（2 ~ " + maxLimit + " 项）")
                .setMultiChoiceItems(GestureConfig.SLOT_LABELS, checked, (d, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("保存", (d, which) -> {
                    List<String> selected = new ArrayList<>();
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
                        Toast.makeText(this, "最少需保留 " + GestureConfig.MIN_CAPSULE_ITEMS + " 项", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (selected.size() > maxLimit) {
                        Toast.makeText(this, "最多选择 " + maxLimit + " 项", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    config.capsuleItems = GestureConfig.joinCapsuleItems(selected);
                    saveAndBroadcast();
                })
                .setNegativeButton("取消", null)
                .create();
        showStyledDialog(dialog);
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

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("圆环中心内容")
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    config.ringCenterItem = values[which];
                    saveAndBroadcast();
                    d.dismiss();
                })
                .setNegativeButton("取消", null)
                .create();
        showStyledDialog(dialog);
    }

    // ==================== 桌面图标切换 ====================

    private boolean isLauncherIconHidden() {
        try {
            ComponentName alias = new ComponentName(this, GestureConfig.MODULE_PKG + ".LauncherAlias");
            return getPackageManager().getComponentEnabledSetting(alias)
                    == PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void setLauncherIconHidden(boolean hide, boolean showToast) {
        try {
            ComponentName alias = new ComponentName(this, GestureConfig.MODULE_PKG + ".LauncherAlias");
            int newState = hide
                    ? PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    : PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
            getPackageManager().setComponentEnabledSetting(alias, newState, PackageManager.DONT_KILL_APP);
            prefs.edit().putBoolean(GestureConfig.KEY_HIDE_LAUNCHER_ICON, hide).apply();
            if (showToast) {
                Toast.makeText(this, hide ? "已隐藏桌面图标" : "已恢复桌面图标", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            if (showToast) {
                Toast.makeText(this, "切换桌面图标失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    // ==================== 状态刷新 ====================

    private void refreshUi() {
        float segOuter = dp(999);
        float segInner = dp(10);

        boolean isRing = GestureConfig.STYLE_RING.equals(config.style);
        styleCapsuleBtn.setText(isRing ? "经典胶囊" : "✓ 经典胶囊");
        styleRingBtn.setText(isRing ? "✓ 圆环样式" : "圆环样式");
        M3EViews.styleSegmentedButton(styleCapsuleBtn, !isRing, true,
                theme.primary, theme.onPrimary, theme.surfaceContainerHigh, theme.onSurface, segOuter, segInner);
        M3EViews.styleSegmentedButton(styleRingBtn, isRing, false,
                theme.primary, theme.onPrimary, theme.surfaceContainerHigh, theme.onSurface, segOuter, segInner);

        ringShapeRow.setVisibility(isRing ? View.VISIBLE : View.GONE);
        boolean isRound = GestureConfig.RING_SHAPE_ROUND.equals(config.ringShapeMode);
        ringShapeOpenBtn.setText(isRound ? "开放圆环" : "✓ 开放圆环");
        ringShapeRoundBtn.setText(isRound ? "✓ 完整正圆" : "完整正圆");
        M3EViews.styleSegmentedButton(ringShapeOpenBtn, !isRound, true,
                theme.primary, theme.onPrimary, theme.surfaceContainerHigh, theme.onSurface, segOuter, segInner);
        M3EViews.styleSegmentedButton(ringShapeRoundBtn, isRound, false,
                theme.primary, theme.onPrimary, theme.surfaceContainerHigh, theme.onSurface, segOuter, segInner);

        adaptiveWidthSwitch.setChecked(config.adaptiveWidth);
        separatorDotSwitch.setChecked(config.capsuleSeparatorDot);
        wavyChargeSwitch.setChecked(config.chargingWavyProgress);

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

        boolean pixelMonet = GestureConfig.COLOR_MODE_PIXEL_MONET.equals(config.colorMode);
        boolean customCol = GestureConfig.COLOR_MODE_CUSTOM.equals(config.colorMode);
        boolean offCol = GestureConfig.COLOR_MODE_OFF.equals(config.colorMode);
        colorModeValue.setText(pixelMonet ? "Pixel 原生融合"
                : (customCol ? "自定义颜色"
                : (offCol ? "已关闭强调色（纯单色）" : "跟随系统莫奈取色")));
        customColorBox.setVisibility(customCol ? View.VISIBLE : View.GONE);
        setSwatchColor(chargeSwatch, config.customChargeColor);
        setSwatchColor(fastChargeSwatch, config.customFastChargeColor);
        setSwatchColor(lowBattSwatch, config.customLowBattColor);
        setSwatchColor(powerSaveSwatch, config.customPowerSaveColor);
        setSwatchColor(vpnSwatch, config.customVpnColor);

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

        lowBattSeekBar.setProgress(config.lowBattThreshold);
        lowBattValue.setText(formatThreshold(config.lowBattThreshold));

        capsuleMaxItemsSeekBar.setProgress(GestureConfig.clampMaxItems(config.capsuleMaxItems) - GestureConfig.MIN_CAPSULE_ITEMS);
        capsuleMaxItemsValue.setText(config.capsuleMaxItems + " 项");
        capsuleItemsValue.setText(GestureConfig.formatCapsuleItemsSummary(config.capsuleItems, config.capsuleMaxItems));
        ringCenterItemValue.setText(GestureConfig.getSlotLabel(config.ringCenterItem));

        boolean useGen = GestureConfig.CELL_DISPLAY_GEN.equals(config.cellDisplayMode);
        cellModeIconBtn.setText(useGen ? "流量图标" : "✓ 流量图标");
        cellModeGenBtn.setText(useGen ? "✓ 4G / 5G" : "4G / 5G");
        M3EViews.styleSegmentedButton(cellModeIconBtn, !useGen, true,
                theme.primary, theme.onPrimary, theme.surfaceContainerHigh, theme.onSurface, segOuter, segInner);
        M3EViews.styleSegmentedButton(cellModeGenBtn, useGen, false,
                theme.primary, theme.onPrimary, theme.surfaceContainerHigh, theme.onSurface, segOuter, segInner);

        showWifiIconSwitch.setChecked(config.showWifiIcon);
        showSignalDotsSwitch.setChecked(config.showSignalDots);
        singleDataSimSwitch.setChecked(config.singleDataSim);
        noSimBottomBatterySwitch.setChecked(config.noSimBottomBattery);

        lockscreenSwitch.setChecked(config.showOnLockscreen);
        qsHeaderSwitch.setChecked(config.showOnQsHeader);
        shadeGlideSwitch.setChecked(config.shadeGlideAnim);
        antiBurnInSwitch.setChecked(config.antiBurnIn);

        tapActionValue.setText(GestureConfig.getActionLabel(config.tapAction));
        tapTileContainer.setVisibility(GestureConfig.ACTION_QS_TILE.equals(config.tapAction) ? View.VISIBLE : View.GONE);
        tapTileValue.setText(formatTileDisplay(config.tapTileLabel, config.tapTileSpec));

        doubleTapActionValue.setText(GestureConfig.getActionLabel(config.doubleTapAction));
        doubleTapTileContainer.setVisibility(GestureConfig.ACTION_QS_TILE.equals(config.doubleTapAction) ? View.VISIBLE : View.GONE);
        doubleTapTileValue.setText(formatTileDisplay(config.doubleTapTileLabel, config.doubleTapTileSpec));

        longActionValue.setText(GestureConfig.getActionLabel(config.longAction));
        longTileContainer.setVisibility(GestureConfig.ACTION_QS_TILE.equals(config.longAction) ? View.VISIBLE : View.GONE);
        longTileValue.setText(formatTileDisplay(config.longTileLabel, config.longTileSpec));

        hapticSwitch.setChecked(config.hapticEnabled);
        toastSwitch.setChecked(config.toastEnabled);

        dualCellSwitch.setChecked(config.dualCellBattery);
        hideLauncherIconSwitch.setChecked(isLauncherIconHidden());
        christmasSnowBadgeSwitch.setChecked(config.christmasSnowBadge);

        updateStatusArea();
    }

    private void updateStatusArea() {
        boolean healthy = tilesLoaded && !liveTileSpecs.isEmpty();
        if (healthy) {
            statusCompactRow.setVisibility(View.VISIBLE);
            statusAlertBanner.setVisibility(View.GONE);
            statusCompactText.setText("已连接 · " + liveTileSpecs.size() + " 个磁贴");
        } else {
            statusCompactRow.setVisibility(View.GONE);
            statusAlertBanner.setVisibility(View.VISIBLE);
            if (tilesLoaded) {
                statusAlertText.setText("已连接但磁贴为空，请下拉控制中心后刷新");
            } else {
                statusAlertText.setText("等待 SystemUI 响应，请检查模块激活状态");
            }
        }
    }

    // ==================== 格式化与布局工具 ====================

    private String formatDpOffset(int v) {
        return (v > 0 ? "+" : "") + v + " dp";
    }

    private String formatThreshold(int v) {
        return v <= 0 ? "已关闭" : (v + "%");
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

    private String formatTileDisplay(String label, String spec) {
        if (TextUtils.isEmpty(spec)) return "当前磁贴：未设置";
        if (!TextUtils.isEmpty(label) && !label.equals(spec)) return "当前磁贴：" + label + " [" + spec + "]";
        return "当前磁贴：" + spec;
    }

    private GradientDrawable ovalBg(int color) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(color);
        return gd;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = matchWrap();
        lp.bottomMargin = dp(10);
        return lp;
    }

    private LinearLayout.LayoutParams sectionLp(boolean withTopGap) {
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = withTopGap ? dp(10) : dp(2);
        lp.bottomMargin = dp(8);
        lp.leftMargin = dp(4);
        return lp;
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
}
