# 时 · 0.7.0 开发交接

[正式发布](https://github.com/7huig/Shi/releases/tag/v0.7.0) · [相对 0.6.0 的变化](upgrade-0.7.md) · [验收记录](QA.md) · [上版交接](https://github.com/7huig/Shi/blob/v0.6.0/docs/PROGRESS.md)

## 版本与数据

- Android 10+，版本 0.7.0，内部版本 21。上一个正式版本为 v0.6.0（1eef711）。使用 `git diff v0.6.0..v0.7.0` 对照两个版本。
- 正式包为 `io.github.huig7.shi`，发布附件为 `Shi-0.7.0.apk` 与同名 `.sha256`。正式签名保持不变。禁止提交签名材料、个人备份和模拟器数据。
- `./gradlew assemblePreview` 可构建独立的「时·体验版」，包名 `io.github.huig7.shi.preview`。体验版与正式版数据独立，可通过 JSON 合并。Debug 与正式包同包名、不同签名。交付体验包前核对调试证书，避免覆盖失败。
- 分类图标保存在 Room 15 的 `category.iconKey`。空串表示继承，根分类自动匹配，`none` 表示隐藏。保留完整迁移链。备份写格式 8，读取 1–8，合并复用同名同父分类时保留本地图标。0.6.0 无法读取格式 8。
- 产品原则是想记就记，记了有帮助。保持纯本地、无账号、无联网权限。首页不显示今日余额、已记录总量、空白时长、完成度或连续打卡。设计代号仅供内部使用，宣传视频等待明确通知。

## 交互与架构

- 页首固定两字标题和小字日期，最近两天显示「今天」「昨天」，更早显示星期。主界面、全屏记录页、统计与搜索共用周一开头的月历，点单日即选中，自定义选两端后确认。首页每日时长和其他提醒分两行独立横滑，新到点的提醒会滚入视野。分类管理与计划合为一页。点分类行设计划，行尾菜单可改分类与图标、添加子分类、归档和删除，长按同级排序。
- 新建滑条右端为当前分钟，旧记录和空档保留原时间。总时长居右，取消「结束设为现在」按钮。编辑器在数据就绪后展示，侧滑与系统返回共用草稿放弃确认。竖屏分类区使用剩余空间，三列各自滚动，小高度和大字体下保留滚动兜底。每日到账播放 4 秒，文字完整停留约 2.6 秒，玉质「时」币收束到实测的圆形加号中心。
- 搜索、数据备份等独占窗口，返回后恢复页签列表位置。搜索默认按日期倒序展示全部记录，每次加载 60 条。搜索和统计共用日、自然周、月、年和自定义的范围组件，点「今天」回本周期，自定义回到今天单日。搜索点「全部时间」只清除日期。
- 桌面图标使用 `shi_trace.xml`，顶栏图形见 `ShiMark.kt`。Material Symbols Rounded 的许可随包分发。[设计预览](../design/material/index.html)使用虚构样例，包含网页专用的周柱图。Android 统计采用多层环图。
- 选择分类后的预估由 `ActivityEstimate.kt` 和 `RecordViewModel.kt` 管理，只在本机保留一条，覆盖导入成功后清除。近四周日均只统计有相关记录的日期，间隔按首末开始时间差除以间隔数。见[分类计划](plan-reminders.md)。
- 相邻记录的交界可长按拖过零点，按整分钟偏移，每段至少保留一分钟。事务内复核两条记录及区间内的第三条记录，撤销共用 UndoSave。跨天拆行的同一记录不可拖动午夜分界。
- [年度报告](annual-report-plan.md)手动打开，心愿独立保存。每日到账由 `DailyArrival.kt` 和 `ArrivalScene.kt` 实现，优先保护编辑会话。音效默认关闭，振动或静音模式不播放。

源码根目录为 [io/github/huig7/shi](../app/src/main/java/io/github/huig7/shi/)。从 `TimeLogRepository` 追踪分类、记录、计划、搜索和备份的读写。

| 入口 | 取舍与原因 |
| --- | --- |
| `HomeViewModel`、`PlanPromptBuilder` | 时间轴按需加载。提醒单独读取今天的记录及此前各分类最近结束时间，避免翻页范围影响跨天提醒。 |
| `EventRepository` | 在事务内复核重叠方案。撤销前检查相关记录是否变化、期间是否导入过数据，避免覆盖后续修改。 |
| `DailyBudget`、`BudgetValidation` | 每个分类取自身下限和子级所需时间之和中的较大值，避免重复分配。界面预算与写入事务共用[同一规则](plan-reminders.md)。 |
| `AutomaticBackup`、`BackupStream` | 上份文件仍在时，同目录 24 小时内或内容未变就跳过备份。摘要排除导出时间，避免把时间戳变化误判为数据变化。 |

## 验证与构建

- JDK 17、Android SDK 36、Build Tools 36.0.0，最低 API 29。仓库使用 `githooks/pre-commit`，每个代码文件不超过 20 KiB。
- Windows 可运行 `.\gradlew.bat --max-workers=2 testDebugUnitTest lintDebug assembleDebug assemblePreview assembleRelease lintRelease`。未配本地签名时 Release 为未签名包。构建产物在 `app/build/outputs/apk/`，不入库。
- 255 项 JVM 测试通过，Debug 和 Release Lint 均无问题。API 31 只读模拟器使用虚构数据，从 0.6.0 正式版覆盖安装，保留分类和起止时间。回归步骤与待测项见 [QA](QA.md)。
