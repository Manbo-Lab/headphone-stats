package com.example.headphonestats.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * 接收统计服务广播，触发小组件刷新。
 * 由 TrackingService 在落库后发送 HeadphoneStatsWidget.ACTION_REFRESH。
 */
class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == HeadphoneStatsWidget.ACTION_REFRESH) {
            HeadphoneStatsWidget.refresh(context)
        }
    }
}
