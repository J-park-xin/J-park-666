package com.example.rssreader.companion.opml

import android.util.Xml
import com.example.rssreader.companion.data.SubscriptionEntity
import org.simpleframework.xml.core.Persister
import org.xmlpull.v1.XmlSerializer
import java.io.StringWriter

/**
 * OPML 解析与生成。
 * 解析使用 SimpleXml；生成使用 Android 自带的 XmlSerializer，自动处理 XML 转义。
 */
object OpmlCodec {

    fun parse(content: String): List<SubscriptionEntity> {
        val document = Persister().read(OpmlDocument::class.java, content)
        val body = document.body ?: throw IllegalArgumentException("OPML 缺少 <body> 节点")

        val result = mutableListOf<SubscriptionEntity>()

        fun walk(outlines: List<OpmlOutline>, parentCategory: String?) {
            outlines.forEach { outline ->
                val xmlUrl = outline.xmlUrl?.trim().orEmpty()
                if (xmlUrl.isNotBlank()) {
                    val title = outline.title?.trim()?.takeIf { it.isNotBlank() }
                        ?: outline.text?.trim()?.takeIf { it.isNotBlank() }
                        ?: xmlUrl
                    result += SubscriptionEntity(
                        title = title,
                        xmlUrl = xmlUrl,
                        htmlUrl = outline.htmlUrl?.trim()?.takeIf { it.isNotBlank() },
                        category = parentCategory
                            ?: outline.category?.trim()?.takeIf { it.isNotBlank() },
                    )
                } else {
                    // 没有 xmlUrl 的节点视为分类目录，继续递归
                    val category = parentCategory
                        ?: outline.text?.trim()?.takeIf { it.isNotBlank() }
                        ?: outline.title?.trim()?.takeIf { it.isNotBlank() }
                    walk(outline.children, category)
                }
            }
        }

        walk(body.outlines, parentCategory = null)

        if (result.isEmpty()) {
            throw IllegalArgumentException("OPML 中没有找到任何订阅源")
        }
        return result.distinctBy { it.xmlUrl }
    }

    fun write(subscriptions: List<SubscriptionEntity>): String {
        val writer = StringWriter()
        val serializer = Xml.newSerializer()
        serializer.setOutput(writer)

        serializer.startDocument("UTF-8", true)
        serializer.startTag(null, "opml")
        serializer.attribute(null, "version", "2.0")

        serializer.startTag(null, "head")
        serializer.startTag(null, "title")
        serializer.text("RSS 阅读器订阅")
        serializer.endTag(null, "title")
        serializer.endTag(null, "head")

        serializer.startTag(null, "body")

        // 按分类生成一层分组 outline
        subscriptions.groupBy { it.category?.trim().orEmpty() }
            .forEach { (category, items) ->
                if (category.isBlank()) {
                    items.forEach { writeOutline(serializer, it) }
                } else {
                    serializer.startTag(null, "outline")
                    serializer.attribute(null, "text", category)
                    serializer.attribute(null, "title", category)
                    items.forEach { writeOutline(serializer, it) }
                    serializer.endTag(null, "outline")
                }
            }

        serializer.endTag(null, "body")
        serializer.endTag(null, "opml")
        serializer.endDocument()
        serializer.flush()

        return writer.toString()
    }

    private fun writeOutline(serializer: XmlSerializer, item: SubscriptionEntity) {
        serializer.startTag(null, "outline")
        serializer.attribute(null, "text", item.title)
        serializer.attribute(null, "title", item.title)
        serializer.attribute(null, "type", "rss")
        serializer.attribute(null, "xmlUrl", item.xmlUrl)
        item.htmlUrl?.let { serializer.attribute(null, "htmlUrl", it) }
        serializer.endTag(null, "outline")
    }
}
