# CapsuleBar

<p align="center">
  <strong>Android 状态栏聚合胶囊 & 圆环 Xposed 模块 · Modern Xposed API 101+</strong><br>
  <em>An all-in-one Android status bar capsule & ring Xposed module built on Modern Xposed API 101+ (libxposed)</em>
</p>

<p align="center">
  <img alt="Android" src="https://img.shields.io/badge/Android-12--17-green?style=flat-square">
  <img alt="Xposed API" src="https://img.shields.io/badge/Xposed-API%20101%2B-purple?style=flat-square">
  <img alt="UI" src="https://img.shields.io/badge/UI-Material%203%20Expressive-teal?style=flat-square">
  <img alt="License" src="https://img.shields.io/badge/License-MIT-orange?style=flat-square">
</p>

[简体中文](#简体中文) | [English](#english)

---

## 简体中文

**CapsuleBar** 是一款基于 **Modern Xposed API 101+（`libxposed`）** 构建的开源 Android 状态栏聚合模块。它能够将系统状态栏右侧原本零散的电池、信号、网络与常用状态图标，收束为一枚简洁、克制且高度可定制的**胶囊**或**圆环**组件。

整个模块采用纯 Android Framework 原生绘制与 **Material 3 Expressive** 设置界面，零 Jetpack / MaterialX 第三方大依赖，体积小巧、配置实时同步，适配 **Android 12–17** 及多款主流定制系统。

### 核心特性

- **双形态布局自由切换**
  - **经典胶囊（Classic Capsule）**：外圈展示实时电量进度条（支持充电波浪进度动画），基于真实内容宽度自适应伸缩；内部可自由组合并排序多项状态内容（网络制式、Wi-Fi、电量百分比、充放电功率含双电芯适配、实时上下行网速、蓝牙、NFC、响铃/静音/震动、闹钟、定位、勿扰、热点、电池温度、飞行模式等）；上下边提供单卡/双卡信号点阵，并支持区分主数据卡、独立开关 Wi-Fi/信号点阵以及无 SIM 卡时底部显示电量百分比。
  - **圆环样式（Ring Style）**：提供开放弧形圆环与完整闭合正圆两种风格，顶部为电量进度环、底部为信号点阵，中央可自定义显示大号电量数字或常用状态图标；未收纳进圆环的原生系统图标自动释放还原，避免信息丢失。
- **深度视觉、字体与防烧屏定制**
  - **多套配色模式**：支持莫奈动态取色、Pixel 经典电量莫奈配色、自由自定义 HEX 色值（含透明度与高对比预设）以及纯系统原生反色，自动适配状态栏与锁屏明暗变化。
  - **原生字体同步与精细排版**：自动捕获当前系统状态栏时钟字体，支持字重调节（`400–900`）、整体缩放（`60%–150%`）、内部图标与文字等比缩放、X/Y 坐标微调以及深色填充自动反色。
  - **OLED 防烧屏保护**：内置绘制级微小轨道偏移机制，降低状态栏常亮线条的局部烧屏风险。
- **快捷手势与系统磁贴联动**
  - 支持为胶囊/圆环绑定单击、双击、长按、滑动等交互手势，可直接执行常用系统操作，或直接调用设备下拉面板中已有的任意快捷磁贴（如定位、锁屏、截屏等）。
  - 支持独立控制锁屏状态栏与下拉控制中心顶栏的显示覆盖，息屏显示（AOD）自动豁免。
- **模块化多 ROM 分流架构**
  - 针对不同系统状态栏架构独立分流适配，覆盖 **Android 12–17**：
    - **Pixel / 类原生 Android 16–17 Compose 状态栏**（`AospComposeFamily`）
    - **AOSP / LineageOS / Evolution X**（`AospViewFamily`）
    - **ColorOS / OxygenOS / Realme UI**（`OplusFamily`）
    - **Xiaomi HyperOS**（`HyperOsFamily`，含插件顶栏适配）与 **MIUI 13/14**（`MiuiFamily`）
    - **vivo OriginOS**（`OriginOsFamily`）
    - **Samsung One UI**（`OneUiFamily`）
    - **Meizu Flyme 12.7+**（`FlymeFamily`）
    - **Nubia / MyOS**（`NubiaFamily`）

### 安装与使用

1. 安装 `CapsuleBar` APK，并在 LSPosed 等支持 **Modern Xposed API 101+** 的框架中启用模块。
2. 在模块作用域中勾选 **系统界面（`com.android.systemui`）**。
3. 打开 CapsuleBar 设置页，按需配置形态、显示项、配色、字重与快捷手势；点击右上角 **「重启 SystemUI」** 或重启设备即可生效。
4. 若在设置中开启了「隐藏桌面图标」，后续仍可直接从 LSPosed 模块列表进入设置界面。

### 本地编译

项目不依赖 Android Studio 或 Gradle，通过 `aapt2` + `javac` + `d8`/`r8` 即可在 **Termux、Linux 或 macOS** 环境下快速完成编译与签名打包：

```bash
git clone https://github.com/MOUAJMD/CapsuleBar.git
cd CapsuleBar
bash BUILD.sh
```

### 反馈与交流

- **Bug 反馈 / 机型适配提交**：[Tally 反馈表单](https://tally.so/r/9N1BlK) 或直接提交 [GitHub Issues](https://github.com/MOUAJMD/CapsuleBar/issues)
- **酷安动态**：`@C_AJMD_W`

### 维护者与贡献者

- **[@MOUAJMD](https://github.com/MOUAJMD)**（酷安 `@C_AJMD_W`）— 项目作者与核心维护
- **[@uuuddddl](https://github.com/uuuddddl)** — OxygenOS / ColorOS 适配维护
- **[@LntanoMinecraft](https://github.com/LntanoMinecraft)**（Lntano N_Station）— Android 17 / Pixel 适配维护与视觉优化
- **[@xbebhxx3](https://github.com/xbebhxx3)** — HyperOS 适配维护

### 自愿赞助

CapsuleBar 永久免费开源，无任何付费墙或功能限制。如果这个小工具对你有帮助，欢迎自愿请作者喝一杯冰美式：

- **爱发电**：[https://afdian.com/a/MOUAJMD](https://afdian.com/a/MOUAJMD)

### 免责声明

玩机有风险，作者仅保证软件不会故意留下后门或恶性 Bug；使用后因为机型不同、系统版本差异等造成的问题，作者概不负责。使用前请做好数据备份并了解救砖方式。

### 开源协议

本项目基于 [MIT License](LICENSE) 开源。

---

## English

**CapsuleBar** is an open-source Android status bar Xposed module built on **Modern Xposed API 101+ (`libxposed`)**. It consolidates fragmented system status icons—battery, cellular signal, network indicators, and everyday status toggles—into a single, clean **Capsule** or **Ring** indicator.

Built entirely with native Android Framework drawing and a zero-dependency **Material 3 Expressive** settings UI (no Jetpack or MaterialX bloat), CapsuleBar keeps a minimal APK footprint while supporting **Android 12–17** across major stock and OEM ROMs.

### Key Features

- **Dual Styles: Classic Capsule & Ring**
  - **Classic Capsule**: Outer battery progress track (with optional charging wave animation) and true content-driven adaptive width. Freely choose and reorder internal status slots (cellular/Wi-Fi indicators, battery percentage, power/wattage with dual-cell support, real-time network speed, Bluetooth, NFC, ringer mode, alarm, location, DND, hotspot, battery temperature, airplane mode, etc.) alongside dual-SIM signal dots and an optional no-SIM bottom battery readout.
  - **Ring Style**: Choose between an open-arc ring or a closed full circle with a customizable center readout (battery percentage or status icon). Native system icons not shown inside the ring are automatically restored.
- **Visual, Typography & Burn-In Controls**
  - **Flexible Color Modes**: Dynamic Monet theming, Pixel-style battery Monet colors, custom HEX colors with opacity presets, and native system tinting with automatic status bar and lockscreen dark/light contrast adaptation.
  - **Native Font Sync & Layout Tuning**: Automatically mirrors your ROM's status bar clock typeface with adjustable font weight (`400–900`), overall scale (`60%–150%`), inner icon/text scaling, X/Y offset tuning, and contrast-aware fills.
  - **OLED Burn-In Protection**: Subtle `onDraw`-level pixel shifting to reduce static outline burn-in.
- **Gestures & Quick Settings Tile Integration**
  - Bind single-tap, double-tap, long-press, or swipe gestures on the capsule/ring to trigger system actions or any existing Quick Settings tile on your device (such as Location, Lock Screen, Screenshot, etc.).
  - Independent toggles for lockscreen and Quick Settings header coverage, with automatic Always-On Display (AOD) exclusion.
- **Modular Multi-ROM Architecture (Android 12–17)**
  - Dedicated ROM families for clean isolation and maintenance:
    - **Pixel / AOSP Android 16–17 Compose Status Bar** (`AospComposeFamily`)
    - **AOSP / LineageOS / Evolution X** (`AospViewFamily`)
    - **ColorOS / OxygenOS / Realme UI** (`OplusFamily`)
    - **Xiaomi HyperOS** (`HyperOsFamily`, including plugin header support) & **MIUI 13/14** (`MiuiFamily`)
    - **vivo OriginOS** (`OriginOsFamily`)
    - **Samsung One UI** (`OneUiFamily`)
    - **Meizu Flyme 12.7+** (`FlymeFamily`)
    - **Nubia / MyOS** (`NubiaFamily`)

### Quick Start

1. Install the `CapsuleBar` APK and enable it in LSPosed (or any framework supporting **Modern Xposed API 101+**).
2. Enable scope for **System UI (`com.android.systemui`)**.
3. Open CapsuleBar to configure style, slots, colors, typography, and gestures, then tap **Restart SystemUI** (or reboot).

### Building Locally

No Android Studio or Gradle required—build directly on **Termux, Linux, or macOS** using `aapt2`, `javac`, and `d8`/`r8`:

```bash
git clone https://github.com/MOUAJMD/CapsuleBar.git
cd CapsuleBar
bash BUILD.sh
```

### Contributors & Support

- **[@MOUAJMD](https://github.com/MOUAJMD)** — Project Author & Core Maintainer
- **[@uuuddddl](https://github.com/uuuddddl)** — OxygenOS / ColorOS Maintainer
- **[@LntanoMinecraft](https://github.com/LntanoMinecraft)** (Lntano N_Station) — Android 17 / Pixel Maintainer & Visual Polish
- **[@xbebhxx3](https://github.com/xbebhxx3)** — HyperOS Maintainer
- **Bug Reports & Device Feedback**: [Tally Feedback Form](https://tally.so/r/9N1BlK) / [GitHub Issues](https://github.com/MOUAJMD/CapsuleBar/issues)
- **Voluntary Support**: CapsuleBar is permanently free and open-source with no paywalls. Voluntary tips are welcome on [Afdian](https://afdian.com/a/MOUAJMD).

### Disclaimer

System modification carries inherent risks. The authors only guarantee that no intentional backdoors or malicious bugs are included and assume no responsibility for issues caused by specific devices, custom ROMs, or system updates.

### License

Licensed under the [MIT License](LICENSE).