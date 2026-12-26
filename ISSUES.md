# 一方课表 — 已知问题与迁移后状态

> 更新日期：2026-12-25
> 说明：本阶段只记录问题与约定，不立即修改实现；后续迭代再逐项优化。

## 一、迁移后状态声明（后续阶段遵循）

- 当前 `applicationId`：`com.yifang.timetable`
- 当前应用名：`一方课表`；英文名：`Yifang Timetable`
- 旧包 `com.example.yifangtimetable` 的数据不迁移，属预期行为。
  - 不读取旧包数据库
  - 不写自动迁移逻辑
  - 不兼容旧 `applicationId`
- 所有新表、新数据从新库起步，Room 的 `version` 从 `1` 开始，不继承旧库 schema；P4 保持 v1，P6 新增提醒两表后当前 `AppDatabase` 为 `version = 2`（`MIGRATION_1_2`）。
- `rootProject.name` 在 P9 已统一改为 `YifangTimetable`（原 `YiFangtimetable`）。
- 图片/Excel 真实解析仍为 Mock。
  - `TimetableMultimodalClient` 接口和 `RepositoryModule` 的 `@Binds` 绑定位置已固化。
  - 本阶段不实现真实多模态调用，不写死任何 API Key。

## 二、已知问题与待优化项

### 1. Room 版本与「从 1 开始」约定偏差（已在 P4 解决）

- 原现状：`AppDatabase` 为 `version = 2`，`DatabaseModule` 注册 `MIGRATION_1_2`。
- P4 处理：新库 schema 已扩展 `schedule_periods`、作息方案字段与 `manualCurrentWeek`，`AppDatabase` 调整为 `version = 1`，移除 `MIGRATION_1_2` 及注册；通过清空新包数据重新建库验证，`PRAGMA user_version = 1`，种子数据与 P4 设置读写正常。

### 2. 本地单元测试执行失败（P9 尝试降级 wrapper，仍为环境阻塞）

- 现状：`testDebugUnitTest` 能完成测试代码编译，但本机 Gradle 9.5 测试进程启动失败：
  `ClassNotFoundException: worker.org.gradle.process.internal.worker.GradleWorkerMain`。
- 已验证：`--no-daemon`、`--no-configuration-cache`、切换 JDK 21 后仍失败；`assembleDebug` 正常。
- P9 尝试：将 wrapper 临时切到 `gradle-8.11.1-bin.zip`（官方校验值一致，缓存于 `~/.gradle/wrapper/dists/gradle-8.11.1-bin`），`gradlew --version` 可识别 8.11.1；但执行 `testDebugUnitTest` / `help` 在 Gradle Kotlin DSL 脚本编译阶段失败 `IllegalArgumentException: 25.0.3`（8.11.1 内置 Kotlin 2.0.20 不兼容 `gradle-daemon-jvm.properties` 指定的 JVM 25.0.3，且项目使用 AGP 9.3.0）。为避免破坏可构建状态，已恢复 `gradle-9.5.0-bin.zip` + 原 SHA-256。
- 结论：`testDebugUnitTest` 属环境/工具链阻塞，`WeekPatternTest`、`CsvTimetableParserTest` 测试源码保留未删；相关逻辑继续以模拟器实测为准。
- 日志：`screenshots/p9_wrapper811_version_final.log`、`p9_unit_test_wrapper811.log`、`p9_wrapper811_stacktrace.log`、`p9_unit_test_gradle950.log`。
- 后续优化方向：在匹配 AGP 9.3.0 的 Gradle 9.x + JDK 25 环境中排查测试 worker classpath / `GradleWorkerMain` 加载问题（或升级 AGP/Gradle 到官方匹配组合），恢复单元测试执行。

### 3. 图片与 Excel 真实解析尚未接入

- 现状：
  - 图片解析返回预置 Mock 课程。
  - XLS/XLSX 解析返回预置 Mock 课程。
  - CSV 已真实读取并支持 UTF-8 / GBK。
- 后续优化方向：实现真实 `TimetableMultimodalClient`，在 `RepositoryModule` 替换 Mock 绑定；凭据通过 `BuildConfig`、本地安全配置或自有后端下发，不写死源码。

### 4. Excel 复杂格式解析能力有限

- 现状：暂无真实 XLS/XLSX 解析实现，因此合并单元格、多工作表、复杂表头、公式单元格等场景尚不支持。
- 后续优化方向：接入真实 Excel 解析后补充对应测试样例与错误提示。

### 5. 工程名模板名（P9 已解决）

- 原现状：`settings.gradle.kts` 中 `rootProject.name = "YiFangtimetable"`。
- P9 处理：已改为 `"YifangTimetable"`，`gradlew projects` 输出 `Root project 'YifangTimetable'`；仅 IDE 工程标题变化，不影响应用名与包名。

