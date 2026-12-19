package com.circular.evox;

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
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.Gravity;
import android.view.animation.DecelerateInterpolator;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * CapsuleBar 图形化设置界面（v7.0 · API 101，默认保留桌面图标并提供隐藏开关）。
 */
public class SettingsActivity extends Activity {

    private static final String COOLAPK_HANDLE = "@C_AJMD_W";
    private static final String GITHUB_URL_1 = "https://github.com/MOUAJMD";
    private static final String GITHUB_URL_2 = "https://github.com/uuuddddl";
    private static final String FEEDBACK_URL = "https://tally.so/r/9N1BlK";

    private static final int[] PRESET_COLORS = new int[]{
            Color.parseColor("#60A5FA"),
            Color.parseColor("#4285F4"),
            Color.parseColor("#34D399"),
            Color.parseColor("#A78BFA"),
            Color.parseColor("#F472B6"),
            Color.parseColor("#FF897D"),
            Color.parseColor("#EF4444"),
            Color.parseColor("#FDD663"),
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
    private TextView scaleValue;
    private SeekBar scaleSeekBar;
    private TextView offsetXValue;
    private SeekBar offsetXSeekBar;
    private TextView offsetYValue;
    private SeekBar offsetYSeekBar;
    private TextView innerGapValue;
    private SeekBar innerGapSeekBar;
    private Button cellModeIconBtn;
    private Button cellModeGenBtn;

    private Switch lockscreenSwitch;
    private Switch qsHeaderSwitch;
    private Switch shadeGlideSwitch;

    private TextView colorModeValue;
    private LinearLayout customColorBox;
    private View chargeSwatch;
    private View fastChargeSwatch;
    private View lowBattSwatch;
    private View powerSaveSwatch;
    private View vpnSwatch;
    private Switch capsuleFillSwitch;
    private LinearLayout capsuleFillColorBox;
    private View capsuleFillSwatch;
    private TextView fillAlphaValue;
    private SeekBar fillAlphaSeekBar;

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
    private SeekBar lowBattSeekBar;

    private Switch adaptiveWidthSwitch;
    private TextView capsuleMaxItemsValue;
    private SeekBar capsuleMaxItemsSeekBar;
    private TextView capsuleItemsValue;
    private TextView ringCenterItemValue;
    private Switch antiBurnInSwitch;
    private Switch wavyChargeSwitch;
    private Switch separatorDotSwitch;
    private Switch dualCellSwitch;
    private Switch hideLauncherIconSwitch;

    private Switch hapticSwitch;
    private Switch toastSwitch;

    private int colorBg;
    private int colorCard;
    private int colorTextPrimary;
    private int colorTextSecondary;
    private int colorAccent;
    private int colorAccentContainer;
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
        loadConfig();
        setContentView(buildContentView());
        refreshUi();

        registerTilesReceiver();
        requestLiveTiles();
    }

    @Override
    protected void onDestroy() {
        try {
            unregisterReceiver(tilesReceiver);
        } catch (Throwable ignored) {}
        super.onDestroy();
    }

