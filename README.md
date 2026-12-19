<div align="center">

<img src="docs/assets/app_icon.png" width="84" height="84" alt="H RIDE App Icon" />

# H RIDE · LiquidVelo

**液态玻璃风格 Android 智能骑行码表 · 三轴 IMU 物理遥测 · 山地 / 公路双车种胎压实验室**  
*Liquid Glass Cycling Computer, 3-Axis IMU Telemetry & Dual-Discipline Tire Pressure Lab for Android*

[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-0A84FF?style=flat-square&logo=android&logoColor=white)](https://github.com/hujinming147258-sudo/H_RIDE/releases/tag/v7.8)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Liquid%20Glass-0A84FF?style=flat-square)](https://github.com/Kyant0/AndroidLiquidGlass)
[![Maps](https://img.shields.io/badge/Maps-OSMDroid%20%7C%20ArcGIS-475569?style=flat-square)](#1-实时骑行驾驶舱与三轴-imu-遥测)
[![License: MIT](https://img.shields.io/badge/License-MIT-64748B?style=flat-square)](LICENSE)
[![Release](https://img.shields.io/badge/Release-v7.8%20APK-14181F?style=flat-square)](https://github.com/hujinming147258-sudo/H_RIDE/releases/tag/v7.8)

[核心亮点](#核心亮点) · [实时驾驶舱](#1-实时骑行驾驶舱与三轴-imu-遥测) · [胎压实验室](#2-双车种胎压物理测算实验室) · [记录与主页](#3-骑行记录管理与个人遥测中心) · [液态玻璃交互](#4-液态玻璃界面与双画廊主题) · [安全锁与架构](#5-防误触控制中心与系统架构) · [安装与构建](#安装与源码构建)

<br/>

<img src="docs/assets/hero_banner.svg" width="100%" alt="H RIDE LiquidVelo Hero Banner" />

</div>

---

## 核心亮点

- **真实光学液态玻璃（Liquid Glass）**：基于 Jetpack Compose 与 `AndroidLiquidGlass` 实时背景折射引擎，在画廊浅色界面中呈现通透的玻璃折射、顶部高光反射与弹簧交互物理。
- **全维度实时骑行遥测**：集成 GPS 速度码表、三轴 IMU 加速度与过弯 G 值雷达、气压/GPS 海拔轮廓曲线，以及前台服务常驻的锁屏轨迹记录。
- **专业双车种胎压实验室**：内置山地车（MTB）与公路车（Road）独立物理测算模型，综合车手体重、整车重量、外胎宽度、真空/内胎胎体与路况工况，实时输出前/后轮 PSI 与 BAR 建议值。
- **本地离线归档与个人定制**：骑行记录以本地 JSON 持久化，支持检索、轨迹回放、重命名、交互式遥测趋势曲线、自定义头像/名片背景及双画廊主题切换。

---

## 1. 实时骑行驾驶舱与三轴 IMU 遥测

[`RideActiveScreen`](app/src/main/java/com/liquidvelo/app/ui/screens/RideActiveScreen.kt) 将 [`LocationTrackingHelper`](app/src/main/java/com/liquidvelo/app/data/LocationTrackingHelper.kt)、[`SensorManagerHelper`](app/src/main/java/com/liquidvelo/app/data/SensorManagerHelper.kt) 与前台服务 [`CyclingTrackingService`](app/src/main/java/com/liquidvelo/app/service/CyclingTrackingService.kt) 的实时数据汇聚到同一驾驶舱界面，熄屏与后台切换时依然稳定采集轨迹点。

<div align="center">
  <img src="docs/assets/cockpit_telemetry.svg" width="100%" alt="H RIDE Live Cockpit: SpeedometerDial, 3-Axis IMU Radar, Elevation Chart & SafeTrajectoryMinimap" />
</div>

| 遥测模块 | 核心源码 | 功能说明 |
| :--- | :--- | :--- |
| **实时速度码表** | [`SpeedometerDial.kt`](app/src/main/java/com/liquidvelo/app/ui/components/SpeedometerDial.kt) | 240° 环形速度弧、平滑动画指针、实时速度与本次最高速度读数 |
| **三轴 G 值雷达** | [`GForceRadarView.kt`](app/src/main/java/com/liquidvelo/app/ui/components/GForceRadarView.kt) | 实时解算横向过弯 G 值与加减速矢量，记录历史峰值加速度 |
| **海拔与爬升剖面** | [`ElevationChart.kt`](app/src/main/java/com/liquidvelo/app/ui/components/ElevationChart.kt) | 动态海拔曲线、最高/最低海拔与累计爬升统计 |
| **实时轨迹小地图** | [`RideActiveScreen.kt`](app/src/main/java/com/liquidvelo/app/ui/screens/RideActiveScreen.kt) | `SafeTrajectoryMinimap` 支持道路矢量 / 卫星影像即时切换与轨迹点数显示 |
| **三栏核心速览** | [`RideActiveScreen.kt`](app/src/main/java/com/liquidvelo/app/ui/screens/RideActiveScreen.kt) | 底部对称 `GlanceCard` 同步展示骑行耗时、累计里程与当前海拔 |

---

## 2. 双车种胎压物理测算实验室

[`ToolsScreen`](app/src/main/java/com/liquidvelo/app/ui/screens/ToolsScreen.kt) 与 [`TirePressureModel`](app/src/main/java/com/liquidvelo/app/model/TirePressureModel.kt) 提供面向山地车与公路车的双模型胎压计算器，避免“经验估压”导致的滚阻过高或磕圈风险。

<div align="center">
  <img src="docs/assets/tire_pressure_lab.svg" width="100%" alt="H RIDE Dual-Discipline MTB & Road Tire Pressure Lab" />
</div>

| 参数维度 | 山地车（MTB）选项 | 公路车（Road）选项 |
| :--- | :--- | :--- |
| **系统负载** | 骑手体重 + 山地整车重量（默认 `70.0 kg + 14.0 kg`） | 骑手体重 + 公路整车重量（默认 `70.0 kg + 8.2 kg`） |
| **外胎规格** | `2.1"` · `2.25"` · `2.35"` · `2.4"` · `2.6"` | `23c` · `25c` · `28c` · `30c` · `32c` · `35c` |
| **胎体系统** | 真空胎（Tubeless）/ 内胎 / 加强防刺胎壁 | 真空胎（Tubeless）/ 开口内胎 / 管胎 |
| **路况工况** | 林道树根碎石 / 干硬土路 / 湿滑泥地 | 平整柏油 / 粗糙破损路面 / 雨天湿滑 |
| **输出形式** | 前/后轮独立配重推荐，同步显示 **PSI** 与 **BAR** | 前/后轮独立配重推荐，同步显示 **PSI** 与 **BAR** |

---

## 3. 骑行记录管理与个人遥测中心

[`HistoryScreen`](app/src/main/java/com/liquidvelo/app/ui/screens/HistoryScreen.kt) 与 [`ProfileScreen`](app/src/main/java/com/liquidvelo/app/ui/screens/ProfileScreen.kt) 基于 [`RideRepository`](app/src/main/java/com/liquidvelo/app/data/RideRepository.kt) 与 [`UserProfile`](app/src/main/java/com/liquidvelo/app/model/UserProfile.kt) 构建本地骑行档案库，所有数据留在设备端无需云端账号。

<div align="center">
  <img src="docs/assets/history_profile_showcase.svg" width="100%" alt="H RIDE HistoryScreen & ProfileScreen Showcase" />
</div>

- **骑行数据管理**：内置关键词搜索、总览四项统计（总记录 / 累计距离 / 极速 / 历史最大 G）、单次记录详情回放、重命名弹窗与二次确认删除。
- **交互式遥测趋势**：`ProfileScreen` 内置 `InteractiveSplineCanvas` 可视化历史里程、均速、峰值 G 值与爬升变化趋势。
- **个人名片定制**：支持通过 [`PhotoCropDialog`](app/src/main/java/com/liquidvelo/app/ui/components/PhotoCropDialog.kt) 裁剪自定义头像、设置 16:9 图片/视频名片背景，并提供后台高耗电与锁屏常驻权限一键引导。

---

## 4. 液态玻璃界面与双画廊主题

应用围绕 [`GlassCore`](app/src/main/java/com/liquidvelo/app/ui/glass/GlassCore.kt)、[`GlassInteractions`](app/src/main/java/com/liquidvelo/app/ui/glass/GlassInteractions.kt)、[`MapScreen`](app/src/main/java/com/liquidvelo/app/ui/screens/MapScreen.kt) 与 [`AppleDockBar`](app/src/main/java/com/liquidvelo/app/ui/components/AppleDockBar.kt) 打造统一光学语言。

<div align="center">
  <img src="docs/assets/liquid_glass_ui.svg" width="100%" alt="H RIDE MapScreen HUD, ThemePreset & AppleDockBar" />
</div>

- **上下分层悬浮操作区**：在骑行地图页中，顶部显示 `GPS 正常` 状态与 `道路矢量 / 卫星影像` 切换；底部上方左右对称分布圆形定位按钮与「开始骑行」液态玻璃胶囊。
- **四栏等宽折射底栏**：`AppleDockBar` 承载 `骑行 · 记录 · 工具 · 我的` 四个主页面，支持滑动手势切换与触感反馈，激活项以高透光学透镜胶囊承托。
- **双画廊主题预设**：在 [`Color.kt`](app/src/main/java/com/liquidvelo/app/theme/Color.kt) 中提供 **晴空冰川白** 与 **暖绒茶白丝绸** 两套低疲劳画廊配色，并支持自定义重点色与玻璃折射强度调节。

---

## 5. 防误触控制中心与系统架构

为防止骑行颠簸或误触导致记录丢失，[`CountdownOverlay`](app/src/main/java/com/liquidvelo/app/ui/components/CountdownOverlay.kt) 与 `ExitSafetyDialog` 构成完整的安全启停闭环；底层采用清晰的分层数据流架构。

<div align="center">
  <img src="docs/assets/ride_control_architecture.svg" width="100%" alt="H RIDE CountdownOverlay, ExitSafetyDialog & System Architecture" />
</div>

- **3-2-1 启程倒计时**：点击开始骑行后呈现环形倒计时与触感波形，支持随时跳过或取消返回。
- **长按 3 秒防误触安全锁**：结束骑行时需长按 3 秒填满环形进度才会完成并保存，同屏提供 `暂停记录 / 继续记录 / 返回码表 / 放弃记录` 四项控制。

### 目录结构

```text
app/src/main/java/com/liquidvelo/app/
├── MainActivity.kt                  # 权限流、4 页 Pager 与全局 GlassBackdrop 挂载
├── data/
│   ├── LocationTrackingHelper.kt    # GPS / 气压海拔采集与定位精度滤波
│   ├── SensorManagerHelper.kt       # 三轴加速度、倾角与峰值 G 值解算
│   └── RideRepository.kt            # Gson 本地骑行记录持久化读写
├── model/
│   ├── RideModels.kt                # 实时遥测状态、轨迹点与历史记录模型
│   ├── TirePressureModel.kt         # 山地车 / 公路车双车种胎压物理算法
│   └── UserProfile.kt               # 骑手资料与本地偏好设置
├── service/
│   └── CyclingTrackingService.kt    # 前台常驻定位服务与通知保活
├── theme/                           # Color / Theme / Type / LiquidGlass 修饰符
└── ui/
    ├── glass/                       # GlassCore 光学折射核心与弹簧交互
    ├── components/                  # SpeedometerDial / GForceRadar / ElevationChart / AppleDockBar
    └── screens/                     # Map / RideActive / History / Tools / Profile
```

---

## 安装与源码构建

### 运行环境与权限说明
- **系统版本**：Android 8.0+（`API 26+`，目标版本 `API 34`，使用 `compileSdk 36` 构建）
- **硬件依赖**：GPS 定位模块与运动传感器（加速度计 / 陀螺仪，支持气压计时自动辅助海拔）
- **推荐设置**：首次骑行时授予精确位置权限，并在「我的 → 后台高耗电与锁屏常驻权限」中允许后台运行，确保长距离骑行不掉点

### 下载预编译安装包
- 前往 GitHub Releases 下载最新版本：[`H_RIDE_v7.8.apk`](https://github.com/hujinming147258-sudo/H_RIDE/releases/tag/v7.8)

<details>
<summary>技术栈与源码构建命令（Gradle Kotlin DSL）</summary>

- **技术栈**：Kotlin `2.3` · Jetpack Compose · Material 3 · `AndroidLiquidGlass`（`kyant.backdrop` + `kyant.shapes`）· `OSMDroid` · `Gson`
- **应用标识**：`com.liquidvelo.app` · `versionName = "7.8"` · `versionCode = 78`

```bash
git clone https://github.com/hujinming147258-sudo/H_RIDE.git
cd H_RIDE
gradle assembleRelease
```

构建完成后，Release 安装包输出位于 `app/build/outputs/apk/release/app-release.apk`。

</details>

---

## License

本项目基于 [MIT License](LICENSE) 开源。
