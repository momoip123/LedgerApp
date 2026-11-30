# 记账本 LedgerApp

一款原生 Android 记账应用：Kotlin + Jetpack Compose + Room，采用悬浮玻璃拟态（Glassmorphism）设计，数据保存在本地，不依赖网页套壳。

当前版本：**v1.28.0**（versionCode 32）

> 版本规则：从 v1.5.0 起建立版本基线。每新增一个功能，`versionName` 递增次版本号、`versionCode` +1，并同步更新本文档的「版本记录」和 `releases/` 目录。

---

## 功能一览

### 账单页

- 按月展示全部账目，按日期分组；顶部显示本月总支出。
- 每个日期与当天账目共用同一张玻璃卡片：日期、星期、支出、收入、笔数在同一行展示。
- 单条账目显示分类图标、标题、分类、时间、金额；支出珊瑚色、收入绿色。
- 左滑单条账目露出删除按钮；点击账目打开详情/编辑/删除。
- 日期栏带蓝色竖条与浅色底，作为一组账目的视觉锚点。

### 统计页

- 本月总消费环形图，按分类占比着色。
- 分类图例显示分类、百分比。
- 月度趋势柱状图，按本机账目实时统计。

### 货币页

- 换算计算器：输入金额、选择目标币种，按实时汇率换算。
- 实时汇率列表：USD / EUR / JPY / GBP / HKD 等，支持刷新。
- 自定义货币管理：添加、删除、查看已保存的自定义币种。
- 汇率 API 可在「我的 → 汇率 API」配置 URL 与可选 Key，保存后立即刷新。

### 我的页

- 账本信息、自定义货币管理、汇率 API、导出/导入账单、界面语言、记账提醒。
- 导出 CSV / Excel；导入 CSV / Excel。
- 每日 20:00 记账提醒（需通知权限）。
- 支持简体中文、繁体中文、英语、日语、韩语、西班牙语、法语、德语、俄语。

### 记账页

- 支出 / 收入切换。
- 分类网格（含二级分类弹窗）。
- 金额输入、币种选择、多币种记账（可填手动汇率）。
- 日期选择（Material 3 DatePickerDialog）、**备注**。
- 保存后回到账单页，数据落 Room。

### 全局交互

- 五格悬浮玻璃底栏：账单、统计、中间蓝色加号、货币、我的。
- 选中指示器按容器实测宽度计算位置，`translateX` 平滑滑动。
- 顶部玻璃标题栏常驻模糊，内容滚动时被高斯模糊遮挡；账单、统计、货币、我的分别显示对应标题。
- 页面顶部留白 `TopContentInset = 92dp`，底部滚动留白 132dp。

---

## 设计系统

### 颜色

| Token | 值 | 用途 |
| --- | --- | --- |
| Navy | `#0E2A47` | 主文字、标题 |
| Blue | `#1A6BFF` | 选中态、主按钮、底栏选中 |
| Coral | `#FF6B4A` | 支出金额 |
| Mint | `#16C79A` | 收入金额 |
| Slate | `#6B7A90` | 次要文字 |
| AppBg | 浅蓝白 | 输入框、标签底色 |
| LedgerGlass.surfaceTop | `#E6FFFFFF` | 玻璃卡片高光 |
| LedgerGlass.surfaceBottom | `#C2FFFFFF` | 玻璃卡片渐变 |
| LedgerGlass.border | `#B3FFFFFF` | 1dp 高光描边 |

背景由 `ledgerBackdrop()` 绘制：浅蓝、薄荷、珊瑚柔光斑，蓝/薄荷/珊瑚透明度约 `0.34 / 0.30 / 0.24`。

### 圆角与阴影

- 卡片圆角：26dp
- 弹窗圆角：30dp
- 底栏容器：56dp 高、28dp 圆角
- 卡片阴影：柔和外阴影，避免硬边

### 玻璃卡片

`GlassCard` 是统一的磨砂表面：

