# 一方课表 · 项目管理

> 版本基线：P1–P9（`53207ce`）→ v1.1.0（`893d6f3`）→ v1.2.0（`70db6db`）→ v1.3.0（本次提交）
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
| v1.4.0+ | 能力扩展 | 图片 / Excel 真实解析接入（可替换 Repository，仍不写死 Key）；周视图重叠课程分栏、早读/晚读/晚自习承载课程；每门课多条课前提醒；Wear OS / Glance 端展示与端到端验证；重复项批量处理 | 候选 |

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
- 其他细节见 `ISSUES.md` 与关于页「已知限制」。

## 6. 变更记录

| 版本 | 日期 | 摘要 | 提交 |
| --- | --- | --- | --- |
| v1.3.0 | 2026-12-25 | P12 学期结束 · 归档 · 历往学期 · 新学期设置 · 启动页 · 全局按钮胶囊化（Room 3→4，`semesters.isArchived/archivedAtEpochDay`） | 本次提交 |
| v1.2.0 | 2026-12-25 | P11 极简主界面与可编辑整周课表：今日极简、课表整周一屏、自定义日程项（Room 2→3）、直接编辑、首次导入引导、备份兼容 `isCustom`、v1.1 遗留清理 | `70db6db` |
| v1.1.0 | 2026-12-25 | P10 体验收口：设置页精简与去技术词、权限页通知 ID 分离与信息精简、备份/导入预览微调、低风险文案与空状态修复 | `893d6f3` |
| 基线文档 | 2026-12-25 | 记录 v1.2.0 / v1.3.0 产品级需求与版本拆分（`docs/PRODUCT_REQUIREMENTS.md`） | `5d98479` |
| P1–P9 基线 | 2026-12-24 | 骨架、数据层、导入、作息学期、今日/周视图、提醒调度、权限引导、数据供给、设置与备份收口 | `53207ce` |

版本细则见 [CHANGELOG.md](CHANGELOG.md)，体验评审记录见 [docs/reviews/](docs/reviews/)。