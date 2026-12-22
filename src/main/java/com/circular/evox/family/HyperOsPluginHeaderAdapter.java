package com.circular.evox.family;

import android.content.res.Resources;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.circular.evox.CircularStatusView;
import com.circular.evox.HookBridge;
import com.circular.evox.core.CapsuleViewManager;
import com.circular.evox.core.ViewMountHelper;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * HyperOS 系统界面插件顶栏适配层。
 *
 * 通过运行时类、方法、字段与资源 ID 探测插件结构并增量挂载控制中心顶栏，
 * 不依赖固定版本判断；后续插件结构变化时只需调整下方「集中配置区」，
 * 无需改动 BaseViewFamily 或其他厂商派系代码。
 *
 * 说明：
 * 1. 主状态栏 / 锁屏 / MiuiStatusBatteryContainer / MiuiBatteryMeterView 仍位于宿主
 *    com.android.systemui（MiuiSystemUI.apk），由 HyperOsFamily 继续接管；
 * 2. 本文件负责插件架构下的控制中心窗口与顶栏适配，各 Hook 按实际存在的结构独立生效。
 */
public final class HyperOsPluginHeaderAdapter {

    // ==================== 集中配置区（后续插件升级只改这里） ====================

    /** 控制中心插件根视图（extends android.widget.FrameLayout） */
    public static final String CLS_CONTROL_CENTER_WINDOW =
            "miui.systemui.controlcenter.windowview.ControlCenterWindowViewImpl";

    /** 控制中心主面板控制器 */
    public static final String CLS_MAIN_PANEL_CONTROLLER =
            "miui.systemui.controlcenter.panel.main.MainPanelController";

    /** 控制中心主面板顶栏控制器（协调 ControlCenterHeader 与 ShadeHeaderController） */
    public static final String CLS_MAIN_PANEL_HEADER_CONTROLLER =
            "miui.systemui.controlcenter.panel.main.header.MainPanelHeaderController";

    /** 控制中心自定义编辑态顶栏控制器 */
    public static final String CLS_CUSTOMIZE_HEADER_CONTROLLER =
            "miui.systemui.controlcenter.panel.main.header.CustomizeHeaderController";

    /** 控制中心消息提示顶栏控制器 */
    public static final String CLS_MSG_HEADER_CONTROLLER =
            "miui.systemui.controlcenter.panel.main.header.MessageHeaderController";

    /** 控制中心顶栏 ViewBinding（含 mainPanelHeader / rootView） */
    public static final String CLS_MAIN_PANEL_HEADER_BINDING =
            "miui.systemui.controlcenter.databinding.MainPanelHeaderBinding";

    /** 插件主入口（用于捕获插件 ClassLoader） */
    public static final String CLS_MIUI_CONTROL_CENTER =
            "miui.systemui.controlcenter.MiuiControlCenter";

    /** 宿主/插件公共顶栏接口 */
    public static final String CLS_CONTROL_CENTER_HEADER_IFACE =
            "com.android.systemui.plugins.miui.controlcenter.ControlCenterHeader";
    public static final String CLS_SHADE_HEADER_CONTROLLER_IFACE =
            "com.android.systemui.plugins.miui.shade.ShadeHeaderController";

    /** 字段名映射 */
    public static final String FIELD_CONTROL_CENTER_HEADER = "controlCenterHeader";
    public static final String FIELD_MAIN_PANEL_HEADER = "mainPanelHeader";
    public static final String FIELD_HEADER_CONTROLLER_2 = "headerController2";
    public static final String FIELD_MSG_HEADER = "msgHeader";
    public static final String FIELD_CUSTOMIZE_HEADER = "customizeHeader";
    public static final String FIELD_HEADER_VIEW = "headerView";

    /** 插件侧新增的控制中心顶栏 / 假状态栏类名关键字 */
    public static final String[] QS_HEADER_CLASS_KEYWORDS = new String[]{
            "ControlCenterWindowViewImpl",
            "MainPanelHeaderController",
            "ControlCenterHeader",
            "CustomizeHeaderController",
            "MessageHeaderController"
    };

