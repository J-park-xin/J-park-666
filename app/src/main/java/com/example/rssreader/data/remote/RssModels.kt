package com.example.rssreader.data.remote

import org.simpleframework.xml.Attribute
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

/**
 * Atom 1.0 的 XML 映射模型。
 *
 * 背景：部分中文源（例如阮一峰的周报）只提供 Atom（<feed><entry>），
 * 根节点与 RSS 2.0 的 <rss> 不同，SimpleXml 无法复用同一个 @Root，
 * 因此单独建一套模型，由 Repository 统一转换成 RssChannel 后再落库。
 *
 * 只映射列表展示需要的字段：标题、链接、时间、摘要。
 * 正文 content 不映射——摘要通常很短，详情页会自动抓取原文全文。
 */
@Root(name = "feed", strict = false)
class AtomFeed(
    @field:Element(name = "title", required = false)
    var title: String? = null,

    @field:Element(name = "subtitle", required = false)
    var subtitle: String? = null,

    // 根节点下有多个 <link>（alternate / self），取 alternate 作为站点地址
    @field:ElementList(inline = true, entry = "link", required = false)
    var links: MutableList<AtomLink> = mutableListOf(),

    @field:ElementList(inline = true, entry = "entry", required = false)
    var entries: MutableList<AtomEntry> = mutableListOf(),
)

@Root(name = "entry", strict = false)
class AtomEntry(
    @field:Element(name = "title", required = false)
    var title: String? = null,

    @field:Element(name = "id", required = false)
    var id: String? = null,

    @field:Element(name = "published", required = false)
    var published: String? = null,

    @field:Element(name = "updated", required = false)
    var updated: String? = null,

    @field:Element(name = "summary", required = false)
    var summary: String? = null,

    @field:ElementList(inline = true, entry = "link", required = false)
    var links: MutableList<AtomLink> = mutableListOf(),
)

/** Atom 的链接是空元素 + href 属性，与 RSS 的 <link>文本</link> 不同 */
@Root(name = "link", strict = false)
class AtomLink(
    @field:Attribute(name = "href", required = false)
    var href: String? = null,

    @field:Attribute(name = "rel", required = false)
    var rel: String? = null,
)
