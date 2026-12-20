package com.circular.evox.family;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.Space;

import com.circular.evox.CircularStatusView;
import com.circular.evox.HookBridge;
import com.circular.evox.core.CapsuleViewManager;
import com.circular.evox.core.ViewMountHelper;

import java.util.Collections;
import java.util.List;

/**
 * 小米派系：MIUI 14 / HyperOS 3 & 4（已结合 MIUI 14.0.2 & HyperOS 3/4 真机 DEX 校验）。
 * 继承 BaseViewFamily，增量叠加小米专属状态栏、锁屏、下拉通知栏与控制中心顶栏容器，
 * 并拦截 HyperOS 4 MiuiBatteryMeterView 的 Folme 显隐恢复方法。
 */
public final class MiuiFamily extends BaseViewFamily {

    private static final String[] PROBE_CLASSES = new String[]{
            "com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView",
            "com.android.systemui.statusbar.phone.MiuiCollapsedStatusBarFragment",
            "com.android.systemui.statusbar.phone.MiuiKeyguardStatusBarView",
            "com.android.systemui.statusbar.views.MiuiBatteryMeterView",
            "com.android.systemui.statusbar.views.MiuiStatusBatteryContainer"
    };

    @Override
    public String getId() {
        return "MiuiFamily";
    }

    @Override
    public String getDisplayName() {
        return "MIUI 13 / 14";
    }

    @Override
    public int getPriority() {
        return 20;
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
                .addIconContainerClasses(
                        "com.android.systemui.statusbar.views.MiuiStatusIconContainer",
                        "com.android.systemui.statusbar.views.MiuiStatusBatteryContainer"
                )
                .addExcludedLinearLayoutKeywords(
                        "MiuiStatusIconContainer",
                        "MiuiDripLeftStatusIconContainer",
                        "MiuiStatusBatteryContainer",
                        "MiuiNotificationHeaderView",
                        "MiuiHeaderView",
                        "QSControlCenterHeaderView"
                )
                .addBatteryClassExclusions(
                        "statusbatterycontainer"
                )
                .addBatteryClasses(
                        "com.android.systemui.statusbar.views.MiuiBatteryMeterView",
                        "com.android.systemui.statusbar.views.MiuiBatteryMeterIconView",
                        "com.android.systemui.statusbar.views.MiuiHollowBatteryMeterIconView"
                )
                .addStatusBarViewClasses(
                        "com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView"
                )
                .addStatusBarFragmentClasses(
                        "com.android.systemui.statusbar.phone.MiuiCollapsedStatusBarFragment"
                )
                .addKeyguardViewClasses(
                        "com.android.systemui.statusbar.phone.MiuiKeyguardStatusBarView"
                )
                .addQsHeaderClassKeywords(
                        "MiuiNotificationHeaderView",
                        "MiuiHeaderView",
                        "ControlCenterStatusBar",
                        "QSControlCenterHeaderView",
                        "ControlCenter",
                        "CcFakeStatusBar"
                )
                .addCandidateContainerIds(
                        "system_icon_area"
                )
                .addQsHeaderIdKeywords(
                        "control_center",
                        "notification_header",
                        "miui_header"
                );
    }

    @Override
    protected List<RomPatch> getPatches() {
        return Collections.singletonList(new MiuiHeaderAndControlCenterPatch());
    }

    @Override
    protected void hookExtraOverlay(ClassLoader cl, HookContext ctx) {
        // HyperOS 4 中 MiuiBatteryMeterView 新增 showView / animateShowView（Folme 动画恢复显示），
        // 拦截并保持非豁免区域电池隐藏
        Class<?> miuiBat = HookBridge.findClassIfExists(
                "com.android.systemui.statusbar.views.MiuiBatteryMeterView", cl);
        if (miuiBat != null) {
            for (String mName : new String[]{"showView", "animateShowView"}) {
                if (!hasDeclaredMethod(miuiBat, mName)) continue;
                ctx.recordHit("miuiBatteryGuard");
                HookBridge.hookAllMethods(miuiBat, mName, new HookBridge.HookCallback() {
                    @Override
                    protected void before(HookBridge.HookParam cb) {
                        if (cb.thisObject instanceof View) {
                            View bv = (View) cb.thisObject;
                            if (!ctx.mountHelper.isExemptArea(bv)) {
                                ctx.mountHelper.enforceHiddenBatteryView(bv);
                                cb.returnAndSkip(null);
                            }
                        }
                    }
                });
            }
        }
    }

    /**
     * MIUI 14 / HyperOS 下拉通知栏 (MiuiNotificationHeaderView) 与控制中心顶栏
     * (ControlCenterStatusBar / QSControlCenterHeaderView) 精准挂载与右对齐补丁，
     * 并兼容 MIUI 14 DarkIconDispatcherImpl 在 mUseTint=false 时的深浅反色同步。
     */
    private static final class MiuiHeaderAndControlCenterPatch implements RomPatch {

