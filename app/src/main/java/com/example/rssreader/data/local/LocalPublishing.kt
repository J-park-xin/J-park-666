package com.example.rssreader.data.local

/**
 * 本地创作源的约定。
 *
 * 没有新增数据库字段，而是用 `local://` 前缀区分"本地创作"与网络订阅源：
 * 刷新、删除、导出等逻辑只需判断一次 URL，改动最小。
 */
object LocalPublishing {

    const val FEED_URL = "local://my-writings"
    const val FEED_TITLE = "我的创作"
    const val FEED_DESCRIPTION = "自己写文章，可导出 RSS 分享给别人订阅"

    /** 文章链接前缀，详情页据此判断是否显示"编辑/删除" */
    const val ARTICLE_LINK_PREFIX = "local://article/"

    fun isLocal(url: String?): Boolean = url?.startsWith("local://") == true
}
