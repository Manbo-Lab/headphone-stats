package com.example.headphonestats.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyUsageDao {

    /** 取某一天记录（不存在返回 null） */
    @Query("SELECT * FROM daily_usage WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): DailyUsage?

    /** 监听某一天记录（实时更新，用于今日统计） */
    @Query("SELECT * FROM daily_usage WHERE date = :date LIMIT 1")
    fun observeByDate(date: String): Flow<DailyUsage?>

    /** 最近 N 天的记录，按日期升序（用于趋势图） */
    @Query("SELECT * FROM daily_usage WHERE date >= :from ORDER BY date ASC")
    fun observeSince(from: String): Flow<List<DailyUsage>>

    /** 累加某个自然日的时长（upsert） */
    @Query("""
        INSERT INTO daily_usage (date, durationMs, bluetoothMs, wiredMs)
        VALUES (:date, :deltaTotal, :deltaBt, :deltaWired)
        ON CONFLICT(date) DO UPDATE SET
            durationMs  = daily_usage.durationMs  + :deltaTotal,
            bluetoothMs = daily_usage.bluetoothMs + :deltaBt,
            wiredMs     = daily_usage.wiredMs     + :deltaWired
    """)
    suspend fun upsertAccumulate(
        date: String,
        deltaTotal: Long,
        deltaBt: Long,
        deltaWired: Long,
    )

    /** 某天累计（不存在返回 0） */
    @Query("SELECT COALESCE(SUM(durationMs),0) FROM daily_usage WHERE date = :date")
    suspend fun sumDuration(date: String): Long

    /** 最近 7 天累计 */
    @Query("SELECT COALESCE(SUM(durationMs),0) FROM daily_usage WHERE date >= :from")
    suspend fun sumSince(from: String): Long

    /** 全部累计 */
    @Query("SELECT COALESCE(SUM(durationMs),0) FROM daily_usage")
    suspend fun sumAll(): Long
}
