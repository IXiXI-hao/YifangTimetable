# 一方课表 · 项目管理

> 版本基线：P1–P9（`53207ce`）→ v1.1.0（`893d6f3`）→ v1.2.0（`70db6db`）→ v1.3.0（`0ee5afe`）→ 第二轮 v1.4.0（`3910e85`）→ **v1.5.0（本次提交）**
> 说明：本文件记录多 Agent 协作的角色分工、迭代路线图、版本范围、验收清单、已知限制与变更记录。产品级目标见 [docs/PRODUCT_REQUIREMENTS.md](docs/PRODUCT_REQUIREMENTS.md)。

## 1. 角色分工（多 Agent 自我迭代）

| 角色 | 承担者 | 职责 | 产出 |
| --- | --- | --- | --- |
| 项目经理 Agent（PM） | OrganizerAgent | 排期与范围取舍、任务拆解、评审裁决、风险控制、文档与版本收口、最终验收 | 本文件、`CHANGELOG.md`、版本提交 |
| 用户 / 产品体验 Agent | Subagent | 以普通学生视角走查页面，提出体验需求与可验证验收标准；实现后独立复核验收 | `docs/reviews/vX.Y.Z-user-requirements.md`、`docs/reviews/vX.Y.Z-user-acceptance.md` |
| 开发 Agent | Subagent | 按 PM 确认的范围实现代码改动，保证编译通过、不破坏既有功能与测试 | 源码改动、`ISSUES.md` 更新、本地提交 |
| 发布 / 上传 | MainAgent（本流程外） | 推送 GitHub、打版本 tag（本流程不 push、不改 remote、不写入任何 Token） | 远程仓库与 tag |

### 迭代闭环

1. **需求**：用户 Agent 只读走查现有页面，输出需求清单（U#）、优先级（P0/P1/P2）与验收标准（AC#）。
2. **裁决**：PM 按「不改底部四 Tab 顺序 / 不重写已有模块 / 不引入真实多模态 Key / 低风险高收益优先」做范围取舍。
3. **实现**：开发 Agent 仅实现 PM 确认的条目，运行 `assembleDebug` 与单元测试。
4. **复核**：用户 Agent 逐条静态走查验收；PM 在可用模拟器上做安装与冒烟截图验证。
5. **收口**：PM 汇总验收结果、更新 `CHANGELOG.md` 与本文件，确认 `git status --porcelain` 干净后提交本地 commit，并给出建议 tag（如 `v1.1.0`）。
6. **上传**：由 MainAgent 统一 push 与打 tag，每个版本至少一个独立 commit。

## 2. 迭代路线图

| 版本 | 主题 | 核心范围 | 状态 |
| --- | --- | --- | --- |
| v1.1.0（P10） | 体验收口 | 设置页精简与去技术词；权限引导页测试通知/测试闹钟通知 ID 分离与信息精简；备份/导入预览微调（URI 折叠、重复项警示色、选项收敛）；低风险文案与空状态修复；版本号升至 1.1.0 | 已交付 `893d6f3` |
| v1.2.0（P11） | 极简主界面与可编辑整周课表 | 「今日」极简（去掉周视图切换与多余控件）；「课表」整周一屏课表；自定义日程项（课程/日程同表区分）；课表内直接编辑（新增/编辑/删除）；首次导入引导；Room `2→3`（`courses.isCustom`） | 已交付 `70db6db`（验收 20/20 通过） |
| v1.3.0（P12） | 学期结束 · 归档 · 启动页 · 全局按钮 | 学期结束提示与最后一周默认；学期自动归档与「历往学期」只读查看；「新学期设置」；设置内「启动页」（今日/课表）持久化；全局文字按钮胶囊化/描边化；Room `3→4`（`semesters.isArchived/archivedAtEpochDay`） | 已交付（本次提交；验收 18/18 通过） |
| v1.4.0（P13） | 今日 · 进行中课程作业 / 备注提醒 | 今日页进行中课程卡片 →「记一笔」弹窗（文字 + 图片，拍照 / 相册，图片持久化到应用私有目录）；提醒时间与一次性提醒（复用现有提醒调度与通知，文案含「一方课表」）；今日页「今日作业 · 备注」列表（查看 / 编辑 / 删除）；Room `4→5` 新增 `homework_notes` 表；备份文字元数据兼容 | 已交付（本次提交；验收 17/17 通过） |
| v1.5.0（P14） | 课表 · 网格点按 / 拖选直接添加 | 移除课表页右上角「＋ 添加」；点击空白方格预填该星期 + 起始节次新增；长按拖选同列连续节次预填起止节新增；点击已有块仍进编辑弹窗；只读网格（历往）不响应；保留首次导入引导与 v1.3 全部功能 | 已交付（本次提交；验收 12 通过 / 1 部分（>12 节滚动共存未实测）/ 0 未通过） |
| v1.6.0+ | 能力扩展 | 图片 / Excel 真实解析接入（可替换 Repository，仍不写死 Key）；周视图重叠课程分栏、早读/晚读/晚自习承载课程；每门课多条课前提醒；Wear OS / Glance 端展示与端到端验证；重复项批量处理；学期管理；跨学期提醒迁移；备份复制复位 | 候选 |

