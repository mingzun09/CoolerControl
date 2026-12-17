package com.cooler.control.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.cooler.control.CoolerApp
import com.cooler.control.ble.ConnectionState
import com.cooler.control.protocol.CoolerMode

/**
 * 通知栏 / 流体云胶囊上的按钮回调：
 * - 已连接时：按顺序循环切换散热模式；
 * - 未连接时：触发快速重连上次设备或扫描。
 */
class CoolerActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? CoolerApp ?: return
        val client = app.client
        when (intent.action) {
            ACTION_CYCLE_MODE -> {
                if (client.state.value.connection != ConnectionState.CONNECTED) {
                    client.reconnectLastOrScan()
                    return
                }
                val current = client.state.value.mode
                val order = CoolerMode.displayOrder
                val next = if (current == null) {
                    order.first()
                } else {
                    val i = order.indexOf(current).coerceAtLeast(0)
                    order[(i + 1) % order.size]
                }
                client.setMode(next)
            }

            ACTION_RECONNECT -> {
                client.reconnectLastOrScan()
            }
        }
    }

    companion object {
        const val ACTION_CYCLE_MODE = "com.cooler.control.action.CYCLE_MODE"
        const val ACTION_RECONNECT = "com.cooler.control.action.RECONNECT"
    }
}
