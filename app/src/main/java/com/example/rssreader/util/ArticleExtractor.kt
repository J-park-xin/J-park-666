package com.example.rssreader.util

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/**
 * 从原文 HTML 中提取正文，去掉广告、导航、评论、分享等噪声。
 *
 * 策略：先用常见正文容器选择器候选，按"文本量 - 链接文本量×2"打分，
 * 取分数最高的容器（链接多的通常是导航/列表页，不是正文）。
 */
object ArticleExtractor {

    private val contentSelectors = listOf(
        "article",
        "[itemprop=articleBody]",
        "#article-content",
        "#articleContent",
        "#article_content",
        "#content",
        ".article-content",
        ".article_content",
        ".article-body",
        ".post-content",
        ".entry-content",
        ".rich_media_content",
        ".markdown-body",
        "main",
    )

    private val noiseSelector = listOf(
        "script", "style", "iframe", "ins", "noscript", "form", "nav", "aside", "footer", "header",
        ".ad", ".ads", ".advert", ".advertisement", ".gg", ".recommend", ".related",
        ".comment", ".comments", ".share", ".sidebar", ".breadcrumb", ".toolbar",
        "[class*=advert]", "[id*=advert]", "[class*=recommend]",
    ).joinToString(",")

    /** 返回纯文本正文，段落之间用空行分隔；提取失败返回空串 */
    fun extract(html: String, minLength: Int = 200): String {
        val doc = Jsoup.parse(html)
        doc.select(noiseSelector).remove()

        val container = pickContainer(doc) ?: return ""
        val text = toPlainText(container)
        return if (text.length >= minLength) text else ""
    }

    private fun pickContainer(doc: Document): Element? {
        var best: Element? = null
        var bestScore = 0.0

        contentSelectors.forEach { selector ->
            doc.select(selector).forEach { element ->
                val textLength = element.text().length
                if (textLength < 200) return@forEach
                val linkTextLength = element.select("a").sumOf { it.text().length }
                val score = textLength - linkTextLength * 2.0
                if (score > bestScore) {
                    bestScore = score
                    best = element
                }
            }
        }
        return best
    }

    private fun toPlainText(root: Element): String {
        val builder = StringBuilder()
        root.select("h1, h2, h3, h4, p, li, blockquote, figcaption").forEach { node ->
            val line = node.text().trim()
            if (line.isNotEmpty()) {
                if (builder.isNotEmpty()) builder.append("\n\n")
                builder.append(line)
            }
        }
        // 没有段落标签时退回整体文本
        return if (builder.isEmpty()) root.text().trim() else builder.toString()
    }
}