> 产品级目标与版本拆分见 [docs/PRODUCT_REQUIREMENTS.md](docs/PRODUCT_REQUIREMENTS.md)。
> 路线图可随每轮验收与用户反馈调整；任何版本仍以「不改底部四 Tab 顺序、不重写已有模块、不删既有测试」为底线。

> 变更记录补充：v1.1.0 提交为 `893d6f3`（24 个文件，+837/−224），验收记录见 `docs/reviews/v1.1.0-user-acceptance.md`（最终 15/15 通过）、运行验证见 `docs/reviews/v1.1.0-runtime-smoke.md`。

## 3. 当前版本范围（v1.1.0）

### 纳入本轮

| 需求 | 内容 | 优先级 | 说明 |
| --- | --- | --- | --- |
| U1 | 移除设置页标题栏下与入口重复的「作息方案 / 学期设置」FilterChip 行 | P0 | 6 个核心入口全部保留可达；`SettingsTab` 枚举与选中态继续用于内容区切换 |
| U7 | 测试通知与测试精确闹钟使用不同通知 ID，标题均带「一方课表」，正文以「测试通知 / 测试闹钟」区分 | P0 | 仅新增 ID 与文案分支，不改调度链路 |
| U2 | 设置页快捷入口副标题口语化 | P1 | 去掉 isActive、Flow、业务表等词 |
| U3 | 作息方案卡片 / 编辑器 / 生效规则卡去技术词，`isActive` 统一表述为「备用方案」 | P1 | 开关语义与数据字段不变 |
| U4 | 学期设置页与保存提示消息去技术词（Flow / Today / Reminder / isActive） | P1 | `SettingsViewModel` 提示文案同步调整 |
| U8 | 权限引导页精简开发者信息（包名、API 级别、footer），说明卡改口语化 | P1 | 状态卡片与测试按钮更靠前 |
| U9 | `PermissionChecker` 详情文案去掉权限常量名与方法名 | P1 | 判定逻辑不变 |
| U10 | 备份页导出结果弱化超长 URI：默认折叠、可复制，突出文件名 | P1 | 「从 JSON 恢复」不被挤出首屏 |
| U11 | 重复项「已存在」标签改 amber 警告色（非 error 红、非成功绿），导入预览与备份预览一致 | P1 | 仅配色与文案 |
| U12 | 重复项交互收敛：去掉与三选项语义重叠的独立复选框，三 Chip 即处理方式，默认「跳过」 | P2 | 保持 SKIP / OVERWRITE / KEEP_BOTH 逻辑与 ViewModel 事件不变 |
| U13 | 备份 / 导入页文案去技术化（Room、SAF、OpenDocument、schemaVersion、业务表） | P1 | 含按钮「正在写入…」 |
| U5 / U6 / U14 / U15 / U16 | 布局收紧、空状态误用红色修正、提醒页调度说明去框架名、关于页包名弱化、空态与文案一致性巡检 | P2 | 低风险顺手清理 |
| — | 版本号 `versionName = "1.1.0"`、`versionCode = 2`；`ISSUES.md` 同步更新 | — | 关于页自动显示新版本 |

### 明确不做（v1.2.0 及以后）

