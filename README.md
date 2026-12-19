# 倒计时台历 · 安卓原生版
Kotlin + Jetpack Compose。封面纪念日（左右滑/缩放）+ 倒班表 + 加班/出勤统计 + 桌面小组件 + 到点提醒。

## 本地打 APK（推荐 Android Studio）
1. 安装 Android Studio（JDK 17）。
2. Open 本目录，等待 Gradle 同步。
3. 菜单 Build → Build Bundle(s)/APK(s) → Build APK(s)。
4. 产物：app/build/outputs/apk/debug/app-debug.apk，传到手机安装。
命令行：SDK 目录建 local.properties（`sdk.dir=...`），执行 `./gradlew :app:assembleDebug`。

## GitHub Actions 云构建（无需装环境）
把本目录推到 GitHub 仓库，Actions 自动构建，完成后在 Artifacts 下载 app-debug-apk。

## 广告接入位置
倒班表页 AdSlot（screen/ScheduleScreen.kt）与设置中 adVisible 开关。无开屏、无摇一摇。
接 AdMob：在 app/build.gradle.kts 加 play-services-ads，把 AdSlot 内容换成 AdView(banner)，开关关闭时不加载。

## 说明
- debug APK 可侧载安装；正式上架需签名 release 包。
- 小组件：桌面长按 → 小部件 → 倒计时台历，可拖拽缩放。
