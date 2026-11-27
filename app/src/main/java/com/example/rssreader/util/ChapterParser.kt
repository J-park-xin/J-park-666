package com.example.rssreader.util

/** 解析出的章节 */
data class Chapter(val title: String, val body: String)

/**
 * 小说章节拆分：识别「第一章」「第 12 回」「第三节」这类标题行。
 * 识别不到足够章节时整本当一章处理。
 */
object ChapterParser {

    private val heading = Regex(
        """^\s*(第\s*[0-9零一二三四五六七八九十百千万两]{1,10}\s*[章节回卷集篇部][^\n]{0,30})$""",
        RegexOption.MULTILINE,
    )

    fun split(text: String): List<Chapter> {
        val normalized = text.replace("\r\n", "\n").trim()
        if (normalized.isEmpty()) return emptyList()

        val matches = heading.findAll(normalized).toList()
        if (matches.size < 2) return listOf(Chapter("全文", normalized))

        val chapters = mutableListOf<Chapter>()
        val preface = normalized.substring(0, matches.first().range.first).trim()
        if (preface.isNotEmpty()) chapters += Chapter("前言", preface)

        matches.forEachIndexed { index, match ->
            val start = match.range.last + 1
            val end = if (index + 1 < matches.size) matches[index + 1].range.first else normalized.length
            val body = normalized.substring(start, end).trim()
            if (body.isNotEmpty()) {
                chapters += Chapter(match.value.trim().take(40), body)
            }
        }
        return chapters.ifEmpty { listOf(Chapter("全文", normalized)) }
    }
}
