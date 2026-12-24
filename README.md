# CapsuleBar

<p align="center">
  <strong>Android 状态栏聚合胶囊 & 圆环 Xposed 模块 · Modern Xposed API 101+</strong><br>
  <em>An all-in-one Android status bar capsule & ring Xposed module built on Modern Xposed API 101+ (libxposed)</em>
</p>

<p align="center">
  <img alt="Version" src="https://img.shields.io/badge/version-v8.0-blue?style=flat-square">
  <img alt="Android" src="https://img.shields.io/badge/Android-12--17-green?style=flat-square">
  <img alt="Xposed API" src="https://img.shields.io/badge/Xposed-API%20101%2B-purple?style=flat-square">
  <img alt="License" src="https://img.shields.io/badge/License-MIT-orange?style=flat-square">
</p>

[简体中文](#简体中文) | [English](#english)

---

## 简体中文

**CapsuleBar** 是一款基于 **Modern Xposed API 101+（`libxposed`）** 构建的 Android 状态栏聚合模块，将电量进度、信号点阵、网络状态与常用状态图标收束为简洁统一的**经典胶囊**或**圆环样式**，并内置纯原生 Framework 实现的 **Material 3 Expressive** 设置界面（零 Jetpack / MaterialX 依赖，安装包轻量精简）。

### v8.0 圣诞特别版更新亮点

- **新增魅族 Flyme 12.7+ 独立适配分流（`FlymeFamily`）**：专门处理 `MzBatteryMeterView` / `FlymeBatteryMeterView` 与相机胶囊联动，严格排除息屏显示（`AODBatteryView`）与系统信息视图。
- **OriginOS Wi-Fi 信号格数修正**：按设备 `WifiManager.getMaxSignalLevel()` 动态归一化 Wi-Fi 信号强度，修复部分 OriginOS 机型信号满格显示偏低的问题。
- **HyperOS 插件顶栏适配与顶边下拉修复**：合并独立 `HyperOsPluginHeaderAdapter` 适配插件架构下的控制中心窗口与顶栏（感谢 `@xbebhxx3`）；优化胶囊触摸事件分发，顶边 6dp 区域及向下滑动手势直接透传系统，未绑定手势时彻底释放点击拦截。
- **跨平台一键构建脚本（`BUILD.sh`）**：自动探测 Termux / Linux / macOS 的 Android SDK 与版本信息，同时兼容 `d8` 与 `r8.jar` 并新增 `.gitignore`。
- **更灵活的胶囊显示控制**：
  - 新增 **「显示 Wi-Fi 图标」** 与 **「显示信号点阵」** 独立开关，按需精简元素。
  - 新增 **「无 SIM 卡底部显示电量%」** 选项（仅在真正无卡时生效，插卡隐藏信号点阵不会误触发）。
  - 重写胶囊 **真实自适应宽度计算**，隐藏分隔点或仅保留少量项目时宽度自动紧致居中。
- **圣诞特别版（零权限飘雪 + 5 个互动彩蛋）**：设置页内置轻量级飘雪动画与右下角 `🎄 0/5` 彩蛋指南（含 5 个线索谜面与三级确认防剧透攻略），所有彩蛋触发后均先弹窗询问，绝不自动覆盖现有配置。
- **特别鸣谢**：赞赏页新增「特别鸣谢」卡片，致谢所有支持开发的伙伴；关于页补充所有核心维护者主页。

### 核心特性

- **双形态自由切换**
  - **经典胶囊（Classic Capsule）**：外圈电量进度条（支持充电波浪进度动画），真实自适应宽度，内部支持自由组合 2–6 项状态内容（网络/Wi-Fi/蜂窝制式、电量百分比、充电功率含双电芯开关、实时上下行网速含自动缩放、蓝牙、NFC、响铃/静音/震动、闹钟、定位、勿扰、热点、电池温度、飞行模式），上下边单卡/双卡 4G/5G 信号点阵并区分当前数据卡。
  - **圆环样式（Ring Style）**：顶部连通粗圆角电量进度环 + 底部宽开口弧形信号点阵（单卡单弧 / 双卡内外双弧），中央支持自定义显示图标或大号电量百分比，未在圆环内显示的原生状态栏图标自动释放还原。
- **深度视觉与字体定制**
  - **4 种配色方案**：莫奈动态取色（跨色相）、Pixel 莫奈（绿/黄/红经典电量配色 + 莫奈快充强调色）、自定义色值（支持 6/8 位 HEX 与透明度滑块及高对比预设）、纯系统原色。
  - **原生字体同步与字重调节**：四级回退自动捕获当前 ROM 状态栏时钟字体，支持 `400–900` 字重滑块、整体缩放（`60%–150%`）、内部图标与文字缩放、X/Y 坐标微调及低亮度自动反色填充。
  - **防烧屏微偏移**：`onDraw` 级极小幅度轨道微移（默认开启，可手动开关），兼顾 OLED 屏幕保护。
- **快捷手势与磁贴联动**
  - 支持对胶囊/圆环绑定单击、双击、长按、滑动手势，直接触发系统快捷操作或设备已有的任意下拉快捷磁贴（支持定位/GPS、锁屏、截屏等）。
  - 支持自定义是否在锁屏状态栏与下拉控制中心顶栏显示，息屏显示（AOD）自动豁免。
- **多系统与 Android 17 适配**
  - 模块化分流架构，兼容 **Android 12–17**：
    - **Pixel / 类原生 Android 16–17 Compose 状态栏**（`AospComposeFamily`，覆盖 12 类 `IconViewModel` 与动态 `getBlockedSlots`）
    - **AOSP / LineageOS / Evolution X**（`AospViewFamily`）
    - **ColorOS / OxygenOS / Realme UI**（`OplusFamily`）
    - **Xiaomi HyperOS**（`HyperOsFamily`）与 **MIUI 13/14**（`MiuiFamily`）
    - **vivo OriginOS**（`OriginOsFamily`）
    - **Meizu Flyme 12.7+**（`FlymeFamily`）

### 使用方法

1. 安装 `CapsuleBar` APK，在 LSPosed 等支持 **Modern Xposed API 101+** 的框架中启用模块，作用域仅勾选 **系统界面（`com.android.systemui`）**。
2. 打开 CapsuleBar 设置页，按需调整样式、显示项、配色、字重与快捷手势；点击右上角 **「重启 SystemUI」** 或重启设备使更改完整生效。
3. 模块配置支持实时同步；如在设置中隐藏了桌面图标，仍可从 LSPosed 模块列表直接进入设置页。

### Termux 一键本地编译

项目无需 Android Studio 或 Gradle，直接通过 `aapt2` + `javac` + `d8` 即可在手机 Termux 中秒级编译打包：

```bash
cd /你的解压路径/CapsuleBar-src-v114-v8.0
bash BUILD.sh
```

### 反馈与交流

- **问题反馈 / 机型适配提交**：[Tally 反馈表单](https://tally.so/r/9N1BlK) 或直接提交 [GitHub Issues](https://github.com/MOUAJMD/CapsuleBar/issues)
- **酷安动态**：`@C_AJMD_W`

### 开发者与贡献者

- **[@MOUAJMD](https://github.com/MOUAJMD)**（酷安 `@C_AJMD_W`）— 项目作者与核心维护
- **[@uuuddddl](https://github.com/uuuddddl)** — OxygenOS / ColorOS 适配维护
- **[@LntanoMinecraft](https://github.com/LntanoMinecraft)**（Lntano N_Station）— Android 17 / Pixel 适配维护与视觉优化
- **[@xbebhxx3](https://github.com/xbebhxx3)** — HyperOS 适配维护

### 自愿赞助

CapsuleBar 永久免费开源、无任何付费墙或功能解锁限制。如果你喜欢这个项目，欢迎请作者喝一杯冰美式：

- **爱发电**：[https://afdian.com/a/MOUAJMD](https://afdian.com/a/MOUAJMD)

### 免责声明

玩机有风险，作者仅保证软件不会故意留下后门或恶性 Bug；因不同机型、ROM 魔改或系统版本差异造成的问题，作者概不负责。使用前请做好数据备份并了解救砖方式。

### 开源协议

本项目基于 [MIT License](LICENSE) 开源。

---

## English

**CapsuleBar** is a modern Android status bar Xposed module built on **Modern Xposed API 101+ (`libxposed`)**. It consolidates battery progress, cellular signal dots, network indicators, and status icons into a clean **Classic Capsule** or **Ring Style** pill, paired with a pure Android Framework **Material 3 Expressive** settings UI (zero Jetpack/MaterialX dependencies for a minimal APK footprint).

### What's New in v8.0 (Christmas Special Edition)

- **Flyme 12.7+ Dedicated Family (`FlymeFamily`)**: Native handling for `MzBatteryMeterView` / `FlymeBatteryMeterView` and camera state guards, while strictly excluding AOD views.
- **OriginOS Wi-Fi Level Fix**: Dynamically normalizes Wi-Fi signal levels using `WifiManager.getMaxSignalLevel()`.
- **HyperOS Plugin Header Adapter & Top-Edge Shade Fix**: Added `HyperOsPluginHeaderAdapter` for plugin-based Control Center headers (thanks to `@xbebhxx3`), plus top-edge (6dp) / downward-drag touch pass-through and zero-gesture click release.
- **Cross-Platform `BUILD.sh` & `.gitignore`**: Auto-detects Android SDK on Termux, Linux, and macOS with both `d8` and `r8.jar` support.
- **Finer Display Controls & True Adaptive Width**: Independent toggles for Wi-Fi icon and signal dots, optional bottom battery percentage when no SIM is inserted, and accurate item-based adaptive capsule width.
- **Christmas Special Edition**: Lightweight zero-permission snowfall overlay, 5 interactive easter eggs with opt-in dialogs (never overwriting user configs), and a 3-step spoiler-protected guide.

### Quick Start

1. Install the `CapsuleBar` APK and enable it in LSPosed (or any **Modern Xposed API 101+** framework) with scope set to **System UI (`com.android.systemui`)**.
2. Open CapsuleBar to configure style, slots, colors, typography, and gestures, then tap **Restart SystemUI** (or reboot).

### Building in Termux

No Gradle or Android Studio required—build directly on-device with `aapt2`, `javac`, and `d8`:

```bash
cd /path/to/CapsuleBar-src-v114-v8.0
bash BUILD.sh
```

### Contributors & Support

- **[@MOUAJMD](https://github.com/MOUAJMD)** — Project Author & Core Maintainer
- **[@uuuddddl](https://github.com/uuuddddl)** — OxygenOS / ColorOS Maintainer
- **[@LntanoMinecraft](https://github.com/LntanoMinecraft)** (Lntano N_Station) — Android 17 / Pixel Maintainer & Visual Polish
- **[@xbebhxx3](https://github.com/xbebhxx3)** — HyperOS Maintainer
- **Bug Reports & Device Feedback**: [Tally Feedback Form](https://tally.so/r/9N1BlK) / [GitHub Issues](https://github.com/MOUAJMD/CapsuleBar/issues)
- **Voluntary Support**: CapsuleBar is 100% free and open-source with no paywalls. Voluntary tips are welcome on [Afdian](https://afdian.com/a/MOUAJMD).

### Disclaimer

System modification carries inherent risks. The authors only guarantee that no intentional backdoors or malicious bugs are included and assume no responsibility for issues caused by specific devices, custom ROMs, or system updates.

### License

Licensed under the [MIT License](LICENSE).