        private static final String PHONE_SB_VIEW =
                "com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView";
        private static final String NOTIF_HEADER =
                "com.android.systemui.qs.MiuiNotificationHeaderView";
        private static final String CC_STATUS_BAR =
                "com.android.systemui.controlcenter.phone.widget.ControlCenterStatusBar";
        private static final String CC_HEADER =
                "com.android.systemui.controlcenter.phone.widget.QSControlCenterHeaderView";

        @Override
        public String getName() {
            return "MiuiHeaderAndControlCenterPatch";
        }

        @Override
        public boolean matches(ClassLoader cl) {
            return HookBridge.findClassIfExists(PHONE_SB_VIEW, cl) != null
                    || HookBridge.findClassIfExists(NOTIF_HEADER, cl) != null
                    || HookBridge.findClassIfExists(CC_STATUS_BAR, cl) != null
                    || HookBridge.findClassIfExists(CC_HEADER, cl) != null;
        }

        @Override
        public void apply(ClassLoader cl, HookContext ctx) {
            // 强制将主状态栏胶囊挂载在 MiuiPhoneStatusBarView.mSystemIconArea 内部：
            // 1) 对齐小米曲面屏右侧原生内边距，主界面不再偏右；
            // 2) MIUI 锁屏/下拉通知/控制中心由 MiuiCollapsedStatusBarFragment.hideSystemIconArea() 隐藏该容器，
            //    挂载在其内部可随系统原生同步隐藏，彻底消灭锁屏/通知栏/控制中心双胶囊重叠。
            Class<?> phoneSb = HookBridge.findClassIfExists(PHONE_SB_VIEW, cl);
            if (phoneSb != null) {
                HookBridge.HookCallback sbCb = new HookBridge.HookCallback() {
                    @Override
                    protected void after(HookBridge.HookParam cb) {
                        if (phoneSb.isInstance(cb.thisObject) && cb.thisObject instanceof ViewGroup) {
                            final ViewGroup sbView = (ViewGroup) cb.thisObject;
                            sbView.post(() -> ensureHomeCapsuleInsideSystemIconArea(sbView, ctx));
                            sbView.postDelayed(() -> ensureHomeCapsuleInsideSystemIconArea(sbView, ctx), 450);
                        }
                    }
                };
                hookMethodOrSuper(phoneSb, "onFinishInflate", sbCb);
                hookMethodOrSuper(phoneSb, "onAttachedToWindow", sbCb);
            }

            // HyperOS 3 中部分状态栏容器由 MiuiCollapsedStatusBarFragment.onViewCreated 绑定完成
            Class<?> miuiFrag = HookBridge.findClassIfExists(
                    "com.android.systemui.statusbar.phone.MiuiCollapsedStatusBarFragment", cl);
            if (miuiFrag != null) {
                HookBridge.hookAllMethods(miuiFrag, "onViewCreated", new HookBridge.HookCallback() {
                    @Override
                    protected void after(HookBridge.HookParam cb) {
                        if (cb.args != null && cb.args.length > 0 && cb.args[0] instanceof ViewGroup) {
                            final ViewGroup root = (ViewGroup) cb.args[0];
                            root.post(() -> ensureHomeCapsuleInsideSystemIconArea(root, ctx));
                            root.postDelayed(() -> ensureHomeCapsuleInsideSystemIconArea(root, ctx), 600);
                        }
                    }
                });
            }

            // HyperOS 4 移除 MiuiCollapsedStatusBarFragment，改由 HomeStatusBarViewBinderImpl.bind(PhoneStatusBarView, ...) 绑定主状态栏
            Class<?> homeBinder = HookBridge.findClassIfExists(
                    "com.android.systemui.statusbar.pipeline.shared.ui.binder.HomeStatusBarViewBinderImpl", cl);
            if (homeBinder != null) {
                HookBridge.hookAllMethods(homeBinder, "bind", new HookBridge.HookCallback() {
                    @Override
                    protected void after(HookBridge.HookParam cb) {
                        if (cb.args != null && cb.args.length > 0 && cb.args[0] instanceof ViewGroup) {
                            final ViewGroup sb = (ViewGroup) cb.args[0];
                            sb.post(() -> ensureHomeCapsuleInsideSystemIconArea(sb, ctx));
                            sb.postDelayed(() -> ensureHomeCapsuleInsideSystemIconArea(sb, ctx), 500);
                        }
                    }
                });
            }

            // HyperOS 4 核心容器 MiuiStatusBatteryContainer：直接接管其 mBattery (android.view.View) 槽位，
            // 让 onMeasure/onLayout 原生排版胶囊并自动将 mStatusIcon（网速等）推到左侧，完美对齐圆角与灵动岛动画
            Class<?> batContCls = HookBridge.findClassIfExists(
                    "com.android.systemui.statusbar.views.MiuiStatusBatteryContainer", cl);
            if (batContCls != null) {
                HookBridge.HookCallback batContCb = new HookBridge.HookCallback() {
                    @Override
                    protected void after(HookBridge.HookParam cb) {
                        if (batContCls.isInstance(cb.thisObject) && cb.thisObject instanceof ViewGroup) {
                            final ViewGroup container = (ViewGroup) cb.thisObject;
                            container.post(() -> attachIntoStatusBatteryContainer(container, null, ctx));
                            container.postDelayed(() -> attachIntoStatusBatteryContainer(container, null, ctx), 450);
                            container.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                                @Override
                                public void onViewAttachedToWindow(View v) {
                                    container.post(() -> attachIntoStatusBatteryContainer(container, null, ctx));
                                    container.postDelayed(() -> attachIntoStatusBatteryContainer(container, null, ctx), 300);
                                }

                                @Override
                                public void onViewDetachedFromWindow(View v) {
                                }
                            });
                        }
                    }
                };
                HookBridge.hookAllMethods(batContCls, "onFinishInflate", batContCb);
                if (hasDeclaredMethod(batContCls, "setIsHideBattery")) {
                    HookBridge.hookAllMethods(batContCls, "setIsHideBattery", new HookBridge.HookCallback() {
                        @Override
                        protected void before(HookBridge.HookParam cb) {
                            if (cb.thisObject instanceof ViewGroup
                                    && ViewMountHelper.findExistingCapsuleView((ViewGroup) cb.thisObject) != null
                                    && cb.args != null && cb.args.length > 0 && Boolean.TRUE.equals(cb.args[0])) {
                                cb.setArg(0, Boolean.FALSE);
                            }
                        }
                    });
                }
            }