### 6. 旧包应用仍可能残留在测试设备

- 现状：模拟器上仍可能同时存在旧包 `com.example.yifangtimetable` 与旧数据库。
- 影响：旧包仅作为历史测试安装残留，新包不会读取其数据；属于预期行为。
- 后续优化方向：测试设备可按需卸载旧包；应用代码不增加任何兼容逻辑。

### 7. 自定义周次解析边界

- 现状：自定义周次支持 1–30、逗号/空格等分隔并自动去重排序；输入超出范围或非数字时在编辑弹窗中报错。
- 后续优化方向：如需支持「1-4,6,8-10」这类区间混合写法，再扩展解析规则；本阶段保持当前简洁格式。

### 8. 去重按当前课表维度匹配

- 现状：去重键包含 `profileId`，只在当前课表内判断重复；不同课表之间允许存在相同课程。
- 后续优化方向：如产品需要跨课表全局查重，再调整查询范围与 UI 提示；当前保持按课表隔离。

### 9. 学期管理入口仅覆盖当前激活学期（P4 已知限制）

- 现状：P4 的「学期设置」编辑的是 `SemesterDao.observeActive()` 返回的当前激活学期；种子里的第二学期仅作为多学期数据存在，尚无切换激活学期、新建/删除学期的 UI。
- 影响：多学期切换需后续迭代补足；当前周次、单双周、开学前/学期结束边界与手动覆盖已完整可用。
- 后续优化方向：在 `feature/settings` 增加学期列表与激活切换，保持 `SemesterRepository` Flow 不变。

### 10. 提醒页实现状态（P4 占位，P6 已实现）

- 现状：P5 已实现 `TodayScreen` 的今日时间轴与周视图；P6 已实现 `ReminderScreen` 的作业提醒、课前提醒、权限提示与测试提醒入口；P7 已实现 `PermissionGuideScreen` 应用内权限引导页，并接入设置页与提醒页。
- 后续优化方向：P9 可统一处理主题/依赖清理等遗留工程项。

### 11. 周视图重叠课程未做分栏（P5 已知限制）

- 现状：周视图按星期/节次绝对定位课程块；若同一天同一节次存在多门课程（重叠时间段），课程块会在网格中相互覆盖。
- 后续优化方向：为重叠课程计算 lane 分栏宽度，或点击空白处/重叠课程弹出课程选择列表；当前种子数据无重叠，未在本阶段扩展。

### 12. 早读/晚读/晚自习暂不承载课程（P5 已知限制）

- 现状：P4 作息方案将早读、晚读、晚自习单独归类，但现有 `TimeSlot` 仅使用 `startPeriod`/`endPeriod`（1–24 常规节次），没有分类字段，因此 Today 时间轴与周视图只渲染常规节次内的课程。
- 后续优化方向：如产品需要为早/晚读排课，再扩展 `TimeSlot` 的分类/节次关联并在导入与设置中同步；本阶段不臆造字段。

### 13. 今日状态与倒计时刷新为 20 秒级（P5 已知限制）

- 现状：`TodayViewModel` 每 20 秒刷新一次设备本地时间，用于更新正在上课/下一节高亮与「距离下节课还有 X 分钟」；进入页面时会立即刷新。
- 影响：跨节次边界或倒计时数字最多延迟约 20 秒变化；分钟级展示可接受。
- 后续优化方向：如需精确到秒，可改为对齐分钟边界或更短周期，并配合 Lifecycle 暂停后台刷新。

### 14. 周视图窄列文本自动截断（P5 已知限制）

- 现状：周视图一列约 1/7 屏宽，课程块内教室名称在部分设备上会以省略号截断（如「教学楼 A-2...」）；课程名、节次/时间与完整教室/教师信息可在点击后的详情弹窗查看。
- 后续优化方向：可在窄屏隐藏楼栋前缀只显示教室编号，或通过周视图横向滚动/放大模式提升可读性；本阶段保持 7 列完整周视图。

### 15. 作业提醒未绑定具体学期（P6 已知限制）

- 现状：按 P6 指定字段，`ReminderTask` 只保存 `title/targetWeek/targetWeekday/offsetDays/remindTime/enabled/courseId`，没有 `semesterId` 字段；计算触发日期时使用当前激活学期的 `startDateEpochDay`。
- 影响：切换激活学期后，同一作业提醒的触发日期会随新学期的开学日期重新计算；暂不支持为不同学期分别保存同一作业的触发规则。
- 当前校验：作业目标周次 1–30、目标星期 1–7、提前天数 0–30（UI 校验 0–30，日期计算器要求非负）；不强制把目标周次限制在当前学期 `totalWeeks` 内，触发日期按 epochDay 纯日期加减自然跨月/跨周/学年；触发日早于今天或触发时刻已过的规则标「已过期」并跳过 AlarmManager 调度。
- 后续优化方向：如产品需要跨学期并存，再为 `ReminderTask` 增加 `semesterId` 与迁移；本阶段不臆造字段。

