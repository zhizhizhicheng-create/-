# 钱包管理小助手：项目上下文与开发约定

这是一份给 Codex、Gemini、Claude 等编码代理使用的项目上下文文件。它描述项目的稳定事实、关键代码入口、开发边界和验证方式；具体功能进度以代码、测试和最新开发日志为准。

## 快速上手

这是一个单模块 Android/Kotlin 本地优先记账应用，项目名为 `WalletAssistant`，应用包名为 `com.q2511.walletassistant`。

开始工作前，按以下顺序了解项目：

1. 先读本文件。
2. 读 `docs/README.md`，再按任务需要阅读 `docs/01-产品需求说明.md`、`docs/02-技术栈规范.md`、`docs/04-开发执行流程.md`、`docs/05-设计规范.md`、`docs/06-阶段验收检查清单.md`、`docs/08-UI设计方案.md`。
3. 查看最新的 `开发日志/YYYY-MM-DD.md` 和相关的 `学习日志/阶段XX-*.md`。
4. 代码导航优先从以下入口开始：
   - `app/src/main/java/com/q2511/walletassistant/MainActivity.kt`
   - `app/src/main/java/com/q2511/walletassistant/data/local/WalletDatabase.kt`
   - `app/src/main/java/com/q2511/walletassistant/service/notification/WalletNotificationListenerService.kt`
   - 与当前功能对应的 `ui`、`service` 或 `data/local` 包。

如果文档和代码不一致，以能编译的代码、测试和数据库 schema 为准；完成工作时应顺手把明显过时的开发日志或阶段计划补齐。

## 当前项目快照

调研日期：2026-08-05。

- 当前是 Android 原生单模块项目，只有 `:app` 模块。
- Kotlin `2.2.10`、Android Gradle Plugin `9.2.1`、Compose BOM `2026.02.01`、Room `2.8.4`、KSP `2.2.10-2.0.2`。
- `compileSdk = 36.1`、`targetSdk = 36`、`minSdk = 26`，Java/Kotlin 编译目标为 Java 11。
- UI 使用 Jetpack Compose + Material 3；数据使用 Room/SQLite；异步使用 Kotlin Coroutines/Flow；OCR 使用 ML Kit 中文文字识别。
- `WalletDatabase` 当前 schema 版本为 11，数据库迁移文件位于 `app/src/main/java/com/q2511/walletassistant/data/local/WalletMigrations.kt`，导出的 schema 位于 `app/schemas/`。
- 目前已经包含手动记账、自定义分类标签、分类预算、账单列表、首页概览、交易编辑/删除、账户入口、支付通知识别、自动入账、待确认交易、商户规则、通知识别调试、跨来源去重、OCR、CSV 导出、本地 `.wabak` 备份/恢复和月度总结相关代码。
- 分类标签管理入口位于“设置 → 分类标签”。新增标签会同步用于记一笔、编辑交易、预算、账单筛选、账单行、商户规则和 CSV 导出。
- `docs/03-阶段开发计划.md` 已将阶段 22 至 25 标为完成，但现有开发日志的最新记录仍集中在 2026-07-17 的 UI、分类和商户规则完善工作。开始新任务时不要只相信阶段表，先核对实际代码、测试和日志。

## 产品边界

这是个人自用的本地优先记账和预算管理 App，核心目标是记录支出、管理分类预算、查看月度消费，并逐步减少手动记账。

必须保持：

- 默认不上传账单数据，不引入没有明确需求的后端、账号或云同步。
- 不爬取微信、支付宝账单，不依赖银行登录。
- 通知权限要说明用途；原始通知文本只在调试/识别链路确有需要时保存。
- 自动识别结果不确定时进入待确认，不得静默入账。
- 自动识别的交易仍必须允许用户修改、确认或忽略。

除非用户明确要求，不要扩展到多人共享、投资理财同步、复杂 AI 财务顾问或其他与当前阶段无关的功能。

## 代码结构与关键数据流

