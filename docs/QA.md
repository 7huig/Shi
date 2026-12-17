# 验收清单与常见问题

[← 返回 README](../README.md)

## 1.0.0 验证

- 选中统计环图扇区应停留在统计页。点击「查看这 3 条记录」才进入搜索。核对周期、子分类和条数。大字体时入口移至环图下方。
- 从搜索返回后，核对统计周期、滚动位置和选中扇区。从顶栏重新打开搜索应回到全部记录。
- 检查冷启动、跨日回到前台和更多菜单。启动后直接进入应用，保留首次使用说明、年度报告和数据备份。

### 安装与构建

- [x] 266 项 JVM 测试通过，Debug 和 Release Lint 均无问题。Debug、Preview 和签名 Release 构建通过。签名证书与 0.7.0 正式版一致。
- [x] Android 12（API 31）模拟器上从 0.7.0 正式版覆盖安装，可从搜索打开原来的「工作 / 沟通」记录。检查新建、放弃修改、周统计、分类计划、搜索默认结果、按周筛选、排序与打开编辑。
- [x] 体验版用虚构账本检查补记、周统计、散步扇区、搜索与返回。年度报告显示 270 天、694 条记录，其中 171 天记过散步。
- [ ] 真机检查自然跨日、大字号和横屏。
- [ ] 补测 Android 16、系统重启后自动备份、外部分享及不同厂商的省电限制。

### 重现正式版升级

在空白、可丢弃的模拟器里安装 0.7.0 正式版。用实际模拟器序列号代替下方示例。脚本使用 Python 3、ADB 与 UI Automator。测试需在同一天完成。

```sh
python tools/shi_ui_smoke.py emulator-5554 seed
adb -s emulator-5554 install -r Shi-1.0.0.apk
python tools/shi_ui_smoke.py emulator-5554 verify
```

历史验收记录见 [v0.7.0 文档](https://github.com/7huig/Shi/blob/v0.7.0/docs/QA.md)。

## 常见问题

### 数据存在哪？卸载会丢吗？

全部数据在应用私有的 Room / SQLite 数据库 `time-log.db`（Android 的 `/data/data/io.github.huig7.shi/databases/`）里。没有云端、没有账号，**卸载应用或清除数据会一并删除**；换机、刷机前请从顶栏「⋮ → 数据备份」导出 JSON。

### 真的不联网吗？

应用没有 `INTERNET` 权限。清单声明的 `RECEIVE_BOOT_COMPLETED` 用于让系统在重启后保留已开启的自动备份任务。导入导出通过系统文件选择器（SAF）授权，建议选择可信的本地目录，其他文件提供程序可能自行同步。

### 当前支持哪些 Android 版本？

源码 minSdk 29，targetSdk 36。模拟器验证环境为 Android 12（API 31）。

### 包名为什么是 `io.github.huig7.shi`？

采用开源项目常见的反向域名写法（`io.github.huig7.shi`），不再使用 `com.example` 这类占位前缀。因为 Java 包名的每一段不能以数字开头，用户名 `7huig` 不能直接作为包名段，所以写成 `huig7`。如果 fork 后要改成自己的包名，需要同步改 `namespace`、`applicationId` 与源码目录，属于破坏性变更：已安装应用的数据不会迁移，相当于一个新应用。

### release 包为什么比 debug 小这么多？

Debug 包包含调试工具依赖。Release 开启 R8 代码压缩与资源收缩，1.0.0 的签名 APK 约 3.2 MB。

### release 签名怎么配置？密钥丢了怎么办？

在仓库根目录新建 `keystore.properties`（已被 `.gitignore` 排除）：

```properties
storeFile=release-keystore.jks
storePassword=你的密码
keyAlias=shi
keyPassword=你的密码
```

并把 `release-keystore.jks` 放在仓库根目录。**keystore 与密码务必离线备份**：Android 要求覆盖安装 / 升级必须使用同一签名，密钥丢失后只能更换包名重新发布。

### 怎么跑测试？有 UI 测试吗？

项目包含 JVM 单元测试，覆盖时间分块、重叠求解、统计、分类计划与热力图、旧备份 UUID、三级分类级联、分类跨层级移动、搜索筛选、分类删除与数据库迁移、展开可见性与拖拽落点数学等纯逻辑：

```bash
./gradlew testDebugUnitTest
```

[升级回归脚本](../tools/shi_ui_smoke.py)使用 ADB 和 UI Automator，只在可丢弃的模拟器上运行。它不包含在上述 JVM 测试中。

### 图标是用什么做的？字体许可？

桌面图标使用 [Android 矢量资源](../app/src/main/res/drawable/shi_trace.xml)。分类图标采用 Material Symbols Rounded 字体子集，随应用提供 [Apache 2.0 许可](../app/src/main/assets/licenses/MaterialSymbols-Apache-2.0.txt)。

### 截图是怎么生成的？

在模拟器 / 真机上截取 1080 像素宽 的 PNG，再等比缩到 720px 宽、转成 WebP（quality 82）放进 `docs/screenshots/`，仓库里只保留 `.webp`，避免 README 加载几 MB 的 PNG。