### 16. 多偏移分组键基于既有字段（P6 已知限制）

- 现状：同一任务的多个 `offsetDays` 以多行 `ReminderTask` 存储，UI 按 `(title, targetWeek, targetWeekday, remindTime, courseId)` 分组展示；没有独立 taskGroupId。
- 影响：若用户通过其他方式写入相同上述组合的不同规则，会被视为同一任务组；编辑时按该组整体保存并复用/增删行。
- 后续优化方向：如需严格的组 ID 语义，可在后续 schema 升级增加分组字段。

### 17. 课程课前提醒每门课仅一条（P6 已知限制）

- 现状：`CourseReminder` 以 `courseId` 唯一索引约束，每门课程一条提醒规则、一个 `offsetMinutes`（0–1440）。
- 课程开始时间只从当前生效作息方案的常规节次 `startPeriod` 开始时间推算；早读/晚读/晚自习不承载课程（同 P5 限制），当前日期无生效作息方案时不调度课程提醒。
- 后续优化方向：如需同课程多偏移/多条提醒，可移除唯一索引并扩展 UI 分组；本阶段保持简洁单条语义。

### 18. 精确闹钟权限与 P7 权限引导页（P7 已实现，仍有平台限制）

- 现状：Android 12+ 无 `SCHEDULE_EXACT_ALARM` 权限时自动降级为 `setAndAllowWhileIdle`；P7 新增 `feature/settings/PermissionGuideScreen` 与 `PermissionChecker`，集中展示通知、精确闹钟、电池优化、自启动状态并提供系统设置入口；提醒页横幅已改为跳转应用内权限引导页。
- 实测：降级模式下 AlarmManager 窗口约 +22 分钟；授予权限后同一作业闹钟 `window=0 exactAllowReason=permission`。
- 平台限制：自启动状态无法通过公开 API 检测，固定显示「系统不支持自动检测」并给出厂商引导；厂商组件不可解析时回退应用详情页。电池优化按钮打开系统电池优化列表，需要用户手动选择「一方课表」；未声明 `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` 权限。
- 后续优化方向：如需更细的厂商自启动状态或直达弹窗，再评估机型适配与额外权限声明。

### 19. WorkManager 兜底周期与补发窗口（P6 已知限制）

- 现状：`ReminderFallbackWorker` 以 WorkManager 最小周期 15 分钟（flex 5 分钟）运行；`performFallbackCheck` 只补发最近 30 分钟内应触发且未投递的提醒，然后重建 AlarmManager 调度。
- 已投递去重使用 SharedPreferences 键 `homework_<id>_<triggerAt>` / `course_<id>_<triggerAt>`，保留 7 天；清空应用数据会重置。
- 未添加 `BOOT_COMPLETED` Receiver：系统重启后 AlarmManager 清除，依赖 WorkManager 持久任务下一次执行或用户打开 App 时 `Application` 重建闹钟。
- 注意：当天已过时刻的作业会在 UI 标「已过期」并跳过 AlarmManager 调度；若该触发时刻仍在最近 30 分钟窗口内，WorkManager 兜底可能按错过提醒补发一次（实测 `Falklb` 13:20 用例）；更早的触发不会补发。

### 20. Room 版本由 1 升至 2（P6 架构变更）

- 现状：P6 扩展 `reminder_tasks` 与 `course_reminders` 两张表，`AppDatabase` 由 `version = 1` 升至 `version = 2`，提供 `AppDatabaseMigrations.MIGRATION_1_2`。
- 已验证：从 P5 的 v1 数据库升级后保留全部种子数据（semesters=2, schedule_profiles=3, schedule_periods=41, courses=3, time_slots=6），新表为空，`PRAGMA user_version = 2`，`foreign_key_check` 为空；新安装直接建 v2 库并 seed。
- 说明：这是 P4 建库后第一次正常 schema 升级，后续新增表继续走 Migration 递增版本。

### 21. 通知渠道与系统来源名语言差异（P6 已知限制）

- 现状：通知标题与正文统一以「一方课表」自称；通知渠道在 `YifangTimetableApplication.onCreate()` 中创建，分为 `作业提醒`（`homework_reminders`）和 `课前提醒`（`course_reminders`）。
- 系统通知面板的来源 App 名跟随系统语言：中文显示「一方课表」，英文 locale 显示 `Yifang Timetable`（来自 `values-en/strings.xml`），属预期行为。
- 作业提醒通知正文当前为「作业提醒：{标题}（《课程》）」，未提供自定义提醒文案字段；课程提醒正文为「一方课表提醒：下一节《课程》在 {教室}，记得带好课本」，与标题「一方课表」保持一致。

