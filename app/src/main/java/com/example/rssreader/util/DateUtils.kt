package com.example.rssreader.util

import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * RSS 的 pubDate 格式并不统一，这里按常见格式依次尝试。
 * 全部失败时回退到当前时间，保证文章仍能显示与排序。
 */
object RssDateParser {

    private val rfc1123: DateTimeFormatter = DateTimeFormatter.RFC_1123_DATE_TIME
    private val withNumericOffset: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US)
    private val withZoneName: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US)
    private val isoOffset: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)
    private val isoNoOffset: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss", Locale.US)

    fun parse(raw: String?): Long {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return System.currentTimeMillis()

        // ISO-8601 且以 Z 结尾，直接按 UTC 解析
        if (text.contains('T') && text.endsWith("Z")) {
            runCatching { return Instant.parse(text).toEpochMilli() }
        }

        val attempts: List<() -> Long> = listOf(
            { OffsetDateTime.parse(text, rfc1123).toInstant().toEpochMilli() },
            { OffsetDateTime.parse(text, withNumericOffset).toInstant().toEpochMilli() },
            { ZonedDateTime.parse(text, withZoneName).toInstant().toEpochMilli() },
            { OffsetDateTime.parse(text, isoOffset).toInstant().toEpochMilli() },
            {
                LocalDateTime.parse(text, isoNoOffset)
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            },
            {
                LocalDateTime.parse("${text}T00:00:00", isoNoOffset)
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            },
        )

        for (attempt in attempts) {
            runCatching { return attempt() }
        }
        return System.currentTimeMillis()
    }
}

/** 统一列表/详情的时间展示格式 */
fun formatPublishDate(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
