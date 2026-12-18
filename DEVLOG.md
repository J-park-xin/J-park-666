# 开发日志

## 第 1 次 · 2026-11-28

### 构建结果

- 命令：`.\gradlew.bat :app:assembleDebug --console=plain`
- 结果：**构建成功**（BUILD SUCCESSFUL，39 个任务均为 up-to-date）
- 耗时：7s
- warning：0 条

### 内容源可用性

| 源 | 状态码 | 响应大小 | 备注 |
| --- | --- | --- | --- |
| `raw.githubusercontent.com/weiyinfu/SiDaMingZhu/master/src/红楼梦.txt` | 200 | 2,588,050 B（约 2.5 MB） | 在线书库名著全文源，内容完整 |
| `https://xkcd.in/?lg=cn` | 200 | 10,414 B | XKCD 中文漫画目录页，可正常解析 |
| `https://xkcd.com/info.0.json` | 200 | 476 B | XKCD 官方接口，用于获取最新期号 |

三个源全部可用，无需切换备用地址。

### 代码规模

- `app/` 下 Kotlin 文件：**59** 个
- Kotlin 代码总行数：**8,880** 行
- Compose 页面（`*Screen.kt`）：**11** 个
  - 订阅、文章列表、文章详情、收藏、搜索
  - 书架、小说阅读、漫画阅读、在线书库、设置、本地创作

### 本次改动

- 新建本开发日志，作为后续周期维护的体检记录。
- 同步 `README.md`：补全书架 / 小说 / 漫画 / 在线书库 / 搜索 / 朗读 / 阅读设置等已上线功能，修正工程结构与技术栈描述（补充 Jsoup、Coil），移除与实际提交数不符的「4 次提交」说明。
- 未改动业务代码、依赖与数据库结构。

## 第 2 次 · 2026-12-01

### 构建结果

- 命令：`.\gradlew.bat :app:assembleDebug --console=plain`
- 结果：**构建成功**（BUILD SUCCESSFUL，首次 39 个任务全部 up-to-date；清理无用 import 后重编 5 个任务执行，耗时 31s）
- warning：0 条

### 内容源可用性

| 源 | 状态码 | 响应大小 | 备注 |
| --- | --- | --- | --- |
| `raw.githubusercontent.com/weiyinfu/SiDaMingZhu/master/src/红楼梦.txt` | 200 | 2,588,050 B（约 2.5 MB） | HEAD 探测通过，大小与上次一致；本机完整下载超过 120s 超时，判定为网络较慢而非源失效 |
| `https://xkcd.in/?lg=cn` | 200 | 10,423 B | XKCD 中文漫画目录页，可正常解析 |
| `https://xkcd.com/info.0.json` | 200 | 331 B | 最新一期为 #3331《Home Advice》，接口正常 |

三个源全部可用，无需切换备用地址。

### 代码规模

- `app/` 下 Kotlin 文件：**59** 个
- Kotlin 代码总行数：**8,880** 行
- Compose 页面（`*Screen.kt`）：**11** 个
  - 订阅、文章列表、文章详情、收藏、搜索
  - 书架、小说阅读、漫画阅读、在线书库、设置、本地创作

### 本次改动

- 清理无用 import（共 11 处，不涉及逻辑）：
  - `ArticleDetailScreen.kt`：`Arrangement`、`Row`、`heightIn`、`size`、`FilterChip`、`ModalBottomSheet`、`rememberModalBottomSheetState`、`FontWeight`、`ReadingSettingsSheet`、`ReadingTheme`
  - `FeedListScreen.kt`：`FeedEntity`
- 同步 `README.md`：内置精选订阅源的分类改为代码中的实际名称（科技资讯 / 数字生活 / 技术开发 / 新闻时讯 / 科学文化）。
- 未改动业务逻辑、依赖与数据库结构。

## 第 3 次 · 2026-12-03

### 构建结果

- 命令：`.\gradlew.bat :app:assembleDebug --console=plain`
- 结果：**构建成功**（BUILD SUCCESSFUL，39 个任务全部 up-to-date，耗时 8s）
- warning：0 条

### 内容源可用性

| 源 | 状态码 | 响应大小 | 备注 |
| --- | --- | --- | --- |
| `raw.githubusercontent.com/weiyinfu/SiDaMingZhu/master/src/红楼梦.txt` | 200 | 2,588,050 B（约 2.5 MB） | HEAD 探测通过，大小与前两次一致 |
| `https://xkcd.in/?lg=cn` | 200 | 10,204 B | XKCD 中文漫画目录页，可正常解析 |
| `https://xkcd.com/info.0.json` | 200 | 426 B | 最新一期为 #3332《Dark Water》（2026-12-02），接口正常 |

