package com.example.rssreader.companion.data

import com.example.rssreader.companion.opml.OpmlCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class CompanionRepository(private val dao: SubscriptionDao) {

    val subscriptions: Flow<List<SubscriptionEntity>> = dao.observeAll()

    suspend fun add(subscription: SubscriptionEntity): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val id = dao.insert(subscription)
            if (id == -1L) {
                throw IllegalStateException("该订阅地址已存在")
            }
            id
        }
    }

    /**
     * 解析 OPML 并批量入库。
     * @return 实际新增的条数（重复项被忽略）
     */
    suspend fun importOpml(content: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val parsed = OpmlCodec.parse(content)
            val rowIds = dao.insertAll(parsed)
            rowIds.count { it != -1L }
        }
    }

    suspend fun buildOpml(): String = withContext(Dispatchers.IO) {
        OpmlCodec.write(dao.getAll())
    }

    suspend fun deleteByIds(ids: Set<Long>): Unit = withContext(Dispatchers.IO) {
        if (ids.isNotEmpty()) {
            dao.deleteByIds(ids.toList())
        }
    }
}