    /** 插件侧新增的资源 ID 关键字（来自 classes.dex 校验） */
    public static final String[] QS_HEADER_ID_KEYWORDS = new String[]{
            "fake_status_bar",
            "fake_status_bar_icons",
            "header_status_bar_icons",
            "main_panel_header"
    };

    /** 挂载假状态栏时按顺序探测的资源 ID 名称 */
    public static final String[] HEADER_CONTAINER_RES_IDS = new String[]{
            "fake_status_bar_icons",
            "header_status_bar_icons",
            "fake_status_bar",
            "main_panel_header"
    };

    /** 排除的 LinearLayout 关键字（避免误挂载） */
    public static final String[] EXCLUDED_LAYOUT_KEYWORDS = new String[]{
            "ControlCenterWindowViewImpl"
    };

    // ==================== 内部状态 ====================

    private static final Set<ClassLoader> HOOKED_LOADERS =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private HyperOsPluginHeaderAdapter() {}

    // ==================== 通用能力探测 ====================

    private static boolean hasAnyDeclaredMethod(Class<?> cls, String... names) {
        if (cls == null || names == null) return false;
        for (String name : names) {
            for (Method m : cls.getDeclaredMethods()) {
                if (name.equals(m.getName())) return true;
            }
        }
        return false;
    }

    private static boolean hasDeclaredField(Class<?> cls, String fieldName) {
        if (cls == null || fieldName == null) return false;
        Class<?> c = cls;
        while (c != null && c != Object.class) {
            try {
                c.getDeclaredField(fieldName);
                return true;
            } catch (Throwable ignored) {
                c = c.getSuperclass();
            }
        }
        return false;
    }

    /**
     * 基于现有通用反射逻辑探测当前 ClassLoader 是否具备插件顶栏结构。
     * 任一相关类及其方法/字段锚点存在即启用，兼容后续插件更新。
     */
    public static boolean supportsPluginHeader(ClassLoader cl) {
        if (cl == null) return false;
        Class<?> windowCls = HookBridge.findClassIfExists(CLS_CONTROL_CENTER_WINDOW, cl);
        Class<?> headerCtrlCls = HookBridge.findClassIfExists(CLS_MAIN_PANEL_HEADER_CONTROLLER, cl);
        Class<?> mainPanelCtrlCls = HookBridge.findClassIfExists(CLS_MAIN_PANEL_CONTROLLER, cl);
        Class<?> entryCls = HookBridge.findClassIfExists(CLS_MIUI_CONTROL_CENTER, cl);
        if (windowCls == null && headerCtrlCls == null
                && mainPanelCtrlCls == null && entryCls == null) {
            return false;
        }
        return hasAnyDeclaredMethod(windowCls, "onFinishInflate", "onAttachedToWindow")
                || hasAnyDeclaredMethod(headerCtrlCls,
                        "onCreate", "onMainPanelVisibleChanged", "onModeChanged")
                || hasAnyDeclaredMethod(mainPanelCtrlCls, "onCreate", "onChildrenCreated")
                || hasDeclaredField(headerCtrlCls, FIELD_CONTROL_CENTER_HEADER)
                || hasDeclaredField(mainPanelCtrlCls, FIELD_HEADER_CONTROLLER_2)
                || entryCls != null;
    }

    // ==================== 对外入口 ====================

    /**
     * 向 HyperOsFamily 的 HookDescriptor 增量注入插件顶栏识别规则。
     */
    public static HookDescriptor augmentDescriptor(HookDescriptor descriptor) {
        if (descriptor == null) return null;
        return descriptor
                .addQsHeaderClassKeywords(QS_HEADER_CLASS_KEYWORDS)
                .addQsHeaderIdKeywords(QS_HEADER_ID_KEYWORDS)
                .addExcludedLinearLayoutKeywords(EXCLUDED_LAYOUT_KEYWORDS);
    }

