# 時 · Shi

> 纯本地、无账号、无联网权限的 Android 时间记录器：用时间块和多层环图记录、复盘一天。

[![Release](https://img.shields.io/badge/release-0.6.0-2F5D50)](https://github.com/7huig/Shi/releases/tag/v0.6.0)
[![Android CI](https://github.com/7huig/Shi/actions/workflows/android.yml/badge.svg)](https://github.com/7huig/Shi/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)
[![minSdk 29](https://img.shields.io/badge/Android-10%2B-brightgreen.svg)](https://developer.android.com/about/versions/android-10)

**[下载 Shi 0.6.0 APK](https://github.com/7huig/Shi/releases/download/v0.6.0/Shi-0.6.0.apk)** · Android 10+ · 约 3.8 MB · 无广告

[全部版本与校验值](https://github.com/7huig/Shi/releases) · [English Quick Start](#english-quick-start) · [验收与 FAQ](docs/QA.md) · [分类计划说明](docs/plan-reminders.md)

> 数据只保存在本机。**卸载或清除应用数据会删除记录，请先导出 JSON 备份。**

## 0.6.0 更新

- **记录和调整时间**　点加号、时间轴空档或提醒卡片，均可打开「记录这段时间」。长按两条相邻记录之间的时间并上下拖动，可同时调整两段时长，支持跨夜和撤销。
- **预估用时**　开始一件事前可选填预估。结束时核对实际时间，表单会显示差值。仍可直接记一段，不必预估。
- **分类计划**　开启每日时长或间隔提醒后，可查看近四周的日均用时或平均间隔，点「填入」即可采用。提醒卡片直接显示差额或时间。
- **年度报告**　在「⋮ → 年度报告」回看这一年，翻看想起的片段，留下一项心愿。备注由你主动展开。
- **每日到账**　每天首次打开时，用一枚「時」字金币迎接新一天。点按可跳过，在「⋮ → 每日到账」可以重播、开启音效或关闭动画。

完整变更和备份兼容性见[升级说明](docs/upgrade-0.6.md)。开发者请先看[开发进度与交接](docs/PROGRESS.md)。

## 记录一天，也看清一天（旧版截图）

| 时间块时间轴 | 可交互的多层环图 |
|:---:|:---:|
| <img src="docs/screenshots/home.webp" width="320" alt="时间轴：时间块、安静空白与松绿新建按钮"> | <img src="docs/screenshots/stats.webp" width="320" alt="统计：环图弧段与分类用时联动"> |

- **时间块时间轴**：连续展示记录与安静空白，点空白即可记录；不写「未记录 / 补记」，记录不全不会被反复提醒；重叠记录仍可分别编辑。
- **统计与下钻**：日／周／月／年／自定义窗口，环图选中、分类联动、层级下钻与环比；不再显示覆盖率百分比。
- **分类计划**支持每日时长、定时提醒、间隔提醒和显示间隔。超过上限后在首页每天提醒一次。热力图按分类开启，在统计页底部展示最近 24 周。
- **轻量记录**支持三级分类。点击分类标题编辑，长按同级排序。点「＋」后选分类，结束时间右侧可点「现在」。搜索结果第一行显示分类与可选备注，第二行显示日期、时段和用时。
- **分类调整**：子分类可升为顶层，父分类可移到其他分类下（含子树整体移动，仍限 3 层）；搜索页支持只按分类筛选，所选分类包含整棵子树。
- **本地备份**：导出 JSON；合并导入识别重复事件，也可覆盖恢复。没有账号、云端同步或网络权限。

## 安装与数据

1. 下载上方 APK，按 Android 提示允许本次侧载安装。
2. 覆盖升级必须使用同一签名；升级前建议先导出 JSON。不要混用不同签名的安装包。
3. 应用不申请网络或存储权限，系统云备份与设备迁移也已排除。系统可在重启后保留已开启的备份任务。换机前请手动导出并核对备份。
4. 已知边界与验收记录见 [QA / FAQ](docs/QA.md)。

<details>
<summary>更多截图</summary>

| 记录表单 | 分类编辑 | 分类管理 | 备注搜索 |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/record-sheet.webp" width="220" alt="记录表单：三级分类三栏、开始结束与时长"> | <img src="docs/screenshots/category-editor.webp" width="220" alt="分类编辑：颜色默认收起"> | <img src="docs/screenshots/categories.webp" width="220" alt="分类管理：目标提醒图标、展开与拖动排序"> | <img src="docs/screenshots/search.webp" width="220" alt="备注搜索与时间总和"> |

深色模式：[时间轴](docs/screenshots/home-dark.webp) · [统计](docs/screenshots/stats-dark.webp)

目标与提醒：[最近 24 周热力图](docs/screenshots/category-heatmap.webp)

</details>

## Roadmap

**Now**：本地数据可靠性、手机端记录与统计体验、Android 10+ 侧载使用。

**Next**（候选方向，不承诺时间）：截图回归、平板／横屏布局、英文界面。欢迎通过 [Issue](https://github.com/7huig/Shi/issues) 讨论优先级。

**Not planned**：账号体系、云端同步、广告与订阅。

## 技术栈与质量

| 项目 | 版本 / 取值 |
| --- | --- |
| 应用版本 | 0.6.0（versionCode 20） |
| Android | minSdk 29 · targetSdk 36 · compileSdk 36 |
| 语言与工具 | Kotlin 2.2.10 · Gradle 9.1.0 · AGP 9.0.1 · JDK 17 |
| UI | Jetpack Compose（BOM 2025.08.01）· Material 3 |
| 数据 | Room 2.7.2（数据库 v14）· Coroutines 1.10.2 |
| 架构 | MVVM + 单向数据流，纯函数 domain 层 |
| 验证 | 247 个 JVM 单元测试（含 Room 迁移、分类计划、24 周热力图、搜索筛选与 JSON 备份编解码）· CI test / lint / assembleDebug / assembleRelease · Pixel 6 API 31 手动验收 |

## 从源码构建

前置：JDK 17、Android SDK Platform 36、Build Tools 36.0.0。

```bash
git clone https://github.com/7huig/Shi.git
cd Shi

./gradlew testDebugUnitTest lintDebug assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n io.github.huig7.shi/.MainActivity
```

已安装正式版时，可用 `./gradlew assemblePreview` 构建可共存的「時·体验版」。两者数据独立。默认 Debug 和正式包使用相同包名，签名不同无法互相覆盖。

Windows 使用 `gradlew.bat`。Release 开启 R8 与资源收缩；如需签名，在仓库根目录配置**不提交到 Git** 的 `keystore.properties`：

```properties
storeFile=release-keystore.jks
storePassword=…
keyAlias=shi
keyPassword=…
```

没有该文件也能构建未签名 Release。贡献代码请阅读 [CONTRIBUTING](CONTRIBUTING.md)；首次克隆后执行一次 `sh githooks/install.sh` 以启用 20 KiB 代码文件上限的提交前检查。

## 工程结构

```text
app/src/main/java/io/github/huig7/shi/
├── MainActivity.kt                # 「時記 / 時計」+ Pager + 整屏浮层
├── TimeLogApplication.kt          # 手动 DI
├── data/                          # Room、Repository、种子分类、JSON 备份
├── domain/                        # 时间轴、重叠、统计、分类树等纯函数
├── ui/                            # home / record / stats / category / search / plan / annual / data
└── util/DateTimeFormat.kt
app/src/test/java/io/github/huig7/shi/          # JVM 单元测试（domain / 备份 / 迁移 / 分类与搜索）
app/schemas/                                    # Room 导出的 schema JSON，迁移测试据此校验
design/icons/                       # 墨時图标与可复现渲染脚本
githooks/                           # pre-commit：拦截超过 20 KiB 的代码文件
```

## 已知限制

- 分类与环图最多 3 层；移动分类时会校验整棵子树，避免超层。
- 单条记录删除后可用 Snackbar 撤销；没有回收站，分类删除本身不可撤销（可以选择保留事件并移到父级或其他分类）。
- 搜索匹配备注，分类筛选按分类树生效；支持日期区间与按时长排序。重叠事件分别累计，总时长可能大于墙钟时长。
- 未做平板／横屏专属布局，targetSdk 36 的新系统行为仍需真机验收。
- 每个分类可设置每日时长、最多 8 个定时提醒、一个间隔提醒，并可显示距上次结束的时间。提醒只在应用内展示，不申请通知权限。

## English Quick Start

**Shi (時)** is a local-only Android time logger with a continuous block timeline and interactive multi-ring statistics. No account, ads, network permission, or cloud sync.

**[Download Shi 0.6.0 APK](https://github.com/7huig/Shi/releases/download/v0.6.0/Shi-0.6.0.apk)** · Android 10+ · [Release notes & checksum](https://github.com/7huig/Shi/releases/tag/v0.6.0)

- Long-press a shared time boundary and drag to adjust both records, even across midnight. You can also estimate a duration before starting and compare it with actual time when saving.
- Open the annual report from the menu. Daily arrival animations and sound can be controlled separately.
- Explore day / week / month / year / custom windows, select ring segments, and drill into categories.
- Set daily minimums or limits, fixed times and recurring intervals. See how long it has been since an activity. Reminders stay in the app. Optional heatmaps cover the last 24 weeks.
- Export JSON before uninstalling or switching devices; local data is erased with app data.

Known limits: three category levels, no cloud sync, phone-first layout, targetSdk 36. Single-record delete can be undone from the snackbar. See [QA / FAQ](docs/QA.md) and [source build instructions](#从源码构建).

## License

[Apache License 2.0](LICENSE) © 2026 [7huig](https://github.com/7huig)

感谢 **DeepSeek-V4.1-Flash** 与 **DeepSeek Harness** 在开发过程中提供的帮助。「墨時」图标使用 Noto Serif SC（SIL OFL 1.1）渲染，字体不随仓库分发。
