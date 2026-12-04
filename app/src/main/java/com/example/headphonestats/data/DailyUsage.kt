package com.example.headphonestats.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 一次耳机使用会话记录。
 *
 * 策略说明：我们采用「会话」模型——从耳机插上/连上开始计时，
 * 到断开或 App 停止统计为止。为了支持跨天（比如深夜用耳机跨过 0 点），
 * 我们把每个「自然日」切分成独立的 [DailyUsage] 聚合，而不是存会话明细。
 * 这里 DailyUsage 才是统计单元。
 */

/** 按「天」聚合的耳机使用时长（单位：分钟，精度到秒则用毫秒）。 */
@Entity(
    tableName = "daily_usage",
    indices = [Index(value = ["date"], unique = true)]
)
data class DailyUsage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** 日期，格式 yyyy-MM-dd，按本地时区 */
    val date: String,
    /** 当天累计使用毫秒数 */
    val durationMs: Long,
    /** 蓝牙耳机毫秒数（可选细分） */
    val bluetoothMs: Long,
    /** 有线耳机毫秒数（可选细分） */
    val wiredMs: Long,
)