三个源全部可用，无需切换备用地址。

### 代码规模

- `app/` 下 Kotlin 文件：**59** 个
- Kotlin 代码总行数：**8,869** 行（较上次少 11 行，来自第 2 次清理的无用 import）
- Compose 页面（`*Screen.kt`）：**11** 个
  - 订阅、文章列表、文章详情、收藏、搜索
  - 书架、小说阅读、漫画阅读、在线书库、设置、本地创作

### 本次改动

- 无代码变更，仅做体检；复查全量 import 未发现新的无用项，`README.md` 功能与统计描述与实际一致，无需同步。
- 未改动业务逻辑、依赖与数据库结构。

## 第 4 次 · 2026-12-07

### 构建结果

- 命令：`.\gradlew.bat :app:assembleDebug --console=plain`
- 结果：**构建成功**（BUILD SUCCESSFUL，39 个任务中 1 个执行、38 个 up-to-date，耗时 10s）
- warning：0 条

### 内容源可用性

| 源 | 状态码 | 响应大小 | 备注 |
| --- | --- | --- | --- |
| `raw.githubusercontent.com/weiyinfu/SiDaMingZhu/master/src/红楼梦.txt` | 200 | 2,588,050 B（约 2.5 MB） | 完整下载通过，大小与历次记录一致 |
| `https://xkcd.in/?lg=cn` | 200 | 10,204 B | XKCD 中文漫画目录页，可正常解析 |
| `https://xkcd.com/info.0.json` | 200 | 464 B | XKCD 官方接口，用于获取最新期号 |

三个源全部可用，无需切换备用地址。

### 代码规模

- `app/` 下 Kotlin 文件：**59** 个
- Kotlin 代码总行数：**8,869** 行
- Compose 页面（`*Screen.kt`）：**11** 个
  - 订阅、文章列表、文章详情、收藏、搜索
  - 书架、小说阅读、漫画阅读、在线书库、设置、本地创作

### 本次改动

- 无代码变更，仅做体检。
- 复查全量 import：仅命中 `runtime.getValue` / `runtime.setValue`，属 `by` 委托必需项，不算无用导入。
- 核对 `README.md`：内置精选订阅源 21 个、Gradle 8.14.3、compileSdk 36 / minSdk 24 / JVM 17 均与实际一致，无需修改。
- 未改动业务逻辑、依赖与数据库结构。

## 第 5 次 · 2026-12-09

### 构建结果

- 命令：`.\gradlew.bat :app:assembleDebug --console=plain`
- 结果：**构建成功**（BUILD SUCCESSFUL，39 个任务全部 up-to-date，耗时 13s）
- warning：0 条

### 内容源可用性

| 源 | 状态码 | 响应大小 | 备注 |
| --- | --- | --- | --- |
| `raw.githubusercontent.com/weiyinfu/SiDaMingZhu/master/src/红楼梦.txt` | 200 | 2,588,050 B（约 2.5 MB） | HEAD 探测通过，大小与历次记录一致 |
| `https://xkcd.in/?lg=cn` | 200 | 10,237 B | XKCD 中文漫画目录页，可正常解析 |
| `https://xkcd.com/info.0.json` | 200 | 316 B | 最新一期为 #3334《Metacleaner》（2026-12-07），接口正常 |

三个源全部可用，无需切换备用地址。

### 代码规模

- `app/` 下 Kotlin 文件：**59** 个
- Kotlin 代码总行数：**8,869** 行
- Compose 页面（`*Screen.kt`）：**11** 个
  - 订阅、文章列表、文章详情、收藏、搜索
  - 书架、小说阅读、漫画阅读、在线书库、设置、本地创作

### 本次改动

- 无代码变更，仅做体检。
- 全量 import 启发式复查未发现无用导入，无需清理。
- 核对 `README.md`：21 个精选订阅源及五个分类名称、Gradle 8.14.3、compileSdk 36 / minSdk 24 / targetSdk 36 / JVM 17 均与实际一致，无需修改。
- 未改动业务逻辑、依赖与数据库结构。

## 第 6 次 · 2026-12-11

### 构建结果

- 命令：`.\gradlew.bat :app:assembleDebug --console=plain`
- 结果：**构建成功**（BUILD SUCCESSFUL，39 个任务全部 up-to-date，耗时 8s，复用 configuration cache）
- warning：0 条

### 内容源可用性

