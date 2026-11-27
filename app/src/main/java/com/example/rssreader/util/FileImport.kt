package com.example.rssreader.util

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import java.nio.charset.Charset

/** 读取 SAF 文件名，取不到时退回路径末段 */
fun ContentResolver.queryDisplayName(uri: Uri): String {
    query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            cursor.getString(0)?.let { return it }
        }
    }
    return uri.lastPathSegment ?: "未命名文件"
}

/** 读取文本文件；UTF-8 解出替换符时按 GBK 重试，兼容中文 txt */
fun ContentResolver.readTextFile(uri: Uri): String {
    val bytes = openInputStream(uri)?.use { it.readBytes() } ?: error("无法打开文件")
    val utf8 = String(bytes, Charsets.UTF_8)
    return if ('\uFFFD' in utf8) String(bytes, Charset.forName("GBK")) else utf8
}