```text
app/src/main/java/com/q2511/walletassistant/
├── MainActivity.kt                 # 应用入口、数据库实例、Compose 页面回调组装
├── data/local/                     # Room Entity、DAO、迁移、备份数据模型
├── service/notification/           # 通知监听、支付解析、分类、去重、自动入账
├── service/ocr/                    # ML Kit OCR 和账单文本解析
├── service/export/                 # CSV 导出和 .wabak JSON 备份/恢复
└── ui/                             # Compose 页面、通用组件和主题
    ├── add/                         # 手动记一笔
    ├── budget/                      # 月度预算与进度
    ├── components/                  # 共用 UI 组件
    ├── home/                        # 首页概览
    ├── ocr/                         # OCR 页面
    ├── pending/                     # 待确认交易
    ├── settings/                    # 权限、分类标签、商户规则、识别调试、备份
    ├── theme/                       # 颜色、字体、间距、形状、主题
    └── transactions/                # 账单列表、编辑、格式化
```

主要数据表：

- `transactions`：正式交易；金额统一使用 `amountCents: Long`，不要用浮点数存钱。
- `categories`：默认及用户自定义分类标签。默认分类首次启动时以“不覆盖已有数据”的方式补齐；自定义标签允许删除，但若仍被交易、预算或商户规则引用，必须拒绝删除以保护历史数据。
- `budgets`：按 `month + categoryId` 保存月度预算，金额使用分。
- `pending_transactions`：无法高置信度自动分类的待确认交易。
- `merchant_rules`：用户自定义商户关键词规则，按 priority 匹配。
- `notification_debug_records`：通知识别调试历史，当前由服务自动清理较早记录。

关键流程：

1. `MainActivity` 创建/获取 `WalletDatabase`，补齐缺失的默认分类，取得各 DAO，并将数据流和保存、编辑、删除、确认、备份等回调传给 `WalletAssistantApp`。
2. `WalletNotificationListenerService` 接收系统通知，组合标题/正文，调用支付通知解析器和商户分类器。
3. 高置信度结果由 `AutoTransactionMapper` 生成正式交易；不确定结果由 `PendingTransactionMapper` 生成待确认交易。
4. 保存前执行跨来源去重：正式交易优先使用通知 fingerprint，待确认交易优先使用订单号；缺少标识时回退到金额 + 时间窗口。
5. `WalletDatabase.confirmPendingTransaction()` 用 Room `@Transaction` 原子完成“插入正式交易 + 标记待确认已处理”。`replaceAll()` 用于覆盖式恢复备份，也必须保持事务性。
6. 分类界面通过 `CategoryDao.observeActiveCategories()` 提供动态列表；不能只用 `DefaultCategories.items` 渲染会受自定义分类影响的页面或导出数据。
7. 商户规则管理页面展示全部规则，开关只更新 `isEnabled`；通知识别服务仍通过 `getActiveRules()` 仅读取启用规则。

## 编码和架构约定

- 新 UI 使用 Jetpack Compose，不新增 XML 布局；遵循 `docs/05-设计规范.md` 与 `docs/08-UI设计方案.md` 的克制、清晰、本地工具风格。
- 维持现有按功能分包的结构。除非用户明确要求，不要为了“标准架构”大规模引入 repository/domain 层或重写导航。
- UI 层负责展示和用户交互；数据库读写通过 DAO 的 `suspend` 函数或 `Flow` 完成，避免在 Composable 中直接执行阻塞操作。
- 金额使用分为单位的 `Long`；日期时间使用毫秒时间戳；月份使用项目现有的 `yyyy-MM` 约定和 `DateUtils` 工具。
- 新增数据库字段/表时必须同时：提升 `WalletDatabase` 版本、添加明确的 `WalletMigrations`、在 `WalletDatabaseProvider` 注册迁移、更新 `app/schemas/`，并补充迁移或 DAO 测试。
- 变更自动识别解析时，先补充失败案例和单元测试，再修改正则、渠道判断或分类优先级。不要用过宽的收入/支出关键词造成误判。
- 新增功能应优先复用现有主题 token、通用组件、默认分类和 DAO；不要重复创建颜色、间距、圆角或金额格式化逻辑。
- 涉及分类时，优先使用数据库的动态分类列表。默认分类只适合作为数据库为空时的回退或初始化数据，不能覆盖用户已添加的标签。
- 删除自定义分类前必须检查 `transactions`、`budgets` 和 `merchant_rules` 的引用；默认分类不得删除。不要为了删除分类而批量更新或清空历史数据。
- Compose 子页面若使用 `Scaffold` 和 `TopAppBar`，避免同时继承父页面的顶部安全区与自身状态栏 inset，防止顶部出现双重留白；只继承底部导航安全区即可。
- 首页重点预算点击应携带 `categoryId` 跳到账单筛选；待确认交易选择忽略后保持可撤销，并使用当前的短等待时间（1.5 秒）返回。
- 不要把真实账单、真实通知文本、密钥、个人路径或隐私数据写进源码、测试样例或日志。

