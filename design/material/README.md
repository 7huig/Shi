# 时 · 设计预览

直接在现代浏览器中打开 [index.html](index.html)。小屏显示一台设备，桌面可同时查看时间轴、记录编辑与按周统计。示例账本只存在于页面内存，刷新即重置。Android 应用不依赖此目录。

## 体验路径

- 时间轴连续展示近 28 天的样例。点顶部日期或分隔处的日期展开日历，回看时点「回到今天」定位到最新记录。
- 日期下方常驻阅读与散步两条示例提醒。每日时长与到点提醒分行横滑，点卡片带入分类。关闭示例计划且没有预估时，这一行收起。
- 点时间轴的空档或加号，新建时右端为示例时钟的现在，拖动范围两端，选择三级分类。按住相邻记录间带双线的时间，可同时调整两段记录，松开保存并允许撤销。
- 计划和分类管理同页。点击分类行设置计划，点击右侧菜单可改名和换图标。Android 另有添加子分类、调整层级、长按排序、归档和删除。使用示例数据计算近四周参照。
- 搜索默认列出全部记录，时间筛选与统计共用一套导航和月历。日、周、月、年和自定义统计默认显示三级环形图，点环段查看用时，再点一次恢复合计。点分类行查看明细。周一为每周首日，周图右下角可切换柱形图。点「今天」回到当前周期，自定义回到今天单日。热力图只在本页显示所选日期与用时。
- 在记录页右上角菜单切换深浅外观、打开音效或重播每日到账，玉币在结束时收进右下角圆形加号。默认总长 4 秒，轻触可跳过。年度报告只演示阅读主题的三张页面。预估用时会模拟经过 42 分钟。
- 原型主要用于评审视觉和交互。未接入真实数据、后台通知、备份和完整的年度报告。

## 设计依据

- [Google Design 的 Material 3 Expressive 研究](https://design.google/library/expressive-material-design-google-research)用于组织动作、层次和分组。
- [Google Calendar](https://play.google.com/store/apps/details?id=com.google.android.calendar)、[Structured](https://structured.app/) 和 [Timery](https://timeryapp.com/) 用于对照日期切换、连续时间轴和高频编辑路径。

## 字体和授权

- [Google Sans Flex](https://github.com/google/fonts/tree/main/ofl/googlesansflex) 使用 Google Fonts 提供的拉丁字符可变字重文件，附 [SIL OFL 1.1](fonts/OFL.txt)。
- [Noto Sans SC](https://github.com/google/fonts/tree/main/ofl/notosanssc) 由 FontTools 裁成仅含示例文案的 WOFF2 子集，附 [SIL OFL 1.1](fonts/Noto-OFL.txt)。未覆盖字符使用系统字体。
- [Material Symbols Rounded](https://developers.google.com/fonts/docs/material_symbols) 使用 Google Fonts 的图标子集，附 [Apache License 2.0](fonts/Apache-2.0.txt)。

字体和脚本均从本地加载。品牌、插画和样例界面属于本项目的设计探索，与 Google 无合作或背书关系。

## 玉币资源

网页与 Android 使用同一份[币面](../../app/src/main/res/drawable-nodpi/shi_jade.webp)，图案与材质由 [jade.cjs](jade.cjs) 生成。需要重新生成时，在项目根目录运行 `node design/material/jade.cjs`，依赖 Node.js 与 FFmpeg。