- 支持时使用 `GraphicsLayer + BlurEffect` 对背景层做真实高斯模糊，`LedgerCard` 模糊半径 24dp。
- 表面白色渐变：`Color.White 0.62 → #F8FBFF 0.46`。
- 无 GPU 模糊能力时降级为 `0.78 / 0.64` 半透明表面，保证旧设备仍有玻璃层次。
- 1dp 白色描边 + 顶部内高光。

### 悬浮底栏

- 外层高度 68dp；左右 24dp、底部 12dp；导航本体 56dp 高、28dp 圆角。
- 背景：有 GPU 模糊时白色 0.30 → 0.38 竖向渐变；无模糊时 0.97 → 0.99，并加底部白雾。
- 选中指示器 56×52dp、26dp 圆角、白色 0.70。
- 图标使用 `Icons.Rounded.*` 面性版本，视觉尺寸 22dp、画板 26dp；图文间距 2dp。
- 文字 10sp、Medium；选中 `#1A6BFF`，未选中 `#4A4A4A`。
- 每个 Tab 点击热区不小于 48×48dp；按压 `scale(0.96)`、100ms。
- 中点加号 48dp 蓝色圆形按钮。

### 顶部模糊遮罩

- `LiquidGlassLayer` 从内容 `GraphicsLayer` 录制画面，使用 24dp 半径高斯模糊。
- 顶部**不铺任何白色背景板**，只在 92dp 高度内对滑到下面的内容做 24dp 高斯模糊；标题直接浮在模糊层上。
- 顶部模糊随滚动触发（`topActive = contentScrolled`），静止时完全透明，滚起来才出现磨砂层。
- 底部导航模糊仍裁成 24dp 边距、56dp 高、28dp 圆角的胶囊区域，删掉整条 124dp 高的全宽模糊遮罩。
- 无模糊能力时仍走不透明降级表面，避免下层文字穿透。
- 四个导航页共用同一套胶囊标题，标题分别为「记账本 · N月」「统计」「货币」「我的」。

---

## 技术栈

| 项目 | 选型 |
| --- | --- |
| 语言 | Kotlin 2.0 |
| UI | Jetpack Compose + Material 3 |
| 架构 | MVVM（Screen / ViewModel / Repository / Room） |
| 本地存储 | Room 2.6.1（KSP）+ DataStore Preferences |
| 网络 | OkHttp 4.12 |
| 后台任务 | WorkManager 2.9.1（记账提醒） |
| 图片/截图测试 | Roborazzi 1.9 + Robolectric 4.13 |
| 最低版本 | Android 8.0（API 26） |
| 编译 / 目标版本 | compileSdk 34 / targetSdk 34 |
| 构建 | AGP 8.5.2 + Gradle 8.7 + JDK 17 |

---

## 目录结构

```
app/src/main/java/com/ledger/app/
├── MainActivity.kt                入口、路由、全局玻璃层、底栏
├── LedgerApplication.kt
├── data/
│   ├── local/                     Room Entity / Dao / Database
│   ├── model/                     交易、分类、金额格式化
│   ├── repository/
│   │   ├── TransactionRepository.kt
│   │   └── CurrencyRepository.kt  汇率 API / 缓存 / 自定义货币
│   ├── settings/                  DataStore 设置
│   └── BillFileIO.kt              CSV / Excel 导入导出
├── reminder/                      WorkManager 提醒
└── ui/
    ├── LedgerViewModel.kt         状态聚合、业务入口
    ├── components/                底栏、卡片、弹窗、通用组件
    ├── glass/                     GlassCard / 全局背景 / 顶部模糊 / 性能策略
    ├── i18n/                      多语言与 Text 包装器
    ├── screens/
    │   ├── bills/                 账单 + 统计
    │   ├── add/                   记账
    │   ├── currency/              货币
    │   ├── profile/               我的
    │   └── home/                  旧首页 / 编辑弹窗
    └── theme/                     颜色、Token、主题
```

---

## 数据与业务约定

