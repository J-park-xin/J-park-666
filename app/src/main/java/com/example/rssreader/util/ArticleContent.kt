package com.example.rssreader.util

/**
 * 详情页正文的基本单元：一段文字或一张图。
 * 图片保留在原文中的位置，渲染时与文字交替出现，而不是全部堆到文末。
 */
sealed interface ArticleBlock {

    data class Text(val text: String) : ArticleBlock

    data class Image(val url: String) : ArticleBlock
}

/**
 * 正文解析。
 *
 * 数据库里的 content 可能是三种形态：
 * 1. 全文抓取结果：纯文本 + `[[img:url]]` 图片标记（由 ArticleExtractor 生成）；
 * 2. RSS 自带的 description：原始 HTML 片段；
 * 3. 本地创作：纯文本，段落之间以空行分隔。
 *
 * 这里统一转换成 ArticleBlock 列表，UI 层只需顺序渲染，不必关心来源。
 */
object ArticleContent {

    private const val IMAGE_MARKER_PREFIX = "[[img:"
    private const val IMAGE_MARKER_SUFFIX = "]]"

    private val imageMarker = Regex("\\[\\[img:(.+?)]]")

    /** 生成图片标记，供 ArticleExtractor 序列化正文时使用 */
    fun imageMarker(url: String): String = "$IMAGE_MARKER_PREFIX$url$IMAGE_MARKER_SUFFIX"

    /** 把正文解析成图文块；content 为空时回退到 summary */
    fun parse(content: String, summary: String, baseUrl: String = ""): List<ArticleBlock> {
        val raw = content.trim().ifBlank { summary.trim() }
        if (raw.isEmpty()) return emptyList()

        return when {
            raw.contains(IMAGE_MARKER_PREFIX) -> parseMarkedText(raw)
            // 含标签说明是 RSS 原生 HTML，交给同一套遍历逻辑，保留图片位置
            raw.contains('<') -> ArticleExtractor.blocksFromHtml(raw, baseUrl).ifEmpty {
                toTextBlocks(raw.htmlToReadableText())
            }
            else -> toTextBlocks(raw)
        }
    }

    /** 只取文字部分，用于朗读，避免把图片地址念出来 */
    fun plainText(blocks: List<ArticleBlock>): String =
        blocks.filterIsInstance<ArticleBlock.Text>()
            .joinToString("\n\n") { it.text }
            .trim()

    private fun parseMarkedText(raw: String): List<ArticleBlock> {
        val blocks = mutableListOf<ArticleBlock>()
        var cursor = 0
        imageMarker.findAll(raw).forEach { match ->
            toTextBlocks(raw.substring(cursor, match.range.first)).forEach(blocks::add)
            blocks += ArticleBlock.Image(match.groupValues[1].trim())
            cursor = match.range.last + 1
        }
        if (cursor < raw.length) {
            toTextBlocks(raw.substring(cursor)).forEach(blocks::add)
        }
        return blocks
    }

    /** 纯文本按空行切段，保留用户/站点原有的分段 */
    private fun toTextBlocks(text: String): List<ArticleBlock> =
        text.split(Regex("\\n{2,}"))
            .map { it.replace('\u00A0', ' ').trim() }
            .filter { it.isNotEmpty() }
            .map { ArticleBlock.Text(it) }
}