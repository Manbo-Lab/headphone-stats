package com.example.headphonestats

import android.app.Application

class HeadphoneApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // 可选：App 启动即启动统计服务。
        // 更稳妥的做法是让用户在主界面点「开始统计」，避免后台常驻争议。
        // tracking.TrackingService.start(this)
    }
}