    private void initThemePalette() {
        int uiMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean dark = (uiMode == Configuration.UI_MODE_NIGHT_YES);

        if (dark) {
            colorBg = lookupColor("system_neutral1_900", Color.parseColor("#121316"));
            colorCard = lookupColor("system_neutral1_800", Color.parseColor("#1E2025"));
            colorTextPrimary = Color.parseColor("#F1F3F4");
            colorTextSecondary = Color.parseColor("#9AA0A6");
            colorAccent = lookupColor("system_accent1_200", Color.parseColor("#8AB4F8"));
            colorAccentContainer = lookupColor("system_accent1_700", Color.parseColor("#2A3B54"));
            colorDivider = Color.parseColor("#2E3138");
        } else {
            colorBg = lookupColor("system_neutral1_50", Color.parseColor("#F6F7FA"));
            colorCard = Color.WHITE;
            colorTextPrimary = Color.parseColor("#1A1C1E");
            colorTextSecondary = Color.parseColor("#5F6368");
            colorAccent = lookupColor("system_accent1_600", Color.parseColor("#1A73E8"));
            colorAccentContainer = lookupColor("system_accent1_100", Color.parseColor("#D3E3FD"));
            colorDivider = Color.parseColor("#E3E6EC");
        }

        try {
            Window w = getWindow();
            w.setStatusBarColor(colorBg);
            w.setNavigationBarColor(colorBg);
            if (!dark && Build.VERSION.SDK_INT >= 23) {
                View decor = w.getDecorView();
                decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                        | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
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
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(tilesReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(tilesReceiver, filter);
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

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        // 标题下移，留出充足顶部安全间距
        int topPad = Math.max(dp(44), getStatusBarHeightPx() + dp(18));
        root.setPadding(pad, topPad, pad, dp(36));
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 顶部标题栏（左侧 CapsuleBar + 右上角重启 SystemUI 按钮）
        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(this);
        title.setText("CapsuleBar");
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        titleCol.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("状态栏聚合胶囊 · v7.0 (API 101)");
        subtitle.setTextColor(colorTextSecondary);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        LinearLayout.LayoutParams subLp = matchWrap();
        subLp.topMargin = dp(3);
        titleCol.addView(subtitle, subLp);

        headerRow.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button restartBtn = createPillButton("重启 SystemUI");
        restartBtn.setOnClickListener(v -> restartSystemUiWithRootCheck());
        headerRow.addView(restartBtn);

        LinearLayout.LayoutParams headerLp = matchWrap();
        headerLp.bottomMargin = dp(16);
        root.addView(headerRow, headerLp);

        // 状态与未生效提示卡片
        LinearLayout statusCard = createCard();
        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);

        statusBanner = new TextView(this);
        statusBanner.setTextColor(colorTextPrimary);
        statusBanner.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        statusRow.addView(statusBanner, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button refreshBtn = createPillButton("刷新磁贴");
        refreshBtn.setOnClickListener(v -> {
            requestLiveTiles();
            Toast.makeText(this, "正在向系统界面请求快捷磁贴列表...", Toast.LENGTH_SHORT).show();
        });
        statusRow.addView(refreshBtn);
        statusCard.addView(statusRow);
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
        scLp.rightMargin = dp(8);
        styleBtnRow.addView(styleCapsuleBtn, scLp);

        styleRingBtn = createPillButton("开放圆环");
        styleRingBtn.setOnClickListener(v -> {
            config.style = GestureConfig.STYLE_RING;
            saveAndBroadcast();
        });
        styleBtnRow.addView(styleRingBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        visualCard.addView(styleBtnRow, sbrLp);
        visualCard.addView(createDivider());

        // 大小缩放 60% ~ 150%
        scaleValue = addSliderRow(visualCard, "图标大小缩放", 90, progress -> {
            config.scalePercent = 60 + progress;
            scaleValue.setText(config.scalePercent + "%");
        }, this::saveAndBroadcast);
        scaleSeekBar = (SeekBar) visualCard.getChildAt(visualCard.getChildCount() - 1);
        visualCard.addView(createDivider());

        // 水平位置微调 -36dp ~ +36dp
        offsetXValue = addSliderRow(visualCard, "水平位置微调 (X)", 72, progress -> {
            config.offsetXdp = progress - 36;
            offsetXValue.setText(formatDpOffset(config.offsetXdp));
        }, this::saveAndBroadcast);
        offsetXSeekBar = (SeekBar) visualCard.getChildAt(visualCard.getChildCount() - 1);
        visualCard.addView(createDivider());

        // 垂直位置微调 -12dp ~ +12dp
        offsetYValue = addSliderRow(visualCard, "垂直位置微调 (Y)", 24, progress -> {
            config.offsetYdp = progress - 12;
            offsetYValue.setText(formatDpOffset(config.offsetYdp));
        }, this::saveAndBroadcast);
        offsetYSeekBar = (SeekBar) visualCard.getChildAt(visualCard.getChildCount() - 1);
        visualCard.addView(createDivider());

        // 胶囊内元素对称间距 -8dp ~ +8dp
        innerGapValue = addSliderRow(visualCard, "电量与网络图标间距（相对中心对称）", 16, progress -> {
            config.innerGapDp = progress - 8;
            innerGapValue.setText(formatDpOffset(config.innerGapDp));
        }, this::saveAndBroadcast);
        innerGapSeekBar = (SeekBar) visualCard.getChildAt(visualCard.getChildCount() - 1);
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
        cmLp.rightMargin = dp(8);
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
        capsuleMaxItemsSeekBar = (SeekBar) contentCard.getChildAt(contentCard.getChildCount() - 1);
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
        fillAlphaSeekBar = (SeekBar) capsuleFillColorBox.getChildAt(capsuleFillColorBox.getChildCount() - 1);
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

        lowBattSeekBar = new SeekBar(this);
        lowBattSeekBar.setMax(50);
        lowBattSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    config.lowBattThreshold = progress;
                    lowBattValue.setText(formatThreshold(progress));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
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
                + "• 虚拟专用网络指示：在线时自动着色对应通道图标与信号点，并隐藏状态栏原生钥匙图标。\n"
                + "• 若修改自定义功能后未立即生效，请点击页面右上角「重启 SystemUI」按钮。");
        infoText.setTextColor(colorTextSecondary);
        infoText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        infoText.setLineSpacing(dp(4), 1f);
        infoCard.addView(infoText);
        addCollapsibleSection(root, "视觉行为说明", "点阵规则 · 网络图标 · 着色说明", infoCard, false);

        // 关于分组
        // 关于分组（常驻展开）
        root.addView(createSectionHeader("关于"), sectionLp());
        LinearLayout aboutCard = createCard();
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
                    config.offsetXdp = 0;
                    config.offsetYdp = 0;
                    config.scalePercent = 100;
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
                    setLauncherIconHidden(false);
                    saveAndBroadcast();
                    Toast.makeText(this, "已恢复默认（如未立即生效请点右上角重启 SystemUI）", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show());
        root.addView(resetBtn, resetLp);

        // 首次打开页面时的轻量级错峰入场动画
        int childCount = root.getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = root.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) continue;
            child.setAlpha(0f);
            child.setTranslationY(dp(12));
            child.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(Math.min(i * 22L, 220L))
                    .setDuration(240L)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }

        return scroll;
    }

    private void addCollapsibleSection(LinearLayout root, String title, String subtitle,
                                       View content, boolean expandedByDefault) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(14), dp(10), dp(14), dp(10));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(colorCard);
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1), colorDivider);
        header.setBackground(bg);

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

        LinearLayout.LayoutParams headerLp = matchWrap();
        headerLp.topMargin = dp(8);
        headerLp.bottomMargin = dp(6);
        root.addView(header, headerLp);

        LinearLayout.LayoutParams contentLp = matchWrap();
        contentLp.bottomMargin = dp(6);
        content.setVisibility(expandedByDefault ? View.VISIBLE : View.GONE);
        chevron.setRotation(expandedByDefault ? 0f : -90f);
        root.addView(content, contentLp);

        final boolean[] expanded = new boolean[]{expandedByDefault};
        header.setOnClickListener(v -> {
            expanded[0] = !expanded[0];
            AutoTransition tr = new AutoTransition();
            tr.setDuration(220L);
            tr.setInterpolator(new DecelerateInterpolator());
            TransitionManager.beginDelayedTransition(root, tr);

            content.setVisibility(expanded[0] ? View.VISIBLE : View.GONE);
            chevron.animate()
                    .rotation(expanded[0] ? 0f : -90f)
                    .setDuration(220L)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
            if (expanded[0]) {
                content.setAlpha(0f);
                content.animate().alpha(1f).setDuration(200L).setInterpolator(new DecelerateInterpolator()).start();
            }
            header.animate().scaleX(0.985f).scaleY(0.985f).setDuration(70L).withEndAction(
                    () -> header.animate().scaleX(1f).scaleY(1f).setDuration(110L).start()
            ).start();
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
        row.addView(tvVal);
        parent.addView(row, matchWrap());

        SeekBar sb = new SeekBar(this);
        sb.setMax(max);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) onProgress.accept(progress);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) { onStop.run(); }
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
        gd.setStroke(dp(1), colorDivider);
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
        String[] labels = new String[]{"跟随系统莫奈取色（推荐）", "自定义颜色", "关闭强调色（纯单色）"};
        int cur = GestureConfig.COLOR_MODE_CUSTOM.equals(config.colorMode) ? 1
                : (GestureConfig.COLOR_MODE_OFF.equals(config.colorMode) ? 2 : 0);
        new AlertDialog.Builder(this)
                .setTitle("选择强调色模式")
                .setSingleChoiceItems(labels, cur, (d, w) -> {
                    config.colorMode = (w == 1) ? GestureConfig.COLOR_MODE_CUSTOM
                            : (w == 2 ? GestureConfig.COLOR_MODE_OFF : GestureConfig.COLOR_MODE_MONET);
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
        hexInput.setHint("#RRGGBB，例如 #4285F4");
        hexInput.setSingleLine(true);
        hexInput.setText(String.format("#%06X", (0xFFFFFF & currentColor)));
        wrap.addView(hexInput, matchWrap());

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(wrap)
                .setPositiveButton("确定", (d, w) -> {
                    try {
                        String raw = hexInput.getText().toString().trim();
                        if (!raw.startsWith("#")) raw = "#" + raw;
                        int parsed = Color.parseColor(raw);
                        onPicked.accept(parsed);
                    } catch (Throwable t) {
                        Toast.makeText(this, "颜色格式无效，请输入 #RRGGBB", Toast.LENGTH_SHORT).show();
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
        hexInput.setHint("#AARRGGBB 或 #RRGGBB，例如 #55000000");
        hexInput.setSingleLine(true);
        hexInput.setText(String.format("#%08X", currentColor));
        wrap.addView(hexInput, matchWrap());

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(wrap)
                .setPositiveButton("确定", (d, w) -> {
                    try {
                        String raw = hexInput.getText().toString().trim();
                        if (!raw.startsWith("#")) raw = "#" + raw;
                        int parsed = Color.parseColor(raw);
                        onPicked.accept(parsed);
                    } catch (Throwable t) {
                        Toast.makeText(this, "颜色格式无效，请输入 #AARRGGBB 或 #RRGGBB", Toast.LENGTH_SHORT).show();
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

    private void addAboutRow(LinearLayout parent, String label, String value, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(4), 0, dp(4));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> onClick.run());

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

    private Switch addSwitchRow(LinearLayout parent, String title, String desc, OnSwitchChange listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(4), 0, dp(4));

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

        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (buttonView.isPressed()) {
                listener.onChanged(isChecked);
            }
        });
        row.addView(sw);

        row.setOnClickListener(v -> {
            boolean next = !sw.isChecked();
            sw.setChecked(next);
            listener.onChanged(next);
        });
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
        boolean isRing = GestureConfig.STYLE_RING.equals(config.style);
        styleCapsuleBtn.setText(isRing ? "经典胶囊" : "✓ 经典胶囊");
        styleRingBtn.setText(isRing ? "✓ 开放圆环" : "开放圆环");
        styleCapsuleBtn.setAlpha(isRing ? 0.55f : 1.0f);
        styleRingBtn.setAlpha(isRing ? 1.0f : 0.55f);
        scaleSeekBar.setProgress(config.scalePercent - 60);
        scaleValue.setText(config.scalePercent + "%");
        offsetXSeekBar.setProgress(config.offsetXdp + 36);
        offsetXValue.setText(formatDpOffset(config.offsetXdp));
        offsetYSeekBar.setProgress(config.offsetYdp + 12);
        offsetYValue.setText(formatDpOffset(config.offsetYdp));
        innerGapSeekBar.setProgress(config.innerGapDp + 8);
        innerGapValue.setText(formatDpOffset(config.innerGapDp));

        boolean useGen = GestureConfig.CELL_DISPLAY_GEN.equals(config.cellDisplayMode);
        cellModeIconBtn.setText(useGen ? "流量图标" : "✓ 流量图标");
        cellModeGenBtn.setText(useGen ? "✓ 显示 4G / 5G" : "显示 4G / 5G");
        cellModeIconBtn.setAlpha(useGen ? 0.55f : 1.0f);
        cellModeGenBtn.setAlpha(useGen ? 1.0f : 0.55f);

        lockscreenSwitch.setChecked(config.showOnLockscreen);
        qsHeaderSwitch.setChecked(config.showOnQsHeader);

        boolean customCol = GestureConfig.COLOR_MODE_CUSTOM.equals(config.colorMode);
        boolean offCol = GestureConfig.COLOR_MODE_OFF.equals(config.colorMode);
        colorModeValue.setText(customCol ? "自定义颜色" : (offCol ? "已关闭强调色（纯单色）" : "跟随系统莫奈取色"));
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
        shadeGlideSwitch.setChecked(config.shadeGlideAnim);
        hideLauncherIconSwitch.setChecked(isLauncherIconHidden());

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
        bg.setCornerRadius(dp(18));
        card.setBackground(bg);
        int p = dp(16);
        card.setPadding(p, p, p, p);
        return card;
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
        btn.setAllCaps(false);
        btn.setTextColor(colorAccent);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(colorAccentContainer);
        bg.setCornerRadius(dp(14));
        btn.setBackground(bg);
        btn.setPadding(dp(14), dp(8), dp(14), dp(8));
        btn.setMinHeight(dp(36));
        btn.setMinimumHeight(dp(36));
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
}
