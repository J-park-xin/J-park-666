package com.example.rssreader.data.remote

import org.simpleframework.xml.Element
import org.simpleframework.xml.ElementList
import org.simpleframework.xml.Root

/**
 * RSS 2.0 的 XML 映射模型。
 *
 * 说明：
 * 1. 使用 @field: 前缀，确保 SimpleXml 能读到 Kotlin 属性背后的 Java 字段；
 * 2. 每个字段都是 var 并提供默认值，Kotlin 会生成无参构造器，满足 SimpleXml 的实例化要求；
 * 3. strict = false 让 <rss version>、<atom:link>、<content:encoded> 等扩展节点被忽略。
 */
@Root(name = "rss", strict = false)
class RssFeed(
    @field:Element(name = "channel", required = false)
    var channel: RssChannel? = null,
)

@Root(name = "channel", strict = false)
class RssChannel(
    @field:Element(name = "title", required = false)
    var title: String? = null,

    @field:Element(name = "link", required = false)
    var link: String? = null,

    @field:Element(name = "description", required = false)
    var description: String? = null,

    // 内联列表：channel 下所有 <item> 节点
    // 注意：默认值必须是可变集合。SimpleXml 解析时会直接往这个已存在的列表里 add()，
    // 若用 emptyList()（Kotlin 只读单例）会抛 "Operation is not supported for read-only collection"。
    @field:ElementList(inline = true, entry = "item", required = false)
    var items: MutableList<RssItem> = mutableListOf(),
)

@Root(name = "item", strict = false)
class RssItem(
    @field:Element(name = "title", required = false)
    var title: String? = null,

    @field:Element(name = "link", required = false)
    var link: String? = null,

    @field:Element(name = "guid", required = false)
    var guid: String? = null,

    @field:Element(name = "description", required = false)
    var description: String? = null,

    @field:Element(name = "pubDate", required = false)
    var pubDate: String? = null,
)