### 22. 权限引导页状态刷新方式（P7 已知限制）

- 现状：`PermissionChecker` 在 `PermissionGuideViewModel` 初始化、页面 `ON_RESUME`、顶部「刷新」按钮以及从系统页面返回时重新采集快照；不会持续监听系统权限变更。
- 通知权限在 Android 13+ 首次点击「去设置」会请求 `POST_NOTIFICATIONS` 运行时权限；若用户拒绝且系统不再弹出授权框，同一页面会话中后续点击会跳转系统通知设置。
- 每个权限项的状态与说明均在 ViewModel/PermissionChecker 中生成，Composable 不直接调用系统权限检查 API；Composable 仅负责承载 `RequestPermission` launcher。
- 自启动状态固定为「系统不支持自动检测」，按 `Build.MANUFACTURER` 给出小米/红米、华为/荣耀、OPPO/一加/realme、vivo/iQOO、三星等引导文案；模拟器（Google）等无厂商入口时回退应用详情页。

### 23. 权限引导页测试入口行为（P7 已知限制，v1.1.0 已拆分通知 ID）

- 发送测试通知使用 `ReminderNotificationBuilder.showTestReminder()`，通知 ID `300_001`，标题「一方课表」，正文以「测试通知」开头；通知权限未开启时不会发送，并在页面给出提示。
- 测试精确闹钟使用 `ReminderNotificationBuilder.showTestAlarmReminder()`，通知 ID `300_002`（与测试通知不相等，互不覆盖），标题「一方课表」，正文以「测试精确闹钟」开头；闹钟链路复用 `ReminderScheduler.scheduleTestReminder(delayMillis = 5000)` 与请求码 `999999`，不会写入 `reminder_tasks` 或 `course_reminders`。
- 两条测试通知共用作业提醒渠道（`homework_reminders`），本轮未新建通知渠道；测试精确闹钟在无精确闹钟权限时仍会安排，但提醒可能延迟数分钟送达，页面文案中明确提示。
- 权限页复用 `androidx.compose.ui.platform.LocalLifecycleOwner`，与现有 ReminderScreen 一致，存在已弃用警告但不影响编译与运行。

### 24. P8 今日课程数据供给与 Wear Data Layer 限制

- 现状：`data/payload/` 已实现 `TodayCoursesPayloadProvider`、`TodayCoursesDataStoreWriter`、`TodayCoursesWearDataLayerSync`、`TodayCoursesPayloadCoordinator` 和 `TodayCoursesMidnightWorker`；由 `SemesterRepository` / `ScheduleProfileRepository` / `CourseRepository` / `TimeSlotRepository` 的 Flow 驱动，写入 DataStore key `today_courses_json` 并同步 Wear OS Data Layer `/today_courses`。
- 字段约定：JSON 字段为 `date`（`yyyy-MM-dd`）、`weekday`（1=周一…7=周日）、`currentWeek`（无学期/未开学/学期结束为 `null`）、`courses[name,startTime,endTime,room,periodIndex]`；`periodIndex` 取起始节次（1-based），`room` 为空时写空字符串；`startTime/endTime` 由 P4 当前作息常规节次推算。
- 去重：payload 内按 P3 去重键（课程名规范化 + weekday + startPeriod + endPeriod + 规范化 weekPattern）去重，同一键保留 slotId 最小的一条；不改数据库中的「保留两者」数据。
- Wear 限制：当前模拟器无 Wear OS 设备且无 Wear OS 手机侧 Play services 模块（日志 `Wearable.API is not available on this device`），已验证无连接时待补推标记（`wear_pending_push`、`wear_pending_json`、`wear_pending_updated_at`）落盘；DataMap 在真实手表端接收未做端到端验证。待补推仅在下一次同步触发（仓库变更 / 应用启动 / 跨天 Worker）时重试，未监听节点连接事件即时补推；推送使用 `PutDataRequest.setUrgent()`。
- 实测：第 16 周周四初始 `courses=[]`；手动覆盖第 15 周后 payload 变为 `大学英语 13:30–15:10 room=教学楼 B-105 periodIndex=7`；单节时长改为 50 分钟后重算为 `14:00–15:50`；恢复后手动导入 `P8Test` 触发 `08:00–09:40 Room101 periodIndex=1`；跨天测试临时将模拟器时间设为 2026-12-25 00:01 并强制运行 WorkManager 任务，payload 重写为 `date=2026-12-25 weekday=5 数据结构 11:40–13:20 room=实验楼 C-302 periodIndex=5`。测试后已恢复系统时间并清理测试数据。
- 后续优化方向：接入真实 Wear OS 设备验证 DataMap 接收与 `updatedAt`；可增加节点连接监听或独立补推 Worker；若产品需要手表端展示教师/结束节次等，再扩展 JSON 字段需同步修改手表消费端。