- 金额统一用「分」存储：`amountMinor`、`cnyCents`。
- `RateState.rates` 语义：**1 CNY = X 外币**；`cnyPerUnit = 1 / rate`。
- 自定义货币 `CurrencyInfo.cnyPerUnit` 语义：**1 单位 = 多少 CNY**。
- 双币种保存：`sourceRate = cnyPerUnit(currency)`、`targetRate = cnyPerUnit(saveCurrency)`、`effectiveRate = manualRate ?: sourceRate / targetRate`。
- 汇率无内置兜底：未配置 API 或请求失败时，换算显示「—」，双币保存禁用。
- API 响应兼容 `result` / `base` / `base_code` / `rates` / `conversion_rates` / `data.rates`。
- 设置键：`rate_api_url`、`rate_api_key`。

---

## 多语言

- `ui/i18n/Language.kt` 的 `TRANS` 维护「中文 key → 7 种语言」映射。
- `I18n.tr` 先精确匹配，再做最长子串替换；未登记的中文原样显示。
- `Text` 包装器在重组时读取 `I18n.language`，切换语言即时生效。
- 新增任何界面文案必须同步补 `TRANS`，否则切语言不会翻译。

---

## 构建与云打包

本机（云主机 Linux）：

```bash
export JAVA_HOME=/home/user/buildenv/jdk-17.0.12+7
cd LedgerApp
/home/user/buildenv/gradle-8.7/bin/gradle assembleDebug --offline --no-daemon --console=plain
```

产物：

```
app/build/outputs/apk/debug/app-debug.apk
```

发布归档：

```
releases/记账本-v1.5.0.apk
```

截图测试：

```bash
JAVA_HOME=/home/user/buildenv/jdk-17.0.12+7 \
/home/user/buildenv/gradle-8.7/bin/gradle testDebugUnitTest \
  --tests "com.ledger.app.ScreenShotTest.billsOnly" \
  --offline --no-daemon --console=plain
```

截图输出在 `app/app/build/outputs/screenshots/`，归档到 `docs/screenshots/`。

> 说明：Robolectric 是软件渲染，无法截出 GPU 高斯模糊，截图中的玻璃为降级表面；真实模糊需在 Android 12+ 真机查看。

---

## 版本与发布流程

1. 开发新功能，保留原有路由、状态、数据结构和业务回调。
2. 修改 `app/build.gradle.kts`：`versionCode +1`，`versionName` 递增次版本号。
3. 更新本 README 的「版本记录」，写清新增/修改点。
4. 执行云打包，将 APK 复制到 `releases/记账本-v<version>.apk`。
5. 需要时补截图到 `docs/screenshots/`，再交付 APK。

### 版本记录