- 底部四个 Tab 顺序、命名与结构；数据表结构、备份协议版本、提醒调度与权限判定逻辑。
- 图片 / Excel 真实多模态解析接入；真实 API Key。
- 手表 / 小组件 UI；多学期切换 UI；周视图分栏；每课多条课前提醒；批量操作。
- push 远程、修改 `git remote`。

## 4. 验收清单（v1.1.0）

> 来源：`docs/reviews/v1.1.0-user-requirements.md` 的 AC1–AC15；由用户 Agent 静态走查 + PM 模拟器冒烟共同判定，逐条结果见 `docs/reviews/v1.1.0-user-acceptance.md`。

- [x] AC1 静态：测试通知与测试闹钟的通知 ID 不相等
- [x] AC2 运行：先「发送测试通知」再「测试精确闹钟」，约 5 秒后通知栏两条并存，标题均含「一方课表」，正文分别可辨认「测试通知 / 测试闹钟」
- [x] AC3 静态：权限引导页不渲染包名 / API 级别；文案不出现 `POST_NOTIFICATIONS`、`SCHEDULE_EXACT_ALARM`、`WorkManager`、`AlarmManager`、`setAndAllowWhileIdle`
- [x] AC4 运行：权限引导页不滚动即可看到四张权限状态卡与两个测试按钮
- [x] AC5 静态：设置页标题栏下不存在「作息方案 / 学期设置」FilterChip 切换行
- [x] AC6 运行：设置页 6 个入口全部可见可点，点击「作息方案切换」「学期设置」内容区切换到对应卡片
- [x] AC7 静态：设置页用户可见文案不再出现 `isActive`、`Flow`、`Room`、`CurrentScheduleResolver`、`业务表`、`schemaVersion`、`SAF`、`OpenDocument`、`DataStore`、`Wear` 等术语
- [x] AC8 运行：切换备用方案、保存作息方案、保存学期设置后的提示为普通中文，不含 Flow / Today / Reminder / isActive
- [x] AC9 静态：空状态文字使用中性色 `onSurfaceVariant`，不用 `error` 红
- [x] AC10 运行：导出完成后结果卡片突出文件名 / 时间 / 大小，URI 折叠不撑开，「从 JSON 恢复」首屏可见，URI 可复制
- [x] AC11 静态：备份预览与导入预览的「已存在」标签使用 amber 暖橙警示色，两处一致，不用 error 红 / primary 绿
- [x] AC12 静态：重复项仍提供「跳过 / 覆盖 / 保留两者」，默认「跳过」，无与 Chip 矛盾的勾选表现
- [x] AC13 静态：备份 / 导入页文案不出现 `Room`、`SAF`、`OpenDocument`、`schemaVersion`、`业务表`；写入按钮为「正在写入…」
- [x] AC14 静态：未改底部四 Tab 顺序与结构；未改数据表与备份格式；未改提醒调度与权限判定逻辑
- [x] AC15 抽查：设置 / 权限 / 备份 / 导入 / 关于 / 提醒页无明显错别字，术语叫法一致
- [x] 构建：`gradlew.bat -p D:\Yifangtimetable assembleDebug --console=plain` → `BUILD SUCCESSFUL`
- [x] 仓库：`git status --porcelain` 干净，已提交本地 commit（不 push、不改 remote）

## 3.1 v1.2.0（P11）范围与验收清单（已交付）

> 来源：`docs/reviews/v1.2.0-user-requirements.md`（U1–U19、AC1–AC20）；验收记录 `docs/reviews/v1.2.0-user-acceptance.md`（最终 20/20 通过）、运行验证 `docs/reviews/v1.2.0-runtime-smoke.md`。

### 范围（全部落地）

