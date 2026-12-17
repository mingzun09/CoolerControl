package com.cooler.control

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cooler.control.ble.ConnectionState
import com.cooler.control.protocol.CoolerMode
import com.cooler.control.service.CoolerService
import com.cooler.control.ui.components.ConnectFluidCloud
import com.cooler.control.ui.design.ColorOs
import com.cooler.control.ui.design.ColorOsAmbientBackground
import com.cooler.control.ui.design.ColorOsFloatingIslandNav
import com.cooler.control.ui.design.ColorOsIconType
import com.cooler.control.ui.design.ColorOsMotion
import com.cooler.control.ui.design.ColorOsStatusBadge
import com.cooler.control.ui.design.ColorOsTheme
import com.cooler.control.ui.design.ColorOsTopBar
import com.cooler.control.ui.design.FloatingIslandTab
import com.cooler.control.ui.screens.HomeScreen
import com.cooler.control.ui.screens.LightScreen
import com.cooler.control.ui.screens.MoreScreen
import com.cooler.control.ui.screens.PermissionItem
import com.cooler.control.ui.screens.PermissionScreen
import com.cooler.control.ui.screens.TimerScreen
import com.cooler.control.update.UpdateResult
import kotlinx.coroutines.delay

enum class MainTab { Home, Light, Timer, More }

private const val PREFS = "cooler"
private const val KEY_ONBOARDED = "permission_onboarded"

class MainActivity : ComponentActivity() {

    private val vm: CoolerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            ColorOsTheme {
                CoolerControlApp(vm)
            }
        }
    }
}

