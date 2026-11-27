package com.example.rssreader.util

import androidx.core.text.HtmlCompat

/**
 * 把 RSS description 中的 HTML 转成列表页可读的纯文本。
 */
fun String.htmlToPlainText(): String =
    HtmlCompat.fromHtml(this, HtmlCompat.FROM_HTML_MODE_LEGACY)
        .toString()
        .replace(Regex("[\\t\\r\\n ]+"), " ")
        .trim()

/**
 * 详情页保留换行，仅压缩多余空白，便于阅读。
 */
fun String.htmlToReadableText(): String =
    HtmlCompat.fromHtml(this, HtmlCompat.FROM_HTML_MODE_LEGACY)
        .toString()
        .replace(Regex("[\\t ]+"), " ")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
