# RSS Reader（Kotlin + Jetpack Compose）

Android 课程项目：一个本地 RSS 阅读器，外加一个独立运行的 OPML 订阅管理工具。

## 工程结构

```
.
├── app/                     # 主阅读器（独立 APK）
│   └── src/main/java/com/example/rssreader/
│       ├── data/local/         # Room：订阅源 / 文章 / 书籍实体、DAO、Database
│       ├── data/remote/        # Retrofit + SimpleXml 解析 RSS、全文抓取
│       ├── data/preset/        # 内置精选订阅源清单
│       ├── data/repository/    # 统一数据入口：RSS / 书籍 / 在线书库
│       ├── di/                 # 手写依赖容器（不使用 Hilt）
│       ├── ui/                 # Compose 页面：订阅 / 发现 / 文章 / 收藏 / 搜索 /
│       │                       #   书架 / 小说 / 漫画 / 在线书库 / 设置 / 创作
│       └── util/               # 时间解析、HTML 转纯文本、全文提取、图片提取、
│                               #   阅读设置、阅读打卡与成就、TTS 朗读、文件导入、RSS 导出
└── companion/               # OPML 伴生工具（独立 APK）
    └── src/main/java/com/example/rssreader/companion/
        ├── data/               # Room：订阅源清单
        ├── opml/               # OPML 解析与生成（支持嵌套分类）
        └── ui/                 # 导入 / 导出 / 批量管理
```

## 功能

**app**

- 添加 RSS 订阅源，自动拉取并入库，重复地址去重
- Retrofit + SimpleXml 解析，同时支持 RSS 2.0（`channel` / `item`）与 Atom 1.0（`feed` / `entry`）
- Room 缓存订阅源与文章，外键级联删除、`(feedId, guid)` 唯一索引防重复
- 内置 23 个精选订阅源，在「发现」页按科技资讯 / 数字生活 / 技术开发 / 新闻时讯 / 科学文化分类浏览、搜索、单个或一键批量订阅
- 阮一峰周报、少数派、GitHub Trending 三个默认源首次启动自动订阅并拉取，打开即有内容
- 文章列表 / 详情、全文收藏、收藏列表、未读标记与未读筛选
- 订阅源列表显示未读数，支持下拉刷新与单源刷新
- 全文自动提取：已知正文容器 + 通用打分回退，兼容无标准容器的站点；正文配图按原位置图文混排，不再丢图
- 全文搜索、阅读统计，阅读设置（字号 / 行距 / 主题）本地持久化
- 阅读打卡与成就徽章：记录连续阅读天数与已读文章数，按里程碑解锁勋章，首页展示进度条
- 阅读进度按文章 ID 记忆，再次打开自动恢复位置
- 支持中文朗读、文章分享、本地文本导入，个人创作可导出为标准 RSS 2.0 文档

**书架（小说 / 漫画）**

- 书架统一管理本地书籍，支持本地文本导入与自建作品
- 小说阅读器：自动分章、章节跳转、字号行距与主题跟随全局设置
- 漫画阅读器：多图纵向浏览，适配长图显示
- 在线书库：四大名著全文一键下载，XKCD 中文 / 原版漫画在线浏览

**companion**

- 通过 SAF（`OpenDocument` / `CreateDocument`）导入、导出标准 OPML
- 递归解析 OPML 分类分组，导出时按分组还原
- 多选批量删除、手动添加订阅源
- 独立 Application / 数据库 / Activity，可单独安装运行

## 技术栈

| 用途 | 方案 |
| --- | --- |
| 构建 | Gradle 8.14.3（KTS）+ Version Catalog |
| UI | Jetpack Compose + Material3 + Navigation Compose |
| 本地存储 | Room + KSP |
| 网络 | Retrofit + converter-simplexml + OkHttp |
| 网页解析 | Jsoup（全文提取 / 在线漫画） |
| 图片加载 | Coil |
| 异步 | Kotlin Coroutines + Flow / StateFlow |
| 依赖注入 | 手写 `AppContainer`（未使用 Hilt） |

- `minSdk 24`，`compileSdk 36`，JVM 17
- `java.time` 依赖 core library desugaring
- SimpleXml 排除 `stax` / `xpp3`，避免与 Android 平台类冲突

## 构建

```bash
./gradlew :app:assembleDebug :companion:assembleDebug
```

产物：

- `app/build/outputs/apk/debug/app-debug.apk`
- `companion/build/outputs/apk/debug/companion-debug.apk`

> `local.properties` 中的 `sdk.dir` 需由本机 Android Studio 生成，不提交到仓库。

## 提交记录

按功能模块拆分提交推进：Gradle 双模块工程 → app 数据层 → app UI 层 →
companion 模块 → 书架 / 在线书库 / 阅读设置等扩展功能。

周期维护与体检记录见 [DEVLOG.md](DEVLOG.md)。
