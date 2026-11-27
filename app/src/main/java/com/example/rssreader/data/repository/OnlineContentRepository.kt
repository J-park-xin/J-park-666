package com.example.rssreader.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.jsoup.Jsoup
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.concurrent.TimeUnit
import kotlin.math.ceil
import kotlin.math.max

/** 在线小说条目，全文下载后转为本地书籍，可离线阅读。 */
data class OnlineNovel(
    val id: String,
    val title: String,
    val author: String,
    val description: String,
    val url: String,
)

enum class ComicSource(val label: String) {
    XKCD_CN("XKCD 中文"),
    XKCD("XKCD 原版"),
}

data class OnlineComic(
    val source: ComicSource,
    val id: Int,
    val title: String,
    val detailUrl: String,
    val imageUrl: String = "",
)

data class ComicCatalog(
    val items: List<OnlineComic>,
    val page: Int,
    val totalPages: Int,
)

/** 在线内容源：四大名著全文、XKCD 中文目录与官方原版接口。 */
class OnlineContentRepository {

    val novels = listOf(
        OnlineNovel(
            id = "sanguo",
            title = "三国演义",
            author = "罗贯中",
            description = "东汉末年群雄逐鹿，魏蜀吴三国兴亡的历史演义。",
            url = "$NOVEL_BASE/三国演义.txt",
        ),
        OnlineNovel(
            id = "shuihu",
            title = "水浒全传",
            author = "施耐庵",
            description = "一百零八位好汉聚义梁山，完整收录梁山故事。",
            url = "$NOVEL_BASE/水浒全传.txt",
        ),
        OnlineNovel(
            id = "hongloumeng",
            title = "红楼梦",
            author = "曹雪芹",
            description = "以贾府兴衰为线索，描绘宝玉、黛玉等人的命运。",
            url = "$NOVEL_BASE/红楼梦.txt",
        ),
        OnlineNovel(
            id = "xiyouji",
            title = "西游记",
            author = "吴承恩",
            description = "唐僧师徒历经九九八十一难，前往西天取经。",
            url = "$NOVEL_BASE/西游记.txt",
        ),
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun downloadNovel(novel: OnlineNovel): String = withContext(Dispatchers.IO) {
        decodeText(get(novel.url)).trim().also {
            require(it.length > 1000) { "下载到的正文不完整，请稍后重试" }
        }
    }

    suspend fun loadComics(source: ComicSource, page: Int): ComicCatalog = when (source) {
        ComicSource.XKCD_CN -> loadChineseComics(page)
        ComicSource.XKCD -> loadOriginalComics(page)
    }

    suspend fun loadComicImage(comic: OnlineComic): String = withContext(Dispatchers.IO) {
        if (comic.imageUrl.isNotBlank()) return@withContext comic.imageUrl
        val document = Jsoup.parse(get(comic.detailUrl).toString(Charsets.UTF_8), comic.detailUrl)
        val image = document.select("img[src*=/resources/compiled_cn/]").firstOrNull()
            ?.absUrl("src")
            .orEmpty()
        require(image.startsWith("http")) { "没有找到漫画图片，请换一篇试试" }
        image
    }

    private suspend fun loadChineseComics(page: Int): ComicCatalog = withContext(Dispatchers.IO) {
        val currentPage = page.coerceAtLeast(1)
        val url = "https://xkcd.in/?lg=cn&page=$currentPage"
        val document = Jsoup.parse(get(url).toString(Charsets.UTF_8), url)
        val seen = mutableSetOf<Int>()
        val comics = document.select("a[href*=comic?lg=cn][href*=id=]").mapNotNull { link ->
            val match = Regex("""^\[(\d+)]\s*(.+)$""").matchEntire(link.text().trim())
                ?: return@mapNotNull null
            val id = match.groupValues[1].toInt()
            if (!seen.add(id)) return@mapNotNull null
            OnlineComic(
                source = ComicSource.XKCD_CN,
                id = id,
                title = match.groupValues[2].trim(),
                detailUrl = link.absUrl("href"),
            )
        }
        require(comics.isNotEmpty()) { "没有解析到漫画目录，请稍后重试" }
        val totalPages = document.select("a[href*=page=]").mapNotNull { link ->
            Regex("""[?&]page=(\d+)""").find(link.attr("href"))?.groupValues?.get(1)?.toIntOrNull()
        }.maxOrNull() ?: 1
        ComicCatalog(comics, currentPage, totalPages)
    }

    private suspend fun loadOriginalComics(page: Int): ComicCatalog = withContext(Dispatchers.IO) {
        val latest = JSONObject(get("https://xkcd.com/info.0.json").toString(Charsets.UTF_8)).getInt("num")
        val totalPages = ceil(latest.toDouble() / ORIGINAL_PAGE_SIZE).toInt()
        val currentPage = page.coerceIn(1, totalPages)
        val end = latest - (currentPage - 1) * ORIGINAL_PAGE_SIZE
        val start = max(1, end - ORIGINAL_PAGE_SIZE + 1)
        val comics = coroutineScope {
            (end downTo start).filter { it != 404 }.map { id ->
                async {
                    runCatching {
                        val url = "https://xkcd.com/$id/info.0.json"
                        val json = JSONObject(get(url).toString(Charsets.UTF_8))
                        OnlineComic(
                            source = ComicSource.XKCD,
                            id = id,
                            title = json.getString("safe_title"),
                            detailUrl = "https://xkcd.com/$id/",
                            imageUrl = json.getString("img"),
                        )
                    }.getOrNull()
                }
            }.awaitAll().filterNotNull()
        }
        require(comics.isNotEmpty()) { "漫画目录加载失败，请检查网络后重试" }
        ComicCatalog(comics, currentPage, totalPages)
    }

    private fun get(url: String): ByteArray {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android) RssReader/1.0")
            .header("Accept", "*/*")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "服务器返回 ${response.code}，请稍后重试" }
            return response.body?.bytes() ?: error("服务器没有返回内容")
        }
    }

    private fun decodeText(bytes: ByteArray): String = try {
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        decoder.decode(ByteBuffer.wrap(bytes)).toString().removePrefix("\uFEFF")
    } catch (_: CharacterCodingException) {
        String(bytes, Charset.forName("GB18030")).removePrefix("\uFEFF")
    }

    private companion object {
        const val NOVEL_BASE = "https://raw.githubusercontent.com/weiyinfu/SiDaMingZhu/master/src"
        const val ORIGINAL_PAGE_SIZE = 12
    }
}