| 模块 | 内容 |
| --- | --- |
| 今日极简 | 移除今日 / 周视图切换、周网格、周切换、作息方案注脚与周视图引导；仅保留标题、周次胶囊、日期/时间、一行类型化摘要、今日列表；日程卡中性灰条 + 「日程」标签 + 地点行 |
| 课表整周一屏 | 课表页重写为整周课表主界面：胶囊「＋ 添加」、描边圆钮周导航 + 「回到当前周」胶囊；7 列 × 12 节一屏完整可见（第 12 节 y2≈2323 < 2790）；>12 节行高下限 48dp 允许滚动 |
| 直接编辑 | 点击块进入编辑弹窗（类型/名称/教师/地点/星期/起止节/周次规则/颜色），行内校验不写库；多时间段课程口径提示；重叠 amber 提示；保存 / 删除后 `rescheduleAll()` 并即时刷新 |
| 自定义日程项 | `courses.isCustom`（Room 2→3 加列迁移）；日程块浅底 + 虚线 + 「日程」小标；教师为空、中性灰 `#94A3B8`；不进课前提醒 / 提醒页 / 调度；课程→日程删除其课前提醒规则；去重键含类型 |
| 首次导入引导 | 当前作息下无任何时间段时显示「先导入一份课表」引导卡（导入课表 / 稍后再说） |
| 备份兼容 | `BackupCourse.isCustom` 缺省 false；旧备份兼容、新备份日程往返保持类型；schemaVersion 仍 1 |
| v1.1 遗留 | 删除 `DuplicateCheckedChanged` 死事件；权限未授权 pill 改 amber |
| 版本 | `versionName 1.2.0`、`versionCode 3` |

### 验收结果

- 用户 Agent 独立复核：AC 通过 20 / 部分 0 / 未通过 0（AC10 跨周过滤由 PM 补测后闭合）；U1–U19 已落地 17、部分落地 2（U3 占位措辞、U18 复制复位按既定口径挂 v1.3.0）、未落地 0。
- PM 运行实测：Room 2→3 迁移零丢失；编辑保存不产生重复 slot（修复 P0 后复测）；日程跨周过滤；旧备份恢复；含日程新备份导出 JSON `isCustom:true` → 删除 → 恢复仍为日程；提醒页不含日程。
- 遗留（记入 v1.3.0）：今日只读详情弹窗对日程仍显示教室/教师占位行；编辑器重叠警示未按周次模式过滤；日程→课程保留中性灰无默认色提示；引导判定按 slots 非空；`ImportClicked` 死事件；`CurrentScheduleResolver` 注释「兜底」；复制按钮复位 ISSUES #29。

## 3.2 v1.3.0（P12）范围与验收清单（已交付）

> 来源：`docs/reviews/v1.3.0-user-requirements.md`（U1–U11、AC1–AC18）；验收记录 `docs/reviews/v1.3.0-user-acceptance.md`（复核 13 通过 / 5 部分 / 0 未通过，PM 补测收口后最终 18/18 通过）。

### 范围（全部落地）

| 模块 | 内容 |
| --- | --- |
| 学期结束态 | 课表页保留整周网格并默认最后一周；结束横幅「本学期已经结束，可以好好休息啦」+「可以进行新学期导入啦」+「导入课表 / 新学期设置 / 历往学期」；末周「›」禁用、不显示「回到当前周」；今日页结束提示卡「本学期已经结束」；未开学且无课程时占位卡含引导句 + 「导入课表」按钮 |
| 自动归档 | Room `3→4`：`semesters.isArchived/archivedAtEpochDay` 加列；`SemesterArchiveCoordinator`（Mutex 幂等）在今日 / 课表页检查：FINISHED 且非手动周次覆盖且未归档 → 事务归档并写当天；首次归档日不被后续覆盖；手动覆盖期间不归档 |
| 历往学期 | 设置页「历往学期」入口 + 结束横幅入口；列表按开学日期倒序（名称 / 起止 / 总周数 / 课程数 / 日程数，空态「还没有历往学期」+ 底部「新学期设置」）；详情只读整周网格（`ScheduleWeekGrid` readOnly），无添加 / 编辑 / 删除，可切周次 |
| 新学期设置 | 路由 `settings/new-semester`；字段默认值（建议名 / 下一周周一 / 20 周）与三类行内校验；单事务：旧 active → `isActive=0, isArchived=1`（保留原归档日），新学年 active 未归档，生成默认作息方案外壳（复制最近方案参数或 45/10/12），不复制课程；创建后 `rescheduleAll()`、回课表并提示「新学期已开始，可导入课表或手动添加。」 |
| 启动页 | `LaunchTabPreferences`（Preferences DataStore `launch_tab`：today / schedule，缺省或损坏回退 today）；设置「启动页」卡单选胶囊；冷启动按偏好直达且底栏高亮；不破坏 Tab `saveState/restoreState` |
| 全局按钮 | `ui/components/PillButtons.kt`：`PillOutlinedButton` / `PillTonalButton` / `PillErrorOutlinedButton`（999dp、≥36dp、禁用态透传）；`feature/` 下 33 处 `TextButton(` 全替换（后续 `TextButton(` 为 0），文案行为不变，破坏性操作 error 色 |
| 备份兼容 | `BackupSemester.isArchived/archivedAtEpochDay` 缺省；旧备份按未归档；新备份导出 → 恢复往返一致；schemaVersion 仍 1 |
| v1.2 遗留 | 今日只读详情日程隐藏教室 / 教师行、显示地点；日程切回课程重置默认色；引导判定按课程显式判断；删 `ImportClicked`；注释「兜底」改「补检」 |
| 版本 | `versionName 1.3.0`、`versionCode 4` |

