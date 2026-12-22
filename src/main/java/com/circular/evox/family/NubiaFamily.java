package com.circular.evox.family;

import com.circular.evox.HookBridge;

/**
 * 努比亚 / 红魔 / 中兴 MyOS 派系（基于 com.zte.mifavor.* / com.zte.adapt.mifavor.* 特征类）。
 * 补齐努比亚专属 MFVBatteryMeterView、KeyguardStatusBarViewAdapt、DarkIconDispatcherImplAdapt
 * 及 QSTileHostAdapt，解决努比亚锁屏状态栏不显示胶囊与原生电池/信号漏隐藏问题。
 */
public final class NubiaFamily extends BaseViewFamily {

    private static final String[] PROBE_CLASSES = new String[]{
            "com.zte.mifavor.views.MFVBatteryMeterView",
            "com.zte.adapt.mifavor.statusbar.KeyguardStatusBarViewAdapt",
            "com.zte.mifavor.policy.KeyguardDarkIconDispatcher"
    };

    @Override
    public String getId() {
        return "NubiaFamily";
    }

    @Override
    public String getDisplayName() {
        return "Nubia / RedMagic / ZTE MyOS";
    }

    @Override
    public int getPriority() {
        return 17;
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
                .addSignalWifiClasses(
                        "com.zte.adapt.mifavor.signal.StatusBarMobileViewAdapt",
                        "com.zte.adapt.mifavor.signal.StatusBarWifiViewAdapt"
                )
                .addSignalClassKeywords(
                        "StatusBarMobileViewAdapt",
                        "StatusBarWifiViewAdapt"
                )
                .addIconContainerClasses(
                        "com.zte.adapt.mifavor.statusbar.StatusIconContainerAdapt"
                )
                .addBatteryClasses(
                        "com.zte.mifavor.views.MFVBatteryMeterView",
                        "com.zte.mifavor.views.MFVBatteryViewLayout",
                        "com.zte.adapt.mifavor.statusbar.BatteryMeterViewAdapt",
                        "com.zte.adapt.mifavor.statusbar.MFVBatteryMeterViewAdapt"
                )
                .addBatteryClassKeywords(
                        "MFVBatteryMeterView",
                        "MFVBatteryViewLayout"
                )
                .addStatusBarViewClasses(
                        "com.zte.adapt.mifavor.statusbar.PhoneStatusBarViewAdapt"
                )
                .addKeyguardViewClasses(
                        "com.zte.adapt.mifavor.statusbar.KeyguardStatusBarViewAdapt"
                )
                .addKeyguardControllerClasses(
                        "com.zte.adapt.mifavor.statusbar.KeyguardStatusBarViewControllerAdapt"
                )
                .addKeyguardClassKeywords(
                        "KeyguardStatusBarViewAdapt"
                )
                .addDarkDispatcherClasses(
                        "com.zte.adapt.mifavor.statusbar.DarkIconDispatcherImplAdapt",
                        "com.zte.mifavor.policy.KeyguardDarkIconDispatcher"
                )
                .addQsTileClasses(
                        "com.zte.adapt.mifavor.qs.QSTileImplAdapt"
                )
                .addQsHostClasses(
                        "com.zte.adapt.mifavor.qs.QSTileHostAdapt"
                );
    }
}
