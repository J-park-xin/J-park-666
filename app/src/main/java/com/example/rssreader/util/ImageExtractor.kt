package com.example.rssreader.util

import org.jsoup.Jsoup
import java.net.URI

/**
 * 从 HTML 中提取图片地址。
 *
 * 处理要点：
 * 1. 兼容懒加载：很多站点把真实地址放在 data-src / data-original / data-lazy-src；
 * 2. 相对路径与协议相对路径（//host/x.jpg）按文章链接（base）补全为绝对地址；
 * 3. 过滤 data: 内联图、svg 图标、宽高极小的像素图与广告素材，去重后限制数量。
 */
object ImageExtractor {

    private val sourceAttributes = listOf(
        "src",
        "data-src",
        "data-original",
        "data-lazy-src",
        "data-actualsrc",
    )

    /** 与 ArticleExtractor 保持一致的广告 / 图标特征 */
    private val noisePattern = Regex(
        "(ad2008|/ad/|advert|qrcode|qr_code|/logo|logo\\.|/icon|icon\\.|avatar|spacer|blank\\.gif|placeholder)",
    )

    fun extract(html: String, baseUrl: String, limit: Int = 10): List<String> {
        if (html.isBlank()) return emptyList()

        val document = Jsoup.parse(html, baseUrl)
        val result = LinkedHashSet<String>()

        document.select("img").forEach { image ->
            val raw = sourceAttributes
                .firstNotNullOfOrNull { attr ->
                    image.attr(attr).trim()
                        // 懒加载占位图常见 data: 内联值，跳过它去找真实地址
                        .takeIf { it.isNotEmpty() && !it.startsWith("data:") && !it.startsWith("blob:") }
                }
                ?: image.attr("srcset").trim().substringBefore(' ').substringBefore(',')
                    .takeIf { it.isNotEmpty() }
                ?: return@forEach

            val absolute = resolve(baseUrl, raw) ?: return@forEach
            if (!absolute.startsWith("http")) return@forEach
            // svg 多为站点图标，正文配图基本不会用
            if (absolute.substringBefore('?').endsWith(".svg", ignoreCase = true)) return@forEach
            if (isTiny(image)) return@forEach
            if (noisePattern.containsMatchIn(absolute.lowercase())) return@forEach

            result += absolute
        }

        return result.take(limit)
    }

    private fun resolve(baseUrl: String, raw: String): String? = when {
        raw.startsWith("http://") || raw.startsWith("https://") -> raw
        raw.startsWith("//") -> "https:$raw"
        else -> runCatching { URI(baseUrl).resolve(raw).toString() }.getOrNull()
    }

    private fun isTiny(image: org.jsoup.nodes.Element): Boolean {
        val width = image.attr("width").filter { it.isDigit() }.toIntOrNull() ?: 0
        val height = image.attr("height").filter { it.isDigit() }.toIntOrNull() ?: 0
        return (width in 1..59) || (height in 1..59)
    }
}
