package com.example.headphonestats.tracking

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.util.Log

/**
 * 监听音频输出路由，判断「耳机是否插着/连着」。
 *
 * 原理：AudioManager.registerAudioDeviceCallback 能监听 TYPE_WIRED_HEADPHONES、
 * TYPE_WIRED_HEADSET、TYPE_BLUETOOTH_A2DP（蓝牙耳机）等音频输出设备的上/下线。
 * 只要检测到任一「耳机类」设备处于活动状态，就认为正在用耳机。
 */
class AudioRouteListener(
    context: Context,
    private val onHeadphoneConnected: (type: HeadphoneType) -> Unit,
    private val onHeadphoneDisconnected: () -> Unit,
) {
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            val head = addedDevices.mapNotNull { it.asHeadphoneType() }
            head.forEach { onHeadphoneConnected(it) }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            // 需要重新扫描：是否还有其它耳机设备在线
            if (!hasAnyHeadphone()) {
                onHeadphoneDisconnected()
            }
        }
    }

    /** 注册监听。返回当前是否已有耳机在线（服务启动时立即生效）。 */
    fun start(): Boolean {
        audioManager.registerAudioDeviceCallback(callback, null)
        return hasAnyHeadphone()
    }

    fun stop() {
        runCatching { audioManager.unregisterAudioDeviceCallback(callback) }
    }

    /** 扫描当前是否有耳机类设备在线 */
    private fun hasAnyHeadphone(): Boolean =
        audioManager.audioDevices[AudioDeviceInfo.TYPE_AUDIO_DEVICE_ALL]
            .mapNotNull { it.asHeadphoneType() }
            .isNotEmpty()

    private fun AudioDeviceInfo.asHeadphoneType(): HeadphoneType? = when (type) {
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_USB_DEVICE -> HeadphoneType.WIRED
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> HeadphoneType.BLUETOOTH
        else -> null
    }

    companion object {
        private const val TAG = "AudioRouteListener"
    }
}

enum class HeadphoneType { WIRED, BLUETOOTH }
