package com.circular.evox.family;

import android.view.View;

import com.circular.evox.HookBridge;

/**
 * 魅族 Flyme 派系（基于 Flyme 12.7.0.0A / Android 16 实机 SystemUI DEX 验证）：
 * - 电池类直接继承 AppCompatImageView（非 AOSP BatteryMeterView）：
 *   FlymeBatteryMeterView / MzBatteryMeterView / FlymeBatteryTextView / CircleBatteryLottieAnimationView
 * - 显隐恢复守卫：拦截 CameraStateController 与 MzBatteryMeterView.onTuningChanged() 对电池视图的显隐重置
 * - 严格豁免：com.flyme.aod.view.AODBatteryView、com.flyme.keyguard.BatteryInfoView
 * - 信号 / Wi-Fi：FlymeStatusBarWifiView、FlymeModernStatusBarMobileView
 * - 锁屏 / 密码页 / 控制中心：KeyguardBouncerStatusBarView、QSStatusBar
 */
public final class FlymeFamily extends BaseViewFamily {

    private static final String[] PROBE_CLASSES = new String[]{
            "com.flyme.statusbar.battery.FlymeBatteryMeterView",
            "com.flyme.statusbar.battery.MzBatteryMeterView",
            "com.flyme.statusbar.battery.CircleBatteryLottieAnimationView",
            "com.flyme.systemui.statusbar.net.wifi.FlymeStatusBarWifiView",
            "com.flyme.systemui.statusbar.net.mobile.ui.view.FlymeModernStatusBarMobileView"
    };

    private static final String[] CAMERA_BATTERY_FIELDS = new String[]{
            "mBatteryView",
            "mCircleBatteryView",
            "mKeyguardBatteryView",
            "mKeyguardBouncerBatteryView"
    };

    @Override
    public String getId() {
        return "FlymeFamily";
    }

    @Override
    public String getDisplayName() {
        return "Flyme (Meizu)";
    }

    @Override
    public int getPriority() {
        return 28;
    }

    @Override
    public boolean matches(ClassLoader cl) {
        for (String cls : PROBE_CLASSES) {
            if (HookBridge.findClassIfExists(cls, cl) != null) return true;
        }
        return false;
    }

    @Override
    public HookDescriptor buildDescriptor() {
        return HookDescriptor.createAospBaseline()
                // 1. Flyme 专属信号 / Wi-Fi 视图类
                .addSignalWifiClasses(
                        "com.flyme.systemui.statusbar.net.wifi.FlymeStatusBarWifiView",
                        "com.flyme.systemui.statusbar.net.mobile.ui.view.FlymeModernStatusBarMobileView"
                )
                .addSignalClassKeywords(
                        "FlymeStatusBarWifiView",
                        "FlymeModernStatusBarMobileView"
                )
                // 2. Flyme 专属电池视图类（严格排除 AODBatteryView 与锁屏底部充电信息 BatteryInfoView）
                .addBatteryClasses(
                        "com.flyme.statusbar.battery.FlymeBatteryMeterView",
                        "com.flyme.statusbar.battery.MzBatteryMeterView",
                        "com.flyme.statusbar.battery.FlymeBatteryTextView",
                        "com.flyme.statusbar.battery.CircleBatteryLottieAnimationView"
                )
                .addBatteryClassExclusions(
                        "aodbatteryview",
                        "batteryinfoview"
                )
                // 3. Flyme 锁屏与密码界面状态栏容器
                .addKeyguardViewClasses(
                        "com.flyme.statusbar.bouncer.KeyguardBouncerStatusBarView"
                )
                .addKeyguardClassKeywords(
                        "KeyguardBouncerStatusBarView",
                        "FlymeKeyguardStatusBar"
                )
                // 4. Flyme 控制中心顶栏
                .addQsHeaderClassKeywords(
                        "QSStatusBar",
                        "FlymeQSStatusBar",
                        "ControlCenterStatusBar"
                );
    }

    @Override
    protected void hookExtraOverlay(ClassLoader cl, HookContext ctx) {
        // 1. 拦截 MzBatteryMeterView.onTuningChanged() 及 FlymeBatteryMeterView 刷新后的原生电池复现
        for (String clsName : new String[]{
                "com.flyme.statusbar.battery.MzBatteryMeterView",
                "com.flyme.statusbar.battery.FlymeBatteryMeterView",
                "com.flyme.statusbar.battery.FlymeBatteryTextView",
                "com.flyme.statusbar.battery.CircleBatteryLottieAnimationView"
        }) {
            Class<?> batCls = HookBridge.findClassIfExists(clsName, cl);
            if (batCls == null) continue;
            for (String mName : new String[]{"onTuningChanged", "updateBatteryView", "updateShowPercent", "updateStyle"}) {
                if (!hasDeclaredMethod(batCls, mName)) continue;
                ctx.recordHit("flymeBatteryGuard");
                HookBridge.hookAllMethods(batCls, mName, new HookBridge.HookCallback() {
                    @Override
                    protected void after(HookBridge.HookParam cb) {
                        if (cb.thisObject instanceof View) {
                            View bv = (View) cb.thisObject;
                            if (!ctx.mountHelper.isExemptArea(bv)) {
                                ctx.mountHelper.enforceHiddenBatteryView(bv);
                            }
                        }
                    }
                });
            }
        }

        // 2. 拦截 CameraStateController 退出相机 / 切换状态时恢复原生电池图标
        Class<?> camCtrl = HookBridge.findClassIfExists(
                "com.flyme.systemui.camera.CameraStateController", cl);
        if (camCtrl != null) {
            for (String mName : new String[]{"updateBatteryVisibility", "onCameraStateChanged", "setCameraActive", "updateVisibility"}) {
                if (!hasDeclaredMethod(camCtrl, mName)) continue;
                ctx.recordHit("flymeCameraBatteryGuard");
                HookBridge.hookAllMethods(camCtrl, mName, new HookBridge.HookCallback() {
                    @Override
                    protected void after(HookBridge.HookParam cb) {
                        if (cb.thisObject == null) return;
                        for (String fieldName : CAMERA_BATTERY_FIELDS) {
                            try {
                                Object fieldVal = HookBridge.getObjectField(cb.thisObject, fieldName);
                                if (fieldVal instanceof View) {
                                    View bv = (View) fieldVal;
                                    if (!ctx.mountHelper.isExemptArea(bv)) {
                                        ctx.mountHelper.enforceHiddenBatteryView(bv);
                                    }
                                }
                            } catch (Throwable ignored) {}
                        }
                    }
                });
            }
        }
    }
}