### 25. P8 跨天 Worker 调度窗口（P8 已知限制）

- 现状：`TodayCoursesMidnightScheduler` 使用 WorkManager 24 小时周期任务，首次 `initialDelay` 为下一个本地午夜后 5 秒，`ExistingPeriodicWorkPolicy.KEEP`；`TodayCoursesMidnightWorker` 重算当日 payload 并重写 DataStore 与 Data Layer。
- 平台限制：WorkManager 触发时间受系统调度、Doze 与省电策略影响，不保证午夜整点；时区/夏令时变化后周期可能相对本地午夜漂移。进程存活时 Provider 内置午夜定时 Flow 会在本地跨天后即时重算，作为应用内兜底。
- 验证边界：已通过 `cmd jobscheduler run -f -n androidx.work.systemjobscheduler com.yifang.timetable <jobId>` 强制触发 Worker 验证跨天重算链路；进程被系统杀死后的 WorkManager 冷启动路径未在模拟器上单独强制验证，代码使用与 `ReminderFallbackWorker` 相同的 Hilt `EntryPointAccessors` 模式。

### 26. P9 全量 JSON 备份与导入的当前语义（含已知限制）

- 备份协议：`feature/settings/export/model/BackupModels.kt` 定义 `TimetableBackup(schemaVersion = 1, exportedAt, semesters, scheduleProfiles, schedulePeriods, courses, timeSlots, reminderTasks, courseReminders)`，覆盖 7 张业务表；`BackupJsonCodec` 先校验顶层 schemaVersion=1、exportedAt、7 个数组字段，再校验字段/外键/范围/重复 ID/周模式；`TimetableBackupRepository` 通过 SAF `CreateDocument`/`OpenDocument` + ContentResolver 读写，不写死外部路径。
- 导入合并：学期按 `(name, startDateEpochDay, totalWeeks)` 匹配复用/更新或新增，备份含生效学期时重置唯一 active；作息方案按 `(semesterId, name, 起止日期, 单节时长, 课间, 总节数)` 匹配，匹配则覆盖 periods，新增则插入；课程按 P3.5 去重键比对，重复项默认跳过，可选跳过/覆盖/保留两者；作业提醒按业务字段去重后插入并映射 courseId；课前提醒按目标课程 upsert。
- 已知限制（用户可感知已写入关于页「已知限制」）：
  - 旧包 `com.example.yifangtimetable` 不自动迁移，且旧包没有 JSON 导出入口；若旧包无导出功能，只能在新版重新录入或通过 CSV/手动导入重建课表（关于页与备份页已有说明）。
  - 导入预览只逐条展示课程重复项；学期/作息方案/提醒规则的冲突由合并规则自动处理，不逐项让用户确认；备份中 active 学期/作息标记会按备份恢复，可能改变当前生效方案。
  - 重复的作业/课前提醒会静默跳过，结果只汇总新增数量，不列出被跳过的提醒明细。
  - 备份读取上限 10 MB，仅 UTF-8；无导入/导出进度条；导出结果默认折叠保存位置，可展开查看并一键复制。
  - 旧版本或未知 schemaVersion 会明确报错且不进入预览。
- 后续优化方向：按需增加学期/作息/提醒冲突预览与开关、跳过明细列表、大文件分块进度；真实 Wear DataLayer 端到端验证仍沿用 #24 未闭合。

### 27. P9 设置页收口与已知限制入口（v1.1.0 已更新）

- 设置页 6 个快速入口（通知管理、作息方案切换、学期设置、权限引导、课表 JSON 导出/导入、关于）与底部四 Tab 保持不变；作息方案开关对应「备用方案」，今日课程与提醒在保存/切换后自动更新。
- 关于页版本行只展示「版本 x.y.z」；当前包名弱化为「排障信息」小字，旧包升级说明中的旧包名保留用于排障。
- v1.1.0 起测试通知与测试精确闹钟使用两个不同通知 ID，两条通知可并存，后者不再覆盖前者。

### 28. P10 / v1.1.0 体验收口关键实现与限制

- 测试通知（ID `300_001`）与测试精确闹钟（ID `300_002`）互不覆盖；两条共用作业提醒渠道，未新建渠道。
- 备份结果卡片突出文件名、时间与大小；完整保存位置 URI 默认折叠为单行小字，提供「展开 / 收起」与「复制」按钮（Compose 剪贴板），不保存 URI 历史。
- 重复项统一使用共享 amber 警示色（`WarningContainer = 0xFFFFE7C2`、`WarningContent = 0xFF8A5200`，见 `ui/theme/Color.kt`），备份预览与导入预览配色一致；不再使用报错红或成功绿表示重复。
- 重复项去掉与三选项语义重叠的独立复选框，直接以「跳过 / 覆盖 / 保留两者」Chip 选择处理方式，默认「跳过」；ViewModel / Repository 合并逻辑与事件定义未改，`DuplicateCheckedChanged` 事件保留但 UI 不再调用。
- 本轮仅做 UI 与文案收口：数据表结构、备份协议版本、提醒调度与权限判定逻辑均未改动；图片 / Excel 真实解析仍为 Mock，Wear OS 端到端验证沿用 #24 未闭合。

