# CapsuleBar

**Android 状态栏聚合胶囊 & 圆环 Xposed 模块 · Modern Xposed API 101+**  
*An all-in-one Android status bar capsule & ring Xposed module built on Modern Xposed API 101+ (libxposed)*

[https://img.shields.io/badge/Version-v8.1-blue?style=flat-square]
[https://img.shields.io/badge/Android-12--17-green?style=flat-square]
[https://img.shields.io/badge/Xposed-API%20101%2B-purple?style=flat-square]
[https://img.shields.io/badge/UI-Material%203%20Expressive-teal?style=flat-square]
[https://img.shields.io/badge/License-MIT-orange?style=flat-square]

[简体中文](#简体中文) · [English](#english)

---

## 简体中文

**CapsuleBar** 是一款基于 **Modern Xposed API 101+（`libxposed`）** 开发的开源 Android 状态栏聚合模块。它可以将状态栏右侧零散的电量、信号、网络与系统状态图标，收束为一枚简洁克制、支持高度自定义的**胶囊**或**圆环**组件。

整个项目采用纯 Android Framework 原生绘制与 **Material 3 Expressive** 设置界面（含 GPU 实时顶栏磨砂模糊），零 Jetpack / MaterialX 第三方大依赖，APK 体积小巧、配置实时热同步，适配 **Android 12–17** 及主流定制系统。

### 核心特性

- **双形态布局自由切换**
  - **经典胶囊（Classic Capsule）**：外圈显示实时电量进度（支持分段式充电波浪动画与平滑未充满底轨），按真实内容宽度自适应伸缩，并锁定功率/网速槽位宽度防止跳动；内部支持自由勾选与排序多项状态（网络制式、Wi-Fi、电量百分比、充放电功率含双电芯与大功率快充适配、实时上下行网速、蓝牙、NFC、响铃/静音/震动、闹钟、定位、勿扰、热点、电池温度、飞行模式等）；上下边提供单卡/双卡信号点阵，支持区分主数据卡、独立开关 Wi-Fi/信号点阵以及无 SIM 卡时底部显示电量。
  - **圆环样式（Ring Style）**：支持开放弧形与完整闭合正圆两种轮廓，顶部为电量进度环、底部为信号点阵，中央可自定义大号电量数字或任意状态图标；未收纳进圆环的原生系统图标自动释放还原，不丢失状态信息。
- **精细视觉、排版与防烧屏**
  - **多套配色方案**：内置莫奈动态取色、Pixel 经典电量莫奈配色、自由 HEX 自定义（含透明度与高对比预设）以及系统原生反色，自动跟随状态栏与锁屏明暗切换。
  - **字体同步与跨 ROM 一致粗细**：自动捕获系统状态栏时钟字体，提供 **6 档文字与图标统一粗细调节（`400–900`）**（跨 ROM 一致渲染，不受系统字体字重轴差异影响）、整体缩放（`60%–150%`）、内部内容等比缩放及 X/Y 坐标微调。
  - **OLED 防烧屏保护**：内置绘制级微小轨道偏移，降低状态栏常亮线条的局部烧屏风险。
  - **原生 M3E 设置页**：支持 Android 12+ GPU 硬件加速顶栏实时高斯模糊，轻量顺滑。
- **快捷手势与实时磁贴联动**
  - 支持单击、双击、长按、滑动等交互手势，既可绑定常用系统操作，也能直接调用设备下拉控制中心中已有的任意快捷磁贴。
  - 支持独立开关锁屏状态栏与下拉控制中心顶栏显示，息屏显示（AOD）自动豁免。
- **内置诊断日志与一键导出**
  - 设置页「关于」中内置 **诊断日志与导出**，可直接查看设备信息、Xposed 框架版本、命中的 ROM 派系与 Hook 点、实时状态快照及 SystemUI 运行日志，支持一键复制、分享或导出 `.txt` 文件，方便高效排查适配问题。

### 适配的 ROM 派系（Android 12–17）

CapsuleBar 采用模块化派系分流架构，按系统状态栏实现自动识别并隔离适配：

| 派系类 | 适配系统 / 场景 |
| --- | --- |
| `AospComposeFamily` | Pixel / 类原生 Android 16–17 Compose 状态栏 |
| `AospViewFamily` | AOSP / LineageOS / Evolution X 等类原生 View 状态栏 |
| `OplusFamily` | ColorOS / OxygenOS / Realme UI |
| `HyperOsFamily` | Xiaomi HyperOS（含插件顶栏与通知中心适配） |
| `MiuiFamily` | Xiaomi MIUI 13 / 14 |
| `OriginOsFamily` | vivo OriginOS（含锁屏插件电池隐藏适配） |
| `OneUiFamily` | Samsung One UI |
| `FlymeFamily` | Meizu Flyme 12.7+ |
| `NubiaFamily` | Nubia / MyOS |

### 安装与使用

1. 安装 `CapsuleBar` APK，并在 LSPosed 等支持 **Modern Xposed API 101+** 的框架中启用模块。
2. 在模块作用域中勾选 **系统界面（`com.android.systemui`）**。
3. 打开 CapsuleBar 设置页，按需调整形态、显示项、配色、粗细与手势；点击右上角 **「重启 SystemUI」** 或重启设备即可生效。
4. 若开启「隐藏桌面图标」，后续仍可直接从 LSPosed 模块列表打开设置页。

### 本地编译

项目无需 Android Studio 或 Gradle，仅依赖 `aapt2` + `javac` + `d8`/`r8`，在 **Termux、Linux 或 macOS** 下即可一键完成编译与签名打包：

```bash
git clone [https://github.com/MOUAJMD/CapsuleBar.git](https://github.com/MOUAJMD/CapsuleBar.git)
cd CapsuleBar
bash BUILD.sh
