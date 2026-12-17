package com.cooler.control.ui.screens

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cooler.control.ble.ConnectionState
import com.cooler.control.ble.CoolerState
import com.cooler.control.ble.FoundDevice
import com.cooler.control.protocol.CoolerMode
import com.cooler.control.protocol.LightColor
import com.cooler.control.protocol.LightMode
import com.cooler.control.protocol.TempFeeling
import com.cooler.control.ui.components.CoolerDeviceStage
import com.cooler.control.ui.components.OdometerText
import com.cooler.control.ui.design.ColorOs
import com.cooler.control.ui.design.ColorOsButtonStyle
import com.cooler.control.ui.design.ColorOsDivider
import com.cooler.control.ui.design.ColorOsFluidSlider
import com.cooler.control.ui.design.ColorOsIcon
import com.cooler.control.ui.design.ColorOsIconType
import com.cooler.control.ui.design.ColorOsListRow
import com.cooler.control.ui.design.ColorOsLuminousCard
import com.cooler.control.ui.design.ColorOsNoticeBanner
import com.cooler.control.ui.design.ColorOsPillButton
import com.cooler.control.ui.design.ColorOsStaggeredEntrance
import com.cooler.control.ui.design.ColorOsStatusBadge
import com.cooler.control.ui.design.ColorOsText
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    state: CoolerState,
    onScan: (Boolean) -> Unit,
    onStopScan: () -> Unit,
    onConnect: (String) -> Unit,
    onDisconnect: () -> Unit,
    onMode: (CoolerMode) -> Unit,
    onOpenLight: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenMore: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val connected = state.connection == ConnectionState.CONNECTED
    var previewMode by remember { mutableStateOf<CoolerMode?>(null) }
    var glowTick by remember { mutableIntStateOf(0) }
    var lastConnected by remember { mutableStateOf(connected) }

    LaunchedEffect(connected) {
        if (connected && !lastConnected) glowTick++
        lastConnected = connected
    }

    val liveTimerSeconds = rememberLiveTimerSeconds(state, connected)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 112.dp),
    ) {
        // 错误通知横幅（带关闭/重试）
        state.error?.let { err ->
            ColorOsNoticeBanner(
                text = err,
                tint = ColorOs.colors.danger,
                icon = ColorOsIconType.Warning,
                actionLabel = "知道了",
                onAction = onDismissError,
                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
            )
        }

        ColorOsStaggeredEntrance(0) {
            DeviceConnectionCard(
                state = state,
                glowTick = glowTick,
                onQuickScan = { onScan(false) },
                onForceScan = { onScan(true) },
                onStopScan = onStopScan,
                onConnect = onConnect,
                onDisconnect = onDisconnect,
            )
        }

        ColorOsStaggeredEntrance(1) {
            HeroStageCard(
                state = state,
                connected = connected,
                displayMode = previewMode ?: state.mode,
            )
        }

        ColorOsStaggeredEntrance(2) {
            CoolingModeCard(
                state = state,
                connected = connected,
                onMode = onMode,
                onPreviewMode = { previewMode = it },
            )
        }

        ColorOsStaggeredEntrance(3) {
            ColorOsLuminousCard(
                title = "背夹功能",
                trailingHeader = if (connected) "已同步" else "连接后可调节",
                enabled = connected,
            ) {
                ColorOsListRow(
                    title = "RGB 灯效",
                    summary = if (connected) {
                        val lm = state.lightMode?.label ?: "常亮"
                        val lc = state.lightColor?.label ?: "单色"
                        if (state.lightMode == LightMode.OFF) "灯带已关闭" else "$lm · $lc"
                    } else {
                        "常亮 / 呼吸 / 流光 / 彩虹"
                    },
                    value = if (connected) state.lightMode?.label ?: "—" else "预览",
                    leadingIcon = ColorOsIconType.Sparkles,
                    leadingTint = Color(0xFF7B61FF),
                    showArrow = true,
                    enabled = true,
                    onClick = onOpenLight,
                )
                ColorOsDivider(startIndent = 68.dp)
                ColorOsListRow(
                    title = "定时关闭",
                    summary = if (connected && liveTimerSeconds != null) "倒计时运行中" else "30 分钟 / 1 小时 / 2 小时",
                    value = if (connected) timerLabel(liveTimerSeconds) else "未连接",
                    valueColor = if (connected && liveTimerSeconds != null) ColorOs.colors.primary else null,
                    leadingIcon = ColorOsIconType.Timer,
                    leadingTint = ColorOs.colors.iceAccent,
                    showArrow = true,
                    enabled = true,
                    onClick = onOpenTimer,
                )
            }
        }

        // 设备信息独立卡片，未连接时依然完全清晰可点（修复原版连带置灰缺陷）
        ColorOsStaggeredEntrance(4) {
            ColorOsLuminousCard(title = "设备与系统") {
                ColorOsListRow(
                    title = "设备信息与权限",
                    summary = "流体云设置、权限状态、检查更新与关于",
                    leadingIcon = ColorOsIconType.Device,
                    leadingTint = ColorOs.colors.primary,
                    showArrow = true,
                    onClick = onOpenMore,
                )
            }
        }
    }
}