### 验收结果

- 用户 Agent 独立复核：AC 通过 13 / 部分 5 / 未通过 0，U 已落地 10 / 部分 1 / 未落地 0，无阻塞缺陷；部分项为运行复测不足（AC5、AC8、AC12、AC17）与 AC10 未开学态口径偏差。
- PM 收口：开发 Agent 小修（未开学占位加引导句 +「导入课表」按钮；README 同步；归档详情流改 `flatMapLatest`）+ 补测全部闭环 → 最终 **AC 18/18 通过、U 11/11 落地**。证据：`v130_ac5_*.png`、`v130_ac8_*.png`、`v130_pm_form_badweeks.png`、`v130_ac10_notstarted.png`、`v130_ac17_export_success.png`、`v130_ac17_restore_success.png` 等，DB 核对 `screenshots/db_check_pm_v13/`。
- 遗留（带入 v1.4.0+）：学期名建议 8–9 月措辞可按学期惯例微调；历往详情默认第 1 周；备份复制复位 ISSUES #29；跨学期提醒迁移；学期管理；单测环境阻塞解除后回归。

## 3.3 v1.4.0（P13）范围与验收清单（已交付）

> 来源：`docs/reviews/v1.4.0-user-requirements.md`（U1–U11、AC1–AC18）；验收记录 `docs/reviews/v1.4.0-user-acceptance.md`（复核 15 通过 / 2 部分（AC7、AC8）/ 0 未通过，PM 补测收口后最终 17/17 通过）。

### 范围（全部落地）

| 模块 | 内容 |
| --- | --- |
| 进行中课程入口 | 仅 `ONGOING` 且非日程课程卡片显示「记一笔」小胶囊；点击卡片 / 胶囊直接进入「记一笔」弹窗（预填课程 + 今天，顶部只读课程名 + 节次 · 时间段 + 日期）；非进行中课程与日程点击仍进只读详情 |
| 记一笔弹窗 | 多行文字（可空）；图片区「拍照」「从相册选」+ 缩略图可删（最多 4 张，满 4 张按钮禁用并提示）；提醒六项 `不提醒`（默认）/ `10 分钟后` / `30 分钟后` / `1 小时后` / `今晚 20:00` / `自定义 HH:mm`，过期快捷项置灰，自定义格式 / 过去时刻行内红字；文字与图片至少一项；保存成功提示「已记下，到点提醒你」/「已记下」 |
| 图片持久化 | `TakePicture` + FileProvider；`PickVisualMedia`（ImageOnly）；落盘 `filesDir/homework_images/<uuid>.jpg`，DB 只存文件名；`BitmapFactory` 采样解码缩略图；失败占位「图片已不可用」；取消 / 删图 / 删备注清理文件；重启后仍可查看 |
| 今日备注区块 | 有今日备注才显示「今日作业 · 备注」，创建时间倒序；课程名 / ≤2 行文字 / 缩略图或「作业照片」/ 提醒时间；点卡片编辑（回显 + 删除二次确认「删除该备注？」） |
| 提醒调度 | `ReminderKind.HOMEWORK_NOTE`；`rescheduleAll()` 学期判定前排期 30 天内到期备注（requestCode 300_000 段）；`handleReminder` 校验存在与时刻一致 + deliveryKey 防重；`performFallbackCheck()` 补检；通知复用 `homework_reminders` 渠道（id 400_000 段，标题「一方课表」，正文含课程名 + 摘要 /「有作业照片，记得查看」）；保存 / 编辑 / 删除后调用 `rescheduleAll()` |
| 数据与迁移 | Room `4→5`：`MIGRATION_4_5` 仅新建 `homework_notes`（外键 `courseId → courses.id` `ON DELETE SET NULL` + 索引、`courseName` 快照、`noteDateEpochDay`、`content`、`imagePaths`、`remindAtEpochMillis`、`createdAtMillis`、`updatedAtMillis`）；`DatabaseModule` 注册；旧数据原样 |
| 备份兼容 | `TimetableBackup.homeworkNotes: List<BackupHomeworkNote>? = null`；导出仅文字元数据（无图片文件名）；旧备份缺字段 → 不动现有备注；含字段 → `replaceAll`（图片路径置空、课程按名匹配）；预览计数加「备注 N 条」；schemaVersion 仍 1 |
| 收口 | v1.2 遗留顺手（详情弹窗日程隐藏教室/教师、日程切回课程重置默认色、引导按课程判断、删 `ImportClicked`、注释改「补检」）在 v1.3 已完成；本轮：版本 1.4.0 / versionCode 5，README、ISSUES #32、About 已知限制 7→11 条 |