            hookHeaderClass(cl, ctx, NOTIF_HEADER, "mBattery", "mSystemIconContainer");
            hookHeaderClass(cl, ctx, CC_HEADER, "mBattery", "mSystemIconContainer");
            hookHeaderClass(cl, ctx, CC_STATUS_BAR, "battery", "statusBarInner");

            // MIUI 14 DarkIconDispatcherImpl 在部分浅色主题下可能 mUseTint=false，兜底按 mDarkIntensity 同步反色
            Class<?> darkImpl = HookBridge.findClassIfExists(
                    "com.android.systemui.statusbar.phone.DarkIconDispatcherImpl", cl);
            if (darkImpl != null) {
                HookBridge.hookAllMethods(darkImpl, "applyDarkIntensity", new HookBridge.HookCallback() {
                    @Override
                    protected void after(HookBridge.HookParam cb) {
                        try {
                            Object useTint = HookBridge.getObjectField(cb.thisObject, "mUseTint");
                            if (Boolean.FALSE.equals(useTint)) {
                                Object intensity = HookBridge.getObjectField(cb.thisObject, "mDarkIntensity");
                                if (intensity instanceof Float) {
                                    int tint = ((Float) intensity) > 0.5f ? 0xCC000000 : Color.WHITE;
                                    ctx.viewManager.updateHomeTint(tint);
                                }
                            }
                        } catch (Throwable ignored) {}
                    }
                });
            }
        }

        private static void hookHeaderClass(ClassLoader cl, HookContext ctx,
                                            String className, String batField, String containerField) {
            Class<?> cls = HookBridge.findClassIfExists(className, cl);
            if (cls == null) return;
            HookBridge.hookAllMethods(cls, "onFinishInflate", new HookBridge.HookCallback() {
                @Override
                protected void after(HookBridge.HookParam cb) {
                    if (cb.thisObject instanceof View) {
                        final View header = (View) cb.thisObject;
                        header.post(() -> attachShadeCapsuleToMiuiHeader(header, batField, containerField, ctx));
                        header.postDelayed(() -> attachShadeCapsuleToMiuiHeader(header, batField, containerField, ctx), 400);
                    }
                }
            });
        }

        private static void attachShadeCapsuleToMiuiHeader(View header, String batField,
                                                           String containerField, HookContext ctx) {
            try {
                ctx.viewManager.loadSysuiCacheIfNeeded(header.getContext());
                if (!ctx.viewManager.getConfig().showOnQsHeader) return;

                Object batObj = HookBridge.getObjectField(header, batField);
                View bat = (batObj instanceof View) ? (View) batObj : null;
                Object contObj = HookBridge.getObjectField(header, containerField);
                View cont = (contObj instanceof View) ? (View) contObj : null;

                if (bat != null) {
                    bat.setVisibility(View.GONE);
                    bat.setAlpha(0f);
                    ctx.viewManager.trackBoundBatteryView(bat);
                }
                if (header instanceof ViewGroup) {
                    ctx.mountHelper.purgeNativeChildrenRecursive((ViewGroup) header);
                }

                // 优先挂在 mBattery 的水平 LinearLayout 父容器（仅排除 StatusIconContainer），
                // 避免因 Header 自身在排除列表中而退化为 FrameLayout 悬浮覆盖左侧网速图标
                ViewGroup target = null;
                View anchor = null;
                if (bat != null && bat.getParent() instanceof LinearLayout) {
                    LinearLayout bp = (LinearLayout) bat.getParent();
                    String bpName = bp.getClass().getName();
                    boolean isIconContainer = bpName.contains("StatusIconContainer")
                            || bpName.contains("MiuiStatusBatteryContainer");
                    if (!isIconContainer && bp.getOrientation() == LinearLayout.HORIZONTAL) {
                        target = bp;
                        anchor = bat;
                    }
                }
                if (target == null && cont instanceof ViewGroup) {
                    ViewGroup cg = (ViewGroup) cont;
                    if (ctx.mountHelper.isSafeHorizontalLinearLayout(cg)) {
                        target = cg;
                    } else if (cg instanceof FrameLayout) {
                        target = cg;
                    }
                }
                if (target == null && header instanceof FrameLayout) {
                    target = (ViewGroup) header;
                }
                if (target == null) return;

                float density = target.getResources().getDisplayMetrics().density;
                int desiredEndMarginDp = Math.max(10, readViewEndInsetDp(bat, density) + 4);
                View existing = ViewMountHelper.findExistingCapsuleView(header);
                if (existing != null) {
                    if (existing.getParent() == target) {
                        removeDuplicateCapsulesExcept(header, existing);
                        if (existing instanceof CircularStatusView) {
                            CircularStatusView existingCv = (CircularStatusView) existing;
                            if (existingCv.baseEndMarginDp != desiredEndMarginDp) {
                                existingCv.baseEndMarginDp = desiredEndMarginDp;
                                existingCv.syncOffsetXLayout();
                            }
                        }
                        return;
                    }
                    removeDuplicateCapsulesExcept(header, null);
                }

                target.setClipChildren(false);
                target.setClipToPadding(false);
                ViewParent tp = target.getParent();
                for (int i = 0; i < 2 && tp instanceof ViewGroup; i++) {
                    ((ViewGroup) tp).setClipChildren(false);
                    ((ViewGroup) tp).setClipToPadding(false);
                    tp = tp.getParent();
                }

                ctx.viewManager.ensureControlReceiver(target.getContext());
                CircularStatusView cv = ctx.viewManager.createConfiguredView(
                        target.getContext(), CapsuleViewManager.SHADE_VIEW_TAG);
                // MIUI 14 下拉通知/控制中心隐藏原生电池后会丢失其自带右侧留白，补足 10dp 右边距与锁屏对齐
                cv.baseEndMarginDp = desiredEndMarginDp;

                if (target instanceof LinearLayout) {
                    LinearLayout ll = (LinearLayout) target;
                    // 若容器无右对齐且无 weight 占位子视图：不改整个 LinearLayout 的 gravity（否则控制中心左侧设备名会跑去右边），
                    // 而是在胶囊前插入一个 0dp/weight=1 的弹性 Space，既保持左侧设备名靠左，又把胶囊稳定推到最右侧
                    int hGrav = ll.getGravity() & Gravity.HORIZONTAL_GRAVITY_MASK;
                    boolean needRightSpacer = (hGrav == Gravity.NO_GRAVITY
                            || hGrav == Gravity.LEFT
                            || hGrav == Gravity.START);
                    if (needRightSpacer) {
                        boolean hasWeightedChild = false;
                        for (int i = 0; i < ll.getChildCount(); i++) {
                            View c = ll.getChildAt(i);
                            if ("capsulebar_miui_spacer".equals(c.getTag())) {
                                hasWeightedChild = true;
                                break;
                            }
                            ViewGroup.LayoutParams clp = c.getLayoutParams();
                            if (clp instanceof LinearLayout.LayoutParams && ((LinearLayout.LayoutParams) clp).weight > 0f) {
                                hasWeightedChild = true;
                                break;
                            }
                        }
                        if (!hasWeightedChild) {
                            Space spacer = new Space(target.getContext());
                            spacer.setTag("capsulebar_miui_spacer");
                            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, 1, 1f);
                            int sIdx = anchor != null ? ll.indexOfChild(anchor) : -1;
                            if (sIdx >= 0 && sIdx <= ll.getChildCount()) {
                                ll.addView(spacer, sIdx, slp);
                            } else {
                                ll.addView(spacer, slp);
                            }
                        }
                    }
                    LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );
                    llp.gravity = Gravity.CENTER_VERTICAL;
                    llp.setMarginStart((int) (2 * density));
                    llp.setMarginEnd((int) (2 * density));
                    int idx = anchor != null ? ll.indexOfChild(anchor) : -1;
                    if (idx >= 0 && idx < ll.getChildCount()) {
                        ll.addView(cv, idx + 1, llp);
                    } else {
                        ll.addView(cv, llp);
                    }
                    cv.syncOffsetXLayout();
                } else if (target instanceof FrameLayout) {
                    FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );
                    flp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
                    flp.setMarginEnd((int) (20 * density));
                    target.addView(cv, flp);
                }

                removeDuplicateCapsulesExcept(header, cv);
                ctx.viewManager.registerAndBindView(target.getContext(), cv);
            } catch (Throwable t) {
                HookBridge.log("CapsuleBar MiuiHeaderPatch err: " + t);
            }
        }
        private static int readViewEndInsetDp(View v, float density) {
            if (v == null || density <= 0f) return 0;
            int px = v.getPaddingEnd();
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                px += ((ViewGroup.MarginLayoutParams) lp).getMarginEnd();
            }
            return Math.min(16, Math.max(0, Math.round(px / density)));
        }

        private static boolean isDescendantOf(View child, View ancestor) {
            if (child == null || ancestor == null) return false;
            View cur = child;
            while (cur != null) {
                if (cur == ancestor) return true;
                ViewParent p = cur.getParent();
                cur = (p instanceof View) ? (View) p : null;
            }
            return false;
        }

        private static void removeDuplicateCapsulesExcept(View root, View keepCapsule) {
            if (!(root instanceof ViewGroup)) return;
            ViewGroup vg = (ViewGroup) root;
            for (int i = vg.getChildCount() - 1; i >= 0; i--) {
                View c = vg.getChildAt(i);
                if (c == keepCapsule) continue;
                if (CapsuleViewManager.isOurCapsuleView(c)) {
                    try { vg.removeViewAt(i); } catch (Throwable ignored) {}
                } else if (c instanceof ViewGroup) {
                    removeDuplicateCapsulesExcept(c, keepCapsule);
                }
            }
        }

        private static void removeStrayCapsulesOutside(ViewGroup root, View keepArea) {
            for (int i = root.getChildCount() - 1; i >= 0; i--) {
                View c = root.getChildAt(i);
                if (c == keepArea) continue;
                if (CapsuleViewManager.isOurCapsuleView(c)) {
                    try { root.removeViewAt(i); } catch (Throwable ignored) {}
                } else if (c instanceof ViewGroup) {
                    removeStrayCapsulesOutside((ViewGroup) c, keepArea);
                }
            }
        }

        private static void hookMethodOrSuper(Class<?> startClass, String methodName, HookBridge.HookCallback cb) {
            Class<?> c = startClass;
            int depth = 0;
            while (c != null && c != Object.class && depth < 5) {
                String cn = c.getName();
                if (cn.startsWith("android.") || cn.startsWith("java.") || cn.startsWith("androidx.")) {
                    return;
                }
                if (hasDeclaredMethod(c, methodName)) {
                    HookBridge.hookAllMethods(c, methodName, cb);
                    return;
                }
                c = c.getSuperclass();
                depth++;
            }
        }

        private static ViewGroup resolveSystemIconArea(ViewGroup sbView) {
            Object areaObj = HookBridge.getObjectField(sbView, "mSystemIconArea");
            if (areaObj instanceof ViewGroup) return (ViewGroup) areaObj;

            android.content.res.Resources res = sbView.getResources();
            for (String idName : new String[]{"system_icon_area", "system_icons", "status_bar_end_side_content"}) {
                int id = res.getIdentifier(idName, "id", "com.android.systemui");
                if (id != 0) {
                    View found = sbView.findViewById(id);
                    if (found instanceof ViewGroup) return (ViewGroup) found;
                }
            }
            Object batCont = HookBridge.getObjectField(sbView, "mStatusBatteryContainer");
            if (batCont instanceof View && ((View) batCont).getParent() instanceof ViewGroup) {
                ViewGroup p = (ViewGroup) ((View) batCont).getParent();
                if (p != sbView) return p;
            }
            Object iconsObj = HookBridge.getObjectField(sbView, "mStatusBarStatusIcons");
            if (iconsObj instanceof View && ((View) iconsObj).getParent() instanceof ViewGroup) {
                ViewGroup p = (ViewGroup) ((View) iconsObj).getParent();
                if (p != sbView) return p;
            }
            return null;
        }

        private static ViewGroup.LayoutParams buildConstraintEndLayoutParams(ViewGroup parent, float density, int marginEndDp) {
            try {
                Class<?> clpClass = Class.forName("androidx.constraintlayout.widget.ConstraintLayout$LayoutParams",
                        false, parent.getClass().getClassLoader());
                Object lp = clpClass.getConstructor(int.class, int.class)
                        .newInstance(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                int parentId = 0; // ConstraintLayout.LayoutParams.PARENT_ID == 0
                clpClass.getField("endToEnd").setInt(lp, parentId);
                clpClass.getField("topToTop").setInt(lp, parentId);
                clpClass.getField("bottomToBottom").setInt(lp, parentId);
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    ((ViewGroup.MarginLayoutParams) lp).setMarginEnd(Math.round(marginEndDp * density));
                }
                return (ViewGroup.LayoutParams) lp;
            } catch (Throwable ignored) {
                return null;
            }
        }

        private static boolean setField(Object target, String fieldName, Object value) {
            if (target == null || fieldName == null) return false;
            Class<?> c = target.getClass();
            int depth = 0;
            while (c != null && c != Object.class && depth < 6) {
                try {
                    java.lang.reflect.Field f = c.getDeclaredField(fieldName);
                    f.setAccessible(true);
                    f.set(target, value);
                    return true;
                } catch (Throwable ignored) {}
                c = c.getSuperclass();
                depth++;
            }
            return false;
        }

        private static boolean attachIntoStatusBatteryContainer(ViewGroup batContainer, ViewGroup sbRoot, HookContext ctx) {
            try {
                if (batContainer == null) return false;
                if (!batContainer.getClass().getName().contains("MiuiStatusBatteryContainer")) return false;
                // HyperOS 4 的桌面主状态栏、锁屏 (KeyguardStatusBarView)、控制中心 (ControlCenterFakeStatusIcons)
                // 均复用 MiuiStatusBatteryContainer；必须先待其挂入父树后再按所属区域独立分配 Tag，
                // 严禁锁屏/控制中心实例误删桌面主状态栏的 primaryView。
                if (sbRoot == null && batContainer.getParent() == null) return false;

                ctx.viewManager.loadSysuiCacheIfNeeded(batContainer.getContext());
                boolean inKeyguard = ctx.mountHelper.isInsideKeyguardHeader(batContainer);
                boolean inQs = !inKeyguard && ctx.mountHelper.isInsideQuickStatusBar(batContainer);
                boolean isHome = !inKeyguard && !inQs;

                if (inKeyguard && !ctx.viewManager.getConfig().showOnLockscreen) return false;
                if (inQs && !ctx.viewManager.getConfig().showOnQsHeader) return false;
                if (isHome && ctx.viewManager.isComposeHomeSlotMounted()) return false;

                String viewTag = inKeyguard ? CapsuleViewManager.KG_VIEW_TAG
                        : (inQs ? CapsuleViewManager.SHADE_VIEW_TAG : CapsuleViewManager.HOME_VIEW_TAG);

                Object origBatObj = HookBridge.getObjectField(batContainer, "mBattery");
                if (origBatObj instanceof View && !(origBatObj instanceof CircularStatusView)) {
                    ctx.mountHelper.enforceHiddenBatteryView((View) origBatObj);
                }
                // HyperOS 4 锁屏/状态栏电池容器内的 mStatusIcon 槽位可能残留隐藏原生信号/Wi-Fi 占位导致与网速之间出现空位，强制折叠清理
                Object statusIconObj = HookBridge.getObjectField(batContainer, "mStatusIcon");
                if (statusIconObj instanceof ViewGroup) {
                    ViewGroup siVg = (ViewGroup) statusIconObj;
                    ctx.mountHelper.purgeNativeChildrenRecursive(siVg);
                    siVg.requestLayout();
                }
                if (inKeyguard && batContainer.getParent() instanceof ViewGroup) {
                    ViewGroup kgParent = (ViewGroup) batContainer.getParent();
                    ctx.mountHelper.purgeNativeChildrenRecursive(kgParent);
                    kgParent.requestLayout();
                }

                View existing = ViewMountHelper.findExistingCapsuleView(batContainer);
                if (existing instanceof CircularStatusView) {
                    CircularStatusView cv = (CircularStatusView) existing;
                    if (!viewTag.equals(cv.getTag())) {
                        cv.setTag(viewTag);
                        cv.tintColor = ctx.viewManager.resolveTintForTag(viewTag);
                        cv.postInvalidate();
                    }
                    if (origBatObj != cv) {
                        setField(batContainer, "mBattery", cv);
                    }
                    setField(batContainer, "mIsHideBattery", Boolean.FALSE);
                    if (isHome && cv.getVisibility() != View.VISIBLE && !ctx.viewManager.isKeyguardShowing()) {
                        cv.setVisibility(View.VISIBLE);
                    }
                    if (isHome) {
                        if (sbRoot != null) {
                            removeStrayCapsulesOutside(sbRoot, batContainer);
                        }
                        ctx.viewManager.setPrimaryView(cv);
                    } else if (inKeyguard) {
                        ctx.viewManager.enforceSingleKeyguardCapsule(cv);
                    }
                    batContainer.requestLayout();
                    return true;
                }

                // 仅桌面主状态栏实例允许清理外部残留的桌面主胶囊，绝不误拆锁屏或控制中心胶囊
                if (isHome) {
                    if (sbRoot != null) {
                        removeStrayCapsulesOutside(sbRoot, batContainer);
                    }
                    CircularStatusView oldPrimary = ctx.viewManager.getPrimaryView();
                    if (oldPrimary != null
                            && CapsuleViewManager.HOME_VIEW_TAG.equals(oldPrimary.getTag())
                            && !isDescendantOf(oldPrimary, batContainer)
                            && oldPrimary.getParent() instanceof ViewGroup) {
                        try { ((ViewGroup) oldPrimary.getParent()).removeView(oldPrimary); } catch (Throwable ignored) {}
                    }
                }

                batContainer.setClipChildren(false);
                batContainer.setClipToPadding(false);
                ViewParent bp = batContainer.getParent();
                for (int i = 0; i < 2 && bp instanceof ViewGroup; i++) {
                    ((ViewGroup) bp).setClipChildren(false);
                    ((ViewGroup) bp).setClipToPadding(false);
                    bp = bp.getParent();
                }

                ctx.viewManager.ensureControlReceiver(batContainer.getContext());
                CircularStatusView cv = ctx.viewManager.createConfiguredView(
                        batContainer.getContext(), viewTag);
                float density = batContainer.getResources().getDisplayMetrics().density;
                ViewGroup.MarginLayoutParams mlp = new ViewGroup.MarginLayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                mlp.setMarginStart(Math.round(4f * density));
                mlp.setMarginEnd(0);

                batContainer.addView(cv, mlp);
                boolean swapped = setField(batContainer, "mBattery", cv);
                setField(batContainer, "mIsHideBattery", Boolean.FALSE);
                batContainer.requestLayout();

                HookBridge.log("CapsuleBar HYPER4-BATTERY-SLOT attached tag=" + viewTag
                        + " swapped=" + swapped
                        + " w=" + batContainer.getWidth() + " h=" + batContainer.getHeight());
                if (isHome) {
                    ctx.viewManager.setPrimaryView(cv);
                }
                ctx.viewManager.registerAndBindView(batContainer.getContext(), cv);
                return swapped;
            } catch (Throwable t) {
                HookBridge.log("CapsuleBar HYPER4-BATTERY-SLOT err: " + t);
                return false;
            }
        }

        private static void ensureHomeCapsuleInsideSystemIconArea(ViewGroup sbView, HookContext ctx) {
            try {
                if (sbView == null || ctx.viewManager.isComposeHomeSlotMounted()) return;
                // HyperOS 4 优先直接接管 MiuiStatusBatteryContainer.mBattery 槽位
                Object batContDirect = HookBridge.getObjectField(sbView, "mStatusBatteryContainer");
                if (!(batContDirect instanceof ViewGroup)) {
                    View foundBatCont = ViewMountHelper.findViewByClassName(sbView,
                            "com.android.systemui.statusbar.views.MiuiStatusBatteryContainer");
                    if (foundBatCont instanceof ViewGroup) batContDirect = foundBatCont;
                }
                if (batContDirect instanceof ViewGroup) {
                    if (attachIntoStatusBatteryContainer((ViewGroup) batContDirect, sbView, ctx)) {
                        return;
                    }
                }
                ViewGroup systemIconArea = resolveSystemIconArea(sbView);
                if (systemIconArea == null) {
                    HookBridge.log("CapsuleBar MIUI-HOME-DIAG no systemIconArea in " + sbView.getClass().getName());
                    return;
                }

                ctx.viewManager.loadSysuiCacheIfNeeded(sbView.getContext());
                ctx.mountHelper.purgeNativeChildrenRecursive(systemIconArea);

                // 清理任何误挂在 MiuiPhoneStatusBarView 外层（mSystemIconArea 之外）的残留胶囊
                removeStrayCapsulesOutside(sbView, systemIconArea);

                // HyperOS 4 的 MiuiStatusBatteryContainer.onMeasure/onLayout 仅排版 mBattery/mHomePrivacyContainer/mStatusIcon，
                // 任何直接加进它的子 View 都会是 0x0 不可见；且其内部 mHomePrivacyContainer 为 GONE 态 LinearLayout，绝不能误挂载进去。
                ViewGroup target = null;
                View insertAfterAnchor = null;
                Object batContObj = HookBridge.getObjectField(sbView, "mStatusBatteryContainer");
                if (ctx.mountHelper.isSafeHorizontalLinearLayout(systemIconArea)
                        && !ctx.mountHelper.isPrivacyContainer(systemIconArea)
                        && systemIconArea.getVisibility() != View.GONE) {
                    target = systemIconArea;
                    if (batContObj instanceof View && ((View) batContObj).getParent() == systemIconArea) {
                        insertAfterAnchor = (View) batContObj;
                    }
                }
                if (target == null && batContObj instanceof View) {
                    ViewParent bp = ((View) batContObj).getParent();
                    if (bp instanceof ViewGroup && ctx.mountHelper.isSafeHorizontalLinearLayout((View) bp)
                            && !ctx.mountHelper.isPrivacyContainer((View) bp)
                            && ((View) bp).getVisibility() != View.GONE) {
                        target = (ViewGroup) bp;
                        insertAfterAnchor = (View) batContObj;
                    }
                }
                if (target == null) {
                    LinearLayout safe = ctx.mountHelper.findSafeHorizontalLinearLayout(systemIconArea);
                    if (safe != null) target = safe;
                }
                if (target == null && !ctx.mountHelper.isExcludedContainer(systemIconArea)
                        && systemIconArea.getVisibility() != View.GONE) {
                    target = systemIconArea;
                }
                if (target == null && systemIconArea.getParent() instanceof ViewGroup) {
                    ViewGroup sp = (ViewGroup) systemIconArea.getParent();
                    if (ctx.mountHelper.isSafeHorizontalLinearLayout(sp) && sp.getVisibility() != View.GONE) {
                        target = sp;
                        insertAfterAnchor = systemIconArea;
                    }
                }
                if (target == null) return;
                ViewGroup keepArea = isDescendantOf(target, systemIconArea) ? systemIconArea : target;
                removeStrayCapsulesOutside(sbView, keepArea);

                boolean isHyper4 = HookBridge.getObjectField(sbView, "mStatusBatteryContainer") != null
                        || ViewMountHelper.findViewByClassName(sbView,
                                "com.android.systemui.statusbar.views.MiuiStatusBatteryContainer") != null;
                View existingInArea = ViewMountHelper.findExistingCapsuleView(keepArea);
                if (existingInArea instanceof CircularStatusView) {
                    CircularStatusView existingCv = (CircularStatusView) existingInArea;
                    if (!isHyper4 && existingCv.baseEndMarginDp != 8) {
                        existingCv.baseEndMarginDp = 8;
                        existingCv.syncOffsetXLayout();
                    }
                    if (existingCv.getVisibility() != View.VISIBLE && !ctx.viewManager.isKeyguardShowing()) {
                        existingCv.setVisibility(View.VISIBLE);
                    }
                    ctx.viewManager.setPrimaryView(existingCv);
                    return;
                }

                // 若已有 primaryView 挂在外部非 mSystemIconArea 容器，移除它避免双胶囊
                CircularStatusView oldPrimary = ctx.viewManager.getPrimaryView();
                if (oldPrimary != null && !isDescendantOf(oldPrimary, keepArea)
                        && oldPrimary.getParent() instanceof ViewGroup) {
                    try { ((ViewGroup) oldPrimary.getParent()).removeView(oldPrimary); } catch (Throwable ignored) {}
                }

                target.setClipChildren(false);
                target.setClipToPadding(false);
                systemIconArea.setClipChildren(false);
                systemIconArea.setClipToPadding(false);

                ctx.viewManager.ensureControlReceiver(target.getContext());
                CircularStatusView cv = ctx.viewManager.createConfiguredView(
                        target.getContext(), CapsuleViewManager.HOME_VIEW_TAG);
                float density = target.getResources().getDisplayMetrics().density;
                if (!isHyper4) {
                    // MIUI 14 主状态栏 mSystemIconArea 右内边距小于锁屏，补足 8dp 右边距对齐锁屏位置
                    cv.baseEndMarginDp = 8;
                }

                if (target instanceof LinearLayout) {
                    LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );
                    llp.gravity = Gravity.CENTER_VERTICAL;
                    llp.setMarginStart((int) (2 * density));
                    llp.setMarginEnd((int) (2 * density));
                    int anchorIdx = (insertAfterAnchor != null) ? target.indexOfChild(insertAfterAnchor) : -1;
                    if (anchorIdx >= 0 && anchorIdx < target.getChildCount()) {
                        target.addView(cv, anchorIdx + 1, llp);
                    } else {
                        target.addView(cv, llp);
                    }
                    cv.syncOffsetXLayout();
                } else if (target instanceof FrameLayout) {
                    FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );
                    flp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
                    if (!isHyper4) flp.setMarginEnd((int) (14 * density));
                    target.addView(cv, flp);
                } else if (target instanceof RelativeLayout) {
                    RelativeLayout.LayoutParams rlp = new RelativeLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );
                    rlp.addRule(RelativeLayout.ALIGN_PARENT_END);
                    rlp.addRule(RelativeLayout.CENTER_VERTICAL);
                    rlp.setMarginEnd((int) ((isHyper4 ? 6 : 14) * density));
                    target.addView(cv, rlp);
                } else if (target.getClass().getName().contains("ConstraintLayout")) {
                    ViewGroup.LayoutParams clp = buildConstraintEndLayoutParams(target, density, isHyper4 ? 6 : 14);
                    if (clp != null) {
                        target.addView(cv, clp);
                    } else {
                        target.addView(cv, new ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                        ));
                    }
                } else {
                    target.addView(cv, new ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    ));
                }

                HookBridge.log("CapsuleBar MIUI-HOME attached target=" + target.getClass().getName()
                        + " area=" + systemIconArea.getClass().getName()
                        + " isHyper4=" + isHyper4 + " vis=" + target.getVisibility());
                ctx.viewManager.setPrimaryView(cv);
                ctx.viewManager.registerAndBindView(target.getContext(), cv);
            } catch (Throwable t) {
                HookBridge.log("CapsuleBar MiuiHomeArea err: " + t);
            }
        }
    }
}
