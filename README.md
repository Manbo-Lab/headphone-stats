# 耳机使用时长统计 App（Headphone Stats）

一个原生 Android（Kotlin + Jetpack Compose）应用，自动统计你使用耳机的时长，
并提供**澎湃 OS（HyperOS）桌面小组件**展示每日/每周/累计数据。

## 功能

- **自动统计**：通过 `AudioManager` 监听音频输出路由，检测有线耳机 / 蓝牙耳机
  上线与断开，自动累加使用时长，无需手动打卡。
- **分类统计**：区分蓝牙与有线耳机（示例代码中已预留字段）。
- **趋势展示**：Compose 界面显示今日、本周、累计时长与近 7 天柱状图。
- **澎湃 OS 小组件**：标准 AppWidget，可添加到 HyperOS 桌面（2×2），
  显示今日、本周、累计时长，点击打开 App。
- **跨天处理**：深夜熬夜跨过 0 点时，时长按自然日正确拆分。
- **后台保活**：前台服务（`dataSync` 类型）持续监听，崩溃 / 重启可恢复。

## 技术栈

| 层面 | 技术 |
|------|------|
| UI | Jetpack Compose + Material 3 |
| 统计核心 | AudioManager 音频设备回调 + 前台服务 |
| 存储 | Room（每日聚合）+ DataStore（进行中会话） |
| 桌面小组件 | AppWidget + RemoteViews |
| 图表 | 自绘 Compose 进度条（示例） |

## 工程结构

```
app/src/main/java/com/example/headphonestats/
├── HeadphoneApp.kt            # Application
├── MainActivity.kt            # 入口 Activity
├── data/                      # 数据层
│   ├── DailyUsage.kt          # 每日聚合实体
│   ├── DailyUsageDao.kt       # Room DAO
│   ├── AppDatabase.kt         # Room 数据库
│   └── StatsRepository.kt     # 仓储 + 会话累计逻辑
├── tracking/                  # 统计核心
│   ├── AudioRouteListener.kt  # 音频路由监听（耳机检测）
│   ├── TrackingService.kt     # 前台统计服务
│   └── BootReceiver.kt        # 开机自启恢复
├── ui/                        # Compose 界面
│   ├── HeadphoneStatsApp.kt   # 主界面
│   ├── StatsViewModel.kt      # 状态管理
│   └── theme/Theme.kt
└── widget/                    # 澎湃 OS 小组件
    ├── HeadphoneStatsWidget.kt    # AppWidgetProvider
    └── WidgetRefreshReceiver.kt   # 数据变化刷新
```

## 关键设计

### 1. 音频路由监听（核心统计逻辑）

`AudioRouteListener` 使用 `AudioManager.registerAudioDeviceCallback`，
监听 `TYPE_WIRED_HEADPHONES`、`TYPE_WIRED_HEADSET`、`TYPE_BLUETOOTH_A2DP` 等
耳机设备的上下线。耳机上线记会话起点，下线结算时长。

### 2. 跨天拆分

`StatsRepository.splitAcrossDays()` 把一段开始–结束时长按本地时区的自然日边界
拆分到多天，避免跨零点统计错误。

### 3. 澎湃 OS 小组件兼容性

HyperOS 桌面小组件基于标准 `AppWidgetManager`。本项目使用经典 `RemoteViews`
方案（比 Glance 更稳），已配置：

- `res/xml/headphone_stats_widget_info.xml`：尺寸、刷新周期、目标网格
- `res/layout/widget_headphone_stats.xml`：小组件布局
- `HeadphoneStatsWidget`：Provider，异步读库并刷新
- `WidgetRefreshReceiver`：统计服务落库后即时刷新小组件

## 构建

需要 Android Studio（Ladybug 或更新）+ JDK 17。

```bash
# 命令行构建
./gradlew assembleDebug
```

安装后：
1. 打开 App，点「开始」启动统计服务。
2. 长按桌面 → 添加小组件 → 选择「耳机使用时长」。

## 说明与后续

- 示例中「开始 / 停止」按钮骨架已预留，实际应调用 `TrackingService.start/stop(context)`。
- 通知权限（Android 13+）与前台服务权限需在首次运行时授权。
- 实际统计时建议过滤「仅媒体播放状态」以减少误计（可选开关）。
- 图表可替换为 yCharts 或 Vico 等真实图表库以增强展示。
