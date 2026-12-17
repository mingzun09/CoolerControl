package com.cooler.control.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.cooler.control.CoolerApp
import com.cooler.control.MainActivity
import com.cooler.control.R
import com.cooler.control.ble.ConnectionState
import com.cooler.control.protocol.CoolerMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * 前台服务：保持连接，并把状态做成“提升型常驻通知”。
 * ColorOS 会把这类通知渲染成流体云胶囊（Fluid Cloud）。
 */
class CoolerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** 仅解码一次并缩放到通知大图标尺寸，避免每次温度上报都在主线程反复解码 PNG */
    private var cachedProductIcon: Bitmap? = null

    private data class NotificationModel(
        val connection: ConnectionState,
        val temperature: Int?,
        val mode: CoolerMode?,
        val deviceName: String?,
    )

    override fun onCreate() {
        super.onCreate()
        if (!hasBluetoothServicePermission(this)) {
            Log.w(TAG, "missing Bluetooth permission for connectedDevice FGS, stopping service")
            stopSelf()
            return
        }
        createChannel()
        cachedProductIcon = decodeScaledProductIcon()

        val initial = NotificationModel(ConnectionState.IDLE, null, null, null)
        val started = runCatching {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, build(initial), fgsType)
        }.onFailure { err ->
            Log.e(TAG, "startForeground failed", err)
            stopSelf()
        }.isSuccess
        if (!started) return

        val client = (application as CoolerApp).client
        scope.launch {
            client.state
                .map { s ->
                    NotificationModel(
                        connection = s.connection,
                        temperature = s.temperature,
                        mode = s.mode,
                        deviceName = s.deviceName,
                    )
                }
                .distinctUntilChanged()
                .collectLatest { model ->
                    notifySafe(build(model))
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!hasBluetoothServicePermission(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        cachedProductIcon?.let { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
        cachedProductIcon = null
        super.onDestroy()
    }

    private fun decodeScaledProductIcon(): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(resources, R.drawable.ic_cooler_product, opts)
        val targetPx = (resources.displayMetrics.density * 64f).toInt().coerceIn(96, 256)
        var sample = 1
        while (opts.outWidth / (sample * 2) >= targetPx && opts.outHeight / (sample * 2) >= targetPx) {
            sample *= 2
        }
        BitmapFactory.decodeResource(
            resources,
            R.drawable.ic_cooler_product,
            BitmapFactory.Options().apply { inSampleSize = sample },
        )
    }.getOrNull()

    private fun createChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "背夹状态", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "显示背夹温度、模式与流体云状态"
                    setShowBadge(false)
                },
            )
        }
    }

    private fun build(model: NotificationModel): Notification {
        val connected = model.connection == ConnectionState.CONNECTED
        val temp = model.temperature
        val modeLabel = model.mode?.label

        val title = when {
            !connected -> when (model.connection) {
                ConnectionState.CONNECTING, ConnectionState.RECONNECTING -> "正在连接背夹…"
                ConnectionState.SCANNING -> "正在搜索背夹…"
                else -> "背夹未连接"
            }
            temp != null -> "背夹 ${temp}℃"
            else -> "背夹已连接"
        }
        val text = when {
            !connected -> "点击打开应用或快速重连散热背夹"
            else -> listOfNotNull(modeLabel, model.deviceName).joinToString(" · ")
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentPi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setShortcutId(SHORTCUT_ID)

        cachedProductIcon?.takeIf { !it.isRecycled }?.let { builder.setLargeIcon(it) }

        if (connected) {
            val cycleIntent = Intent(this, CoolerActionReceiver::class.java).apply {
                action = CoolerActionReceiver.ACTION_CYCLE_MODE
            }
            val cyclePi = PendingIntent.getBroadcast(
                this,
                1,
                cycleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "切换模式", cyclePi)
        } else {
            val reconnectIntent = Intent(this, CoolerActionReceiver::class.java).apply {
                action = CoolerActionReceiver.ACTION_RECONNECT
            }
            val reconnectPi = PendingIntent.getBroadcast(
                this,
                2,
                reconnectIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "重新连接", reconnectPi)
        }

        // Android 16+：提升为“实时更新”，ColorOS 渲染为流体云胶囊
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            builder.setShortCriticalText(
                when {
                    !connected -> "未连接"
                    temp != null -> "${temp}℃"
                    else -> "--"
                },
            )
            builder.setRequestPromotedOngoing(connected)
        }

        return builder.build()
    }

    private fun notifySafe(n: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            Log.d(TAG, "canPostPromoted=${nm.canPostPromotedNotifications()}")
        }
        runCatching { nm.notify(NOTIFICATION_ID, n) }
    }

    companion object {
        private const val TAG = "CoolerService"
        private const val CHANNEL_ID = "cooler_status"
        private const val NOTIFICATION_ID = 1001
        private const val SHORTCUT_ID = "cooler_live"

        fun hasBluetoothServicePermission(context: Context): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                    PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                true
            }

        fun start(context: Context) {
            if (!hasBluetoothServicePermission(context)) return
            runCatching {
                val intent = Intent(context, CoolerService::class.java)
                ContextCompat.startForegroundService(context, intent)
            }.onFailure { err ->
                Log.w(TAG, "unable to start foreground service: ${err.message}")
            }
        }
    }
}
