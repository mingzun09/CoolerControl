<div align="center">

# ❄️ 背夹控制 · CoolerControl

**小米冰封散热背夹的第三方 Android 控制客户端 · ColorOS 17「流体设计」重构版**

[![Build APK](https://github.com/mingzun09/CoolerControl/actions/workflows/build.yml/badge.svg)](https://github.com/mingzun09/CoolerControl/actions/workflows/build.yml)
[![Latest Release](https://img.shields.io/github/v/release/mingzun09/CoolerControl?color=1677FF&label=Release)](https://github.com/mingzun09/CoolerControl/releases/latest)
[![Android](https://img.shields.io/badge/Android-10%2B%20(API%2029–36)-00B578?logo=android&logoColor=white)](https://developer.android.com/)
[![Compose](https://img.shields.io/badge/UI-Pure%20Jetpack%20Compose%20%C2%B7%20ColorOS%2017-3B8DFF)](app/src/main/java/com/cooler/control/ui/design)
[![License](https://img.shields.io/badge/License-Apache--2.0-5A657A)](LICENSE)

*免配对直连 · 实时温度与体感 · 三档流体滑块 · 12 扇区 RGB 灯效 · 凝光倒计时环 · ColorOS 流体云 · 游戏空间 X 模式*

</div>

---

## 为什么做这个项目？

在非小米系统（如 **ColorOS / 一加 OxygenOS / 类原生 Android**）手机上使用小米冰封散热背夹时，原厂只能靠机身上的物理按键盲切档位，既看不到实时温度，也无法调节 RGB 灯效与定时关闭。

**CoolerControl** 基于对 `com.xiaomi.bluetooth` 的逆向分析与真机实测协议（详见 [docs/protocol.md](docs/protocol.md)），完整实现了原厂全部控制能力，并在 **v0.27.0** 中彻底移除 Miuix 依赖，采用纯原生 Jetpack Compose 全面重构为 **ColorOS 17「流体设计（Living Flow Design）」** 组件体系与交互体验。

> **免责声明**：本项目为第三方开源客户端，与小米官方及 OPPO/ColorOS 官方无关，不含任何厂商受版权保护素材，仅供个人学习与日常使用。

---

## ✨ ColorOS 17 流体设计与核心功能

### 🎨 视觉与组件体系（Living Flow Design）

| 设计维度 | 实现亮点 |
|---|---|
| **凝光视效（Luminous Effect）** | 自研液态亚克力半透明卡片、连续曲率 `24dp` 圆角、深浅色自适应光感描边（Light Border），顶部动态极光氛围底布随制冷档位实时流转 |
| **柔性反馈（Flexible Feedback）** | 全量按钮、列表与单选行内置弹簧阻尼按压回弹（`flexiblePress`）、触觉反馈与指尖凝光晕染（`luminousTouchGlow`） |
| **浮岛式导航（Floating Island）** | 底部悬浮亚克力胶囊导航岛（**控制 / 灯效 / 定时 / 设备**），带弹簧滑动凝光指示胶囊与实时状态呼吸点 |
| **流体分段滑块（Fluid Slider）** | 复刻 ColorOS 17 控制中心风格的 `54dp` 凝光胶囊分段滑块，支持磁吸刻度、触觉震动、实时风扇预览及拖动防轮询回弹 |
| **流体云（Fluid Cloud）** | 适配 Android 16+ 实时更新 API：状态栏胶囊直显实时温度，通知卡片支持一键切换档位；App 内连接成功弹出带「切模式」按钮的流体云胶囊 |
| **三层 Z 轴硬件舞台** | 内腔 → 12 扇区 RGB 灯盘 + 7 叶惯性扇叶（高速残影） → 拉丝金属外壳与中缝横梁自然遮挡，兼顾硬件纵深与动效流畅度 |

### ⚙️ 功能矩阵

- **蓝牙直连与自动重连**：无需系统配对即可直接 GATT 连接；自动记忆上次背夹与已绑定设备，直连失败自动回落至附近扫描，并提供显式「扫描附近」入口。
- **实时温度与体感**：每 2–3 秒接收硬件主动上报温度，右对齐位权键控数字滚轮（`OdometerText`）丝滑翻动，自动换算体感等级（冰凉 / 有点凉 / 无感 / 有点热 / 很热）。
- **三档散热控制**：**自动 / 静音 / 冰封** 三档位无缝切换，拖动滑块实时预览风扇转速，松手下发硬件指令。
- **RGB 灯效与离线预览**：支持 **常亮 / 呼吸 / 流光 / 彩虹 / 关闭** × **单色 / 三色 / 彩色**；风扇灯盘与预览光谱条共用唯一取色引擎（`LightEffect`），未连接时亦可自由预览，静态灯效自动停帧省电。
- **凝光倒计时关闭**：支持 **30 分钟 / 1 小时 / 2 小时** 及取消定时，内置本地 1 秒平滑倒计时圆环，并每 8 秒与背夹硬件校准。
- **内置安全检查更新**：启动时静默查询 GitHub Releases，支持 SemVer 预发布版本比较与 HTTPS + GitHub 域名白名单校验。
- **深浅色无缝适配**：跟随系统自动切换「日光冰雾白」与「暗夜深邃黑」主题，冷启动窗口背景同步对齐不闪白。

---

## 📥 下载与安装

1. 前往 [**Releases 页面**](https://github.com/mingzun09/CoolerControl/releases/latest) 下载最新正式签名包 `CoolerControl-vX.Y.Z-release.apk`。
2. 安装后打开 App，根据引导授予**附近的设备（蓝牙）**与**通知**权限（Android 10–11 需授予位置权限以启用 BLE 扫描）。
3. 将背夹通电并靠近手机，App 会自动发现并连接。

> **关于升级与签名**：正式版使用独立自签证书打包，与本地自行编译的 Debug 包签名不一致，切换版本时请先卸载旧包。
>
> 正式发布版证书指纹（SHA-256）：
> ```text
> 8A:38:7E:FA:6E:BC:61:6C:A6:2F:2E:F1:B9:FA:78:D4:87:A1:CF:66:40:84:50:1C:ED:93:8E:FF:14:BB:12:9F
> ```

---

## ☁️ ColorOS 流体云（实时更新）开启指南

ColorOS 将 Android 16（API 36）的「提升型常驻通知（Live Update）」渲染为状态栏流体云胶囊。系统默认关闭该权限，可通过以下任一方式开启：

- **方式一（推荐）**：打开 App → 底部浮岛进入 **设备 → 系统与流体云 → 流体云 / 实时更新**，前往系统通知设置页开启开关（返回后状态自动刷新）。
- **方式二（ADB）**：
  ```bash
  adb shell cmd appops set com.cooler.control POST_PROMOTED_NOTIFICATIONS allow
  ```

---

## 🧩 LSPosed 模块：解锁 ColorOS 游戏空间 X 模式（可选）

本应用内置轻量 LSPosed 模块入口，可在支持的 ColorOS / 一加设备上让游戏空间（`com.oplus.games`）识别散热背夹并展示 **X 模式**。未在 LSPosed 中启用时，App 行为与普通应用完全一致。

### 启用步骤

1. 在 LSPosed 管理器中启用「背夹控制」模块。
2. 作用域仅勾选 **游戏空间**（`com.oplus.games`）。
3. 强制停止游戏空间（或重启设备）后重新进入游戏。

### 原理与已知副作用

| Hook 目标 | 作用 |
|---|---|
| `business.module.perfmode.backclip.{a,b,c,d}` | 拦截背夹连接判定方法（自动排除 `equals`/`hashCode` 等基础方法与合成方法） |
| `com.oplus.games.feature.gameaitool.game.GameAiToolFeature#gameStart / gameStop` | 短路会因固件裁剪类（如 `wgd`）触发 `NoClassDefFoundError` 的入口，避免游戏侧边栏闪退重启 |

- **实测环境**：一加 15 / ColorOS 16 / 原神 —— X 模式正常显示，侧边栏稳定。
- **已知副作用**：由于短路了 `GameAiToolFeature`，游戏 AI 助手相关功能会受影响。

---

## 🖼️ 可选自定义实拍机身底图

主页设备舞台默认使用高精度自绘拉丝金属八边形外壳 + 中缝横梁（完全无版权依赖）。若希望替换为本地实拍图：

- 将正面实拍图（建议宽高比 `897:676`）放置于 `app/src/main/assets/cooler_body.webp`（该路径已加入 `.gitignore`，不会入库）。
- App 会在后台线程自动执行批量像素 BFS 抠洞，将风扇窗口挖空并与底层灯盘/扇叶形成真实三层遮挡。

---

## 📡 蓝牙协议速览

完整抓包与逆向文档见 [docs/protocol.md](docs/protocol.md)。

```text
GATT Service : 0000af00-0000-1000-8000-00805f9b34fb
Write Char   : 0000af07-0000-1000-8000-00805f9b34fb  (Write Without Response)
Notify Char  : 0000af08-0000-1000-8000-00805f9b34fb  (Notify + CCCD 0x2902)

Frame : FE DC BA | flags | opcode | len(2, BE) | seq | payload(len-1) | EF
TLV   : [len][type(2, BE)][value...]
```

| 属性 ID | 含义 | 取值说明 |
|---|---|---|
| `0x003F` | 实时温度 | 1 字节有符号整数（单位 `℃`，如 `0xF6` = `-10℃`） |
| `0x0040` | 散热模式 | `0` 自动 · `1` 静音 · `2` 冰封 |
| `0x0041` | 定时关闭 | 2 字节大端剩余秒数；`0xFFFF` 表示未启用 |
| `0x0042` | RGB 灯效 | 字节 0（模式）：`0` 关闭 · `1` 彩虹 · `2` 呼吸 · `3` 流光 · `4` 常亮<br>字节 1（配色）：`0` 彩色 · `1` 单色 · `2` 三色 |

---

## 🏗️ 工程架构与技术栈

```text
CoolerControl/
├── app/src/main/java/com/cooler/control/
│   ├── protocol/      私有帧编解码、TLV 解析与枚举（纯 Kotlin，附单元测试）
│   ├── ble/           主线程串行化 GATT 客户端、有界写队列、自动重连与状态流
│   ├── service/       前台常驻服务、缓存产品图标与 ColorOS 流体云广播接收器
│   ├── update/        GitHub Releases 更新检查、SemVer 比较与受信任 URL 校验
│   ├── xposed/        LSPosed 模块入口（游戏空间 X 模式适配）
│   ├── ui/
│   │   ├── design/      ColorOS 17 流体设计系统（色板、光感描边、弹簧动效、图标与组件库）
│   │   ├── components/  硬件舞台、惯性风扇、统一灯效引擎、数字滚轮与流体云连接弹窗
│   │   └── screens/     控制主页 / RGB 灯效 / 定时关闭 / 设备与系统 / 权限引导
│   ├── CoolerApp.kt
│   ├── CoolerViewModel.kt
│   └── MainActivity.kt
├── app/src/test/      协议编解码、帧尾校验/重同步、版本号与安全链接单元测试
└── xposed-stub/       LSPosed 编译期桩模块（compileOnly，不打入 APK）
```

| 技术项 | 版本 / 说明 |
|---|---|
| Gradle / AGP | `8.14.8` / `8.13.2` |
| Kotlin / Jetpack Compose | `2.4.21` / JetBrains Compose `1.10.3` |
| UI 组件库 | 自研 **ColorOS 17 流体设计组件库**（纯原生 Compose，零 Miuix / Material3 冗余） |
| SDK 级别 | `compileSdk = 36` · `targetSdk = 36` · `minSdk = 29` |
| 安全与稳定性 | 主线程串行 BLE 队列 · `0xEF` 帧尾校验 · 后台异步抠洞 · Android 14+ FGS 权限兜底 · HTTPS 域名白名单 |

---

## 🛠️ 本地构建与测试

环境要求：**JDK 21**、**Android SDK**（`platforms;android-36`、`build-tools;36.0.0`）。

```bash
# 1. 配置本地 SDK 路径
echo "sdk.dir=/path/to/Android/Sdk" > local.properties

# 2. 运行全部单元测试（协议编解码 + 版本与链接校验）
./gradlew :app:testDebugUnitTest

# 3. 构建 Debug APK
./gradlew :app:assembleDebug
```

### 构建正式签名版（Release）

在仓库根目录创建 `keystore.properties`（已被 `.gitignore` 忽略，切勿提交密钥）：

```properties
storeFile=../release-keystore/cooler.jks
storePassword=***
keyAlias=cooler
keyPassword=***
```

执行 `./gradlew :app:assembleRelease` 即可输出已签名的 `app/build/outputs/apk/release/app-release.apk`。

---

## 📄 开源许可

本项目基于 [Apache-2.0 License](LICENSE) 开源。
更新记录请查看 [CHANGELOG.md](CHANGELOG.md)。