| 版本 | 日期 | 内容 |
| --- | --- | --- |
| v1.6.0 | 2026-11-29 | 原生顶栏改为 18dp 真实高斯模糊 + 底部 16dp 羽化，白膜压薄突出透视，四个导航页分别显示页面标题；新增可下载 APK 交付 |
| v1.7.0 | 2026-11-29 | 顶部/底部统一 24dp 真实毛玻璃，白膜压到 0.32/0.20/0.06；修正底部模糊图层位移错误，前后各 20dp 羽化；底栏白膜降到 0.48/0.58，滚动内容在上下遮罩处均呈参考图磨砂效果 |
| v1.8.0 | 2026-11-29 | 顶部标题栏改为滚动触发：内容滑到标题栏下方时才渐显 24dp 毛玻璃，顶部初始态保持干净渐变；底栏白膜压到 0.30/0.38，滚动内容从导航玻璃后透出 |
| v1.9.0 | 2026-11-29 | 顶部参考录屏改为悬浮圆角胶囊，模糊只裁在胶囊内并随滚动渐显；底栏模糊改为仅覆盖 56dp 胶囊，删除整条 124dp 全宽遮罩 |
| v1.10.0 | 2026-11-29 | 顶部改回全宽 92dp 毛玻璃白带，内容滑入后触发 24dp 模糊；底部仍只保留 56dp 胶囊模糊，去除全宽遮罩 |
| v1.11.0 | 2026-11-29 | 顶部删除白色背景面板，只保留滚动内容的 24dp 高斯模糊层；标题浮在模糊层上；底栏胶囊模糊保持不变 |
| v1.12.0 | 2026-11-29 | 顶部与底部升级为 Haze 渐进式模糊，内容滑入时由边缘向中间平滑过渡；移除底栏多余全宽白膜 |
| v1.13.0 | 2026-11-29 | 统计板块重做为「收支报表」：周期/收支部切换、AI小结、趋势折线、分类环形图与排行、月对比、交易排行 |
| v1.14.0 | 2026-11-29 | 移除统计页 AI 月度小结；周期、收支、主/子分类选项统一为 App 现有深蓝胶囊选中样式 |
| v1.15.0 | 2026-11-29 | 首页顶部间距收紧；统计选项改为亮蓝白底胶囊；自定义日期弹窗美化并默认近15天 |
| v1.16.0 | 2026-11-29 | 修复顶部标题区内容透出：加顶部渐隐遮罩；底部导航加白色渐隐层，所有页面生效 |
| v1.17.0 | 2026-11-29 | 汇率面板上线、账单详情精简、报表顶栏清理 |
| v1.18.0 | 2026-11-29 | 汇率面板支持下拉刷新与三点加载动画 |
| v1.19.0 | 2026-11-29 | 统计页自定义日期改为 iOS 浅色日历 |
| v1.20.0 | 2026-11-29 | 汇率列表按 ISO 4217 代码字母升序 |
| v1.21.0 | 2026-11-29 | 报表选项统一为账单页玻璃框样式 |
| v1.22.0 | 2026-11-29 | 统计各卡片接入明细与图表点击动画 |
| v1.23.0 | 2026-11-29 | 精简报表选项并移除支出趋势板块 |
| v1.24.0 | 2026-11-29 | 收支按钮更扁并移除自定义报表 |
| v1.25.0 | 2026-11-29 | 移除饼图主分类子分类切换 |
| v1.26.0 | 2026-11-29 | 账单左滑删除、环形图动效与日期自动跟随记账 |
| v1.26.1 | 2026-11-29 | 左滑删除按钮改为图标在左文字在右的紧凑布局 |
| v1.26.2 | 2026-11-29 | 修复左滑删除按钮点击后自动回弹 |
| v1.26.3 | 2026-11-29 | 同一时间只保留一条账单滑开 |
| v1.26.4 | 2026-11-29 | 删除确认弹窗改为左右按钮 |
| v1.27.0 | 2026-11-29 | 个人资料设置、汇率金额换算与参考提示 |
| v1.28.0 | 2026-11-29 | 统一弹窗浅色按钮、移除自定义货币、汇率 API 支持多接口与测速 |
| v1.5.0 | 2026-11-29 | 建立版本文档基线；全页面磨砂玻璃卡片、悬浮五格底栏、日期与账目合卡、紧凑间距、常驻顶部模糊遮罩、底栏图标文字收紧与整体缩窄、备注字段精简 |
| v1.4.x | 2026-11-29 | 汇率 API 配置与刷新、多币种手动汇率、多语言补齐、账单日期收支汇总、Material 3 日期选择器 |
| v1.3.x | 2026-11-28 | 玻璃拟态设计系统、账单/统计/货币/我的四页、五格底栏、导入导出、记账提醒 |
| v1.0 | 2026-11-28 | 初始可运行版本：记账、分类、账单列表、本地 Room 存储 |

---

## 已知限制

- 实时高斯模糊依赖 Android 12+ 的 `RenderEffect`；低版本或低内存设备走半透明降级表面。
- 云主机无 KVM / GPU 模拟器，模糊、通知、导入导出选择器等链路需真机验收。
- 汇率 API 需要用户自行配置可用地址；未配置时不做汇率兜底。
- 部分新增中文文案若未加入 `TRANS`，切换语言时仍显示中文。