    /**
     * 安装插件适配 Hook；支持传入宿主 SystemUI ClassLoader 或独立插件 ClassLoader（自动去重）。
     */
    public static void install(ClassLoader cl, HookContext ctx) {
        if (cl == null || ctx == null) return;
        if (!supportsPluginHeader(cl)) return;
        if (!HOOKED_LOADERS.add(cl)) return;

        int hits = 0;

        // 1. Hook ControlCenterWindowViewImpl（onFinishInflate / onAttachedToWindow）
        Class<?> windowCls = HookBridge.findClassIfExists(CLS_CONTROL_CENTER_WINDOW, cl);
        if (windowCls != null) {
            hits++;
            ctx.recordHit("hyperPluginHeaderWindow");
            HookBridge.HookCallback windowCb = new HookBridge.HookCallback() {
                @Override
                protected void after(HookBridge.HookParam cb) {
                    if (cb.thisObject instanceof ViewGroup) {
                        final ViewGroup root = (ViewGroup) cb.thisObject;
                        root.post(() -> tryAttachToPluginHeader(root, ctx));
                        root.postDelayed(() -> tryAttachToPluginHeader(root, ctx), 450);
                    }
                }
            };
            hookIfDeclared(windowCls, "onFinishInflate", windowCb);
            hookIfDeclared(windowCls, "onAttachedToWindow", windowCb);
        }

        // 2. Hook MainPanelHeaderController（onCreate / onMainPanelVisibleChanged / onModeChanged）
        Class<?> headerCtrlCls = HookBridge.findClassIfExists(CLS_MAIN_PANEL_HEADER_CONTROLLER, cl);
        if (headerCtrlCls != null) {
            hits++;
            ctx.recordHit("hyperPluginHeaderCtrl");
            HookBridge.HookCallback ctrlCb = new HookBridge.HookCallback() {
                @Override
                protected void after(HookBridge.HookParam cb) {
                    Object headerObj = HookBridge.getObjectField(cb.thisObject, FIELD_CONTROL_CENTER_HEADER);
                    if (headerObj instanceof ViewGroup) {
                        final ViewGroup header = (ViewGroup) headerObj;
                        header.post(() -> tryAttachToPluginHeader(header, ctx));
                        header.postDelayed(() -> tryAttachToPluginHeader(header, ctx), 350);
                    }
                }
            };
            hookIfDeclared(headerCtrlCls, "onCreate", ctrlCb);
            hookIfDeclared(headerCtrlCls, "onMainPanelVisibleChanged", ctrlCb);
            hookIfDeclared(headerCtrlCls, "onModeChanged", ctrlCb);
        }

        // 3. Hook MainPanelController（监听 onCreate / onChildrenCreated，从 headerController2 获取顶栏）
        Class<?> mainPanelCtrlCls = HookBridge.findClassIfExists(CLS_MAIN_PANEL_CONTROLLER, cl);
        if (mainPanelCtrlCls != null) {
            hits++;
            ctx.recordHit("hyperPluginHeaderMainPanelCtrl");
            HookBridge.HookCallback panelCb = new HookBridge.HookCallback() {
                @Override
                protected void after(HookBridge.HookParam cb) {
                    Object hc = HookBridge.getObjectField(cb.thisObject, FIELD_HEADER_CONTROLLER_2);
                    if (hc == null) return;
                    Object headerObj = HookBridge.getObjectField(hc, FIELD_CONTROL_CENTER_HEADER);
                    if (headerObj instanceof ViewGroup) {
                        final ViewGroup header = (ViewGroup) headerObj;
                        header.post(() -> tryAttachToPluginHeader(header, ctx));
                    }
                }
            };
            hookIfDeclared(mainPanelCtrlCls, "onCreate", panelCb);
            hookIfDeclared(mainPanelCtrlCls, "onChildrenCreated", panelCb);
        }

        // 4. 若在插件 ClassLoader 中命中 MiuiControlCenter，确保后续动态创建时记录诊断
        Class<?> pluginEntryCls = HookBridge.findClassIfExists(CLS_MIUI_CONTROL_CENTER, cl);
        if (pluginEntryCls != null) {
            hits++;
            ctx.recordHit("hyperPluginHeaderEntry");
            hookIfDeclared(pluginEntryCls, "onCreated", new HookBridge.HookCallback() {
                @Override
                protected void after(HookBridge.HookParam cb) {
                    ClassLoader pluginCl = cb.thisObject != null ? cb.thisObject.getClass().getClassLoader() : null;
                    if (pluginCl != null && pluginCl != cl) {
                        install(pluginCl, ctx);
                    }
                }
            });
        }

        HookBridge.log("CapsuleBar HyperOsPluginHeader install hits=" + hits
                + " cl=" + cl.getClass().getSimpleName());
    }