## 文档和阶段工作流

项目采用“一个阶段只做一件事”的边学边做流程：

- 开始前确认当前阶段目标、前置阶段验收状态和目标是否已写入 `docs/03-阶段开发计划.md`。
- 写代码前说明本阶段要学什么、只改什么；不要夹带无关重构或功能。
- 完成后运行合适的编译/测试/手动验证，更新当天开发日志。
- 阶段完成后补充 `学习日志/阶段XX-阶段名称.md`，解释本阶段实际用到的知识。
- 每日开发日志至少记录：今日目标、已完成事项、验证记录、待办、问题与风险、下一步计划。
- 可以使用 `.\tools\New-DailyDevLog.ps1` 创建当天日志；脚本不会覆盖已有日志。

## 常用命令

在项目根目录 `D:\Q2511\钱包管理小助手` 执行：

```powershell
# 运行 JVM 单元测试
.\gradlew.bat :app:testDebugUnitTest --no-daemon

# 构建 Debug APK
.\gradlew.bat :app:assembleDebug --no-daemon

# 需要设备或模拟器时再运行 Android instrumented tests
.\gradlew.bat :app:connectedDebugAndroidTest --no-daemon

# 创建当天开发日志
.\tools\New-DailyDevLog.ps1
```

改动业务逻辑、解析器、DAO 或数据库后，至少运行相关单元测试；改动跨模块/资源/Manifest 时再补充 Debug 构建。不要因为只改 Markdown 就无意义地重跑完整 Android 验证。

分类和商户规则相关改动的针对性验证示例：

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.q2511.walletassistant.data.local.CategoryDaoTest" --no-daemon
.\gradlew.bat :app:testDebugUnitTest --tests "com.q2511.walletassistant.data.local.MerchantRuleDaoTest" --no-daemon
```

## 文件操作和安全边界

- 禁止批量删除文件或目录。
- 不要使用 `del /s`、`rd /s`、`rmdir /s`、`Remove-Item -Recurse`、`rm -rf`。
- 必须删除时，只能一次删除一个明确路径的文件；如果需要批量删除，停止操作并让用户手动处理。
- 不要覆盖用户已有的开发日志、学习日志或未提交改动；编辑前先读取并保留原有内容。
- 不要修改 `local.properties` 中的本机 SDK 路径，也不要提交它包含的本机环境信息。
- 不要为了排查问题清空数据库、删除 `app/schemas/` 或删除构建目录；优先使用 Gradle 的明确任务和测试夹具。

## 交付前检查清单

- 改动是否只服务于当前目标，是否保持了本地优先和隐私边界？
- 是否添加/更新了对应测试？
- 如果涉及数据库，版本、迁移、schema 和测试是否同步？
- 是否运行了合适的测试或构建命令，并把结果写入开发日志？
- 是否需要更新学习日志、阶段计划、验收清单或 UI 规范？
- 最终说明中应列出改动文件、验证命令和仍存在的风险/待办。