### 29. 备份页「复制」按钮反馈态暂未自动复位（v1.1.0 遗留）

- 现状：`BackupScreen.kt` 的 `ExportResultCard` 点击「复制」后按钮文案即时切换为「已复制」，剪贴板写入正常；但 1.5 秒后自动恢复为「复制」的定时复位在当前 Compose 版本（Kotlin 2.2.10 / Compose BOM 2026.02.01）下未能稳定接入。
- 已尝试：卡片内 `LaunchedEffect(copied)+delay`、`rememberCoroutineScope+scope.launch`、`Handler.postDelayed`、抽取独立 `CopyButton` 透传 Boolean 参数、ViewModel `copyFeedback` StateFlow + 事件复位；任一卡片侧定时/协程结构加入后，本地反馈态的即时标签刷新即不生效（同卡「展开/收起」内部态刷新正常，边界疑似与该 LazyColumn item 内小卡片的状态 memoization 有关）。
- 影响：用户看到「已复制」后会停留，不会自动变回「复制」；剪贴板复制功能本身不受影响。
- 后续优化方向：将结果卡整体内联到 `BackupSourceContent`（与已验证可由 ViewModel 状态刷新标签的「导出 JSON」按钮同层），或定位该 Compose 版本在 LazyColumn item 抽取卡片内的状态跳转/跳过规则，再接回 1.5s 复位。

### 30. P11 / v1.2.0 极简主界面与可编辑整周课表（实现与限制）

- 数据层：`courses` 新增 `isCustom INTEGER NOT NULL DEFAULT 0`（`Room version = 3`，`MIGRATION_2_3`，旧库 2→3 迁移保留既有数据）；课程为 `isCustom=false`，日程项为 `isCustom=true`。去重键纳入 `isCustom`，导入与备份恢复按类型分别查重。
- 两套写库入口口径：
  - 导入链路（图片/Excel/CSV/手动录入预览）仍走 `TimetableImportRepository` 预览确认后写库，写入的课程一律 `isCustom=false`，保留原有预览/重复处理流程。
  - 课表页直接编辑走 `ScheduleEditorRepository`（事务写库）：新增课程/日程、更新当前时间段、删除整门课程；保存/删除后调用 `reminderScheduler.rescheduleAll()`，Flow 自动刷新今日/课表/数据供给。
- 多时间段课程口径：编辑器中名称/教师/地点/颜色作用于整门课程；星期/节次/周次作用于当前点击的时间段，并提示「这门课共有 N 个时间段；此处修改的是当前时间段」。删除 = 删除整门课程（含全部时间段与课前提醒规则，外键级联；作业提醒 courseId 按 SET NULL 解绑）。
- 类型切换：课程改日程时删除该课程的课前提醒规则，`teacher=null`、颜色存中性灰 `#94A3B8`；日程改课程时不自动补建提醒规则。日程项不创建课前提醒规则；提醒页取数与调度均过滤 `isCustom=true`，日程项不出现在提醒页、不参与触发。
- 课表网格：12 节及以内按行高自适应压缩到一屏内完整显示；节次 >12 时行高约 48dp 并允许纵向滚动，字号不小于 9sp。首屏要求 448×997dp 模拟器上不滚动即可看到周一到周日列与第 1–12 节最后一行。
- 编辑器校验：名称非空、星期 1–7、节次合法、结束节≥开始节、周次 1–30、自定义周次可解析；不合法行内红字提示且不写库。同周次下与已有块（课程/日程，排除自身）时间重叠时给出 amber 提示「与「xxx」时间重叠，课表会相互覆盖」，不阻断保存。
- 备份兼容：`BackupCourse` 增加 `isCustom`（默认 false，旧备份缺省解码为 false）；导出/恢复映射 `isCustom`，覆盖时保留/写入类型；日程恢复后仍为日程、教师为空、地点保留；`schemaVersion` 保持 1。
- v1.1 遗留清理：删除 `BackupEvent.DuplicateCheckedChanged` 及 `BackupViewModel` 对应处理器 / `updateResetResolution`（#28 中「事件保留但 UI 不再调用」的描述本轮已闭环）；权限引导页未授权状态由 error 红改为 amber 警示色，与重复项一致。
- 编辑器写库修复（v1.2.0 复核 P0）：更新已有项时按 `editingSlotId` 定位原 `time_slots` 行做 REPLACE，不再恒以 id=0 插入导致重复时间段；`editingSlotId` 缺失时回退取该课程首条 slot，仍为空则跳过 slot 写入，不会误插重复行。
- 未覆盖/后续：学期结束、未开学、无生效作息方案本轮仅给简洁占位卡，完整归档与提示在 v1.3.0；编辑器暂不支持一次为同一课程批量保存多个时间段；重叠课程仍按绝对定位覆盖（沿用 #11 分栏限制）。

