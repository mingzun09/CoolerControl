package com.cooler.control.ble

import com.cooler.control.protocol.CoolerMode
import com.cooler.control.protocol.LightColor
import com.cooler.control.protocol.LightMode

enum class ConnectionState { IDLE, SCANNING, CONNECTING, CONNECTED, RECONNECTING, FAILED }

data class FoundDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    val isKnown: Boolean = false,
)

data class CoolerState(
    val connection: ConnectionState = ConnectionState.IDLE,
    val deviceName: String? = null,
    val address: String? = null,
    val temperature: Int? = null,
    val mode: CoolerMode? = null,
    val lightMode: LightMode? = null,
    val lightColor: LightColor? = null,
    val timerSeconds: Int? = null,
    /** 上次同步 timerSeconds 时的 SystemClock.elapsedRealtime()，用于 UI 平滑 1 秒倒计时 */
    val timerUpdatedAtMs: Long = 0L,
    /** 本次定时设定的参考总时长（用于圆环进度展示） */
    val timerTotalSeconds: Int? = null,
    val error: String? = null,
    val foundDevices: List<FoundDevice> = emptyList(),
)
