package com.example.rssreader.util

import android.content.ContentResolver
import android.net.Uri
import com.example.rssreader.data.local.ArticleEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 把"我的创作"导出为标准 RSS 2.0 文档，实现"自出版"：
 * 导出的 .xml 可以直接分享给别人，用任意阅读器导入或订阅。
 */
object RssExporter {

    private val rfc822 = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH)

    fun buildXml(
        channelTitle: String,
        articles: List<ArticleEntity>,
        buildTime: Long = System.currentTimeMillis(),
    ): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        append("<rss version=\"2.0\">\n")
        append("  <channel>\n")
        append("    <title>").append(escape(channelTitle)).append("</title>\n")
        append("    <link>https://example.com/my-writings</link>\n")
        append("    <description>").append(escape("由 RSS 阅读器导出的个人创作")).append("</description>\n")
        append("    <language>zh-cn</language>\n")
        append("    <lastBuildDate>").append(rfc822.format(Date(buildTime))).append("</lastBuildDate>\n")

        articles.forEach { article ->
            append("    <item>\n")
            append("      <title>").append(escape(article.title)).append("</title>\n")
            append("      <link>").append(escape(article.link)).append("</link>\n")
            append("      <guid isPermaLink=\"false\">").append(escape(article.guid)).append("</guid>\n")
            append("      <pubDate>").append(rfc822.format(Date(article.pubDate))).append("</pubDate>\n")
            append("      <description>").append(escape(article.content)).append("</description>\n")
            append("    </item>\n")
        }

        append("  </channel>\n")
        append("</rss>\n")
    }

    /** 通过 SAF 返回的 Uri 写入文件 */
    fun write(resolver: ContentResolver, uri: Uri, xml: String) {
        val stream = resolver.openOutputStream(uri)
            ?: throw IllegalStateException("无法写入所选文件")
        stream.use { it.write(xml.toByteArray(Charsets.UTF_8)) }
    }

    /** 先转义 &，再转义其余字符，顺序不能颠倒 */
    private fun escape(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