### 31. P12 / v1.3.0 学期归档、历往学期、新学期与启动页偏好（实现与限制）

- Room 3→4：`semesters` 新增 `isArchived INTEGER NOT NULL DEFAULT 0`、`archivedAtEpochDay INTEGER`；`MIGRATION_3_4` 保留既有数据，旧学期缺省未归档。归档与 active 是两套标记：归档不代表停用，`isActive` 仍由生效学期解析维护。
- 自动归档：`SemesterArchiveCoordinator`（Mutex 防重入、只更新 `isArchived=0` 的行、不覆盖首次归档日）在今日页/课表页监听 FINISHED 且非手动周次覆盖时触发；手动覆盖期间（IN_PROGRESS）不归档；已归档行不再写库。
- 课表结束态：默认周 = 总周数（最后一周），可 ‹ 回看更早周，› 在最后一周禁用；`isCurrentWeek=false`、不高亮今天列、不显示「回到当前周」；TopBar 保留「＋ 添加」，结束横幅含导入课表 / 新学期设置 / 历往学期入口。横幅占位后首屏可能放不下第 12 节，允许纵向滚动。
- 历往学期：设置页新增「历往学期」入口；列表按开学日期倒序，展示课程数 / 日程数（按 `isCustom` 区分）；详情页只读，复用整周网格（`readOnly` 不可点、无波纹），无添加 / 编辑 / 删除，作息方案取该学期 active 方案、缺省取最近一个。
- 新学期：表单默认建议名（8–12 月 → 春季、1–7 月 → 秋季）、下一周周一、20 周；校验名称非空、日期可解析、周数 1–30。创建事务：旧 active 学期转归档、插入新 active 学期、复制最近旧方案的节次/课间/节数生成默认作息方案与节次，不建课程 / 日程 / 提醒规则；创建后 `rescheduleAll()` 并回课表 Tab。
- 启动页偏好：`launch_prefs` DataStore 存 `launch_tab`（today / schedule，缺省 today），冷启动按偏好选择起始 Tab；读取期间显示背景空态，偏好只影响下次冷启动。
- 全局按钮胶囊化：新增 `PillOutlinedButton / PillTonalButton / PillErrorOutlinedButton`（999dp 圆角、高 ≥36dp），feature 下业务 `TextButton` 全部替换；保存/确认用 tonal，取消/返回/次要描边，删除/移除 error 描边。
- 备份兼容：`BackupSemester` 增加 `isArchived`（默认 false）、`archivedAtEpochDay`（可空）；旧备份缺省按未归档解析；`schemaVersion` 保持 1。
- 未覆盖/限制：
  - 历往学期只读取自该学期既有作息方案，不支持在归档页调整方案；
  - 新建学期复制最近旧方案的外壳参数（节次/课间/节数），不复制课程与时间段；
  - 旧作业提醒不跨学期迁移：新建学期后旧学期作业提醒按旧开学日期计算，过期即跳过，不自动迁移；
  - 未开学：占位卡保留状态文案，空课表时补一句引导与「导入课表」主按钮（跳转现有导入页），仅对 NOT_STARTED 生效；无生效作息方案仍为纯占位卡；空课表引导卡仅在 ACTIVE 阶段出现；
  - 备份「复制」反馈态自动复位仍挂 #29；重叠课程分栏限制沿用 #11。

### 32. P13 / v1.4.0 今日记一笔与备注一次性提醒（实现与限制）

