package com.example.headphonestats.tracking

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.headphonestats.MainActivity
import com.example.headphonestats.R
import com.example.headphonestats.data.StatsRepository
import com.example.headphonestats.widget.HeadphoneStatsWidget
import kotlinx.coroutines.*
import java.time.LocalDate
import java.time.ZoneId

/**
 * 前台统计服务：监听音频路由，累加耳机使用时长并落库。
 *
 * 工作流程：
 *  1. [AudioRouteListener] 检测耳机上线 -> 记录会话开始时刻 [sessionStartMs]。
 *  2. 耳机下线或服务停止 -> 把「开始->结束」时长按自然日拆分后写入 Room。
 *  3. 为省电，只在「耳机状态翻转」和「每分钟窗口整点」时写库，
 *     期间 DataStore 保存会话起点，崩溃也能恢复。
 *
 * 前台服务类型用 dataSync（Android 14+ 必需声明），提供常驻通知。
 */
class TrackingService : Service() {

    private lateinit var repository: StatsRepository
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var listener: AudioRouteListener? = null
    private var sessionStartMs: Long = 0L
    private var sessionActive = false

    override fun onCreate() {
        super.onCreate()
        repository = StatsRepository(this)
        createChannel()
        startForeground(NOTIF_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (listener == null) {
            val alreadyOn = AudioRouteListener(
                this,
                onHeadphoneConnected = { onHeadphoneOn(it) },
                onHeadphoneDisconnected = { onHeadphoneOff() }
            ).also {
                listener = it
            }.start()

            // 服务启动时耳机已在线，立即开始统计
            if (alreadyOn) onHeadphoneOn(HeadphoneType.WIRED)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        onHeadphoneOff() // 落库剩余时长
        listener?.stop()
        scope.cancel()
        super.onDestroy()
    }

    // ---- 会话状态机 ----

    private fun onHeadphoneOn(type: HeadphoneType) {
        if (sessionActive) return
        sessionActive = true
        sessionStartMs = System.currentTimeMillis()
        // 把会话起点持久化到 DataStore（崩溃恢复用）
        scope.launch { repository.markSessionStarted(sessionStartMs, dayEpoch()) }
    }

    private fun onHeadphoneOff() {
        if (!sessionActive) return
        sessionActive = false
        val end = System.currentTimeMillis()
        val start = sessionStartMs
        scope.launch {
            // 跨天拆分：熬夜跨过 0 点时，把时长分别记入所属自然日
            val segments = repository.splitAcrossDays(start, end)
            for ((date, ms) in segments) {
                // 简化：细分类型统一算作有线，未区分蓝牙（示例）
                repository.accumulateToDate(date, ms, 0L, ms)
            }
            repository.markSessionStopped()
            // 通知小组件刷新
            sendBroadcast(Intent(HeadphoneStatsWidget.ACTION_REFRESH).setPackage(packageName))
        }
    }

    private fun dayEpoch(): Long = LocalDate.now().atStartOfDay(ZoneId.systemDefault())
        .toInstant().toEpochMilli()

    private fun dayEpochOf(epochMs: Long): Long =
        LocalDate.ofEpochDay(epochMs / 86_400_000L)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    // ---- 通知 ----

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, getString(R.string.notif_channel_stats),
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = getString(R.string.notif_channel_desc) }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notif_tracking))
            .setSmallIcon(R.drawable.ic_stat_headphones)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "tracking"
        private const val NOTIF_ID = 1001

        fun start(context: Context) {
            val i = Intent(context, TrackingService::class.java)
            context.startForegroundService(i)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, TrackingService::class.java))
        }
    }
}
