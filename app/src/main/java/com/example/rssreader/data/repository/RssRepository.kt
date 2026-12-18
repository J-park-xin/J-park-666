package com.example.rssreader.data.repository

import com.example.rssreader.data.local.ArticleDao
import com.example.rssreader.data.local.ArticleEntity
import com.example.rssreader.data.local.ArticleSearchResult
import com.example.rssreader.data.local.FeedDao
import com.example.rssreader.data.local.FeedEntity
import com.example.rssreader.data.local.FeedWithUnread
import com.example.rssreader.data.local.LocalPublishing
import com.example.rssreader.data.preset.PresetFeeds
import com.example.rssreader.data.remote.ArticleFetcher
import com.example.rssreader.data.remote.AtomFeed
import com.example.rssreader.data.remote.AtomLink
import com.example.rssreader.data.remote.RssApi
import com.example.rssreader.data.remote.RssChannel
import com.example.rssreader.data.remote.RssItem
import com.example.rssreader.util.AppPrefs
import com.example.rssreader.util.ArticleExtractor
import com.example.rssreader.util.ImageExtractor
import com.example.rssreader.util.ReadingCheckIn
import com.example.rssreader.util.ReadingStatsStore
import com.example.rssreader.util.RssDateParser
import com.example.rssreader.util.htmlToPlainText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

/**
 * 单一数据仓库：对 UI 只暴露 Flow / suspend 方法，所有 I/O 都切到 Dispatchers.IO。
 */
