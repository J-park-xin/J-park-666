package com.example.rssreader.data.preset

/**
 * 一条内置的精选读物（订阅源）配置。
 *
 * 这里的地址都经过实际请求验证：返回标准 RSS 2.0 或 Atom 文档，可直接被 RssApi 解析。
 */
data class PresetFeed(
    val title: String,
    val url: String,
    val category: String,
    val description: String,
    /** 是否为默认订阅源：首次启动时自动加入订阅列表，无需用户手动添加 */
    val isDefault: Boolean = false,
)

/**
 * 内置精选读物清单。
 *
 * 说明：RssApi 支持 RSS 2.0（<rss><channel><item>）与 Atom 1.0（<feed><entry>）两种文档，
 * 因此这里可以同时收录两种格式的源。
 */
object PresetFeeds {

    const val CATEGORY_TECH = "科技资讯"
    const val CATEGORY_LIFE = "数字生活"
    const val CATEGORY_DEV = "技术开发"
    const val CATEGORY_NEWS = "新闻时讯"
    const val CATEGORY_CULTURE = "科学文化"

    val all: List<PresetFeed> = listOf(
        // ---------- 科技资讯 ----------
        PresetFeed(
            title = "IT之家",
            url = "https://www.ithome.com/rss/",
            category = CATEGORY_TECH,
            description = "科技新闻、数码产品与行业动态",
        ),
        PresetFeed(
            title = "爱范儿",
            url = "https://www.ifanr.com/feed",
            category = CATEGORY_TECH,
            description = "消费电子与科技产品体验报道",
        ),
        PresetFeed(
            title = "极客公园",
            url = "https://www.geekpark.net/rss",
            category = CATEGORY_TECH,
            description = "科技趋势观察与创业者访谈",
        ),
        PresetFeed(
            title = "数字尾巴",
            url = "https://www.dgtle.com/rss/dgtle.xml",
            category = CATEGORY_TECH,
            description = "数字生活、开箱与影像分享",
        ),
        PresetFeed(
            title = "量子位",
            url = "https://www.qbitai.com/feed",
            category = CATEGORY_TECH,
            description = "人工智能前沿资讯与论文解读",
        ),
        PresetFeed(
            title = "雷锋网",
            url = "https://www.leiphone.com/feed",
            category = CATEGORY_TECH,
            description = "AI、智能硬件与产业报道",
        ),
        PresetFeed(
            title = "新浪科技",
            url = "https://rss.sina.com.cn/tech/rollnews.xml",
            category = CATEGORY_TECH,
            description = "门户科技频道滚动新闻",
        ),

        // ---------- 数字生活 ----------
        PresetFeed(
            title = "少数派",
            url = "https://sspai.com/feed",
            category = CATEGORY_LIFE,
            description = "高效工作与数字生活指南",
            isDefault = true, // 默认订阅源：首次启动自动加入
        ),
        PresetFeed(
            title = "小众软件",
            url = "https://www.appinn.com/feed/",
            category = CATEGORY_LIFE,
            description = "实用软件推荐与使用技巧",
        ),
        PresetFeed(
            title = "机核",
            url = "https://www.gcores.com/rss",
            category = CATEGORY_LIFE,
            description = "游戏文化、播客与亚文化话题",
        ),
        PresetFeed(
            title = "游研社",
            url = "https://www.yystv.cn/rss/feed",
            category = CATEGORY_LIFE,
            description = "游戏行业观察与怀旧考据",
        ),

        // ---------- 技术开发 ----------
        // 阮一峰的博客只提供 Atom 1.0 源，需要 RssApi 的 Atom 解析分支配合
        PresetFeed(
            title = "阮一峰的网络日志",
            url = "https://www.ruanyifeng.com/blog/atom.xml",
            category = CATEGORY_DEV,
            description = "科技爱好者周刊与技术随笔（Atom 源）",
            isDefault = true, // 默认订阅源：首次启动自动加入
        ),
        // GitHub Trending 没有官方 RSS。这里使用第三方镜像 mshibanami/GitHubTrendingRSS
        // （仓库：https://github.com/mshibanami/GitHubTrendingRSS），
        // 由 GitHub Actions 每日生成 RSS 2.0，镜像地址为：
        // https://mshibanami.github.io/GitHubTrendingRSS/daily/all.xml
        PresetFeed(
            title = "GitHub Trending",
            url = "https://mshibanami.github.io/GitHubTrendingRSS/daily/all.xml",
            category = CATEGORY_DEV,
            description = "GitHub 每日趋势仓库（第三方镜像源）",
            isDefault = true, // 默认订阅源：首次启动自动加入
        ),
        PresetFeed(
            title = "InfoQ 中文",
            url = "https://www.infoq.cn/feed",
            category = CATEGORY_DEV,
            description = "软件开发、架构设计与工程实践",
        ),
        PresetFeed(
            title = "掘金",
            url = "https://juejin.cn/rss",
            category = CATEGORY_DEV,
            description = "中文开发者社区的技术文章",
        ),
        PresetFeed(
            title = "开源中国",
            url = "https://www.oschina.net/news/rss",
            category = CATEGORY_DEV,
            description = "开源项目动态与国内技术新闻",
        ),
        PresetFeed(
            title = "Solidot",
            url = "https://www.solidot.org/index.rss",
            category = CATEGORY_DEV,
            description = "奇客资讯，开源与安全领域简讯",
        ),
        PresetFeed(
            title = "张鑫旭的博客",
            url = "https://www.zhangxinxu.com/wordpress/feed/",
            category = CATEGORY_DEV,
            description = "前端 CSS / JavaScript 深度原创",
        ),
        PresetFeed(
            title = "美团技术团队",
            url = "https://tech.meituan.com/feed/",
            category = CATEGORY_DEV,
            description = "一线互联网工程实践与架构复盘",
        ),

        // ---------- 新闻时讯 ----------
        PresetFeed(
            title = "中国新闻网",
            url = "https://www.chinanews.com.cn/rss/scroll-news.xml",
            category = CATEGORY_NEWS,
            description = "国内外时讯滚动播报",
        ),
        PresetFeed(
            title = "新浪新闻 · 国内",
            url = "https://rss.sina.com.cn/news/china/focus15.xml",
            category = CATEGORY_NEWS,
            description = "国内要闻速览",
        ),

        // ---------- 科学文化 ----------
        PresetFeed(
            title = "科学空间",
            url = "https://www.kexue.fm/feed",
            category = CATEGORY_CULTURE,
            description = "数学、物理与机器学习随笔",
        ),
        PresetFeed(
            title = "豆瓣最受欢迎的影评",
            url = "https://www.douban.com/feed/review/movie",
            category = CATEGORY_CULTURE,
            description = "影迷视角的电影评论精选",
        ),
    )

    /** 按分类分组，Map 保持声明顺序，首项即分组展示顺序 */
    val grouped: Map<String, List<PresetFeed>> = all.groupBy { it.category }

    /** 默认订阅源：首次启动时由 Repository 自动播种 */
    val defaults: List<PresetFeed> = all.filter { it.isDefault }
}