- Room 4→5：新增 `homework_notes` 表（`id` 自增、`courseId` 可空外键 SET NULL、`courseName`、`noteDateEpochDay`、`content`、`imagePaths` JSON 数组、`remindAtEpochMillis`、`createdAtMillis`、`updatedAtMillis`），`MIGRATION_4_5` 建表与 `courseId` 索引，既有表与数据原样保留。
- 入口：仅今日页「正在上课」的非日程课程卡片显示「记一笔」胶囊；点按直接进记一笔弹窗，其他状态课程点按仍是只读详情；日程项不可记一笔。
- 编辑器：新建/编辑共用同一弹窗；顶部只读课程名与节次时间、日期；多行文字；图片最多 4 张，支持拍照（FileProvider）与系统相册选择；草稿（文字、已选图片、提醒选择）保存在 ViewModel，跳转系统选择器不丢失；取消时清理本次新增图片，保存时才删除被移除的原图。
- 提醒：默认「不提醒」；可选 10 分钟后 / 30 分钟后 / 1 小时后 / 今晚 20:00 / 自定义 HH:mm；已过的快捷项置灰，自定义时间需格式合法且晚于当前时刻；一次性提醒按 `remindAtEpochMillis` 排精确闹钟，编辑改时间后旧闹钟随新时间重排，删除后取消排期。
- 调度：备注提醒不依赖 active 学期，单独排期（30 天窗口）；`HOMEWORK_NOTE` 类型，requestCode 300_000 段、通知 id 400_000 段；fallback 补检只扫回看窗口内未送达的备注提醒；deliveryKey `homework_note_{id}_{triggerAt}` 防重复。
- 备份：`TimetableBackup.homeworkNotes` 为可空列表，旧备份缺字段时不动现有备注；导出不含图片文件与文件名；恢复时按课程名匹配 `courseId`，匹配不到置空，图片路径一律置空；导入后 `rescheduleAll()` 带上备注提醒。
- 未覆盖/限制：
  - 备份不含备注图片，跨设备恢复后图片需重新添加，也不清理本地遗留图片文件；
  - 备注提醒不在提醒页展示和管理，提醒页只含作业截止提醒与课前提醒；
  - 备注按保存当天（`noteDateEpochDay`）出现在今日区块，不按课程周次回溯到其他日期；
  - 备注提醒依赖通知权限与精确闹钟权限，未授予时可能不送达；
  - 单测环境仍受 GradleWorkerMain 阻塞，未补本地单测。

### 33. P14 / v1.5.0 课表网格点按与长按拖选直接添加（实现与限制）

- 入口调整：课表页 TopBar 仅保留标题「课表」，移除右上角「＋ 添加」胶囊及 `AddClicked` 事件；新增路径改为网格内交互（本节取代 #31 中「TopBar 保留『＋ 添加』」的旧口径）。
- 交互：可编辑网格（ACTIVE / FINISHED）支持单击空白格按单节打开编辑器；长按起手并拖动框选连续多节（锁定起点列，纵向取锚点~当前节次区间），松手后按区间打开编辑器；长按起手触发 LongPress 触感反馈；选区以半透明 primary（alpha 0.18）+ 1.5dp primary 描边圆角矩形绘制在网格底层，不遮挡已有块。点已有块仍走原编辑弹窗，点击由块 `clickable` 消费，不穿透到网格手势。
- 草稿口径：`CellTapped` 按单节、`DraftForSelection` 按区间构造新建草稿；星期/开始节/结束节由命中格预填，其余字段沿用既有新建态（类型课程、名称/教师/地点空、每周、默认色板首项 `#4F6BED`、自定义周次空）。偏差：新建草稿 `endWeek` 取当前学期 `totalWeeks`（而非固定 1），保证每周课程在第 16 周等非首周可见；`startWeek=1`。
- 只读：历往学期详情页 `readOnly=true` 时不挂网格点按/拖选手势、块不可点；归档页未改。
- 手势实现口径：两个独立 `pointerInput` 串联（`detectTapGestures` + `detectDragGesturesAfterLongPress`），选择态为网格内部 `remember` 局部状态，不进入 ViewModel 流；编辑器弹窗打开后选区即清除。坐标换算按网格本地 px（左轴 34dp 除外），列 `(x/colW).coerceIn(0,6)+1`、行 `(y/rowH).coerceIn(0,n-1)+1`，越界 clamp 不崩。
- 已知限制 / 未覆盖：
  - 不支持跨列框选（拖选锁定起点列），后续如需横向多列选区再扩展；
  - 不支持拖拽移动 / 复制已有课程块，也没有块长按菜单；块的编辑/删除仍走点按弹窗；
  - 手势在 `LazyColumn` 内：长按阈值前若移动超过 touch slop 会让位给纵向滚动；长按起手后的拖动由拖选手势 consume，不再触发滚动。12 节一屏内一般不滚动，节次 >12 时纵向滚动与拖选的边界仍按现有 Compose 手势仲裁，未做专门锁定；
  - 重叠课程仍按绝对定位覆盖（沿用 #11 分栏限制）；拖选覆盖已有块仅复用既有 amber 重叠提示，不拦截；
  - 模拟器注入：`input swipe` 匀速移动会先被滚动抢走、不触发长按拖选；实测可用 `input motionevent DOWN → sleep 0.8s → 多条 MOVE → UP` 序列，真实设备手势由 Compose 手势系统正常识别；
  - 本轮无 DB schema / 备份协议 / 提醒调度变更，Room 仍为 `version = 5`；单测环境阻塞沿用 #2，未补本地单测。
