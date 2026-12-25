# Changelog

本项目遵循「每版本一个独立提交 + 语义化版本号」的记录方式。日期为本地日期（Asia/Shanghai）。

## [v1.1.0] - 2026-12-25

P10 体验收口：面向普通用户的设置页 / 权限引导页 / 备份与导入预览精简与文案去技术化。不改底部四个 Tab 顺序，不重写已有模块，不改数据结构、备份协议与提醒调度逻辑。

### 设置页
- 移除标题栏下与下方入口重复的「作息方案 / 学期设置」筛选 Chip；6 个核心入口（通知管理、作息方案切换、学期设置、权限引导、课表 JSON 导出 / 导入、关于）全部保留可达，点击后在入口卡片下方内容区切换对应卡片。
- 用户可见文案去技术化：`isActive` 统一表述为「备用方案 / 设为备用方案」，去掉 Flow、Room、CurrentScheduleResolver、业务表、schemaVersion、SAF、OpenDocument、DataStore、Wear 等开发术语；保存 / 切换提示改为普通中文。
- 布局收紧：标题区留白减半、卡片间距 12dp → 10dp；空状态「暂无节次数据」改用中性色，不再误用报错红。

### 权限引导页
- 测试通知与测试精确闹钟使用不同通知 ID（`300_001` / `300_002`），两条通知可并存、互不覆盖；标题均含「一方课表」，正文分别以「测试通知」「测试精确闹钟」开头可辨认。
- 删除页头包名、底部「包名 · Android API」开发者信息；说明卡与权限详情文案去掉权限常量名与方法名（POST_NOTIFICATIONS、SCHEDULE_EXACT_ALARM、WorkManager、setAndAllowWhileIdle 等），改为口语化说明；状态卡片与测试按钮更靠前。

### 备份 / 导入预览
- 导出结果卡片突出文件名、导出时间与大小；完整保存位置 URI 默认折叠为单行小字，可展开查看并一键复制，不再把「从 JSON 恢复」挤出首屏。
- 重复项「已存在」标签改为暖橙（amber）警示风格，备份预览与导入预览配色一致，不再使用报错红或与成功色混淆。
- 重复项交互收敛：去掉与三选项语义重叠的独立复选框，直接以「跳过 / 覆盖 / 保留两者」Chip 选择处理方式，默认「跳过」；处理逻辑与 ViewModel 事件保持不变。
- 备份 / 导入文案去技术化：去掉 Room、SAF、OpenDocument、schemaVersion、业务表等表述，写入态按钮统一为「正在写入…」。

### 其他
- 提醒页调度说明去掉 AlarmManager / WorkManager / setAndAllowWhileIdle 等框架名，改为普通用户可读的说明。
- 关于页版本行只保留版本号；当前包名弱化为「排障信息」小字（旧包升级说明中的旧包名保留）。
- 空状态与提示文案一致性巡检。
- 版本号：`versionName 1.0 → 1.1.0`，`versionCode 1 → 2`。
- 文档：新增 `PROJECT_MANAGEMENT.md`、`CHANGELOG.md`、`docs/reviews/v1.1.0-user-requirements.md`、`docs/reviews/v1.1.0-user-acceptance.md`；更新 `ISSUES.md` 中与测试通知 ID、权限页文案、备份 URI 相关的已知限制条目。

### 未包含（移至后续版本）
- 重复项批量处理、导入跳过明细、大文件进度条（v1.2.0 候选）。
- 图片 / Excel 真实多模态解析接入、多学期切换 UI、周视图分栏、早读/晚读/晚自习承载课程、每课多条课前提醒（v1.3.0 候选）。
- 手表 / 桌面小组件 UI 与真实设备端到端验证。

## [P1–P9 基线] - 2026-12-24

- 基线提交 `53207ce`（chore: P9 baseline for iterative development），完成 feature-first 骨架与 Navigation Compose 四 Tab、Hilt/Room 数据层、图片/Excel/CSV/手动导入与预览校验、作息方案与学期周次、今日时间轴与周视图、作业/课前提醒调度（精确闹钟 + WorkManager 兜底）、权限引导、DataStore/Wear OS 数据供给、全量 JSON 备份与导入及设置页收口。