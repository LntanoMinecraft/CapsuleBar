package com.circular.evox.family;

import com.circular.evox.HookBridge;

/**
 * 三星 One UI 派系（基于 SamsungBatteryMeterDrawable / SecQuickStatusBarHeader / SQSTileImpl 特征类）。
 * 继承 BaseViewFamily，保留 AOSP 基础能力并增量叠加三星专属电池视图、下拉顶栏、锁屏控制器与磁贴宿主类。
 */
public final class OneUiFamily extends BaseViewFamily {

    private static final String[] PROBE_CLASSES = new String[]{
            "com.android.systemui.battery.SamsungBatteryMeterDrawable",
            "com.android.systemui.statusbar.events.SamsungBatteryStatusChip",
            "com.android.systemui.statusbar.pipeline.mobile.ui.util.SamsungMobileIcons",
            "com.android.systemui.qs.SecQuickStatusBarHeader",
            "com.android.systemui.qs.tileimpl.SQSTileImpl"
    };

    @Override
    public String getId() {
        return "OneUiFamily";
    }

    @Override
    public String getDisplayName() {
        return "Samsung One UI";
    }

    @Override
    public int getPriority() {
        return 16;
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
                .addBatteryClasses(
                        "com.android.systemui.battery.BatteryMeterView",
                        "com.android.systemui.statusbar.events.SamsungBatteryStatusChip"
                )
                .addKeyguardViewClasses(
                        "com.android.systemui.statusbar.phone.KeyguardStatusBarView"
                )
                .addKeyguardControllerClasses(
                        "com.android.systemui.statusbar.phone.KeyguardStatusBarViewController",
                        "com.android.systemui.statusbar.phone.KeyguardStatusBarViewControllerExt"
                )
                .addQsHeaderClassKeywords(
                        "SecQuickStatusBarHeader",
                        "SecQuickStatusBarHeaderController",
                        "QuickStatusBarHeader"
                )
                .addQsTileClasses(
                        "com.android.systemui.qs.tileimpl.SQSTileImpl"
                )
                .addQsHostClasses(
                        "com.android.systemui.qs.SecQSTileInstanceManager"
                );
    }
}