### 验收结果

- 用户 Agent 独立复核：AC 通过 15 / 部分 2（AC7、AC8）/ 未通过 0，U 已落地 9 / 部分 2，无阻塞缺陷；部分项为运行补测不足。
- PM 收口：开发 Agent 小修（`saveNote` 先写库后删图、写库失败提示、拍照启动失败清理临时文件、备份预览「备注 N 条」、自定义时间错误文案分类）+ 补测（自定义过去时刻红字 `v140_18/19`、4 张上限 `v140_20`、4 图保存与删除清理 `v140_21`、预览计数 `v140_22`）→ 最终 **AC 17/17 通过、U 11/11 落地**。截图 `v140_01`–`v140_23`，DB 核对 `screenshots/db_check_pm_v14/`。
- 遗留（带入 v1.5.0+）：测试设备 3 个无 DB 引用孤儿 jpg（不进 APK/仓库，回收机制后续）；备注图片全屏预览 / 压缩；备注完成打勾、提醒页管理；单测环境阻塞回归。

## 3.4 v1.5.0（P14）范围与验收清单（已交付）

> 来源：`docs/reviews/v1.5.0-user-requirements.md`（U1–U10、AC1–AC13）；验收记录 `docs/reviews/v1.5.0-user-acceptance.md`（复核 8 通过 / 5 部分 / 0 未通过；PM 补测与裁决后 12 通过 / 1 部分（AC6）/ 0 未通过）。

### 范围（全部落地）

| 模块 | 内容 |
| --- | --- |
| 主入口 | 移除课表 TopBar「＋ 添加」及 `AddClicked` / `onAdd`；占位 / 引导文案改为指向空白格；只读与占位态不渲染可交互网格 |
| 空白格单击 | 坐标命中星期列 + 节次（左轴 34dp 排除、越界 clamp）→ 现有「添加课程」弹窗新建态，预填星期、开始节 = 结束节 = 命中节、类型课程、每周、起始周 1、结束周 = 当前学期总周数、默认色板首项 |
| 长按拖选 | `detectTapGestures` + `detectDragGesturesAfterLongPress` 两个独立 `pointerInput`；长按触感一次；同列上下拖选连续节次，底层半透明主色 + 1.5dp 描边高亮；松手弹窗预填星期 + 起止节；未移动 / 拖回起点退化单格；跨列锁起点列；上下边缘 clamp；抬手 / 取消 / 弹窗打开即清高亮 |
| 已有块 | 点击块仍进现有编辑 / 删除二次确认 / 校验 / 重叠 amber 提示 / 保存后刷新与 `rescheduleAll()`；块消费点击不穿透；拖选覆盖已有块不拦截（重叠由弹窗提示） |
| 只读 / 空态 / 结束态 | `readOnly = true` 不挂手势（历往详情零改动）；首次空课表引导卡保留两按钮 + 弱说明；结束态网格仍可点按 / 拖选并保留横幅三按钮；弱提示仅可编辑网格下方一行小字（第 12 节 y2≈2305，提示行 y≈2337–2385 未挤出首屏） |
| 事件 / 数据 | `ScheduleEvent` 删 `AddClicked`，增 `CellTapped`、`DraftForSelection`；`ScheduleViewModel.newDraft` 构造预填草稿并 clamp；无 Room 变更（仍 v5）；无备份模型变更；既有测试未改 |
| 版本 | `versionName 1.5.0`、`versionCode 6`；README、ISSUES #33 同步 |

