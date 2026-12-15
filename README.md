# CapsuleBar（状态栏聚合胶囊）

基于 **Modern Xposed API 101+**（`libxposed`）开发的通用 Android 状态栏聚合胶囊模块，将系统状态栏右侧的电池、信号与网络图标聚合成一枚极简胶囊或开放圆环，支持多 ROM 派系独立适配、快捷手势与深浅自适应反色。

## ✨ 核心特性

- **双形态自由切换**：支持「经典胶囊」与「开放圆环」两种显示样式，支持电量数字、单/双卡信号点阵、`4G/5G` 网络制式与流量指示。
- **精细化布局与配色**：支持 `60%–150%` 整体缩放、`±36dp` 水平微调与 `±12dp` 垂直微调；支持系统莫奈取色（Material You）或自定义充电、低电量、省电模式强调色。
- **多区域独立接管**：支持按需开启桌面状态栏、锁屏状态栏与下拉通知栏/控制中心接管，设置页支持一键重启 SystemUI 实时生效。
- **胶囊快捷手势**：支持单击与长按手势绑定，快速触发省电模式、快捷磁贴（QS Tile）等常用系统操作。
- **现代化架构**：完全基于 `libxposed` API 101+ 与 `META-INF/xposed/` 标准元数据构建，无旧版 `legacy` 接口警告。

## 📱 派系适配架构（v6.0）

模块采用**派系自动探测与隔离架构**，根据 SystemUI 特征类精准匹配对应实现，互不干扰：

| 派系 | 适配系统 | 核心机制 |
| :--- | :--- | :--- |
| `HyperOsFamily` | **HyperOS 3 / 4** | 原生接管 `MiuiStatusBatteryContainer` 槽位与 Folme 显隐防恢复 |
| `MiuiFamily` | **MIUI 13 / 14** | 适配 `MiuiPhoneStatusBarView`、通知栏与控制中心顶栏挂载及去重 |
| `OplusFamily` | **ColorOS 16–17 / OxygenOS / Realme UI** | 适配分离式控制中心、通知页顶栏宽度重算与锁屏状态栏去重 |
| `AospComposeFamily` | **Android 17+ Compose（Pixel 等）** | Hook `StatusBarRootKt`、`UnifiedBatteryKt` 与 `ShadeHeaderKt` 原位嵌入 |
| `AospViewFamily` | **Evolution X / LineageOS / 类原生** | 通用 View 体系状态栏、锁屏与下拉顶栏适配 |

## 🛠️ 使用说明

1. 安装 `CapsuleBar` 并在 **LSPosed** 中启用模块。
2. 作用域**仅勾选「系统界面（SystemUI）」**（`com.android.systemui`）。
3. 打开模块设置页调整样式、位置与覆盖区域，点击右上角「重启 SystemUI」即可生效。

## 📦 本地编译（Termux）

在 Termux 中配置好 `android-35` SDK 与 `r8.jar` / `aapt2` / `apksigner` 后，进入源码根目录执行：

```bash
bash BUILD.sh
```

编译产物位于 `build/CapsuleBar-v6.0.apk`，并会自动同步复制到 `/storage/emulated/0/Download/CapsuleBar-v6.0.apk`。

---

# CapsuleBar

A universal Android status bar aggregation module built on **Modern Xposed API 101+** (`libxposed`). It merges battery, cellular signal, and Wi-Fi/mobile data indicators into a clean capsule or open-ring indicator with per-ROM family isolation, gesture shortcuts, and adaptive tinting.

## ✨ Features

- **Two Visual Styles**: Switch between **Classic Capsule** and **Open-Bottom Ring**, with battery percentage, single/dual-SIM signal dots, and `4G/5G` / mobile data indicators.
- **Fine-Grained Layout & Colors**: `60%–150%` scaling, `±36dp` X-axis and `±12dp` Y-axis offsets, plus System Monet or custom hex accent colors for charging, low battery, and power saver states.
- **Multi-Surface Coverage**: Independent toggles for Home Status Bar, Lockscreen, and Notification Shade / Control Center headers, with a built-in one-tap **Restart SystemUI** button.
- **Gesture Shortcuts**: Bind tap and long-press gestures on the capsule to trigger system actions such as Power Saver or Quick Settings tiles.
- **Modern Xposed API 101+**: Uses `META-INF/xposed/` metadata and `libxposed` interfaces with zero legacy API deprecation warnings.

## 📱 ROM Family Architecture (v6.0)

`CapsuleBar` detects SystemUI classes at runtime and routes hooks into isolated ROM families:

| Family | Target ROMs | Highlights |
| :--- | :--- | :--- |
| `HyperOsFamily` | **HyperOS 3 / 4** | Native `MiuiStatusBatteryContainer` slot takeover & Folme visibility guard |
| `MiuiFamily` | **MIUI 13 / 14** | `MiuiPhoneStatusBarView`, notification header & Control Center alignment |
| `OplusFamily` | **ColorOS 16–17 / OxygenOS / Realme UI** | Split-shade width expansion, ConstraintLayout header & lockscreen deduplication |
| `AospComposeFamily` | **Android 17+ Compose (Pixel, etc.)** | In-place Compose interop via `StatusBarRootKt`, `UnifiedBatteryKt` & `ShadeHeaderKt` |
| `AospViewFamily` | **Evolution X / LineageOS / AOSP** | Baseline View-based SystemUI status bar, keyguard & QS header support |

## 🛠️ Usage

1. Install **CapsuleBar** and enable it in **LSPosed**.
2. Select **System UI** (`com.android.systemui`) only in the module scope.
3. Configure your preferred style, offsets, and covered areas in the settings app, then tap **Restart SystemUI**.

## 📦 Build (Termux)

With Android SDK (`android-35`), `aapt2`, `r8.jar`, `zipalign`, and `apksigner` configured, run from the project root:

```bash
bash BUILD.sh
```

The signed APK is generated at `build/CapsuleBar-v6.0.apk` and copied to `/storage/emulated/0/Download/CapsuleBar-v6.0.apk`.