    // ==================== 内部挂载逻辑 ====================

    private static void tryAttachToPluginHeader(ViewGroup root, HookContext ctx) {
        try {
            if (root == null || root.getContext() == null) return;
            ctx.viewManager.loadSysuiCacheIfNeeded(root.getContext());
            if (!ctx.viewManager.getConfig().showOnQsHeader) return;

            ViewGroup target = resolvePluginHeaderContainer(root);
            if (target == null) return;

            // 若已有 HyperOsFamily 的 MiuiStatusBatteryContainer 挂载胶囊，则不重复添加
            if (ViewMountHelper.findExistingCapsuleView(target) != null) {
                return;
            }
            if (ViewMountHelper.findExistingCapsuleView(root) != null) {
                return;
            }

            ctx.mountHelper.purgeNativeChildrenRecursive(target);

            target.setClipChildren(false);
            target.setClipToPadding(false);
            ViewParent p = target.getParent();
            for (int i = 0; i < 2 && p instanceof ViewGroup; i++) {
                ((ViewGroup) p).setClipChildren(false);
                ((ViewGroup) p).setClipToPadding(false);
                p = p.getParent();
            }

            ctx.viewManager.ensureControlReceiver(target.getContext());
            CircularStatusView cv = ctx.viewManager.createConfiguredView(
                    target.getContext(), CapsuleViewManager.SHADE_VIEW_TAG);
            float density = target.getResources().getDisplayMetrics().density;

            if (target instanceof LinearLayout) {
                LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                llp.gravity = Gravity.CENTER_VERTICAL;
                llp.setMarginStart(Math.round(2f * density));
                llp.setMarginEnd(Math.round(8f * density));
                target.addView(cv, llp);
                cv.syncOffsetXLayout();
            } else if (target instanceof FrameLayout) {
                FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                flp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
                flp.setMarginEnd(Math.round(12f * density));
                target.addView(cv, flp);
            } else {
                target.addView(cv, new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ));
            }

            ctx.viewManager.registerAndBindView(target.getContext(), cv);
            HookBridge.log("CapsuleBar HyperOsPluginHeader attached to "
                    + target.getClass().getSimpleName());
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar HyperOsPluginHeader attach err: " + t);
        }
    }

    private static ViewGroup resolvePluginHeaderContainer(ViewGroup root) {
        if (root == null) return null;
        Resources res = root.getResources();
        String pkg = root.getContext().getPackageName();

        for (String idName : HEADER_CONTAINER_RES_IDS) {
            int id = res.getIdentifier(idName, "id", pkg);
            if (id == 0 && !"com.android.systemui".equals(pkg)) {
                id = res.getIdentifier(idName, "id", "com.android.systemui");
            }
            if (id == 0) {
                id = res.getIdentifier(idName, "id", "miui.systemui.plugin");
            }
            if (id != 0) {
                View v = root.findViewById(id);
                if (v instanceof ViewGroup) {
                    return (ViewGroup) v;
                }
            }
        }
        return null;
    }

    private static void hookIfDeclared(Class<?> cls, String methodName, HookBridge.HookCallback cb) {
        if (cls == null || methodName == null || cb == null) return;
        for (Method m : cls.getDeclaredMethods()) {
            if (methodName.equals(m.getName())) {
                HookBridge.hookAllMethods(cls, methodName, cb);
                return;
            }
        }
    }
}