### 验收结果

- 用户 Agent 独立复核：AC 通过 8 / 部分 5（AC2、AC4、AC6/7、AC9/10）/ 未通过 0，无阻塞缺陷；U 已落地 8 / 部分 2。
- PM 收口：`endWeek` 口径裁决为 `totalWeeks`（原稿 1 会使每周课程首周后不可见），需求文档 U2 已回写；PM 模拟器复测：单击周日第 3 节 → 弹窗预填 起始周 1 / 结束周 20（`v150_pm_tap_dialog.png`）→ AC2 通过；长按周一第 2 节拖到第 4 节再拖回第 2 节松手 → 单格（周一 / 2–2，`v150_pm_dragback.png`）；长按周日第 3 节拖出底部 → 夹取到 12（周日 / 3–12，`v150_pm_edge_clamp.png`）→ AC4 通过；长按拖选复现方式 `input motionevent DOWN → sleep 0.9s → MOVE（150ms 间隔）→ UP`。AC9 / AC10 以静态 + 既有版本证据闭环；AC6 中 >12 节滚动与拖选共存未实测，记入 ISSUES #33 与已知限制（当前默认 12 节不阻塞）。
- 构建：`assembleDebug` BUILD SUCCESSFUL（`screenshots/v150_dev_build.log`、`v150_pm_build.log`）；改动 7 个文件（`app/build.gradle.kts`、`ScheduleUiState.kt`、`ScheduleViewModel.kt`、`ScheduleWeekGrid.kt`、`ScheduleScreen.kt`、`README.md`、`ISSUES.md`）。
- 遗留（带入 v1.6.0+）：>12 节滚动 / 拖选共存细化；跨列拖选、拖拽移动 / 复制块、块长按菜单；弱提示无障碍；v1.4 遗留（孤儿图片回收、备注图片预览 / 压缩、备注提醒进提醒页、备注打勾）；v1.3 遗留（学期名 8–9 月措辞、ISSUES #29、跨学期提醒迁移、学期管理、单测环境阻塞回归）。

## 5. 已知限制（沿用 ISSUES.md）

