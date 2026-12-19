<div align="center">

<img src="docs/assets/app_icon.png" width="84" height="84" alt="H RIDE App Icon" />

# H RIDE · LiquidVelo

**Liquid Glass Cycling Computer, 3-Axis IMU Telemetry & Dual-Discipline Tire Pressure Lab for Android**

[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-0284C7?style=flat-square&logo=android&logoColor=white)](https://github.com/hujinming147258-sudo/H_RIDE/releases/tag/v7.8)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Liquid%20Glass-38BDF8?style=flat-square)](https://github.com/Kyant0/AndroidLiquidGlass)
[![Maps](https://img.shields.io/badge/Maps-OSMDroid%20%7C%20ArcGIS-0F766E?style=flat-square)](#live-cockpit--3-axis-imu-telemetry)
[![License: MIT](https://img.shields.io/badge/License-MIT-64748B?style=flat-square)](LICENSE)
[![Release](https://img.shields.io/badge/Release-v7.8%20APK-0F172A?style=flat-square)](https://github.com/hujinming147258-sudo/H_RIDE/releases/tag/v7.8)

<br/>

<img src="docs/assets/hero_banner.svg" width="100%" alt="H RIDE LiquidVelo Hero Banner" />

</div>

---

## Live Cockpit & 3-Axis IMU Telemetry

[`RideActiveScreen`](app/src/main/java/com/liquidvelo/app/ui/screens/RideActiveScreen.kt), [`SensorManagerHelper`](app/src/main/java/com/liquidvelo/app/data/SensorManagerHelper.kt), and [`CyclingTrackingService`](app/src/main/java/com/liquidvelo/app/service/CyclingTrackingService.kt) combine continuous foreground GPS tracking with high-frequency IMU physics, giving riders a real-time instrument cluster even with the screen off:

<div align="center">
  <img src="docs/assets/cockpit_telemetry.svg" width="100%" alt="H RIDE Live Cockpit: Speedometer Dial, G-Force Radar & Elevation Profile" />
</div>

| Telemetry Module | Implementation | Highlights |
| :--- | :--- | :--- |
| **Speedometer Dial** | [`SpeedometerDial.kt`](app/src/main/java/com/liquidvelo/app/ui/components/SpeedometerDial.kt) | Radial tick arc, smooth animated needle, live speed / avg / peak readout |
| **3-Axis G-Force Radar** | [`GForceRadarView.kt`](app/src/main/java/com/liquidvelo/app/ui/components/GForceRadarView.kt) | Live lean-angle tilt, cornering lateral G & braking/acceleration vector trail |
| **Elevation & Grade** | [`ElevationChart.kt`](app/src/main/java/com/liquidvelo/app/ui/components/ElevationChart.kt) | Barometric + GPS altitude profile, real-time gradient `%`, total ascent/descent |
| **Background Tracking** | [`LocationTrackingHelper.kt`](app/src/main/java/com/liquidvelo/app/data/LocationTrackingHelper.kt) | Foreground notification lock, 3-2-1 countdown start, persistent JSON ride history |

---

## Dual-Discipline Tire Pressure Lab

[`TirePressureModel`](app/src/main/java/com/liquidvelo/app/model/TirePressureModel.kt) and [`ToolsScreen`](app/src/main/java/com/liquidvelo/app/ui/screens/ToolsScreen.kt) compute front/rear pressure recommendations tailored to total system weight, tire casing width, rim setup, and terrain surface:

<div align="center">
  <img src="docs/assets/tire_pressure_lab.svg" width="100%" alt="Dual-Discipline MTB & Road Tire Pressure Calculator" />
</div>

- **Dual Bike Presets**: Dedicated **Road / Gravel** and **MTB / Trail** models with independent front-to-rear weight distribution ratios.
- **Fine-Grained Calibration**: Adjusts for rider + bike mass (`kg`), tire width (`mm` / `in`), inner-tube vs. tubeless setup, and wet/dry surface grip.
- **Instant Unit Conversion**: Live synchronized **PSI** and **BAR** outputs with safe casing pressure bounds.

---

## Liquid Glass UI & Multi-Map Explorer

Powered by [`GlassCore`](app/src/main/java/com/liquidvelo/app/ui/glass/GlassCore.kt), [`AppleDockBar`](app/src/main/java/com/liquidvelo/app/ui/components/AppleDockBar.kt), and [`MapScreen`](app/src/main/java/com/liquidvelo/app/ui/screens/MapScreen.kt), H RIDE wraps every map, chart, and rider tool in refractive frost glass with tactile spring physics:

<div align="center">
  <img src="docs/assets/liquid_glass_ui.svg" width="100%" alt="Liquid Glass Dock, Multi-Layer Map Explorer & Theme Studio" />
</div>

- **4-Tab Floating Glass Dock**: Seamless switching across **Map**, **History**, **Tools**, and **Profile** with animated refractive capsule indicator.
- **Multi-Source Map Layers**: Supports **OSMDroid** vector/standard tiles, **ArcGIS World Imagery** satellite mode, and elevation contour overlays with GPS auto-follow.
- **Theme Studio & Rider Profile**: Switch accent palettes, dark/light glass surfaces, custom avatar cropping ([`PhotoCropDialog.kt`](app/src/main/java/com/liquidvelo/app/ui/components/PhotoCropDialog.kt)), and full ride log archiving ([`RideRepository.kt`](app/src/main/java/com/liquidvelo/app/data/RideRepository.kt)).

---

## Requirements, Download & Build

- **Device Requirements**: Android 8.0+ (`API 26+`) with GPS & motion sensors (`Accelerometer` / `Gyroscope` / optional `Barometer`).
- **Prebuilt APK**: Download [`H_RIDE_v7.8.apk`](https://github.com/hujinming147258-sudo/H_RIDE/releases/tag/v7.8) from GitHub Releases.

<details>
<summary>Architecture Overview & Build Commands</summary>

- **Stack**: Kotlin `2.3` · Jetpack Compose · Material 3 · `AndroidLiquidGlass` (`kyant.backdrop` + `kyant.shapes`) · `OSMDroid` · `Gson`
- **Package**: `com.liquidvelo.app` · `versionName = "7.8"` · `versionCode = 78`

```bash
git clone https://github.com/hujinming147258-sudo/H_RIDE.git
cd H_RIDE
gradle assembleRelease
```

The signed release APK is output to `app/build/outputs/apk/release/app-release.apk`.

</details>
