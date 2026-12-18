package com.example.rssreader.util

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/**
 * 从原文 HTML 中提取正文，去掉广告、导航、评论、分享等噪声。
 *
 * 提取分三级，逐级放宽，避免像中新网这种"没有标准正文容器"的站点直接失败：
 * 1. 已知正文容器选择器（大多数博客 / 媒体站能直接命中）；
 * 2. 通用回退：按「段落文本量 - 链接文本量」给所有容器打分，取分数最高者，
 *    链接多的通常是导航、推荐位而不是正文；
 * 3. 仍无 <p> 的极少数站点（正文用 div/br 排版）：从最高分容器向内收缩到
 *    「文字几乎不减少」的最内层节点。
 *
 * 正文中的 <img> 按原位置输出为图片标记，交由 ArticleContent 还原成图文混排。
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

    /** class / id 中带这些词的子块基本是推荐位、下载引导、评论区 */
    private val noiseNamePattern = Regex(
        "(?:^|[-_ ])(?:ad|ads|advert|advertisement|recommend|related|share|comment|comments|" +
            "sidebar|toolbar|breadcrumb|qrcode|appdownload|download|nav|navbar|footer|header|hot|rank)" +
            "(?:$|[-_ ])",
    )

    /** 图片地址里出现这些片段的，多是图标、二维码、广告素材 */
    private val noiseImagePattern = Regex(
        "(ad2008|/ad/|advert|qrcode|qr_code|/logo|logo\\.|/icon|icon\\.|avatar|spacer|blank\\.gif|placeholder)",
    )

    /** 单篇正文最多保留的配图数量，避免长图站一次插入上百张 */
    private const val MAX_IMAGES = 30

    /**
     * 提取正文并序列化为「纯文本 + 图片标记」。
     * @param baseUrl 文章地址，用于把相对 / 协议相对的图片地址补全为绝对地址
     * @param minLength 文字少于该长度视为提取失败，返回空串
     */
    fun extract(html: String, baseUrl: String = "", minLength: Int = 80): String {
        val blocks = blocksFromHtml(html, baseUrl)
        if (blocks.isEmpty()) return ""

        val text = blocks.joinToString("\n\n") { block ->
            when (block) {
                is ArticleBlock.Text -> block.text
                is ArticleBlock.Image -> ArticleContent.imageMarker(block.url)
            }
        }
        val textOnly = blocks.filterIsInstance<ArticleBlock.Text>().sumOf { it.text.length }
        return if (textOnly >= minLength) text else ""
    }

    /** 解析 HTML 并返回图文块；正文容器都没找到时退回 body */
    fun blocksFromHtml(html: String, baseUrl: String = ""): List<ArticleBlock> {
        if (html.isBlank()) return emptyList()

        val doc = Jsoup.parse(html, baseUrl)
        doc.select(noiseSelector).remove()
        // 文本极短的噪声容器直接移除；长文容器保留，避免误删正文里的分节标题
        doc.select("div, section, aside").forEach { element ->
            if (element.text().length < 200 && element.isNoiseContainer()) element.remove()
        }

        val container = pickContainer(doc) ?: doc.body() ?: return emptyList()
        return readBlocks(container, baseUrl)
    }

    /** 按文档顺序遍历正文容器：文字成段，图片按出现位置插入 */
    private fun readBlocks(container: Element, baseUrl: String): List<ArticleBlock> {
        val blocks = mutableListOf<ArticleBlock>()
        val emittedImages = HashSet<String>()
        var lastText: String? = null

        container.select("h1, h2, h3, h4, p, li, blockquote, pre, figcaption, img").forEach { node ->
            if (node.tagName() == "img") {
                if (emittedImages.size >= MAX_IMAGES) return@forEach
                val url = resolveImageUrl(node, baseUrl) ?: return@forEach
                if (emittedImages.add(url)) blocks += ArticleBlock.Image(url)
                return@forEach
            }

            val text = normalizeText(node.text())
            if (text.isEmpty() || text == lastText) return@forEach
            // 图片 / 表格单元格里的短标签（如"图1"）不作为正文段落
            if (text.length < 2) return@forEach
            blocks += ArticleBlock.Text(text)
            lastText = text
        }
        return blocks
    }

    /**
     * 选取正文容器：先试已知选择器，再走通用打分回退。
     */
    private fun pickContainer(doc: Document): Element? {
        val known = doc.select(contentSelectors.joinToString(","))
            .filter { it.text().length >= 200 }
            .maxByOrNull { paragraphTextLength(it) - it.select("a").sumOf { a -> a.text().length } * 2.0 }
        if (known != null) return known

        val candidates = doc.select("div, section, article, td, main")
            .filter { paragraphTextLength(it) >= 120 || it.text().length >= 400 }
        if (candidates.isEmpty()) return null

        var chosen = candidates.maxByOrNull { scoreCandidate(it) } ?: return null

        // 正文没有 <p> 的站点：向内收缩到文字量基本不减少的最内层节点
        if (paragraphTextLength(chosen) < 120) {
            while (true) {
                val parentTextLength = chosen.text().length
                val child = chosen.children().maxByOrNull { it.text().length } ?: break
                if (child.text().length < parentTextLength * 0.9) break
                chosen = child
            }
        }
        return chosen
    }

    private fun scoreCandidate(element: Element): Double {
        val paragraphLength = paragraphTextLength(element)
        val linkLength = element.select("a").sumOf { it.text().length }
        // 没有段落标签时按整体文字量打折，避免整页 body 误胜出
        val base = if (paragraphLength >= 120) paragraphLength.toDouble() else element.text().length * 0.6
        return base - linkLength * 2.0
    }

    private fun paragraphTextLength(element: Element): Int =
        element.select("p").sumOf { it.text().length }

    private fun Element.isNoiseContainer(): Boolean {
        val name = "${className()} ${id()}".lowercase()
        return name.isNotBlank() && noiseNamePattern.containsMatchIn(name)
    }

    /**
     * 解析图片真实地址：
     * 1. 懒加载站点把地址放在 data-src / data-original 等属性里；
     * 2. srcset 取第一个候选；
     * 3. 协议相对地址（//host/x.jpg）与相对路径都按文章地址补全。
     */
    private fun resolveImageUrl(image: Element, baseUrl: String): String? {
        val raw = listOf("src", "data-src", "data-original", "data-lazy-src", "data-actualsrc", "data-url")
            .firstNotNullOfOrNull { attr ->
                image.attr(attr).trim()
                    // 懒加载站点常把占位图放在 src，真实地址才在 data-src，这里跳过内联占位
                    .takeIf { it.isNotBlank() && !it.startsWith("data:") && !it.startsWith("blob:") }
            }
            ?: image.attr("srcset").trim().substringBefore(' ').substringBefore(',')
                .takeIf { it.isNotBlank() }
            ?: return null

        if (raw.startsWith("data:") || raw.startsWith("blob:") || raw.startsWith("about:")) return null

        val absolute = when {
            raw.startsWith("http://") || raw.startsWith("https://") -> raw
            raw.startsWith("//") -> "https:$raw"
            baseUrl.isNotBlank() ->
                runCatching { java.net.URI(baseUrl).resolve(raw).toString() }.getOrNull()
            else -> null
        } ?: return null

        if (!absolute.startsWith("http")) return null
        if (absolute.substringBefore('?').endsWith(".svg", ignoreCase = true)) return null
        if (isTinyImage(image)) return null
        if (noiseImagePattern.containsMatchIn(absolute.lowercase())) return null
        return absolute
    }

    /** 宽高属性明确小于 60px 的通常是分隔线、统计像素或小图标 */
    private fun isTinyImage(image: Element): Boolean {
        val width = image.attr("width").filter { it.isDigit() }.toIntOrNull() ?: 0
        val height = image.attr("height").filter { it.isDigit() }.toIntOrNull() ?: 0
        return (width in 1..59) || (height in 1..59)
    }

    /** 去掉全角空格、连续空白，保留段落内部正常间隔 */
    private fun normalizeText(text: String): String =
        text.replace('\u00A0', ' ')
            .replace(Regex("[\\t\\r\\n ]+"), " ")
            .trim()
}