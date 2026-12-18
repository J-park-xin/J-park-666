package com.example.rssreader.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.ZoneId

/**
 * 成就徽章的统计维度。
 * READ_ARTICLES：累计已读文章数（数据来自 Room 的 articles 表）
 * STREAK_DAYS：历史最长连续阅读天数（数据来自本文件的 SharedPreferences 打卡记录）
 */
enum class AchievementMetric { READ_ARTICLES, STREAK_DAYS }

/** 一枚成就徽章的静态定义，target 为解锁所需的指标值 */
data class ReadingAchievement(
    val id: String,
    val title: String,
    val description: String,
    val metric: AchievementMetric,
    val target: Int,
)

/**
 * 徽章目录。
 *
 * 列表顺序即「下一枚待解锁徽章」的优先顺序，读文章与坚持打卡交替排列，
 * 让进度条不会长期停在同一个维度上。
 */
object ReadingAchievements {

    val all: List<ReadingAchievement> = listOf(
        ReadingAchievement("read_5", "初读入门", "累计读完 5 篇文章", AchievementMetric.READ_ARTICLES, 5),
        ReadingAchievement("streak_3", "三日不辍", "连续阅读 3 天", AchievementMetric.STREAK_DAYS, 3),
        ReadingAchievement("read_20", "博览群书", "累计读完 20 篇文章", AchievementMetric.READ_ARTICLES, 20),
        ReadingAchievement("streak_7", "一周坚持", "连续阅读 7 天", AchievementMetric.STREAK_DAYS, 7),
        ReadingAchievement("read_50", "阅读达人", "累计读完 50 篇文章", AchievementMetric.READ_ARTICLES, 50),
        ReadingAchievement("read_100", "百篇成就", "累计读完 100 篇文章", AchievementMetric.READ_ARTICLES, 100),
        ReadingAchievement("streak_30", "月度自律", "连续阅读 30 天", AchievementMetric.STREAK_DAYS, 30),
    )
}

/**
 * 打卡记录快照。
 *
 * 只存连续天数相关数据；「已读文章数」始终以数据库为准，
 * 避免同一份数据在两处维护导致不一致。
 */
data class ReadingCheckIn(
    val streakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val totalCheckInDays: Int = 0,
)

/** 单枚徽章的实时进度 */
data class AchievementProgress(
    val achievement: ReadingAchievement,
    val currentValue: Int,
) {
    val target: Int get() = achievement.target

    val unlocked: Boolean get() = currentValue >= target

    /** 进度条比例，0f~1f */
    val fraction: Float
        get() = if (target <= 0) 1f else (currentValue.toFloat() / target).coerceIn(0f, 1f)

    /** 距离解锁还差多少 */
    val remaining: Int get() = (target - currentValue).coerceAtLeast(0)
}

/**
 * 首页汇总的阅读进度：打卡天数 + 已读文章数 + 每枚徽章的完成度。
 * 纯数据对象，由 ViewModel 通过 combine(打卡记录, 已读数 Flow) 生成。
 */
data class ReadingProgress(
    val streakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val totalCheckInDays: Int = 0,
    val readArticles: Int = 0,
) {

    private fun valueOf(metric: AchievementMetric): Int = when (metric) {
        AchievementMetric.READ_ARTICLES -> readArticles
        AchievementMetric.STREAK_DAYS -> bestStreakDays
    }

    val achievements: List<AchievementProgress>
        get() = ReadingAchievements.all.map { AchievementProgress(it, valueOf(it.metric)) }

    val unlockedCount: Int get() = achievements.count { it.unlocked }

    /** 下一枚待解锁徽章，全部解锁后为 null */
    val nextAchievement: AchievementProgress?
        get() = achievements.firstOrNull { !it.unlocked }
}

/**
 * 阅读打卡的持久化。
 *
 * 沿用项目现有的 SharedPreferences 方案（与 ReadingPrefs 一致），不新增 Room 表，
 * 因此不需要数据库版本迁移，也不会影响已有的订阅与文章数据。
 *
 * 打卡时机：文章详情页首次把文章标记为已读时调用 [recordCheckIn]，
 * 同一天多次阅读只算一次打卡。
 */
class ReadingStatsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("reading_stats", Context.MODE_PRIVATE)

    // Compose 侧订阅这个 StateFlow 即可随打卡实时刷新
    private val _checkIn = MutableStateFlow(readCheckIn())
    val checkIn: StateFlow<ReadingCheckIn> = _checkIn.asStateFlow()

    /**
     * 记录一次阅读打卡。
     * - 与上次打卡同一天：不处理（一天只算一次）
     * - 与上次打卡相差一天：连续天数 +1
     * - 间隔更久或首次打卡：连续天数重置为 1
     */
    fun recordCheckIn(nowMillis: Long = System.currentTimeMillis()) {
        val today = epochDay(nowMillis)
        val lastDay = prefs.getLong(KEY_LAST_DAY, NO_RECORD)
        if (lastDay == today) return

        val streak = if (lastDay == today - 1) prefs.getInt(KEY_STREAK, 0) + 1 else 1
        val best = maxOf(streak, prefs.getInt(KEY_BEST_STREAK, 0))
        val total = prefs.getInt(KEY_TOTAL_DAYS, 0) + 1

        prefs.edit()
            .putLong(KEY_LAST_DAY, today)
            .putInt(KEY_STREAK, streak)
            .putInt(KEY_BEST_STREAK, best)
            .putInt(KEY_TOTAL_DAYS, total)
            .apply()

        _checkIn.value = ReadingCheckIn(
            streakDays = streak,
            bestStreakDays = best,
            totalCheckInDays = total,
        )
    }

    /** 读取打卡状态；若已经断档一天以上，当前连续天数显示为 0（历史最佳保留） */
    private fun readCheckIn(): ReadingCheckIn {
        val lastDay = prefs.getLong(KEY_LAST_DAY, NO_RECORD)
        val storedStreak = prefs.getInt(KEY_STREAK, 0)
        val today = epochDay(System.currentTimeMillis())
        val streak = if (lastDay == NO_RECORD || today - lastDay > 1) 0 else storedStreak
        return ReadingCheckIn(
            streakDays = streak,
            bestStreakDays = prefs.getInt(KEY_BEST_STREAK, 0),
            totalCheckInDays = prefs.getInt(KEY_TOTAL_DAYS, 0),
        )
    }

    /** 把时间戳换算成本地时区的「天」，用于判断是否跨天 */
    private fun epochDay(millis: Long): Long =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

    private companion object {
        /** 从未打卡过的哨兵值 */
        const val NO_RECORD = Long.MIN_VALUE
        const val KEY_LAST_DAY = "last_check_in_day"
        const val KEY_STREAK = "current_streak"
        const val KEY_BEST_STREAK = "best_streak"
        const val KEY_TOTAL_DAYS = "total_check_in_days"
    }
}
