package com.cooler.control.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.cooler.control.protocol.CoolerMode
import com.cooler.control.protocol.CoolerProtocol
import com.cooler.control.protocol.LightColor
import com.cooler.control.protocol.LightMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.ArrayDeque

/**
 * 背夹 BLE 客户端：扫描、连接、串行化读写队列、状态解析与安全重连。
 *
 * 线程模型：
 * - 所有内部可变状态（gatt、特征句柄、写队列、重连计数、扫描标志）均严格串行在主线程 Looper 上操作；
 * - Binder 回调（BluetoothGattCallback / ScanCallback）一律先拷贝载荷再投递回 mainHandler，
 *   并通过 `g === gatt` 校验杜绝陈旧 GATT 回调误杀新连接。
 */
class CoolerBleClient(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val adapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private val _state = MutableStateFlow(CoolerState())
    val state: StateFlow<CoolerState> = _state.asStateFlow()

    private var gatt: BluetoothGatt? = null
    private var writeChar: BluetoothGattCharacteristic? = null
    private var notifyChar: BluetoothGattCharacteristic? = null

    private var seq = 0
    private var wantConnection = false
    private var reconnectAttempts = 0
    private var discoveryRetries = 0
    private var scanAlreadyStartedRetries = 0
    private var lastAddress: String? = null

    private var scanning = false
    private var fallbackScheduled = false

    /** 搜到设备就自动连一次；用户手动断开或仅浏览扫描时置 false */
    private var autoConnectArmed = false

    /** CCCD 启用完成后才放行队列写，避免首包触发 201 BUSY */
    private var notificationsReady = false
    private var writeInFlight = false
    private val writeQueue = ArrayDeque<PendingWrite>()

    private data class PendingWrite(val frame: ByteArray, var retriesLeft: Int = MAX_WRITE_RETRIES)

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val lastKnownAddress: String?
        get() = prefs.getString(KEY_LAST_ADDRESS, null)

    private val lastKnownName: String?
        get() = prefs.getString(KEY_LAST_NAME, null)

    private val scanSettings = ScanSettings.Builder()
        .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
        .build()

    // ---- 独立 Runnable，杜绝 removeCallbacksAndMessages(null) 误杀无关任务 ----

    private val scanFallbackRunnable = Runnable {
        if (scanning && _state.value.foundDevices.none { !it.isKnown } && !fallbackScheduled) {
            fallbackScheduled = true
            stopBleScannerOnly()
            _state.update { it.copy(connection = ConnectionState.SCANNING) }
            startScanInternal(null)
            mainHandler.removeCallbacks(scanTimeoutRunnable)
            mainHandler.postDelayed(scanTimeoutRunnable, FALLBACK_SCAN_DURATION_MS)
        }
    }

    private val scanTimeoutRunnable = Runnable {
        if (scanning) stopScanInternal(updateToIdle = true)
    }

    private val scanRetryRunnable = Runnable {
        if (_state.value.connection == ConnectionState.SCANNING) {
            startScanInternal(
                if (fallbackScheduled) null
                else listOf(ScanFilter.Builder().setServiceUuid(ParcelUuid(CoolerProtocol.SERVICE_UUID)).build()),
            )
        }
    }

    private val pollRunnable = object : Runnable {
        override fun run() {
            if (_state.value.connection == ConnectionState.CONNECTED && gatt != null) {
                requestConfigOnMain()
                mainHandler.postDelayed(this, POLL_INTERVAL_MS)
            }
        }
    }

    private val reconnectRunnable = Runnable {
        val address = lastAddress
        if (wantConnection && address != null) {
            connectOnMain(address, autoReconnect = true, resetAttempts = false)
        }
    }

    private val notifyReadyFallbackRunnable = Runnable {
        if (!notificationsReady && gatt != null && writeChar != null) {
            Log.w(TAG, "CCCD callback timed out, proceeding with config fetch")
            onNotificationsReady()
        }
    }

    private val writeWatchdogRunnable = Runnable {
        if (writeInFlight) {
            writeInFlight = false
            drainWriteQueue()
        }
    }

    private val scanCallback = object : ScanCallback() {

        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val record = result.scanRecord
            val deviceName = runCatching { record?.deviceName ?: result.device.name }.getOrNull()
            val hasService = record?.serviceUuids?.any { it.uuid == CoolerProtocol.SERVICE_UUID } == true
            val address = result.device.address
            val rssi = result.rssi
            runOnMain {
                handleScanResult(deviceName, hasService, address, rssi)
            }
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            val snapshot = results.map { r ->
                val record = r.scanRecord
                val name = runCatching { record?.deviceName ?: r.device.name }.getOrNull()
                val hasSvc = record?.serviceUuids?.any { it.uuid == CoolerProtocol.SERVICE_UUID } == true
                Triple(name, hasSvc, r.device.address to r.rssi)
            }
            runOnMain {
                snapshot.forEach { (name, hasSvc, addrRssi) ->
                    handleScanResult(name, hasSvc, addrRssi.first, addrRssi.second)
                }
            }
        }

        override fun onScanFailed(errorCode: Int) {
            runOnMain {
                Log.w(TAG, "onScanFailed code=$errorCode retries=$scanAlreadyStartedRetries")
                if (errorCode == SCAN_FAILED_ALREADY_STARTED && scanAlreadyStartedRetries < MAX_SCAN_RETRIES) {
                    scanAlreadyStartedRetries++
                    scanning = false
                    mainHandler.removeCallbacks(scanRetryRunnable)
                    mainHandler.postDelayed(scanRetryRunnable, 1200L * scanAlreadyStartedRetries)
                    return@runOnMain
                }
                stopScanInternal(updateToIdle = false)
                _state.update {
                    it.copy(
                        connection = ConnectionState.FAILED,
                        error = scanErrorMessage(errorCode),
                    )
                }
            }
        }
    }

    private fun handleScanResult(name: String?, hasService: Boolean, address: String, rssi: Int) {
        if (!isCoolerName(name) && !hasService) return
        val label = if (isCoolerName(name)) name!!.trim() else "小米冰封散热背夹"
        Log.d(TAG, "found $address name=$name rssi=$rssi svc=$hasService")
        val found = FoundDevice(label, address, rssi, isKnown = false)
        _state.update { current ->
            val existing = current.foundDevices.firstOrNull { it.address == found.address }
            val updatedList = current.foundDevices.filterNot { it.address == found.address } + found
            if (existing == null || existing.isKnown || existing.name != found.name || kotlin.math.abs(existing.rssi - found.rssi) >= 5) {
                current.copy(foundDevices = updatedList, error = null)
            } else {
                current
            }
        }
        if (autoConnectArmed &&
            _state.value.connection != ConnectionState.CONNECTED &&
            _state.value.connection != ConnectionState.CONNECTING
        ) {
            autoConnectArmed = false
            Log.d(TAG, "auto connect to ${found.address}")
            connectOnMain(found.address, autoReconnect = true, resetAttempts = true)
        }
    }

    // ---- 公开 API ----

    fun startScan(forceScan: Boolean = false) = runOnMain {
        startScanOnMain(forceScan)
    }

    fun stopScan() = runOnMain {
        stopScanInternal(updateToIdle = true)
    }

    fun connect(address: String, autoReconnect: Boolean = true) = runOnMain {
        connectOnMain(address, autoReconnect, resetAttempts = true)
    }

    fun reconnectLastOrScan() = runOnMain {
        val known = lastKnownAddress
        if (known != null) {
            connectOnMain(known, autoReconnect = true, resetAttempts = true)
        } else {
            startScanOnMain(forceScan = true)
        }
    }

    fun disconnect() = runOnMain {
        disconnectOnMain()
    }

    fun requestConfig() = runOnMain {
        requestConfigOnMain()
    }

    fun setMode(mode: CoolerMode) = runOnMain {
        if (_state.value.connection != ConnectionState.CONNECTED) return@runOnMain
        enqueueWrite(
            CoolerProtocol.encodeSetConfig(
                listOf(CoolerProtocol.Tlv(CoolerProtocol.ATTR_MODE, CoolerProtocol.modeValue(mode.value))),
                nextSeq(),
            ),
        )
        _state.update { it.copy(mode = mode, error = null) }
    }

    fun setLight(mode: LightMode, color: LightColor) = runOnMain {
        if (_state.value.connection != ConnectionState.CONNECTED) return@runOnMain
        enqueueWrite(
            CoolerProtocol.encodeSetConfig(
                listOf(CoolerProtocol.Tlv(CoolerProtocol.ATTR_LIGHT, CoolerProtocol.lightValue(mode.value, color.value))),
                nextSeq(),
            ),
        )
        _state.update { it.copy(lightMode = mode, lightColor = color, error = null) }
    }

    /** seconds = null 表示取消定时 */
    fun setTimer(seconds: Int?) = runOnMain {
        if (_state.value.connection != ConnectionState.CONNECTED) return@runOnMain
        enqueueWrite(
            CoolerProtocol.encodeSetConfig(
                listOf(CoolerProtocol.Tlv(CoolerProtocol.ATTR_TIMER, CoolerProtocol.timerValue(seconds))),
                nextSeq(),
            ),
        )
        _state.update {
            it.copy(
                timerSeconds = seconds,
                timerUpdatedAtMs = SystemClock.elapsedRealtime(),
                timerTotalSeconds = seconds,
                error = null,
            )
        }
    }

    fun clearError() = runOnMain {
        _state.update { it.copy(error = null) }
    }

    // ---- 扫描实现（主线程） ----

    @SuppressLint("MissingPermission")
    private fun startScanOnMain(forceScan: Boolean) {
        val a = adapter
        if (a == null) {
            _state.update { it.copy(connection = ConnectionState.FAILED, error = "当前设备不支持蓝牙") }
            return
        }
        if (!hasScanPermission()) {
            _state.update {
                it.copy(
                    connection = ConnectionState.FAILED,
                    error = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        "缺少附近的设备权限，请在权限页或系统设置中允许"
                    } else {
                        "缺少位置权限（Android 10–11 蓝牙扫描必需），请授予后重试"
                    },
                )
            }
            return
        }
        if (!a.isEnabled) {
            _state.update { it.copy(connection = ConnectionState.FAILED, error = "蓝牙未开启，请先打开系统蓝牙") }
            return
        }

        mainHandler.removeCallbacks(reconnectRunnable)
        stopScanInternal(updateToIdle = false)
        scanAlreadyStartedRetries = 0

        val seeds = loadKnownDevices()
        Log.d(TAG, "startScan force=$forceScan seeds=${seeds.size}")
        _state.update {
            it.copy(
                connection = ConnectionState.SCANNING,
                foundDevices = seeds,
                error = null,
            )
        }

        // 非强制扫描且存在已配对/上次连接设备时，尝试快捷直连（若失败会回落至扫描）
        if (!forceScan && seeds.isNotEmpty()) {
            Log.d(TAG, "auto connect to known ${seeds.first().address}")
            connectOnMain(seeds.first().address, autoReconnect = true, resetAttempts = true, fallbackToScanOnFail = true)
            return
        }

        autoConnectArmed = !forceScan
        fallbackScheduled = false
        startScanInternal(
            listOf(ScanFilter.Builder().setServiceUuid(ParcelUuid(CoolerProtocol.SERVICE_UUID)).build()),
        )
        mainHandler.postDelayed(scanFallbackRunnable, 4000L)
        mainHandler.postDelayed(scanTimeoutRunnable, 15000L)
    }

    @SuppressLint("MissingPermission")
    private fun startScanInternal(filters: List<ScanFilter>?) {
        if (scanning) return
        try {
            val scanner = adapter?.bluetoothLeScanner
            if (scanner == null) {
                _state.update { it.copy(connection = ConnectionState.FAILED, error = "蓝牙扫描器不可用，请确认蓝牙已开启") }
                return
            }
            scanner.startScan(filters, scanSettings, scanCallback)
            scanning = true
        } catch (e: SecurityException) {
            _state.update { it.copy(connection = ConnectionState.FAILED, error = "蓝牙扫描权限被拒绝") }
        } catch (e: Exception) {
            _state.update { it.copy(connection = ConnectionState.FAILED, error = "无法开始扫描：${e.message}") }
        }
    }

    private fun stopScanInternal(updateToIdle: Boolean) {
        mainHandler.removeCallbacks(scanFallbackRunnable)
        mainHandler.removeCallbacks(scanTimeoutRunnable)
        mainHandler.removeCallbacks(scanRetryRunnable)
        stopBleScannerOnly()
        if (updateToIdle && (_state.value.connection == ConnectionState.SCANNING ||
                _state.value.connection == ConnectionState.FAILED)
        ) {
            _state.update { it.copy(connection = ConnectionState.IDLE) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopBleScannerOnly() {
        if (!scanning) return
        scanning = false
        runCatching {
            if (hasScanPermission()) {
                adapter?.bluetoothLeScanner?.stopScan(scanCallback)
            }
        }
    }

    private fun scanErrorMessage(code: Int): String = when (code) {
        SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "扫描注册失败，请关闭再打开蓝牙后重试"
        SCAN_FAILED_INTERNAL_ERROR -> "系统蓝牙内部错误，请重试"
        SCAN_FAILED_FEATURE_UNSUPPORTED -> "系统不支持 BLE 扫描"
        SCAN_FAILED_OUT_OF_HARDWARE_RESOURCES -> "蓝牙资源紧张，请稍后重试"
        SCAN_FAILED_SCANNING_TOO_FREQUENTLY -> "扫描过于频繁，请稍后重试"
        else -> "扫描失败（错误码 $code）"
    }

    // ---- 连接实现（主线程） ----

    private var fallbackToScanAfterQuickConnect = false

    @SuppressLint("MissingPermission")
    private fun connectOnMain(
        address: String,
        autoReconnect: Boolean,
        resetAttempts: Boolean,
        fallbackToScanOnFail: Boolean = false,
    ) {
        val a = adapter
        if (a == null) {
            _state.update { it.copy(connection = ConnectionState.FAILED, error = "当前设备不支持蓝牙") }
            return
        }
        if (!hasConnectPermission()) {
            _state.update { it.copy(connection = ConnectionState.FAILED, error = "缺少蓝牙连接权限，请在系统设置中允许") }
            return
        }
        if (!a.isEnabled) {
            _state.update { it.copy(connection = ConnectionState.FAILED, error = "蓝牙未开启") }
            return
        }

        wantConnection = autoReconnect
        fallbackToScanAfterQuickConnect = fallbackToScanOnFail
        if (resetAttempts) {
            reconnectAttempts = 0
            discoveryRetries = 0
        }
        lastAddress = address
        prefs.edit().putString(KEY_LAST_ADDRESS, address).apply()

        mainHandler.removeCallbacks(reconnectRunnable)
        stopScanInternal(updateToIdle = false)
        closeGattInternal()

        _state.update {
            it.copy(
                connection = ConnectionState.CONNECTING,
                address = address,
                error = null,
            )
        }

        val device: BluetoothDevice = try {
            a.getRemoteDevice(address)
        } catch (_: IllegalArgumentException) {
            _state.update { it.copy(connection = ConnectionState.FAILED, error = "蓝牙地址无效：$address") }
            return
        }

        try {
            gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } catch (e: SecurityException) {
            _state.update { it.copy(connection = ConnectionState.FAILED, error = "蓝牙连接权限被拒绝") }
        } catch (e: Exception) {
            _state.update { it.copy(connection = ConnectionState.FAILED, error = "连接失败：${e.message}") }
        }
    }

    @SuppressLint("MissingPermission")
    private fun disconnectOnMain() {
        wantConnection = false
        autoConnectArmed = false
        fallbackToScanAfterQuickConnect = false
        reconnectAttempts = 0
        discoveryRetries = 0
        mainHandler.removeCallbacks(reconnectRunnable)
        stopScanInternal(updateToIdle = false)
        val current = gatt
        closeGattInternal()
        if (current != null && hasConnectPermission()) {
            runCatching { current.disconnect() }
        }
        _state.update {
            it.copy(
                connection = ConnectionState.IDLE,
                temperature = null,
                mode = null,
                lightMode = null,
                lightColor = null,
                timerSeconds = null,
                timerTotalSeconds = null,
                timerUpdatedAtMs = 0L,
                error = null,
            )
        }
    }

    private fun scheduleReconnectOrFail(status: Int) {
        val address = lastAddress
        if (address == null) {
            _state.update { it.copy(connection = ConnectionState.IDLE) }
            return
        }
        // 如果是快速直连上次设备且首次即失败，自动转入蓝牙扫描，避免旧地址锁死扫描入口
        if (fallbackToScanAfterQuickConnect && reconnectAttempts == 0) {
            fallbackToScanAfterQuickConnect = false
            wantConnection = false
            Log.d(TAG, "quick connect failed (status=$status), falling back to BLE scan")
            startScanOnMain(forceScan = true)
            return
        }
        if (reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
            wantConnection = false
            _state.update {
                it.copy(
                    connection = ConnectionState.FAILED,
                    temperature = null,
                    mode = null,
                    lightMode = null,
                    lightColor = null,
                    timerSeconds = null,
                    timerTotalSeconds = null,
                    error = "连接超时，请确认背夹已通电并靠近手机（状态 $status）",
                )
            }
            return
        }
        reconnectAttempts++
        _state.update {
            it.copy(
                connection = ConnectionState.RECONNECTING,
                temperature = null,
            )
        }
        val delay = (1500L * reconnectAttempts).coerceAtMost(10000L)
        mainHandler.removeCallbacks(reconnectRunnable)
        mainHandler.postDelayed(reconnectRunnable, delay)
    }

    @SuppressLint("MissingPermission")
    private fun closeGattInternal() {
        mainHandler.removeCallbacks(pollRunnable)
        mainHandler.removeCallbacks(notifyReadyFallbackRunnable)
        mainHandler.removeCallbacks(writeWatchdogRunnable)
        notificationsReady = false
        writeInFlight = false
        writeQueue.clear()
        writeChar = null
        notifyChar = null
        val g = gatt
        gatt = null
        if (g != null) {
            runCatching { g.close() }
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {

        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            val remoteAddress = g.device.address
            val remoteName = runCatching { g.device.name }.getOrNull()
            runOnMain {
                if (g !== gatt) {
                    Log.d(TAG, "ignoring stale onConnectionStateChange status=$status newState=$newState")
                    runCatching { g.close() }
                    return@runOnMain
                }
                when (newState) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        if (status != BluetoothGatt.GATT_SUCCESS) {
                            Log.w(TAG, "connected with non-zero status=$status, closing")
                            closeGattInternal()
                            if (wantConnection) scheduleReconnectOrFail(status)
                            else _state.update { it.copy(connection = ConnectionState.FAILED, error = "连接异常（状态 $status）") }
                            return@runOnMain
                        }
                        Log.d(TAG, "connected $remoteAddress")
                        fallbackToScanAfterQuickConnect = false
                        reconnectAttempts = 0
                        prefs.edit()
                            .putString(KEY_LAST_ADDRESS, remoteAddress)
                            .apply {
                                if (!remoteName.isNullOrBlank()) putString(KEY_LAST_NAME, remoteName)
                            }
                            .apply()
                        _state.update {
                            it.copy(
                                connection = ConnectionState.CONNECTING,
                                deviceName = remoteName?.takeIf { n -> n.isNotBlank() } ?: it.deviceName ?: "小米冰封散热背夹",
                                address = remoteAddress,
                                error = null,
                            )
                        }
                        runCatching {
                            if (hasConnectPermission()) {
                                g.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH)
                                g.discoverServices()
                            } else {
                                closeGattInternal()
                                _state.update { it.copy(connection = ConnectionState.FAILED, error = "缺少蓝牙连接权限") }
                            }
                        }.onFailure { err ->
                            Log.e(TAG, "discoverServices failed", err)
                            closeGattInternal()
                            _state.update { it.copy(connection = ConnectionState.FAILED, error = "服务发现启动失败") }
                        }
                    }

                    BluetoothProfile.STATE_DISCONNECTED -> {
                        Log.d(TAG, "disconnected status=$status want=$wantConnection")
                        closeGattInternal()
                        if (wantConnection) {
                            scheduleReconnectOrFail(status)
                        } else {
                            _state.update {
                                it.copy(
                                    connection = ConnectionState.IDLE,
                                    temperature = null,
                                    mode = null,
                                    lightMode = null,
                                    lightColor = null,
                                    timerSeconds = null,
                                    timerTotalSeconds = null,
                                    timerUpdatedAtMs = 0L,
                                )
                            }
                        }
                    }
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            runOnMain {
                if (g !== gatt) {
                    runCatching { g.close() }
                    return@runOnMain
                }
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    handleDiscoveryFailure(g, "服务发现失败（状态 $status）", retryable = true)
                    return@runOnMain
                }
                val service = g.getService(CoolerProtocol.SERVICE_UUID)
                if (service == null) {
                    // 协议文档记录：上次连接刚释放时偶发服务表为空，短重试 1~2 次可恢复
                    handleDiscoveryFailure(g, "设备没有背夹服务，可能不是小米冰封散热背夹", retryable = true)
                    return@runOnMain
                }
                val wc = service.getCharacteristic(CoolerProtocol.WRITE_UUID)
                val nc = service.getCharacteristic(CoolerProtocol.NOTIFY_UUID)
                if (wc == null || nc == null) {
                    handleDiscoveryFailure(g, "设备缺少读写特征（AF07 / AF08）", retryable = true)
                    return@runOnMain
                }
                discoveryRetries = 0
                writeChar = wc
                notifyChar = nc
                _state.update { it.copy(connection = ConnectionState.CONNECTED, error = null) }
                enableNotifications(g, nc)
            }
        }

        override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            runOnMain {
                if (g !== gatt) return@runOnMain
                if (descriptor.uuid == CoolerProtocol.CCCD_UUID) {
                    Log.d(TAG, "onDescriptorWrite status=$status")
                    onNotificationsReady()
                }
            }
        }

        override fun onCharacteristicChanged(
            g: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            val copy = value.copyOf()
            runOnMain {
                if (g !== gatt) return@runOnMain
                handleIncoming(copy)
            }
        }

        @Deprecated("API < 33")
        override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION")
            val copy = characteristic.value?.copyOf() ?: return
            runOnMain {
                if (g !== gatt) return@runOnMain
                handleIncoming(copy)
            }
        }

        override fun onCharacteristicWrite(
            g: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            runOnMain {
                if (g !== gatt) return@runOnMain
                mainHandler.removeCallbacks(writeWatchdogRunnable)
                writeInFlight = false
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    Log.w(TAG, "onCharacteristicWrite failed status=$status")
                    _state.update { it.copy(error = "指令写入失败（状态 $status）") }
                }
                drainWriteQueue()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleDiscoveryFailure(g: BluetoothGatt, message: String, retryable: Boolean) {
        if (retryable && discoveryRetries < MAX_DISCOVERY_RETRIES && hasConnectPermission()) {
            discoveryRetries++
            Log.w(TAG, "discovery retry #$discoveryRetries: $message")
            mainHandler.postDelayed({
                if (g === gatt && hasConnectPermission()) {
                    runCatching { g.discoverServices() }
                }
            }, 450L)
            return
        }
        Log.w(TAG, "discovery failed permanently: $message")
        wantConnection = false
        runCatching { if (hasConnectPermission()) g.disconnect() }
        closeGattInternal()
        _state.update { it.copy(connection = ConnectionState.FAILED, error = message) }
    }

    // ---- 通知与串行写队列（主线程） ----

    @SuppressLint("MissingPermission")
    private fun enableNotifications(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
        if (!hasConnectPermission()) return
        notificationsReady = false
        runCatching { g.setCharacteristicNotification(characteristic, true) }
        val descriptor = characteristic.getDescriptor(CoolerProtocol.CCCD_UUID)
        if (descriptor == null) {
            onNotificationsReady()
            return
        }
        val value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        val written = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                g.writeDescriptor(descriptor, value) == BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                descriptor.value = value
                @Suppress("DEPRECATION")
                g.writeDescriptor(descriptor)
            }
        }.getOrDefault(false)
        Log.d(TAG, "enableNotify initiated=$written")
        mainHandler.removeCallbacks(notifyReadyFallbackRunnable)
        mainHandler.postDelayed(notifyReadyFallbackRunnable, if (written) 900L else 250L)
    }

    private fun onNotificationsReady() {
        mainHandler.removeCallbacks(notifyReadyFallbackRunnable)
        if (notificationsReady) return
        notificationsReady = true
        requestConfigOnMain()
        mainHandler.removeCallbacks(pollRunnable)
        mainHandler.postDelayed(pollRunnable, POLL_INTERVAL_MS)
        drainWriteQueue()
    }

    private fun handleIncoming(raw: ByteArray) {
        Log.d(TAG, "RX ${raw.hex()}")
        val nowMs = SystemClock.elapsedRealtime()
        for (frame in CoolerProtocol.decodeAll(raw)) {
            if (frame.isCommand) continue
            if (frame.status != 0 && (frame.op == CoolerProtocol.OP_GET_CONFIG || frame.op == CoolerProtocol.OP_SET_CONFIG)) {
                Log.w(TAG, "device returned error status=${frame.status} for op=${frame.op}")
                continue
            }
            Log.d(TAG, "frame op=${frame.op} seq=${frame.seq} tlvs=${frame.tlvs.map { it.type }}")
            _state.update { current ->
                var s = current
                frame.tlv(CoolerProtocol.ATTR_TEMP)?.let {
                    s = s.copy(temperature = CoolerProtocol.tempOf(it))
                }
                frame.tlv(CoolerProtocol.ATTR_MODE)?.let {
                    CoolerMode.from(CoolerProtocol.modeOf(it))?.let { parsed ->
                        s = s.copy(mode = parsed)
                    }
                }
                frame.tlv(CoolerProtocol.ATTR_TIMER)?.let {
                    val remaining = CoolerProtocol.timerOf(it)
                    val prevTotal = s.timerTotalSeconds
                    val total = when {
                        remaining == null -> null
                        prevTotal == null || remaining > prevTotal -> remaining
                        else -> prevTotal
                    }
                    s = s.copy(
                        timerSeconds = remaining,
                        timerUpdatedAtMs = nowMs,
                        timerTotalSeconds = total,
                    )
                }
                frame.tlv(CoolerProtocol.ATTR_LIGHT)?.let {
                    val lm = LightMode.from(CoolerProtocol.lightModeOf(it))
                    val lc = LightColor.from(CoolerProtocol.lightColorOf(it))
                    s = s.copy(
                        lightMode = lm ?: s.lightMode,
                        lightColor = lc ?: s.lightColor,
                    )
                }
                s
            }
        }
    }

    private fun requestConfigOnMain() {
        if (_state.value.connection != ConnectionState.CONNECTED) return
        enqueueWrite(
            CoolerProtocol.encodeGetConfig(
                listOf(
                    CoolerProtocol.ATTR_TEMP,
                    CoolerProtocol.ATTR_MODE,
                    CoolerProtocol.ATTR_TIMER,
                    CoolerProtocol.ATTR_LIGHT,
                ),
                nextSeq(),
            ),
        )
    }

    private fun enqueueWrite(frame: ByteArray) {
        if (writeQueue.size >= MAX_QUEUE_SIZE) {
            writeQueue.pollFirst()
        }
        writeQueue.addLast(PendingWrite(frame))
        drainWriteQueue()
    }

    @SuppressLint("MissingPermission")
    private fun drainWriteQueue() {
        if (writeInFlight || !notificationsReady) return
        val g = gatt ?: return
        val c = writeChar ?: return
        if (!hasConnectPermission()) return
        val pending = writeQueue.pollFirst() ?: return

        val status = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                g.writeCharacteristic(c, pending.frame, BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE)
            } else {
                @Suppress("DEPRECATION")
                c.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                @Suppress("DEPRECATION")
                c.value = pending.frame
                @Suppress("DEPRECATION")
                if (g.writeCharacteristic(c)) BluetoothStatusCodes.SUCCESS else BluetoothStatusCodes.ERROR_GATT_WRITE_REQUEST_BUSY
            }
        }.getOrElse { BluetoothStatusCodes.ERROR_UNKNOWN }

        Log.d(TAG, "TX ${pending.frame.hex()} status=$status")

        if (status == BluetoothStatusCodes.SUCCESS) {
            writeInFlight = true
            mainHandler.removeCallbacks(writeWatchdogRunnable)
            mainHandler.postDelayed(writeWatchdogRunnable, WRITE_WATCHDOG_MS)
        } else if (status == BluetoothStatusCodes.ERROR_GATT_WRITE_REQUEST_BUSY && pending.retriesLeft > 0) {
            pending.retriesLeft--
            writeQueue.addFirst(pending)
            mainHandler.postDelayed({ drainWriteQueue() }, 120L)
        } else {
            _state.update { it.copy(error = "指令发送失败（状态 $status）") }
            drainWriteQueue()
        }
    }

    private fun ByteArray.hex(): String = joinToString(" ") { String.format("%02X", it) }

    private fun nextSeq(): Int {
        seq = (seq + 1) and 0xFF
        return seq
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    /** 已配对 / 上次连接过的背夹：配对后设备可能不再广播，直接从系统里取 */
    @SuppressLint("MissingPermission")
    private fun loadKnownDevices(): List<FoundDevice> {
        val out = ArrayList<FoundDevice>()
        if (hasConnectPermission()) {
            runCatching {
                adapter?.bondedDevices?.forEach { d ->
                    val name = runCatching { d.name }.getOrNull()
                    if (isCoolerName(name)) {
                        out.add(FoundDevice(name ?: "小米冰封散热背夹", d.address, 0, isKnown = true))
                    }
                }
            }
        }
        val addr = lastKnownAddress
        if (addr != null && out.none { it.address == addr }) {
            out.add(FoundDevice(lastKnownName ?: "上次连接的背夹", addr, 0, isKnown = true))
        }
        return out
    }

    private fun isCoolerName(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        return name.contains("背夹") ||
            name.contains("COOLER", ignoreCase = true) ||
            name.contains("MI COOLER", ignoreCase = true)
    }

    fun hasScanPermission(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun hasConnectPermission(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    companion object {
        private const val TAG = "CoolerBle"
        private const val PREFS_NAME = "cooler"
        private const val KEY_LAST_ADDRESS = "last_address"
        private const val KEY_LAST_NAME = "last_name"

        private const val POLL_INTERVAL_MS = 8000L
        private const val FALLBACK_SCAN_DURATION_MS = 11000L
        private const val WRITE_WATCHDOG_MS = 350L
        private const val MAX_QUEUE_SIZE = 16
        private const val MAX_WRITE_RETRIES = 3
        private const val MAX_RECONNECT_ATTEMPTS = 8
        private const val MAX_DISCOVERY_RETRIES = 2
        private const val MAX_SCAN_RETRIES = 3

        const val SCAN_FAILED_ALREADY_STARTED = 1
        const val SCAN_FAILED_APPLICATION_REGISTRATION_FAILED = 2
        const val SCAN_FAILED_INTERNAL_ERROR = 3
        const val SCAN_FAILED_FEATURE_UNSUPPORTED = 4
        const val SCAN_FAILED_OUT_OF_HARDWARE_RESOURCES = 5
        const val SCAN_FAILED_SCANNING_TOO_FREQUENTLY = 6
    }
}
