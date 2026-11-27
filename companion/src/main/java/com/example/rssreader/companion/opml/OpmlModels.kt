package com.example.rssreader.companion.opml

import org.simpleframework.xml.Attribute
import org.simpleframework.xml.Element
import org.simpleframework.xml.ElementList
import org.simpleframework.xml.Root

/**
 * OPML 2.0 的最小映射模型。
 * 同样使用 @field: 注解 + 全默认参数，保证 SimpleXml 能反射实例化与赋值。
 */
@Root(name = "opml", strict = false)
class OpmlDocument(
    @field:Attribute(name = "version", required = false)
    var version: String? = null,

    @field:Element(name = "head", required = false)
    var head: OpmlHead? = null,

    @field:Element(name = "body", required = false)
    var body: OpmlBody? = null,
)

@Root(name = "head", strict = false)
class OpmlHead(
    @field:Element(name = "title", required = false)
    var title: String? = null,
)

@Root(name = "body", strict = false)
class OpmlBody(
    // 默认值必须可变：SimpleXml 会向已存在的集合里 add()，emptyList() 会抛只读异常
    @field:ElementList(inline = true, entry = "outline", required = false)
    var outlines: MutableList<OpmlOutline> = mutableListOf(),
)

/**
 * outline 可以嵌套（分类目录），只有带 xmlUrl 的节点才是真正的订阅源。
 */
@Root(name = "outline", strict = false)
class OpmlOutline(
    @field:Attribute(name = "text", required = false)
    var text: String? = null,

    @field:Attribute(name = "title", required = false)
    var title: String? = null,

    @field:Attribute(name = "type", required = false)
    var type: String? = null,

    @field:Attribute(name = "xmlUrl", required = false)
    var xmlUrl: String? = null,

    @field:Attribute(name = "htmlUrl", required = false)
    var htmlUrl: String? = null,

    @field:Attribute(name = "category", required = false)
    var category: String? = null,

    @field:ElementList(inline = true, entry = "outline", required = false)
    var children: MutableList<OpmlOutline> = mutableListOf(),
)