@Composable
private fun DeviceConnectionCard(
    state: CoolerState,
    glowTick: Int,
    onQuickScan: () -> Unit,
    onForceScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnect: (String) -> Unit,
    onDisconnect: () -> Unit,
) {
    val colors = ColorOs.colors
    val connected = state.connection == ConnectionState.CONNECTED
    val scanning = state.connection == ConnectionState.SCANNING
    val busy = state.connection == ConnectionState.CONNECTING || state.connection == ConnectionState.RECONNECTING

    val (badgeText, badgeColor, pulsing) = when (state.connection) {
        ConnectionState.CONNECTED -> Triple("已连接", colors.success, false)
        ConnectionState.SCANNING -> Triple("扫描中", colors.primary, true)
        ConnectionState.CONNECTING -> Triple("连接中", colors.primaryBright, true)
        ConnectionState.RECONNECTING -> Triple("重连中", colors.warning, true)
        ConnectionState.FAILED -> Triple("未连上", colors.danger, false)
        ConnectionState.IDLE -> Triple("未连接", colors.textTertiary, false)
    }

    ColorOsLuminousCard(
        glowTrigger = glowTick,
        glowColor = colors.iceAccent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(badgeColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f))
                    .border(0.8.dp, badgeColor.copy(alpha = 0.28f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center,
            ) {
                ColorOsIcon(
                    type = if (connected) ColorOsIconType.Snowflake else ColorOsIconType.Bluetooth,
                    tint = badgeColor,
                    size = 21.dp,
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ColorOsText(
                        text = when {
                            connected -> state.deviceName ?: "小米冰封散热背夹"
                            scanning -> "正在搜寻背夹"
                            busy -> state.deviceName ?: "正在建立连接"
                            else -> "小米冰封散热背夹"
                        },
                        style = ColorOs.typography.cardTitle.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(8.dp))
                    ColorOsStatusBadge(text = badgeText, dotColor = badgeColor, pulsing = pulsing)
                }
                Spacer(Modifier.height(3.dp))
                ColorOsText(
                    text = when {
                        connected -> state.address ?: "BLE 实时通道已建立"
                        scanning -> "靠近背夹即可发现，点击列表直接连接"
                        busy -> state.address ?: "请保持背夹通电且靠近手机"
                        else -> "免配对直连 · 自动记忆上次设备"
                    },
                    style = ColorOs.typography.subtitle,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }

            Spacer(Modifier.width(10.dp))

            when {
                connected -> ColorOsPillButton(
                    text = "断开",
                    onClick = onDisconnect,
                    style = ColorOsButtonStyle.Danger,
                    compact = true,
                )
                scanning -> ColorOsPillButton(
                    text = "停止",
                    onClick = onStopScan,
                    style = ColorOsButtonStyle.Tonal,
                    compact = true,
                )
                busy -> ColorOsPillButton(
                    text = "取消",
                    onClick = onDisconnect,
                    style = ColorOsButtonStyle.Tonal,
                    compact = true,
                )
                else -> ColorOsPillButton(
                    text = "连接",
                    onClick = onQuickScan,
                    style = ColorOsButtonStyle.Primary,
                    compact = true,
                )
            }
        }

        // 未连接且发现设备或存在历史设备时展示设备列表 + 显式“扫描新设备”入口
        if (!connected && (state.foundDevices.isNotEmpty() || state.connection == ConnectionState.FAILED)) {
            ColorOsDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ColorOsText(
                    text = if (state.foundDevices.isNotEmpty()) "可用设备（${state.foundDevices.size}）" else "附近设备",
                    style = ColorOs.typography.caption,
                    color = colors.textTertiary,
                )
                if (!scanning) {
                    ColorOsPillButton(
                        text = "扫描附近",
                        onClick = onForceScan,
                        style = ColorOsButtonStyle.Glass,
                        compact = true,
                        leadingIcon = ColorOsIconType.Refresh,
                    )
                }
            }

            state.foundDevices.forEachIndexed { index, dev: FoundDevice ->
                if (index > 0) ColorOsDivider(startIndent = 18.dp)
                ColorOsListRow(
                    title = dev.name,
                    summary = dev.address,
                    value = if (dev.isKnown) "历史设备" else "${dev.rssi} dBm",
                    valueColor = if (dev.isKnown) colors.primary else colors.textSecondary,
                    showArrow = true,
                    onClick = { onConnect(dev.address) },
                )
            }
        }
    }
}