| 源 | 状态码 | 响应大小 | 备注 |
| --- | --- | --- | --- |
| `raw.githubusercontent.com/weiyinfu/SiDaMingZhu/master/src/红楼梦.txt` | 200 | 2,588,050 B（约 2.5 MB） | HEAD 探测通过，大小与历次记录一致 |
| `https://xkcd.in/?lg=cn` | 200 | 10,793 B | XKCD 中文漫画目录页，可正常解析 |
| `https://xkcd.com/info.0.json` | 200 | 362 B | 最新一期为 #3335《Restrictions》（2026-12-09），接口正常 |

三个源全部可用，无需切换备用地址。

### 代码规模

- `app/` 下 Kotlin 文件：**59** 个
- Kotlin 代码总行数：**8,869** 行
- Compose 页面（`*Screen.kt`）：**11** 个
  - 订阅、文章列表、文章详情、收藏、搜索
  - 书架、小说阅读、漫画阅读、在线书库、设置、本地创作

### 本次改动

- 无代码变更，仅做体检。
- 全量 import 启发式复查：仅命中 `runtime.getValue` / `runtime.setValue`，属 `by` 委托必需项，无需清理。
- 核对 `README.md`：21 个精选订阅源（`PresetFeed(` 共 22 处，其中 1 处为数据类声明）、Gradle 8.14.3、compileSdk 36 / minSdk 24 / targetSdk 36 / JVM 17 均与实际一致，无需修改。
- 未改动业务逻辑、依赖与数据库结构。

## 第 7 次 · 2026-12-11

### 构建结果

- 命令：`.\gradlew.bat :app:assembleDebug --console=plain`
- 结果：**构建成功**（BUILD SUCCESSFUL，39 个任务；增量编译三次分别 30s / 21s / 17s，复用 configuration cache）
- warning：4 条，全部是 `SimpleXmlConverterFactory` 的 Java 弃用提示（历史遗留，仅在真正执行 `compileDebugKotlin` 时出现，非本次引入）

### 内容源可用性

| 源 | 状态码 | 响应大小 | 备注 |
| --- | --- | --- | --- |
| `raw.githubusercontent.com/weiyinfu/SiDaMingZhu/master/src/红楼梦.txt` | 200 | 2,588,050 B（约 2.5 MB） | HEAD 探测通过，大小与历次记录一致 |
| `https://xkcd.in/?lg=cn` | 200 | — | XKCD 中文漫画目录页，可正常解析 |
| `https://xkcd.com/info.0.json` | 200 | 362 B | 最新一期接口正常 |
| `https://www.ruanyifeng.com/blog/atom.xml` | 200 | 73,182 B | Atom 1.0 源，3 条 entry，需 Atom 解析分支 |
| `https://sspai.com/feed` | 200 | 5,831 B | 本次探测恢复正常（此前偶发超时） |
| `https://mshibanami.github.io/GitHubTrendingRSS/daily/all.xml` | 200 | 386,454 B | 第三方 GitHub Trending 镜像，RSS 2.0，12 条 item |

六个源全部可用。GitHub Trending 无官方 RSS，使用 `mshibanami/GitHubTrendingRSS` 镜像，来源已在 `PresetFeeds.kt` 注释中写明。

### 代码规模

- `app/src` 下 Kotlin 文件：**57** 个
- Kotlin 代码总行数：**7,354** 行
- Compose 页面（`*Screen.kt`）：**12** 个
  - 订阅、发现、文章列表、文章详情、收藏、搜索
  - 书架、小说阅读、漫画阅读、在线书库、设置、本地创作

### 本次改动

本轮包含两组功能，均未新增依赖、未引入 Hilt、**未改动 Room 数据库结构（无版本迁移）**。

一、阅读打卡 + 成就徽章、默认内容源

