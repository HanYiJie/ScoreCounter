# 计分器（ScoreCounter）

安卓计分 App + 桌面小部件。主屏只负责加减，规则与重置放在编辑页；适合小米等 HyperOS / Android 手机。

当前版本：**v2.0.0**

## 下载安装

推荐从 Releases 下载最新包：

- [ScoreCounter-v2.0.0.apk](https://github.com/HanYiJie/ScoreCounter/releases/download/v2.0.0/ScoreCounter-v2.0.0.apk)
- [Releases 页面](https://github.com/HanYiJie/ScoreCounter/releases)

仓库内也有一份：`release/ScoreCounter-v2.0.0.apk`

安装步骤：

1. 手机下载 APK
2. 允许「未知来源 / 安装未知应用」
3. 安装后打开一次 App（便于系统识别小部件）
4. 桌面添加小部件「计分器加减」

覆盖安装可保留本地分数与规则；若异常，可在编辑页「恢复默认」。

## 功能一览

### App 主屏

- 大号分数展示，加减后有轻微缩放反馈
- **连扣进度灯**：直观看到当前连扣档位
- **+ / −**：加分、扣分（扣分按连扣递增）
- **撤销**：回退上一次加减
- **重置**：回到起始分，并清空连扣
- **编辑**：进入规则与外观设置
- 标题可左对齐 / 居中

### 编辑页

- **外观**：标题文案、标题对齐
- **分数**：起始分、加分步长（步进器调节）
- **扣分**：起始扣分、单次上限、加分是否清空连扣
- **下限**：可选「分数不低于 0」
- **导出 / 恢复**：导出当前配置与分数；一键恢复默认
- **小部件说明**：添加与使用提示

### 桌面小部件

- 仅标题 + 分数 + 连扣灯 + ±（不做重置，避免误触）
- 点击分数**不会**打开 App
- 与 App 共用本地数据，加减后两边同步
- 无障碍标签完整，添加小部件时有预览图

## 计分规则

| 项目 | 默认 | 说明 |
|------|------|------|
| 起始分 | 100 | 重置时回到此值 |
| 加分 | +1 | 可在编辑页改步长 |
| 扣分 | −1 起 | 连续扣分：−1、−2… 递增 |
| 单次扣分上限 | 5 | 到上限后不再继续加大 |
| 加分清连扣 | 开 | 加分后连扣进度归零 |
| 分数下限 | 关 | 开启后扣分不会低于 0 |

连扣进度灯格数 =「上限 − 起始扣分 + 1」（最多 8 格）。

分数、连扣、规则均保存在本机 SharedPreferences，不上传网络。

## 添加小部件（小米 / HyperOS）

不同机型文案略有差异，常见路径：

1. 桌面空白处长按 → **小部件 / 插件**
2. 搜索「计分器」或下滑找到 **计分器加减**
3. 拖到桌面；可按需要调整尺寸

若列表里没有：先打开一次 App，或重启桌面后再试。  
重置、改规则请打开 App，不要指望小部件上的长按菜单。

## 自行编译

环境建议：

- JDK 17
- Android SDK（compileSdk / targetSdk 34）
- 命令行或 Android Studio

```bat
gradlew.bat assembleDebug
```

产物：

```text
app/build/outputs/apk/debug/app-debug.apk
```

也可在 Android Studio 中打开工程后 Run / Build APK。

## 工程说明

| 项 | 值 |
|----|----|
| 语言 | Kotlin |
| UI | ViewBinding + AppCompat / Material |
| minSdk | 26 |
| targetSdk | 34 |
| 包名 | `com.local.scorecounter` |
| 小部件 | `AppWidgetProvider` + `RemoteViews` |

主要代码：

- `ScoreStore.kt` — 分数 / 规则 / 撤销 / 导出
- `MainActivity.kt` / `EditActivity.kt` — 主屏与编辑
- `ScoreWidgetProvider.kt` — 桌面小部件
- `StreakDots.kt` / `Stepper.kt` — 连扣灯与步进器

## 版本记录

### v2.0.0

- 主屏减负：突出分数、连扣灯与 ±
- 编辑页分组 + 步进器，支持撤销、下限 0、导出与恢复默认
- 小部件去重、补连扣灯与无障碍 / 预览
- 动画、边缘 insets、按钮 ripple 等交互打磨

### v1.3.0

- 小部件点击分数不再打开 App
- 标题对齐：靠左 / 居中

### v1.2.0

- 首个公开发布：App + 小部件加减、可配置连扣规则

## 许可

仅供个人学习与自用。欢迎提 Issue / PR。