/** App 实际需要的运行时权限 */
private fun runtimePermissions(): List<String> {
    val list = ArrayList<String>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        list.add(Manifest.permission.BLUETOOTH_SCAN)
        list.add(Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        list.add(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        list.add(Manifest.permission.POST_NOTIFICATIONS)
    }
    return list
}

private fun hasBluetoothPermissions(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        granted(context, Manifest.permission.BLUETOOTH_SCAN) &&
            granted(context, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        granted(context, Manifest.permission.ACCESS_FINE_LOCATION)
    }

private fun granted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

@Composable
private fun CoolerControlApp(vm: CoolerViewModel) {
    val state by vm.state.collectAsState()
    val update by vm.update.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    var activeTab by rememberSaveable { mutableStateOf(MainTab.Home) }
    var showPermission by rememberSaveable { mutableStateOf(!prefs.getBoolean(KEY_ONBOARDED, false)) }
    var showFluidCloud by remember { mutableStateOf(false) }
    var wasConnected by rememberSaveable { mutableStateOf(state.connection == ConnectionState.CONNECTED) }
    var resumeTick by remember { mutableIntStateOf(0) }

    // 启动时静默检查一次更新
    LaunchedEffect(Unit) { vm.checkUpdate() }

    // 监听 ON_RESUME：从系统设置返回后自动刷新权限状态与流体云开关状态
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        resumeTick++
        if (hasBluetoothPermissions(context)) {
            CoolerService.start(context)
            vm.scan(forceScan = false)
        }
    }

    fun requestPermissions() = launcher.launch(runtimePermissions().toTypedArray())

    fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    // 显式读取 resumeTick 确保每次授权/返回即刷新
    @Suppress("UNUSED_EXPRESSION") resumeTick
    val nearbyGranted = hasBluetoothPermissions(context)
    val notifyGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        granted(context, Manifest.permission.POST_NOTIFICATIONS)
    } else {
        true
    }
    val allPermissionsReady = nearbyGranted && notifyGranted

    val permissionItems = listOf(
        PermissionItem(
            title = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "附近的设备" else "位置信息（蓝牙扫描）",
            desc = "用于本地扫描并直连小米冰封散热背夹",
            icon = ColorOsIconType.Bluetooth,
            granted = nearbyGranted,
        ),
        PermissionItem(
            title = "通知与流体云",
            desc = "常驻状态栏显示实时温度，支持流体云一键切档",
            icon = ColorOsIconType.FluidCloud,
            granted = notifyGranted,
        ),
    )

    // 仅在“未连接 → 已连接”边沿触发流体云弹窗；并与自动收起计时器解耦，避免断线取消协程导致弹窗滞留
    val isConnected = state.connection == ConnectionState.CONNECTED
    LaunchedEffect(isConnected) {
        if (isConnected && !wasConnected) {
            showFluidCloud = true
        } else if (!isConnected) {
            showFluidCloud = false
        }
        wasConnected = isConnected
    }
    LaunchedEffect(showFluidCloud, isConnected) {
        if (showFluidCloud && isConnected) {
            delay(4200L)
            showFluidCloud = false
        }
    }

    // 首次进入且已授权时自动拉起前台服务并搜索连接
    LaunchedEffect(showPermission, nearbyGranted) {
        if (!showPermission && nearbyGranted) {
            CoolerService.start(context)
            if (state.connection == ConnectionState.IDLE) {
                vm.scan(forceScan = false)
            }
        }
    }

    // ColorOS 17 顶部极光氛围色：随背夹工作模式动态变化
    val colors = ColorOs.colors
    val (ambientPrimary, ambientSecondary) = when {
        showPermission -> colors.primary to colors.iceAccent
        activeTab == MainTab.Light -> Color(0xFF7B61FF) to colors.iceAccent
        !isConnected -> Color(0xFF5D76A6) to colors.primary
        state.mode == CoolerMode.ICE -> Color(0xFF0077FF) to colors.iceAccent
        state.mode == CoolerMode.SILENT -> colors.success to Color(0xFF28B8F0)
        else -> colors.primary to Color(0xFF00C2B8)
    }

    // 统一返回键管理：权限页返回主页，非主页返回主页
    val isFirstRun = !prefs.getBoolean(KEY_ONBOARDED, false)
    BackHandler(enabled = (showPermission && !isFirstRun) || (!showPermission && activeTab != MainTab.Home)) {
        if (showPermission) {
            showPermission = false
        } else {
            activeTab = MainTab.Home
        }
    }

    ColorOsAmbientBackground(
        accentColor = ambientPrimary,
        secondaryColor = ambientSecondary,
    ) {
        if (showPermission) {
            Column(modifier = Modifier.fillMaxSize()) {
                ColorOsTopBar(
                    title = "权限",
                    onBack = if (isFirstRun) null else ({ showPermission = false }),
                )
                PermissionScreen(
                    items = permissionItems,
                    firstRun = isFirstRun,
                    onRequest = { requestPermissions() },
                    onOpenSettings = { openAppSettings() },
                    onDone = {
                        prefs.edit().putBoolean(KEY_ONBOARDED, true).apply()
                        showPermission = false
                        if (hasBluetoothPermissions(context)) {
                            CoolerService.start(context)
                            vm.scan(forceScan = false)
                        }
                    },
                    onSkip = {
                        prefs.edit().putBoolean(KEY_ONBOARDED, true).apply()
                        showPermission = false
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            return@ColorOsAmbientBackground
        }

        val pageTitle = when (activeTab) {
            MainTab.Home -> "散热背夹"
            MainTab.Light -> "RGB 灯效"
            MainTab.Timer -> "定时关闭"
            MainTab.More -> "设备与系统"
        }
        val pageSubtitle = when (activeTab) {
            MainTab.Home -> if (isConnected) "${state.mode?.label ?: "已连接"} · 实时控温" else "ColorOS 17 流体控温"
            MainTab.Light -> "12 扇区凝光同步预览"
            MainTab.Timer -> "到时自动停止制冷"
            MainTab.More -> "遥测、权限、流体云与更新"
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                ColorOsTopBar(
                    title = pageTitle,
                    subtitle = pageSubtitle,
                    trailing = if (activeTab == MainTab.Home && isConnected && state.temperature != null) {
                        {
                            ColorOsStatusBadge(
                                text = "${state.temperature}℃",
                                dotColor = colors.iceAccent,
                            )
                        }
                    } else {
                        null
                    },
                )

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val enterSlide = slideInHorizontally(ColorOsMotion.fluidSpring()) {
                            if (forward) it / 8 else -it / 8
                        }
                        val exitSlide = slideOutHorizontally(tween(180)) {
                            if (forward) -it / 12 else it / 12
                        }
                        (enterSlide + fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.985f)) togetherWith
                            (exitSlide + fadeOut(tween(140)))
                    },
                    label = "mainTabContent",
                    modifier = Modifier.weight(1f),
                ) { tab ->
                    when (tab) {
                        MainTab.Home -> HomeScreen(
                            state = state,
                            onScan = { force ->
                                if (hasBluetoothPermissions(context)) {
                                    CoolerService.start(context)
                                    vm.scan(forceScan = force)
                                } else {
                                    requestPermissions()
                                }
                            },
                            onStopScan = vm::stopScan,
                            onConnect = { address ->
                                if (hasBluetoothPermissions(context)) {
                                    CoolerService.start(context)
                                    vm.connect(address)
                                } else {
                                    requestPermissions()
                                }
                            },
                            onDisconnect = vm::disconnect,
                            onMode = vm::setMode,
                            onOpenLight = { activeTab = MainTab.Light },
                            onOpenTimer = { activeTab = MainTab.Timer },
                            onOpenMore = { activeTab = MainTab.More },
                            onDismissError = vm::clearError,
                        )

                        MainTab.Light -> LightScreen(
                            state = state,
                            onPick = { mode, color -> vm.setLight(mode, color) },
                        )

                        MainTab.Timer -> TimerScreen(
                            state = state,
                            onPick = { seconds -> vm.setTimer(seconds) },
                        )

                        MainTab.More -> MoreScreen(
                            state = state,
                            permissionsReady = allPermissionsReady,
                            resumeTick = resumeTick,
                            onOpenPermission = { showPermission = true },
                            update = update,
                            onCheckUpdate = { vm.checkUpdate() },
                        )
                    }
                }
            }

            // ColorOS 17 全局浮岛式底部导航
            val tabs = listOf(
                FloatingIslandTab(
                    id = 0,
                    label = "控制",
                    icon = ColorOsIconType.Fan,
                    showDot = isConnected,
                    dotColor = colors.success,
                ),
                FloatingIslandTab(
                    id = 1,
                    label = "灯效",
                    icon = ColorOsIconType.Sparkles,
                ),
                FloatingIslandTab(
                    id = 2,
                    label = "定时",
                    icon = ColorOsIconType.Timer,
                    showDot = isConnected && state.timerSeconds != null,
                    dotColor = colors.iceAccent,
                ),
                FloatingIslandTab(
                    id = 3,
                    label = "设备",
                    icon = ColorOsIconType.Device,
                    showDot = update is UpdateResult.Available || !allPermissionsReady,
                    dotColor = colors.warning,
                ),
            )
            ColorOsFloatingIslandNav(
                tabs = tabs,
                selectedIndex = activeTab.ordinal,
                onSelect = { idx -> activeTab = MainTab.entries[idx] },
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            // 顶部 ColorOS 17 流体云连接胶囊
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                ConnectFluidCloud(
                    visible = showFluidCloud,
                    state = state,
                    onCycleMode = {
                        val order = CoolerMode.displayOrder
                        val nextIdx = (order.indexOf(state.mode) + 1) % order.size
                        vm.setMode(order[nextIdx])
                    },
                    onDismiss = { showFluidCloud = false },
                )
            }
        }
    }
}
