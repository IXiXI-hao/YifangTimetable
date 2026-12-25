# 一方课表 · Yifang Timetable

> 一方课表，你的课表与提醒中心。

## 项目简介

「一方课表」是一款 Android 课程表与提醒应用，包名 `com.yifang.timetable`，当前完成 P1–P10（v1.1.0）：

- 课表导入：图片、Excel/CSV、手动录入，带预览校验与重复处理
- 作息与学期：多套作息方案、单双周、自动/手动周次
- 今日与周视图：正在上课/下一节高亮、课程详情
- 提醒：作业提醒、课前提醒、精确闹钟 + WorkManager 兜底
- 权限引导：通知权限、精确闹钟、电池优化/自启动
- 数据供给：DataStore 今日课程 JSON + Wear OS Data Layer
- 设置与备份：全量 JSON 导出/导入、关于页与已知限制

## 技术栈

- Kotlin + Jetpack Compose + Material 3
- Navigation Compose
- Hilt
- Room（version = 2）
- WorkManager、AlarmManager
- Kotlinx Serialization
- DataStore

## 构建

```bash
./gradlew assembleDebug
```

APK 输出：`app/build/outputs/apk/debug/app-debug.apk`

## 已知限制

详细内容见 [ISSUES.md](ISSUES.md) 以及应用内「设置 → 关于 → 已知限制」。