package com.example.headphonestats.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.headphonestats.MainActivity
import com.example.headphonestats.R
import com.example.headphonestats.data.AppDatabase
import com.example.headphonestats.data.StatsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * 桌面小组件（澎湃 OS / AppWidget）。
 * 显示：今日时长、本周时长、累计时长。
 *
 * 澎湃 OS 兼容说明：HyperOS 桌面小组件基于标准 AppWidgetManager，
 * 本 Provider 与 remoteViews 布局可直接被添加到桌面（2x2 单元格）。
 */
class HeadphoneStatsWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        // 异步读取数据库后刷新所有实例
        CoroutineScope(Dispatchers.IO).launch {
            val dao = AppDatabase.get(context).dailyUsageDao()
            val today = dao.sumDuration(StatsRepository.todayString())
            val week = dao.sumSince(StatsRepository.weekStartString())
            val total = dao.sumAll()

            withContext(Dispatchers.Main) {
                appWidgetIds.forEach { id ->
                    appWidgetManager.updateAppWidget(id, buildViews(context, today, week, total))
                }
            }
        }
    }

    /** 构建小组件视图 */
    private fun buildViews(context: Context, todayMs: Long, weekMs: Long, totalMs: Long): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_headphone_stats)
        views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_name))
        views.setTextViewText(R.id.widget_today, "今日 ${fmtShort(todayMs)}")
        views.setTextViewText(R.id.widget_week, "本周 ${fmtShort(weekMs)} · 累计 ${fmtShort(totalMs)}")

        // 点击打开 App
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, open)
        return views
    }

    private fun fmtShort(ms: Long): String {
        val minutes = TimeUnit.MILLISECONDS.toMinutes(ms)
        val h = minutes / 60
        val m = minutes % 60
        return if (h > 0) "${h}时${m}分" else "${m}分"
    }

    companion object {
        const val ACTION_REFRESH = "com.example.headphonestats.REFRESH_WIDGET"

        /** 供统计服务在数据变化时调用，立即刷新小组件 */
        fun refresh(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = appWidgetManager.getAppWidgetIds(
                ComponentName(context, HeadphoneStatsWidget::class.java)
            )
            if (ids.isNotEmpty()) {
                HeadphoneStatsWidget().onUpdate(context, appWidgetManager, ids)
            }
        }
    }
}