class RssRepository(
    private val feedDao: FeedDao,
    private val articleDao: ArticleDao,
    private val rssApi: RssApi,
    /** 阅读打卡记录（SharedPreferences），在标记已读时写入 */
    private val readingStats: ReadingStatsStore,
    /** 应用级一次性标记，用于默认订阅源只播种一次 */
    private val appPrefs: AppPrefs,
) {

    fun observeFeeds(): Flow<List<FeedWithUnread>> = feedDao.observeFeeds()

    fun observeArticles(feedId: Long?): Flow<List<ArticleEntity>> =
        if (feedId == null) articleDao.observeAll() else articleDao.observeByFeed(feedId)

    fun observeFavorites(): Flow<List<ArticleEntity>> = articleDao.observeFavorites()

    fun observeArticle(articleId: Long): Flow<ArticleEntity?> = articleDao.observeById(articleId)

    suspend fun getFeed(feedId: Long): FeedEntity? = withContext(Dispatchers.IO) {
        feedDao.getById(feedId)
    }

    /**
     * 添加订阅源：
     * 1. 规范化 URL 并检查重复
     * 2. 先用 Retrofit 拉取 RSS，确认地址有效后再落库
     * 3. 同时保存订阅源与它的全部文章
     */
    suspend fun addFeed(inputUrl: String): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val url = normalizeUrl(inputUrl)
            require(url.startsWith("http://") || url.startsWith("https://")) {
                "请输入 http(s) 开头的 RSS 地址"
            }
            if (feedDao.findByUrl(url) != null) {
                throw IllegalStateException("该订阅源已存在")
            }

            val channel = fetchChannel(url)
            val feedId = feedDao.insert(
                FeedEntity(
                    title = channel.displayTitle(fallback = url),
                    url = url,
                    siteUrl = channel.link?.trim()?.takeIf { it.isNotBlank() },
                    description = channel.description
                        ?.htmlToPlainText()
                        ?.takeIf { it.isNotBlank() },
                    lastUpdated = System.currentTimeMillis(),
                )
            )
            articleDao.insertAll(channel.toArticles(feedId, url))
            feedId
        }
    }

    /** 刷新单个订阅源，返回新增文章数量 */
    suspend fun refreshFeed(feed: FeedEntity): Result<Int> = withContext(Dispatchers.IO) {
        if (LocalPublishing.isLocal(feed.url)) {
            return@withContext Result.success(0) // 本地创作源无需刷新
        }
        runCatching { refreshOne(feed) }
    }

    /** 刷新全部订阅源，单个源失败不会中断整体流程 */
    suspend fun refreshAll(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var newArticles = 0
            feedDao.getAll()
                .filterNot { LocalPublishing.isLocal(it.url) } // 本地创作源无需联网
                .forEach { feed ->
                    runCatching { newArticles += refreshOne(feed) }
                }
            newArticles
        }
    }

    /**
     * 首次启动时播种内置默认订阅源（阮一峰周报 / 少数派 / GitHub Trending）。
     *
     * 用 AppPrefs 里的标记保证只执行一次，不会重复插入也不会覆盖用户已有的订阅。
     * 先把订阅源落库（不依赖网络，列表立刻可见），再尝试拉取文章；
     * 拉取失败不影响已有数据，用户后续手动刷新即可补齐。
     */
    suspend fun ensureDefaultFeeds(): Unit = withContext(Dispatchers.IO) {
        if (appPrefs.defaultFeedsSeeded) return@withContext

        val inserted = runCatching {
            PresetFeeds.defaults.forEach { preset ->
                if (feedDao.findByUrl(preset.url) == null) {
                    feedDao.insert(
                        FeedEntity(
                            title = preset.title,
                            url = preset.url,
                            siteUrl = null,
                            description = preset.description,
                            lastUpdated = 0L, // 0 表示尚未成功刷新
                        )
                    )
                }
            }
        }

        if (inserted.isSuccess) {
            appPrefs.defaultFeedsSeeded = true
            runCatching { refreshAll() } // 首次打开就能看到内容；离线时静默失败
        }
    }

    suspend fun deleteFeed(feedId: Long): Unit = withContext(Dispatchers.IO) {
        val feed = feedDao.getById(feedId)
        if (feed != null && LocalPublishing.isLocal(feed.url)) {
            return@withContext // "我的创作"不允许删除，避免连文章一起丢失
        }
        feedDao.deleteById(feedId) // 外键 CASCADE 会同步删除文章
    }

    suspend fun setFavorite(articleId: Long, favorite: Boolean): Unit = withContext(Dispatchers.IO) {
        articleDao.updateFavorite(articleId, favorite)
    }

    suspend fun markRead(articleId: Long): Unit = withContext(Dispatchers.IO) {
        val article = articleDao.getById(articleId)
        articleDao.markRead(articleId)
        // 只有「未读 -> 已读」才算一次阅读打卡，重复打开同一篇不会刷连续天数
        if (article != null && !article.isRead) {
            readingStats.recordCheckIn()
        }
    }

    /** 一键全部已读；传 feedId 时只处理该订阅源 */
    suspend fun markAllRead(feedId: Long? = null): Unit = withContext(Dispatchers.IO) {
        if (feedId == null) articleDao.markAllRead() else articleDao.markAllReadByFeed(feedId)
    }

    /** 全文搜索标题 / 摘要 / 正文 */
    fun searchArticles(keyword: String): Flow<List<ArticleSearchResult>> =
        articleDao.search(keyword)

    fun observeArticleCount(): Flow<Int> = articleDao.observeArticleCount()

    /** 已读文章总数（不含本地创作），与打卡天数一起驱动成就徽章进度 */
    fun observeReadCount(): Flow<Int> = articleDao.observeReadCount(LocalPublishing.FEED_URL)

    /** 打卡状态（连续天数 / 历史最佳），随标记已读实时更新 */
    val readingCheckIn: StateFlow<ReadingCheckIn> get() = readingStats.checkIn

    fun observeFavoriteCount(): Flow<Int> = articleDao.observeFavoriteCount()

    fun observeUnreadCount(feedId: Long?): Flow<Int> =
        if (feedId == null) articleDao.observeUnreadCount() else articleDao.observeUnreadCountByFeed(feedId)

    /** 随机取一篇文章，用于「随机读一篇」 */
    suspend fun randomArticle(): ArticleEntity? = withContext(Dispatchers.IO) {
        articleDao.getRandomArticle()
    }

    // ---------------- 本地创作 ----------------

    /** 确保"我的创作"这个本地源存在，返回它的 id */
    suspend fun ensureLocalFeed(): Long = withContext(Dispatchers.IO) {
        feedDao.findByUrl(LocalPublishing.FEED_URL)?.id
            ?: feedDao.insert(
                FeedEntity(
                    title = LocalPublishing.FEED_TITLE,
                    url = LocalPublishing.FEED_URL,
                    siteUrl = null,
                    description = LocalPublishing.FEED_DESCRIPTION,
                    lastUpdated = System.currentTimeMillis(),
                )
            )
    }

    /** 我的创作下的全部文章，供导出 RSS 使用 */
    suspend fun localArticles(): List<ArticleEntity> = withContext(Dispatchers.IO) {
        val feedId = feedDao.findByUrl(LocalPublishing.FEED_URL)?.id ?: return@withContext emptyList()
        articleDao.getByFeed(feedId)
    }

    /**
     * 发布或更新一篇本地文章。
     * @param editingId 为 null 表示新建，否则覆盖该文章的标题与正文
     */
    suspend fun publishArticle(
        title: String,
        content: String,
        editingId: Long? = null,
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmedTitle = title.trim()
            val body = content.trim()
            require(trimmedTitle.isNotBlank()) { "标题不能为空" }
            require(body.isNotBlank()) { "正文不能为空" }

            val feedId = ensureLocalFeed()
            val summary = body.replace(Regex("\\s+"), " ").take(120)
            val now = System.currentTimeMillis()

            if (editingId != null) {
                articleDao.updateContent(editingId, trimmedTitle, summary, body, now)
                editingId
            } else {
                articleDao.insertOne(
                    ArticleEntity(
                        feedId = feedId,
                        guid = "local-${now}-${trimmedTitle.hashCode()}",
                        title = trimmedTitle,
                        link = LocalPublishing.ARTICLE_LINK_PREFIX + now,
                        summary = summary,
                        content = body,
                        pubDate = now,
                        isRead = true, // 自己写的文章不计入未读
                    )
                )
            }
        }
    }

    suspend fun deleteArticle(articleId: Long): Unit = withContext(Dispatchers.IO) {
        articleDao.deleteById(articleId)
    }

    /** 把本地文本文件导入为一篇作品：文件名作标题，正文作内容 */
    suspend fun importText(fileName: String, text: String): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val title = fileName.substringBeforeLast('.').trim().ifBlank { "未命名文本" }
            val body = text.trim()
            require(body.isNotBlank()) { "「$fileName」内容为空" }
            publishArticle(title, body).getOrThrow()
        }
    }

    /** 判断某篇文章是否属于本地创作源 */
    suspend fun isLocalArticle(feedId: Long): Boolean = withContext(Dispatchers.IO) {
        val feed = feedDao.getById(feedId) ?: return@withContext false
        LocalPublishing.isLocal(feed.url)
    }

    /**
     * 抓取文章原文并提取正文，成功后把全文写回数据库缓存。
     * 返回提取到的正文文字数（不含图片标记）。
     */
    suspend fun loadFullText(articleId: Long): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val article = articleDao.getById(articleId) ?: error("文章不存在")
            require(article.link.startsWith("http")) { "这篇文章没有可访问的原文地址" }

            val html = ArticleFetcher.fetch(article.link)
            // 传入文章地址，让相对路径与协议相对的图片都能补全为绝对地址
            val text = ArticleExtractor.extract(html, baseUrl = article.link)
            require(text.isNotBlank()) {
                "没能从页面提取到正文，该站点可能限制了抓取，可改用浏览器打开"
            }

            // 原文页通常比 RSS 描述有更多配图，一并更新
            val images = ImageExtractor.extract(html, article.link)
            val cover = images.firstOrNull() ?: article.coverUrl
            val imageUrls = if (images.isEmpty()) article.imageUrls else images.joinToString("\n")

            articleDao.updateContentAndImages(articleId, text, cover, imageUrls)
            // 只统计正文文字数，图片标记不计入
            text.replace(Regex("\\[\\[img:.+?]]"), "").replace(Regex("\\s"), "").length
        }
    }

    private suspend fun refreshOne(feed: FeedEntity): Int {
        val channel = fetchChannel(feed.url)
        val existingGuids = articleDao.getGuids(feed.id).toHashSet()
        val newArticles = channel.toArticles(feed.id, feed.url)
            .filter { it.guid !in existingGuids }

        if (newArticles.isNotEmpty()) {
            articleDao.insertAll(newArticles)
        }
        feedDao.update(feed.copy(lastUpdated = System.currentTimeMillis()))
        return newArticles.size
    }

    /**
     * 拉取并解析订阅源。
     *
     * 先用 RSS 2.0 模型解析；根节点不匹配（Atom 的 <feed>）或解析失败时，
     * 再尝试 Atom 模型。只有两种格式都不认时才算真正失败，
     * 这样既兼容了 Atom 源，又不会给普通 RSS 源带来额外请求。
     */
    private suspend fun fetchChannel(url: String): RssChannel {
        val rssChannel = runCatching { rssApi.getFeed(url).channel }.getOrNull()
        if (rssChannel != null) return rssChannel

        val atom = runCatching { rssApi.getAtomFeed(url) }.getOrNull()
            ?: throw IllegalStateException("解析失败：该地址不是受支持的 RSS 2.0 / Atom 文档")
        return atom.toChannel(url)
    }

    /** Atom 模型 -> 内部统一的 RssChannel，后续落库逻辑与 RSS 完全一致 */
    private fun AtomFeed.toChannel(feedUrl: String): RssChannel = RssChannel(
        title = title,
        link = links.pickHref(),
        description = subtitle,
        items = entries.mapNotNull { entry ->
            // Atom 用 <link href> 表示文章地址，个别源没有 link 时退回用 id
            val rawHref = entry.links.pickHref()
                ?: entry.id?.trim()?.takeIf { it.startsWith("http") }
                ?: return@mapNotNull null
            val href = upgradeToHttps(feedUrl, rawHref)
            RssItem(
                title = entry.title,
                link = href,
                guid = entry.id?.trim()?.takeIf { it.isNotBlank() } ?: href,
                description = entry.summary,
                // published 缺失时用 updated 兜底
                pubDate = entry.published ?: entry.updated,
            )
        }.toMutableList(),
    )

    /**
     * 部分 Atom 源（例如阮一峰博客）的文章链接是 http，
     * Android 9+ 默认禁止明文流量，会导致详情页抓取全文失败。
     * 只在与订阅源同域名时把协议升级为 https，不影响其它站点的原始链接。
     */
    private fun upgradeToHttps(feedUrl: String, link: String): String {
        if (!link.startsWith("http://")) return link
        val feedHost = runCatching { java.net.URI(feedUrl).host }.getOrNull() ?: return link
        val linkHost = runCatching { java.net.URI(link).host }.getOrNull() ?: return link
        return if (feedHost == linkHost) "https://" + link.removePrefix("http://") else link
    }

    /** 多个 Atom <link> 中优先取 rel="alternate"（正文地址），没有 rel 时取第一个有效地址 */
    private fun List<AtomLink>.pickHref(): String? =
        firstOrNull { it.rel == null || it.rel == "alternate" }
            ?.href?.trim()?.takeIf { it.isNotBlank() }
            ?: firstNotNullOfOrNull { link -> link.href?.trim()?.takeIf { it.isNotBlank() } }

    private fun RssChannel.displayTitle(fallback: String): String =
        title?.htmlToPlainText()?.takeIf { it.isNotBlank() } ?: fallback

    /** XML 模型 -> Room 实体，过滤缺标题/缺链接的脏数据 */
    private fun RssChannel.toArticles(feedId: Long, feedUrl: String): List<ArticleEntity> =
        items.mapNotNull { item ->
            val title = item.title
                ?.htmlToPlainText()
                ?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null

            val link = resolveLink(feedUrl, item.link?.trim().orEmpty())
            if (link.isBlank()) return@mapNotNull null

            val guid = item.guid?.trim()?.takeIf { it.isNotBlank() } ?: link
            val rawContent = item.description.orEmpty()
            val plainText = rawContent.htmlToPlainText()

            // 第一张图作为封面，全部图片存入 imageUrls 供详情页展示
            val images = ImageExtractor.extract(rawContent, link)

            ArticleEntity(
                feedId = feedId,
                guid = guid,
                title = title,
                link = link,
                summary = plainText.take(200).ifBlank { title },
                content = rawContent.ifBlank { plainText },
                pubDate = RssDateParser.parse(item.pubDate),
                coverUrl = images.firstOrNull(),
                imageUrls = images.joinToString("\n"),
            )
        }

    /** 兼容相对链接：以订阅源地址为 base 解析 */
    private fun resolveLink(feedUrl: String, link: String): String {
        if (link.isBlank() || link.startsWith("http://") || link.startsWith("https://")) {
            return link
        }
        return runCatching { java.net.URI(feedUrl).resolve(link).toString() }
            .getOrDefault(link)
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.contains("://")) trimmed else "https://$trimmed"
    }
}
