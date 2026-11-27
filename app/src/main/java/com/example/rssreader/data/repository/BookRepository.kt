package com.example.rssreader.data.repository

import android.content.ContentResolver
import android.net.Uri
import com.example.rssreader.data.local.BookDao
import com.example.rssreader.data.local.BookEntity
import com.example.rssreader.util.queryDisplayName
import com.example.rssreader.util.readTextFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 书架仓库：导入小说 / 漫画，管理阅读进度。
 * 漫画图片会复制到应用私有目录，避免 SAF 授权过期后无法显示。
 */
class BookRepository(
    private val bookDao: BookDao,
    private val filesDir: File,
) {

    fun observeBooks(): Flow<List<BookEntity>> = bookDao.observeAll()

    fun observeBook(id: Long): Flow<BookEntity?> = bookDao.observeById(id)

    fun observeCount(): Flow<Int> = bookDao.observeCount()

    suspend fun getBook(id: Long): BookEntity? = withContext(Dispatchers.IO) {
        bookDao.getById(id)
    }

    suspend fun updateProgress(id: Long, index: Int): Unit = withContext(Dispatchers.IO) {
        bookDao.updateProgress(id, index)
    }

    /** 导入 txt 小说，文件名即书名 */
    suspend fun importNovel(fileName: String, text: String): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = text.trim()
                require(body.isNotBlank()) { "「$fileName」内容为空" }
                val title = fileName.substringBeforeLast('.').trim().ifBlank { "未命名小说" }
                bookDao.insert(BookEntity(title = title, type = BookEntity.TYPE_NOVEL, content = body))
            }
        }

    /** 在线小说下载到书架；同名小说直接复用，避免重复下载。 */
    suspend fun addOnlineNovel(title: String, text: String): Long = withContext(Dispatchers.IO) {
        val body = text.trim()
        require(body.isNotBlank()) { "「$title」内容为空" }
        bookDao.findByTitleAndType(title, BookEntity.TYPE_NOVEL)?.id
            ?: bookDao.insert(BookEntity(title = title, type = BookEntity.TYPE_NOVEL, content = body))
    }

    /** 在线漫画保存图片地址，阅读时直接加载，不占用本地图片空间。 */
    suspend fun addOnlineComic(title: String, imageUrl: String): Long = withContext(Dispatchers.IO) {
        require(imageUrl.startsWith("http")) { "漫画图片地址无效" }
        bookDao.findByTitleAndType(title, BookEntity.TYPE_COMIC)?.id
            ?: bookDao.insert(
                BookEntity(title = title, type = BookEntity.TYPE_COMIC, imagePaths = imageUrl)
            )
    }

    /** 批量导入本地 txt */
    suspend fun importNovels(resolver: ContentResolver, uris: List<Uri>): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                var success = 0
                var firstError: String? = null
                uris.forEach { uri ->
                    runCatching {
                        val name = resolver.queryDisplayName(uri)
                        importNovel(name, resolver.readTextFile(uri)).getOrThrow()
                    }.onSuccess {
                        success++
                    }.onFailure { error ->
                        if (firstError == null) firstError = error.message ?: "无法读取文件"
                    }
                }
                if (success == 0) error(firstError ?: "书籍导入失败")
                success
            }
        }

    /** 导入图片漫画：把图片复制到私有目录后按顺序落库 */
    suspend fun importComic(resolver: ContentResolver, uris: List<Uri>): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(uris.isNotEmpty()) { "没有选择图片" }
                val stamp = System.currentTimeMillis()
                val dir = File(filesDir, "books/comic_$stamp").apply { mkdirs() }
                val paths = uris.mapIndexedNotNull { index, uri ->
                    runCatching {
                        val target = File(dir, "%03d.jpg".format(index))
                        resolver.openInputStream(uri)?.use { input ->
                            target.outputStream().use { output -> input.copyTo(output) }
                        } ?: error("无法读取图片")
                        target.absolutePath
                    }.getOrNull()
                }
                if (paths.isEmpty()) {
                    dir.deleteRecursively()
                    error("图片导入失败")
                }
                val title = SimpleDateFormat("漫画 MM-dd HH:mm", Locale.CHINA).format(Date(stamp))
                bookDao.insert(
                    BookEntity(
                        title = title,
                        type = BookEntity.TYPE_COMIC,
                        imagePaths = paths.joinToString("\n"),
                        addedAt = stamp,
                    )
                )
            }
        }

    /** 删除书籍，漫画同时清理本地图片 */
    suspend fun deleteBook(id: Long): Unit = withContext(Dispatchers.IO) {
        val book = bookDao.getById(id) ?: return@withContext
        bookDao.deleteById(id)
        if (!book.isNovel) {
            book.imagePaths.lineSequence()
                .firstOrNull { it.isNotBlank() }
                ?.takeUnless { it.startsWith("http://") || it.startsWith("https://") }
                ?.let { File(it).parentFile }
                ?.deleteRecursively()
        }
    }

    /** 内置示例小说，方便第一次打开就有的看 */
    suspend fun addSampleNovel(): Long = withContext(Dispatchers.IO) {
        bookDao.insert(
            BookEntity(
                title = SAMPLE_TITLE,
                type = BookEntity.TYPE_NOVEL,
                content = SAMPLE_TEXT,
            )
        )
    }

    private companion object {
        const val SAMPLE_TITLE = "山海拾遗（示例）"
        val SAMPLE_TEXT = """
            第一章 山脚的灯

            夜里十一点，镇口那盏路灯又闪了两下，像是在同谁打招呼。阿远把最后一箱书搬上三轮车，额头的汗顺着下巴滴在纸箱上，晕开一小片深色。他抬头看了看天，云压得很低，看不见星星。

            「明天要来台风。」隔壁修车铺的老周坐在门槛上抽烟，烟头一明一暗，「书这种东西，最怕潮。」

            阿远笑了笑，没有接话。他在这条街上开了三年书店，卖出去的书还没有搬进来的多。可每次有人问起，他总说，快了，快有人来了。

            第二章 借书的人

            台风比预报来得更早。

            清晨六点，雨点砸在卷帘门上，像有人在外头急着敲门。阿远披着外套下楼，发现店门口蹲着一个女孩，怀里紧紧抱着一个用塑料袋裹了三层的信封。

            「你是老板吗？」她站起来，声音被风吹得有些散，「我想借一本《山海经》，图书馆说没有。」

            阿远愣了一下。他打开门，让女孩进来，从最里层的书架抽出一本旧书。书脊已经裂了，扉页上有一行铅笔写的小字：愿它遇到下一个愿意翻开的人。

            第三章 灯还亮着

            台风过境后的第三天，天气好得不像话。

            女孩把书还回来时，信封里多了一张纸，上面画着一盏路灯，灯下是一间小小的书店。画的背面写着：谢谢你把灯留着。

            阿远把画贴在收银台后面。那天晚上，他没有像往常一样十一点关灯。他坐在柜台后面，听着雨后的风穿过街道，忽然觉得，这间店也许真的会有人来。

            灯一直亮到很晚。
        """.trimIndent()
    }
}