/** 硬件舞台 + 温度/体感双凝光指标卡 */
@Composable
private fun HeroStageCard(
    state: CoolerState,
    connected: Boolean,
    displayMode: CoolerMode?,
) {
    val colors = ColorOs.colors
    val temp = if (connected) state.temperature else null

    val tempAccentTarget = when {
        temp == null -> colors.textTertiary
        temp <= 10 -> colors.iceAccent
        temp <= 25 -> colors.primary
        temp <= 35 -> colors.warning
        else -> colors.danger
    }
    val tempAccent by animateColorAsState(
        targetValue = tempAccentTarget,
        animationSpec = tween(420),
        label = "tempAccent",
    )

    val rpmCaption = when {
        !connected -> "待机未连接"
        displayMode == CoolerMode.ICE -> "高转速极速制冷"
        displayMode == CoolerMode.SILENT -> "低转速静音散热"
        displayMode == CoolerMode.AUTO -> "智能动态控温"
        else -> "等待状态同步"
    }

    ColorOsLuminousCard(enableTouchGlow = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CoolerDeviceStage(
                mode = displayMode,
                connected = connected,
                lightMode = state.lightMode ?: LightMode.ALWAYS_ON,
                lightColor = state.lightColor ?: LightColor.SINGLE,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            Spacer(Modifier.height(10.dp))

            // 双磨砂内嵌遥测卡片
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile(
                    label = "背夹温度",
                    accent = tempAccent,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        OdometerText(
                            text = temp?.toString() ?: "--",
                            fontSize = 30.sp,
                            color = tempAccent,
                            fontWeight = FontWeight.SemiBold,
                        )
                        ColorOsText(
                            text = "℃",
                            style = ColorOs.typography.cardTitle.copy(fontWeight = FontWeight.SemiBold),
                            color = tempAccent.copy(alpha = 0.88f),
                            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp),
                        )
                    }
                }

                MetricTile(
                    label = "体感与风速",
                    accent = if (connected) colors.primary else colors.textTertiary,
                    modifier = Modifier.weight(1f),
                ) {
                    AnimatedContent(
                        targetState = if (temp != null) TempFeeling.of(temp) else "—",
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 3 }) togetherWith
                                (fadeOut(tween(140)) + slideOutVertically(tween(180)) { -it / 3 })
                        },
                        label = "feelingAnim",
                    ) { feeling ->
                        ColorOsText(
                            text = feeling,
                            style = ColorOs.typography.pageTitle.copy(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
                            color = tempAccent,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    ColorOsText(
                        text = rpmCaption,
                        style = ColorOs.typography.caption,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = ColorOs.colors
    Column(
        modifier = modifier
            .clip(ColorOs.shapes.cardInner)
            .background(
                if (colors.isDark) Color.White.copy(alpha = 0.045f)
                else accent.copy(alpha = 0.055f),
            )
            .border(
                width = 0.75.dp,
                color = if (colors.isDark) Color.White.copy(alpha = 0.08f) else accent.copy(alpha = 0.14f),
                shape = ColorOs.shapes.cardInner,
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ColorOsText(
            text = label,
            style = ColorOs.typography.caption,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(6.dp))
        content()
    }
}

/** 散热模式：ColorOS 17 控制中心风格流体三档滑块 */
@Composable
private fun CoolingModeCard(
    state: CoolerState,
    connected: Boolean,
    onMode: (CoolerMode) -> Unit,
    onPreviewMode: (CoolerMode?) -> Unit,
) {
    val colors = ColorOs.colors
    val order = CoolerMode.displayOrder
    val currentIndex = order.indexOfFirst { it == state.mode }.coerceAtLeast(0)
    var previewIndex by remember { mutableStateOf<Int?>(null) }

    val displayIdx = previewIndex ?: currentIndex
    val shown = order[displayIdx.coerceIn(0, order.lastIndex)]

    val (accentStart, accentEnd) = when (shown) {
        CoolerMode.SILENT -> colors.success to Color(0xFF1EC8A5)
        CoolerMode.ICE -> Color(0xFF0077FF) to colors.iceAccent
        CoolerMode.AUTO -> colors.primary to colors.primaryBright
    }

    ColorOsLuminousCard(
        title = "散热档位",
        trailingHeader = if (connected) "拖动或轻点切换" else "未连接",
        enabled = connected,
        enableTouchGlow = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AnimatedContent(
                    targetState = if (connected) shown.label else "未连接",
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 3 }) togetherWith
                            fadeOut(tween(120))
                    },
                    label = "modeHeader",
                ) { label ->
                    ColorOsText(
                        text = label,
                        style = ColorOs.typography.pageTitle.copy(fontSize = 18.sp),
                        color = if (connected) accentStart else colors.textPrimary,
                    )
                }

                ColorOsText(
                    text = if (connected) shown.desc else "连接背夹后即可调节档位",
                    style = ColorOs.typography.subtitle,
                    color = colors.textSecondary,
                )
            }

            Spacer(Modifier.height(14.dp))

            ColorOsFluidSlider(
                labels = order.map { it.label },
                selectedIndex = currentIndex,
                enabled = connected,
                accentStart = accentStart,
                accentEnd = accentEnd,
                onPreviewIndex = { idx ->
                    previewIndex = idx
                    onPreviewMode(idx?.let { order[it] })
                },
                onCommitIndex = { idx ->
                    previewIndex = null
                    onMode(order[idx])
                    onPreviewMode(null)
                },
            )
        }
    }
}

/**
 * 基于硬件上报时间戳在本地做 1 秒平滑递减，解决 8 秒轮询间隔导致的倒计时停滞问题。
 */
@Composable
fun rememberLiveTimerSeconds(state: CoolerState, connected: Boolean): Int? {
    val base = if (connected) state.timerSeconds else null
    val anchor = state.timerUpdatedAtMs
    var nowMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(base, anchor, connected) {
        if (base == null || base <= 0) return@LaunchedEffect
        while (true) {
            nowMs = SystemClock.elapsedRealtime()
            delay(1000L)
        }
    }

    if (base == null) return null
    val elapsedSec = if (anchor > 0L) ((nowMs - anchor).coerceAtLeast(0L) / 1000L).toInt() else 0
    return (base - elapsedSec).coerceAtLeast(0)
}

fun timerLabel(seconds: Int?): String {
    if (seconds == null) return "未启用"
    val safe = seconds.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}