- 新增 `util/ReadingStats.kt`：打卡记录（连续天数 / 历史最佳 / 累计打卡）用 SharedPreferences 持久化，与既有 `ReadingPrefs` 方案一致；徽章按「已读篇数 / 连续天数」两个维度定义 7 个里程碑，进度由数据实时推导。
- 新增 `util/AppPrefs.kt`：独立的一次性标记，保证默认订阅源只播种一次。
- 新增 `ui/components/ReadingAchievementCard.kt`：首页成就卡片，含连续天数 / 累计打卡 / 已读文章三栏、指向下一枚徽章的进度条与徽章墙。
- `data/repository/RssRepository.kt`：`markRead` 在「未读 → 已读」时记账；新增 `ensureDefaultFeeds()` 首次启动播种默认源并拉取文章；新增 `observeReadCount()` 暴露已读数。
- `data/local/ArticleDao.kt`：新增已读计数查询，排除「我的创作」（自写文章入库即已读，不应计入阅读量）。
- `data/preset/PresetFeeds.kt`：新增阮一峰周报、GitHub Trending，少数派标记为默认；`PresetFeed` 增加 `isDefault` 字段与 `defaults` 列表。精选源由 21 个增至 **23** 个，默认源 3 个。
- `data/remote/RssModels.kt` / `RssApi.kt`：新增 Atom 1.0（`feed` / `entry` / `link href`）映射与 `getAtomFeed` 接口；`RssRepository.fetchChannel` 先试 RSS、失败回落 Atom，普通 RSS 源不增加额外请求。
- `di/AppContainer.kt`、`RssReaderApplication.kt`：注入打卡与标记对象，启动时用应用级协程播种默认源。
- `ui/feeds/FeedListViewModel.kt`、`FeedListScreen.kt`：首页合流打卡状态与已读数，插入成就卡片。

二、正文完整性修复 + 「发现」页

- 复现问题：中新网等站点正文容器是 `div.left_zw`，旧抽取器只认 14 个固定选择器，全部不命中 → 返回空串 → 详情页报「没能从页面提取到正文」，正文只剩 RSS 摘要、配图丢失（用户截图即此现象）。
- `util/ArticleExtractor.kt` 重写为三级定位：已知选择器 → 通用打分回退（段落文字量 − 链接文字量 × 2）→ 无 `<p>` 站点向内收缩；正文图片按原位置输出为 `[[img:url]]` 标记，并过滤 `data:` 占位图、svg、宽高 < 60px 像素图与二维码/广告素材。
- 新增 `util/ArticleContent.kt`：把「全文抓取结果 / RSS HTML / 本地纯文本」统一解析成文字块与图片块，UI 顺序渲染。
- `util/ImageExtractor.kt`：补充 `srcset`、协议相对地址（`//host/x.jpg`）、像素图与广告图过滤。
- `ui/articles/ArticleDetailScreen.kt`：详情页改为图文混排（图片 `ContentScale.Fit`，长图可完整显示，不再限制 4 张）；朗读只取文字块，不念图片地址。
- `ui/discover/DiscoverScreen.kt`、`DiscoverViewModel.kt`（新增）：内置读物集中一个界面，支持分类筛选、关键词搜索、单个订阅与一键批量订阅（串行执行 + 进度条 + 失败汇总）。
- `ui/navigation/RssReaderNavHost.kt`：底部导航由三栏改为四栏（阅读 / 发现 / 书架 / 设置）。
- `ui/feeds/FeedListScreen.kt`、`FeedListViewModel.kt`：顶栏星标与空列表入口跳转「发现」页，移除旧的精选读物半屏弹层及其状态。
- `AndroidManifest.xml`：放开 `usesCleartextTraffic`，使仅有 `http` 地址的源也能站内加载全文（此前 Android 9+ 会拦截明文请求，导致只能看摘要）。

### 验证方式

- 用真实页面离线复刻抽取算法校验：中新网该篇由 0 段恢复为 29 段完整正文；小众软件一篇得到 24 段文字 + 6 张按原位置排列的配图。
- 项目无网络单测环境，回归依赖 `:app:assembleDebug` 编译通过 + 上述离线校验。

### 待办（移交第 8 次周期维护，第一优先级）

- **补推第 7 次改动**。本轮 commit / push 未执行：本机找不到 `git.exe`（`PATH`、注册表 `App Paths`、`Program Files`、`LocalAppData` 均无，也未安装 WSL），仅有个建好的 `.git` 目录，无法作为推送工具使用。
- 第 6 次记录中的 `commit 71e2c7c 已推送` 来自自动化任务在另一套执行环境中的运行结果，与本机 PowerShell 环境无关；下次排查时不要据此认为本机 git 可用。
- 第 8 次处理步骤（按顺序）：
  1. 先确认执行环境是否有 git：`Test-Path` 常见路径 + `Get-Command git`；仍无则请用户放行安装免管理员便携版（`winget install --id Git.MinGit -e`），或让用户提供便携版 `git.exe` 绝对路径。
  2. `git -C C:\Users\l1817\Documents\Trae-CN\default status` 确认工作区（预期：本轮新增/修改的 12 个文件 + DEVLOG + README 全部未提交）。
  3. `git add -A` 后提交，提交信息：`第 7 次周期维护：阅读打卡与成就徽章、默认内容源、正文图文完整性与发现页`。
  4. 推送 `main`：remote 为 `git@github.com:J-park-xin/J-park-666.git`，本机已有 `~/.ssh/id_ed25519`，认证是否可用待验证；只做普通推送，不强推。
