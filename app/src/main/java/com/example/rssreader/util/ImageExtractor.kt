package com.example.rssreader.util

import org.jsoup.Jsoup
import java.net.URI

/**
 * 从 HTML 中提取图片地址。
 *
 * 处理要点：
 * 1. 兼容懒加载：很多站点把真实地址放在 data-src / data-original / data-lazy-src；
 * 2. 相对路径按文章链接（base）补全为绝对地址；
 * 3. 过滤 data: 内联图与 svg 图标，去重后限制数量，避免列表流量过大。
 */
object ImageExtractor {

    private val sourceAttributes = listOf(
        "src",
        "data-src",
        "data-original",
        "data-lazy-src",
        "data-actualsrc",
    )

    fun extract(html: String, baseUrl: String, limit: Int = 10): List<String> {
        if (html.isBlank()) return emptyList()

        val document = Jsoup.parse(html, baseUrl)
        val result = LinkedHashSet<String>()

        document.select("img").forEach { image ->
            val raw = sourceAttributes
                .firstNotNullOfOrNull { attr -> image.attr(attr).trim().takeIf { it.isNotEmpty() } }
                ?: return@forEach

            if (raw.startsWith("data:")) return@forEach

            val absolute = resolve(baseUrl, raw) ?: return@forEach
            if (!absolute.startsWith("http")) return@forEach
            // svg 多为站点图标，正文配图基本不会用
            if (absolute.substringBefore('?').endsWith(".svg", ignoreCase = true)) return@forEach

            result += absolute
        }

        return result.take(limit)
    }

    private fun resolve(baseUrl: String, raw: String): String? =
        if (raw.startsWith("http://") || raw.startsWith("https://")) {
            raw
        } else {
            runCatching { URI(baseUrl).resolve(raw).toString() }.getOrNull()
        }
}
