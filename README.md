# 数独乐园

给家里小朋友练脑用的原生 Android / iOS 数独。

- 🗺️ **闯关地图**：60 关固定盘面，三星解锁下一关，首页顶部显示进度
- **三种盘面**：🐣 4×4 入门 → 🐥 6×6 进阶 → 🦉 9×9 标准，默认从 4×4 开始
- **四档难度**：轻松 / 进阶 / 挑战 / 大师，每局唯一解
- 笔记、撤销、暂停、自动存档、通关星级
- 🪜 **分层提示**：先给思路 → 再指格子 → 最后才给答案，前两步不消耗提示次数
- 🔔 **音效与震动**：填对轻响、填错轻震、通关小旋律，右上角一键静音
- 🎯 **专项练习**：每题只填 1 格，含"找缺数 / 找唯一位置 / 找错误"三类，5 题一组并统计独立答对
- 🐻 **图形数独**：4×4 用水果 / 动物 / 交通工具代替数字，不会认数字也能练逻辑
- 💡 **错题说人话**：填错时说明原因并高亮冲突格；错数临时显示 3.2 秒后消失，不写入盘面存档
- Android：Kotlin + Jetpack Compose；iOS：Swift + SwiftUI
- 两端均离线运行，无广告、不请求网络权限；都支持跟随系统深色模式

| Android 首页 | iOS 首页 | 闯关地图 |
| --- | --- | --- |
| ![Android 首页](docs/screenshots/home.png) | ![iOS 首页](docs/screenshots/ios_home.png) | ![Android 闯关地图](docs/screenshots/levels.png) |

![iOS 闯关地图](docs/screenshots/ios_levels.png)

## iOS 原生版

用 Xcode 打开 `ios/SudokuKids.xcodeproj`，选择 iPhone 或 iPad 模拟器/设备，运行 `SudokuKids` scheme。最低系统 iOS 16.0；iPad 支持横竖屏。

iPad 专属布局：首页在平板上左右双栏（闯关地图 / 自由练习），内容纵向铺满而不挤在上半屏；游戏页竖屏用 95% 屏宽的大棋盘，横屏则棋盘加右侧操作栏。键盘按盘面分列铺开，棋盘数字在大格子里明显放大（不再受手机端 54pt 上限约束），笔记同样按格子缩放。

![iPad 首页预览](docs/screenshots/ios_ipad_home.png)

命令行模拟器构建与测试：

```bash
xcodebuild -project ios/SudokuKids.xcodeproj \
  -scheme SudokuKids \
  -destination 'platform=iOS Simulator,name=iPhone 17' \
  -derivedDataPath ios/build/DerivedData build

xcodebuild -project ios/SudokuKids.xcodeproj \
  -scheme SudokuKids \
  -destination 'platform=iOS Simulator,name=iPhone 17' \
  -derivedDataPath ios/build/DerivedData test
```

```bash
xcodebuild -project ios/SudokuKids.xcodeproj \
  -scheme SudokuKids \
  -destination 'platform=iOS Simulator,name=iPad Pro 13-inch (M5)' \
  -derivedDataPath ios/build/DerivedData build
```

在 Xcode 中选中 `SudokuKids` scheme 后使用 Product → Test（⌘U）运行 XCTest。连接真机运行时，需要在 Signing & Capabilities 里选择自己的 Apple 开发团队。

iOS 使用自己的 UserDefaults 本地存档；Android 与 iOS 的排行榜和存档彼此独立，不会自动同步。

## 运行

需要 JDK 17 和 Android SDK（compileSdk 36）。用 Android Studio 打开会自动生成
`local.properties`；命令行构建则设置 `ANDROID_HOME` 环境变量即可。

```bash
./gradlew installRelease   # 装到设备（正式版，1MB）
./gradlew installDebug     # 调试版（11MB，带调试工具）
./gradlew testDebugUnitTest
```

**下载安装包**：[Releases · 最新版](https://github.com/zhangxiang0316/sudoku/releases/latest)（1.0 MB，Android 8.0+）

本地构建的产物在 `app/build/outputs/apk/release/app-release.apk`。

> release 签名密钥放在 `keystore.properties`（不入库）。缺少该文件时 release 构建仍可完成，只是不签名。

或用 Android Studio 打开本目录直接运行。

详细规划见 [docs/规划与实现说明.md](docs/规划与实现说明.md)。
