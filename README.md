# YXT Clock · 阅星曈时钟

[![Download APK](https://img.shields.io/badge/下载-yxt.apk-black?style=flat-square)](https://github.com/httcup/yxt/releases/latest/download/yxt.apk)
[![minSdk](https://img.shields.io/badge/Android-5.0%2B-black?style=flat-square)](https://github.com/httcup/yxt)

给 **阅星曈阅读器**（480×800 墨水屏）做的全屏时钟屏保。
镂空数字时间 + 中文台历（公历 / 农历 / 干支），纯离线、无联网、无广告。

<img src="docs/screenshot-clock.png" width="260"> <img src="docs/screenshot-settings.png" width="260"> <img src="docs/screenshot-background.png" width="260">

> 左：默认纯白底 ｜ 中：设置页（连点时间 5 次进入）｜ 右：换成自定义背景 + 背景淡化 40%

默认安装即用名片背景 + 顶部紧凑版式：

<img src="docs/screenshot-default.png" width="260">

```
┌───────────────────────────┐
│                            │
│    10:01                   │  ← 镂空数字，按屏宽自动铺满
│                            │
│  2026年12月         14     │  ← 公历年月 + 星期 + 大号日号
│  星期一                    │
│  ───────────────────────── │
│  农历丙午年冬月初六        │  ← 农历日期
│  丙午年庚子月壬戌日        │  ← 干支纪年 / 月 / 日
│                            │
└───────────────────────────┘
```

## 特性

- **480×800 竖屏适配**：版式以 480 宽为基准等比缩放，其他分辨率（含横屏）也不会错位压字；时间字号按当前时间的真实文字宽度自动拟合，`11:11` 也不会溢出。
- **墨水屏友好**：纯黑白、无阴影、无动画；只在**分钟变化时**重绘一次，减少残影与刷新。
- **可换背景**：设置页选图，自动压缩到本机（不占太多空间），可调「背景淡化」0–100% 让黑字保持清晰。
- **隐藏入口**：在时间数字上**连续点击 5 次**进入设置页，避免误触。
- **常亮 / 全屏 / 开机自启** 三个开关，做纯时钟设备时<|place_holder_mm_span_0442|>。
- **农历干支**离线算法（1900–2100，含闰月），显示形如 `农历丙午年冬月初六` / `丙午年庚子月壬戌日`。

## 网页版（在线预览 / 在线设置）

- 时钟屏：https://httcup.github.io/yxt/
- 在时钟上**双击**（手机上连点两下）进入 **在线设置**：https://httcup.github.io/yxt/settings.html
  - 换背景图（浏览器本地压到 480×800，不上传）、背景淡化、版式切换（竖排 / 紧凑横排）、顶部/居中/底部 + `↑↓←→` 微调
  - 改动存在浏览器 `localStorage`，返回首页立即生效；和 App 内的设置互不影响
- 单击时钟进入全屏；`docs/clock-core.js` 与 `docs/clock.css` 为首页与设置页共用，保证两处像素一致

## 自定义屏保（配套工具）

仓库里的 [`docs/badge/`](docs/badge/) 是配套的**工牌 / 名片生成器**（原 [httcup/yuedu](https://github.com/httcup/yuedu)）：8 套墨水屏模板，文字、头像、二维码都能拖，一键导出 **480×800 PNG**。

- 在线用：https://httcup.github.io/yxt/badge/
- 导出图存到阅读器后，在 App 设置页「从文件夹选」导入即可当背景

## 安装

从 [下载页](https://httcup.github.io/yxt/download.html) 或 [Releases](https://github.com/httcup/yxt/releases/latest) 拿 `yxt.apk`，拷贝到设备上用文件管理器安装（需允许「安装未知来源应用」）。

- 最低支持 Android 5.0（API 21）
- 覆盖安装升级**不会丢失**设置里的背景与偏好——请始终使用同一个 `keystore/yxt.jks` 签名，仓库里已带。

## 使用

| 操作 | 效果 |
| --- | --- |
| 连续点击时间数字 5 次 | 进入设置页 |
| 设置页「返回屏保」 | 回到时钟 |
| 设置页「从文件夹选」 | 用内置文件浏览器按目录挑图（不依赖系统选择器） |
| 设置页「系统相册」 | 走系统的图片/文档选择器 |
| 「背景淡化」滑条 | 数值越大背景越浅，文字越清晰 |
| 「时钟位置」顶部/居中/底部 | 配合不同背景构图 |
| 「版式」竖排 / 紧凑横排 | 整屏构图 / 顶部窄条构图 |
| 「位置微调」↑↓←→ | 每次 6px 微调，点「归零」复位 |

## 自行构建

不需要 Gradle / Android Studio，一条脚本用 SDK 自带工具链打包：

```bash
# 依赖：JDK 11+、Android SDK（build-tools 34/35 + platforms/android-34）
export ANDROID_SDK_ROOT=$HOME/Library/Android/sdk
./build.sh          # 产物：./yxt.apk
```

脚本流程：`aapt2 compile` → `aapt2 link`（生成 R.java、打进 assets 字体）→ `javac` → `d8` → `zipalign` → `apksigner`。
若 `keystore/yxt.jks` 不存在会自动生成（口令 `yxtclock`，别名 `yxt`）。

## 目录结构

```
app/src/main/
  AndroidManifest.xml
  assets/SairaStencilOne-Regular.ttf   镂空数字字体
  assets/default_background.png        内置默认背景（名片）
  java/com/yxt/clock/
    ClockActivity.java   全屏屏保页，每分钟刷新
    ClockView.java       自绘版式：时间 + 台历 + 背景（竖排 / 紧凑横排）
    FilePickerActivity.java 内置选图器（真实目录 / 媒体库按文件夹）
    SettingsActivity.java 设置页（背景/淡化/位置/开关/下载）
    Lunar.java           农历与干支推算（1900-2100）
    Prefs.java           设置读写
    BootReceiver.java    开机自启（默认关）
  res/                   主题、字符串、图标
build.sh                 命令行打包脚本
keystore/yxt.jks         固定签名（升级覆盖安装用）
```

## 说明

- 干支**年**按农历年、干支**月**按农历月计算（未做节气分界），个别交节前后会与万年历差一位；农历日期本身准确。
- Pebble/老设备若无 `ACTION_OPEN_DOCUMENT`，会自动回退到 `ACTION_GET_CONTENT` 选图。
- 字体 [Saira Stencil One](https://fonts.google.com/specimen/Saira+Stencil+One)，SIL Open Font License 1.1。

## License

MIT
