# 时 · Shi

> 纯本地、无账号、无联网权限的 Android 时间记录器：用时间块和多层环图记录、复盘一天。

[![Release](https://img.shields.io/badge/release-0.7.0-2F5D50)](https://github.com/7huig/Shi/releases/tag/v0.7.0)
[![Android CI](https://github.com/7huig/Shi/actions/workflows/android.yml/badge.svg)](https://github.com/7huig/Shi/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)
[![minSdk 29](https://img.shields.io/badge/Android-10%2B-brightgreen.svg)](https://developer.android.com/about/versions/android-10)

**[下载 Shi 0.7.0 APK](https://github.com/7huig/Shi/releases/download/v0.7.0/Shi-0.7.0.apk)** · Android 10+ · 约 3.3 MB · 无广告

[全部版本与校验值](https://github.com/7huig/Shi/releases) · [English Quick Start](#english-quick-start) · [验收与 FAQ](docs/QA.md) · [分类计划说明](docs/plan-reminders.md)

> 数据只保存在本机。**卸载或清除应用数据会删除记录，请先导出 JSON 备份。**

## 0.7.0 更新

与 0.6.0 相比，应用名从「時」改为「时」，换用绿色主题和新图标。底部可以直接切换「记录」「统计」「计划」。

- **记录**　全屏选择分类和时间。拖动时间条两端调整起止时间，新建时把右端拖到底就是现在。侧滑可退出，有未保存的修改时会先确认。
- **日期与提醒**　首页固定显示日期，今天和昨天直接标明，更早的日期显示星期。各页使用同一套日历。新到点的提醒会自动滚入视野，不打断查看每日时长。
- **搜索**　打开就能按时间倒序浏览全部记录。日期筛选与统计一致，可选日、周、月、年或自定义范围，也可一键回到当前周期。
- **计划**　点分类行设置计划，点行尾菜单管理分类。可以为分类选择图标，让子分类沿用上级图标，或隐藏图标。
- **每日到账**　金色硬币换成了玉质「时」币，提示结束后落入右下角的加号。
- **备份**　新版备份包含分类图标，格式从 7 升至 8。可导入旧备份，0.6.0 无法读取新版备份。建议保留升级前的备份。

[开发进度与交接](docs/PROGRESS.md) · [版本差异](https://github.com/7huig/Shi/compare/v0.6.0...v0.7.0)

## 记录一天，也看清一天

| 时间轴 | 用时统计 |
|:---:|:---:|
| <img src="docs/screenshots/home.webp" width="320" alt="首页时间轴与分类提醒"> | <img src="docs/screenshots/stats.webp" width="320" alt="多层环图与分类用时"> |

- **时间轴**　点空白处补记，长按相邻记录之间的时刻可拖动调整，支持跨夜和撤销。也可以提前预估用时，结束时核对差值。
- **统计**　按日、周、月、年或自定义范围回顾时间，点选多层环图查看分类用时。支持环比和最近 24 周的分类热力图。
- **计划**　设置每日时长、定时提醒或间隔提醒，查看距上次记录的时间。开启每日时长或间隔提醒后，可参考近四周的实际记录。
- **年度报告**　从右上角菜单打开年度报告，回顾这一年的片段，留下一项心愿。分享摘要不含备注。

## 安装与数据

1. 下载上方 APK，按 Android 提示允许本次侧载安装。
2. 覆盖升级必须使用同一签名；升级前建议先导出 JSON。不要混用不同签名的安装包。
3. 应用不申请网络或存储权限，系统云备份与设备迁移也已排除。系统可在重启后保留已开启的备份任务。换机前请手动导出并核对备份。
4. 已知边界与验收记录见 [QA / FAQ](docs/QA.md)。

<details>
<summary>更多截图</summary>

| 全屏记录 | 分类计划 | 搜索 |
|:---:|:---:|:---:|
| <img src="docs/screenshots/record-sheet.webp" width="240" alt="时间条与三级分类"> | <img src="docs/screenshots/categories.webp" width="240" alt="分类与计划同页管理"> | <img src="docs/screenshots/search.webp" width="240" alt="全部记录和时间筛选"> |

[深色模式下的时间轴](docs/screenshots/home-dark.webp)

</details>

## Roadmap

**Now**：本地数据可靠性、手机端记录与统计体验、Android 10+ 侧载使用。

**Next**（候选方向，不承诺时间）：截图回归、平板／横屏布局、英文界面。欢迎通过 [Issue](https://github.com/7huig/Shi/issues) 讨论优先级。

**Not planned**：账号体系、云端同步、广告与订阅。

## 技术栈与质量

| 项目 | 版本 / 取值 |
| --- | --- |
| 应用版本 | 0.7.0（versionCode 21） |
| Android | minSdk 29 · targetSdk 36 · compileSdk 36 |
| 语言与工具 | Kotlin 2.2.10 · Gradle 9.1.0 · AGP 9.0.1 · JDK 17 |
| UI | Jetpack Compose（BOM 2025.08.01）· Material 3 |
| 数据 | Room 2.7.2（数据库 v15）· Coroutines 1.10.2 |
| 架构 | MVVM + 单向数据流，纯函数 domain 层 |
| 验证 | 255 个 JVM 单元测试（含 Room 迁移、分类计划、24 周热力图、搜索筛选与 JSON 备份编解码）· CI test / lint / assembleDebug / assembleRelease · Pixel 6 API 31 手动验收 |

## 从源码构建

前置：JDK 17、Android SDK Platform 36、Build Tools 36.0.0。

```bash
git clone https://github.com/7huig/Shi.git
cd Shi

./gradlew testDebugUnitTest lintDebug assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n io.github.huig7.shi/.MainActivity
```

已安装正式版时，可用 `./gradlew assemblePreview` 构建可共存的「时·体验版」。两者数据独立。默认 Debug 和正式包使用相同包名，签名不同无法互相覆盖。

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
├── MainActivity.kt                # 记录、统计、计划与全屏编辑
├── TimeLogApplication.kt          # 手动 DI
├── data/                          # Room、Repository、种子分类、JSON 备份
├── domain/                        # 时间轴、重叠、统计、分类树等纯函数
├── ui/                            # home / record / stats / category / search / plan / annual / data
└── util/DateTimeFormat.kt
app/src/test/java/io/github/huig7/shi/          # JVM 单元测试（domain / 备份 / 迁移 / 分类与搜索）
app/schemas/                                    # Room 导出的 schema JSON，迁移测试据此校验
design/material/                    # 交互预览与玉币资源生成脚本
githooks/                           # pre-commit：拦截超过 20 KiB 的代码文件
```

## 已知限制

- 分类与环图最多 3 层；移动分类时会校验整棵子树，避免超层。
- 单条记录删除后可用 Snackbar 撤销；没有回收站，分类删除本身不可撤销（可以选择保留事件并移到父级或其他分类）。
- 搜索匹配备注，分类筛选按分类树生效；支持日期区间与按时长排序。重叠事件分别累计，总时长可能大于墙钟时长。
- 未做平板／横屏专属布局，targetSdk 36 的新系统行为仍需真机验收。
- 每个分类可设置每日时长、最多 8 个定时提醒、一个间隔提醒，并可显示距上次结束的时间。提醒只在应用内展示，不申请通知权限。

## English Quick Start

**Shi (时)** is a local-only Android time logger with a continuous block timeline and interactive multi-ring statistics. No account, ads, network permission, or cloud sync.

**[Download Shi 0.7.0 APK](https://github.com/7huig/Shi/releases/download/v0.7.0/Shi-0.7.0.apk)** · Android 10+ · [Release notes & checksum](https://github.com/7huig/Shi/releases/tag/v0.7.0)

- Long-press a shared time boundary and drag to adjust both records, even across midnight. You can also estimate a duration before starting and compare it with actual time when saving.
- Open the annual report from the menu. Daily arrival animations and sound can be controlled separately.
- Explore day / week / month / year / custom windows, select ring segments, and drill into categories.
- Set daily minimums or limits, fixed times and recurring intervals. See how long it has been since an activity. Reminders stay in the app. Optional heatmaps cover the last 24 weeks.
- Export JSON before uninstalling or switching devices; local data is erased with app data.

Known limits: three category levels, no cloud sync, phone-first layout, targetSdk 36. Single-record delete can be undone from the snackbar. See [QA / FAQ](docs/QA.md) and [source build instructions](#从源码构建).

## License

[Apache License 2.0](LICENSE) © 2026 [7huig](https://github.com/7huig)

感谢 **DeepSeek-V4.1-Flash** 与 **DeepSeek Harness** 在开发过程中提供的帮助。应用内图标使用 Material Symbols Rounded，随包提供 [Apache 2.0 许可](app/src/main/assets/licenses/MaterialSymbols-Apache-2.0.txt)。