- 除推送外的第 7 次功能（打卡与成就徽章、默认内容源、正文抽取与图文混排、发现页）已实现并通过 `:app:assembleDebug`，无需重做。
- 下次维护若 git 仍不可用，先解决执行环境再谈体检，避免连续两轮留下未推送的改动。

## 第 8 次 · 2026-12-18

### 构建结果

- 命令：`.\gradlew.bat :app:assembleDebug --console=plain`
- 结果：**构建成功**（BUILD SUCCESSFUL，39 个任务全部 up-to-date，耗时 16s，复用 configuration cache）
- warning：0 条

### 内容源可用性

| 源 | 状态码 | 响应大小 | 备注 |
| --- | --- | --- | --- |
| `raw.githubusercontent.com/weiyinfu/SiDaMingZhu/master/src/红楼梦.txt` | 200 | 2,588,050 B（约 2.5 MB） | 完整下载通过，大小与历次记录一致 |
| `https://xkcd.in/?lg=cn` | 无（TLS 握手失败） | 10,388 B（跳过校验后） | **站点证书已过期**，见下方说明 |
| `https://xkcd.com/info.0.json` | 200 | 343 B | XKCD 官方接口正常，英文原版漫画源可用 |

**xkcd.in 证书过期（本轮唯一异常）**

- `curl` 直连报 `schannel: SEC_E_CERT_EXPIRED`，PowerShell `Invoke-WebRequest` 报「未能为 SSL/TLS 安全通道建立信任关系」，状态码拿不到（等价于失败）。
- 证书信息：`CN=xkcd.in`，签发者 `Let's Encrypt`，有效期 `2026-09-13 20:45` → **`2026-12-12 20:45`（已过期 6 天）**。
- 加 `--insecure` 跳过校验后返回 200 / 10,388 B，说明站点本身与目录结构正常，只是证书没续期。
- `http://xkcd.in/?lg=cn` 返回 301 跳回 HTTPS，没有可退的明文入口。
- 影响：App 内「在线书库 → XKCD 中文漫画」当前会因 `SSLHandshakeException` 失败；英文原版走 `xkcd.com`，不受影响。
- 处理：**不做代码规避**。让 OkHttp / Coil 信任过期证书属于降低安全水位，不该为上游运维失误买单；等站点续期即自动恢复。若长期不续期，可考虑把中文源整体下线或改接其它镜像。

### 代码规模

- `app/src` 下 Kotlin 文件：**57** 个
- Kotlin 代码总行数：**7,354** 行（含空行）
- Compose 页面（`*Screen.kt`）：**12** 个
  - 订阅、发现、文章列表、文章详情、收藏、搜索
  - 书架、小说阅读、漫画阅读、在线书库、设置、本地创作

与第 7 次记录完全一致，说明第 7 次之后无新增代码。

### 本次改动

本轮体检未发现需要修改的代码，`README.md` 与实际一致，因此**无新增代码变更**；本次提交的实质内容是补推第 7 次的遗留改动。

- 提交补推第 7 次功能（此前因本机无 `git.exe` 未推送）：阅读打卡与成就徽章、默认内容源播种、Atom 1.0 支持、正文三级定位抽取与图文混排、新增「发现」页与四栏导航、放开 `usesCleartextTraffic`。这次 `C:\Users\l1817\.local\git\cmd\git.exe` 已就位，遗留问题闭环，后续不再需要人工代推。
- 全量 import 启发式复查（扫描 `app/src` + `companion/src`）：仅命中 `runtime.getValue` / `runtime.setValue`，属 `by` 委托必需项，不算无用导入，无需清理。
- 核对 `README.md`：23 个精选订阅源（`PresetFeed(` 共 23 处实际条目 + 1 处数据类声明）、3 个默认源、五个分类名称（科技资讯 / 数字生活 / 技术开发 / 新闻时讯 / 科学文化）、Gradle 8.14.3、compileSdk 36 / minSdk 24 / targetSdk 36 / JVM 17、12 个页面，均与实际一致，无需修改。
- 未改动业务逻辑、依赖与数据库结构。

### 待办（移交第 9 次）

- 复查 `https://xkcd.in` 证书是否已续期；若仍为过期状态且已超过一个月，考虑下线中文漫画源或改接镜像，避免用户点了必失败。