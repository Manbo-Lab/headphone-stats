package com.example.headphonestats.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * 开机自启：设备重启后若用户已开启统计，则恢复前台服务。
 * （示例：默认重启后总是尝试恢复；实际可读 DataStore 里是否 running。）
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            TrackingService.start(context)
        }
    }
}
