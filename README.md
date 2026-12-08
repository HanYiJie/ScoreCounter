# 计分器（ScoreCounter）

安卓计分 App + 桌面小部件。适合小米等 HyperOS / Android 手机。

## 下载安装

预编译包在 [release/](./release/) 目录：

- [ScoreCounter-v1.3.0.apk](./release/ScoreCounter-v1.3.0.apk)

也可在 GitHub Releases 下载。手机安装时需允许「未知来源」。

## 功能

- App 内加减分、重置、编辑规则
- 桌面小部件仅支持加减（不可重置，点分数不再打开 App）
- 标题可自定义，并对齐方式可选：默认靠左 / 居中
- 初始分默认 100
- 加分：每次可配置（默认 +1）；加分后连扣进度可重置
- 扣分：第 1 次 −1、第 2 次 −2… 递增，单次最多可配置（默认 −5）
- 分数与规则本地保存，App 与小部件同步

## 自行编译

```bat
gradlew.bat assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

手机上：卸载旧版后安装 APK → 打开一次 App → 桌面长按空白处 → 小部件 → 搜索「计分器」→ 添加「计分器加减」。

## 工程说明

- 语言：Kotlin
- minSdk 26 / targetSdk 34
- 包名：`com.local.scorecounter`

## 许可

仅供个人学习与自用。
