package com.example.headphonestats.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val Context.dataStore by preferencesDataStore(name = "headphone_stats")

/**
 * 仓储层：封装 Room(每日聚合) + DataStore(会话中临时累计)。
 *
 * 关键设计 ——「进行中的会话」：
 * 统计服务运行期间，耳机连上的时长先记在一个内存/DataStore 缓存里，
 * 只有整点时（或服务停止时）才落库到 [DailyUsage]，避免高频写库。
 * 这既省电也保证崩溃不丢太多数据（DataStore 至少每整点持久化）。
 */
class StatsRepository(private val context: Context) {

    private val dao: DailyUsageDao = AppDatabase.get(context).dailyUsageDao()
    private val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    private object Keys {
        val sessionStartEpoch = longPreferencesKey("session_start_epoch")
        val sessionStartDay = longPreferencesKey("session_start_day")
        val running = booleanPreferencesKey("session_running")
    }

    // ---- DataStore 读写 ----

    /** 是否正在统计（服务存活标记，用于跨进程判断 UI） */
    val isRunning: Flow<Boolean> = context.dataStore.data.map { it[Keys.running] ?: false }

    /** 记录一个「开始」事件，保存起始时刻与起始自然日 */
    suspend fun markSessionStarted(nowMillis: Long, dayEpochStart: Long) {
        context.dataStore.edit { p ->
            p[Keys.sessionStartEpoch] = nowMillis
            p[Keys.sessionStartDay] = dayEpochStart
            p[Keys.running] = true
        }
    }

    suspend fun markSessionStopped() {
        context.dataStore.edit { p ->
            p.remove(Keys.sessionStartEpoch)
            p.remove(Keys.sessionStartDay)
            p[Keys.running] = false
        }
    }

    /**
     * 把一段时长累计到指定自然日。
     * [date] 形如 yyyy-MM-dd；[deltaTotal] 总毫秒；[deltaBt]/[deltaWired] 细分。
     */
    suspend fun accumulateToDate(
        date: String,
        deltaTotal: Long,
        deltaBt: Long,
        deltaWired: Long,
    ) {
        dao.upsertAccumulate(date, deltaTotal, deltaBt, deltaWired)
    }

    /** 返回跨天拆分后的两个 (日期, 毫秒) 段。核心：处理熬夜跨日。 */
    suspend fun splitAcrossDays(startMs: Long, endMs: Long): List<Pair<String, Long>> {
        if (endMs <= startMs) return emptyList()
        val result = mutableListOf<Pair<String, Long>>()
        var cursor = startMs
        while (cursor < endMs) {
            val dayEnd = nextMidnight(cursor)
            val segEnd = minOf(dayEnd, endMs)
            val date = LocalDate.ofEpochDay(cursor / 86_400_000L).format(dateFmt)
            result.add(date to (segEnd - cursor))
            cursor = segEnd
        }
        return result
    }

    private fun nextMidnight(epochMs: Long): Long {
        val day = LocalDate.ofEpochDay(epochMs / 86_400_000L)
        val next = day.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault())
        return next.toInstant().toEpochMilli()
    }

    // ---- Room 读取 ----

    fun observeToday(today: String): Flow<DailyUsage?> = dao.observeByDate(today)
    fun observeRange(from: String): Flow<List<DailyUsage>> = dao.observeSince(from)
    suspend fun todayMs(today: String): Long = dao.sumDuration(today)
    suspend fun weekMs(from: String): Long = dao.sumSince(from)
    suspend fun totalMs(): Long = dao.sumAll()

    companion object {
        fun todayString(): String = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        fun weekStartString(): String =
            LocalDate.now().minusDays(6).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    }
}