- 旧包 `com.example.yifangtimetable` 数据不自动迁移，旧版无导出入口时只能在新版重新录入或重新导入。
- 图片 / Excel 真实多模态解析仍为 Mock 预览流程，真实 `TimetableMultimodalClient` 未接入。
- Wear OS Data Layer 待补推机制已落盘，真实手表端接收未做端到端验证（ISSUES #24）。
- WorkManager 跨天 Worker 冷启动路径未单独强制验证（ISSUES #25）。
- 导入预览只逐条展示课程重复项；学期 / 作息方案 / 提醒规则冲突按合并规则自动处理（ISSUES #26）。
- 本轮后测试通知与测试闹钟相互独立、可并存；仍共用作业提醒渠道（不新建渠道）。
- 课表页直接编辑与导入预览写库为两套入口：直接编辑写库不做重复课程确认（由编辑器重叠 amber 提示提示用户）；多时间段课程在课表页一次只编辑当前时间段（基础信息作用于整门课程）。
- 自定义日程项不进入课前提醒与提醒页；课表节次超过 12 节时允许纵向滚动；重叠课程块仍沿用覆盖显示（不分栏，ISSUES #11）。
- 学期结束后课表页保留网格并默认最后一周，结束横幅会占用首屏空间（此时允许纵向滚动）；未开学且无课程时课表为占位卡 + 引导句 +「导入课表」入口，不展开空网格（ISSUES #31）。
- 归档自动触发以进入今日 / 课表页当天为准（跨天未开 App 归档日取首次进入日）；手动周次覆盖期间不归档；历往学期只读、取自该学期既有作息方案，不提供编辑 / 回滚。
- 新建学期只复制最近一套作息方案的节次 / 课间 / 节数外壳，不复制课程、日程与提醒规则；旧学期作业提醒不跨学期迁移（按当前学期开学日期计算，过期沿用跳过逻辑）；旧课程课前提醒随旧课程保留在旧学期、不在新学期触发。
- 启动页偏好仅支持「今日」「课表」两项，修改后下次冷启动生效；无学期 / 已结束 / 未开学时按偏好落在课表对应占位或结束态。
- 今日「记一笔」仅在进行中课程（非日程）卡片开放；进行中点击直接进记一笔弹窗，不再进只读详情；备注只归属当天，按日期回看历史备注不在本轮；备注提醒为一次性（过去不补排到明天），只在今日页管理，不进入提醒页；备注图片存应用私有目录，备份仅含文字元数据不含图片（恢复后备注无缩略图）；仅进行中入口、通知权限 / 精确闹钟权限依赖沿用现有权限引导。
- 课表网格手势：仅支持单击空白格与同列上下长按拖选（拖出列锁起点列、拖出网格上下边缘 clamp）；不支持跨列拖选、拖拽移动 / 复制已有块、块长按菜单；编辑弹窗、只读历往网格、块点击编辑与校验沿用既有链路；新建草稿结束周默认当前学期总周数（`endWeek = totalWeeks`，避免每周课程首周后不可见），仍可在弹窗手动改起止周；>12 节时网格纵向滚动与长按拖选共存未专门实测（默认 12 节，ISSUES #33）。
- 其他细节见 `ISSUES.md` 与关于页「已知限制」。

## 6. 变更记录

| 版本 | 日期 | 摘要 | 提交 |
| --- | --- | --- | --- |
| v1.5.0 | 2026-12-25 | P14 课表 · 网格点按 / 拖选直接添加：移除右上角「＋ 添加」、单击空白格预填、长按拖选同列连续节并高亮 + 触感、已有块点击编辑、只读不响应、引导与弱提示口径、`endWeek = totalWeeks`（无 DB 变更） | 本次提交 |
| v1.4.0 | 2026-12-25 | P13 今日 · 进行中课程作业 / 备注提醒：记一笔弹窗（文字 + 图片持久化 + 六项提醒）、今日「今日作业 · 备注」区块、`HOMEWORK_NOTE` 一次性提醒、Room 4→5 `homework_notes`、备份元数据兼容、关于页限制与预览计数 | `3910e85` |
| 第二轮需求 | 2026-12-25 | 记录 v1.4.0 / v1.5.0 用户目标、技术口径与拆分（`docs/PRODUCT_REQUIREMENTS.md` 第 5 节） | `be23d12` |
| v1.3.0 | 2026-12-25 | P12 学期结束 · 归档 · 历往学期 · 新学期设置 · 启动页 · 全局按钮胶囊化（Room 3→4，`semesters.isArchived/archivedAtEpochDay`） | `0ee5afe` |
| v1.2.0 | 2026-12-25 | P11 极简主界面与可编辑整周课表：今日极简、课表整周一屏、自定义日程项（Room 2→3）、直接编辑、首次导入引导、备份兼容 `isCustom`、v1.1 遗留清理 | `70db6db` |
| v1.1.0 | 2026-12-25 | P10 体验收口：设置页精简与去技术词、权限页通知 ID 分离与信息精简、备份/导入预览微调、低风险文案与空状态修复 | `893d6f3` |
| 基线文档 | 2026-12-25 | 记录 v1.2.0 / v1.3.0 产品级需求与版本拆分（`docs/PRODUCT_REQUIREMENTS.md`） | `5d98479` |
| P1–P9 基线 | 2026-12-24 | 骨架、数据层、导入、作息学期、今日/周视图、提醒调度、权限引导、数据供给、设置与备份收口 | `53207ce` |

版本细则见 [CHANGELOG.md](CHANGELOG.md)，体验评审记录见 [docs/reviews/](docs/reviews/)。