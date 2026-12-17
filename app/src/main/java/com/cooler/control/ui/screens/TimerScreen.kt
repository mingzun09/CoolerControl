package com.cooler.control.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cooler.control.ble.ConnectionState
import com.cooler.control.ble.CoolerState
import com.cooler.control.ui.components.OdometerText
import com.cooler.control.ui.design.ColorOs
import com.cooler.control.ui.design.ColorOsButtonStyle
import com.cooler.control.ui.design.ColorOsDivider
import com.cooler.control.ui.design.ColorOsIconType
import com.cooler.control.ui.design.ColorOsLuminousCard
import com.cooler.control.ui.design.ColorOsMotion
import com.cooler.control.ui.design.ColorOsNoticeBanner
import com.cooler.control.ui.design.ColorOsPillButton
import com.cooler.control.ui.design.ColorOsRadioRow
import com.cooler.control.ui.design.ColorOsText
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TimerScreen(
    state: CoolerState,
    onPick: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ColorOs.colors
    val connected = state.connection == ConnectionState.CONNECTED
    val liveSeconds = rememberLiveTimerSeconds(state, connected)
    val totalSeconds = state.timerTotalSeconds?.coerceAtLeast(1) ?: liveSeconds?.coerceAtLeast(1) ?: 1

    val targetProgress = if (liveSeconds != null && connected) {
        (liveSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = ColorOsMotion.fluidSpring(),
        label = "timerRingProgress",
    )

    val options = listOf(
        Triple("不自动关闭", "持续散热直至手动断开或拔电", null),
        Triple("30 分钟", "适合单局竞技或短时降温", 30 * 60),
        Triple("1 小时", "常规游戏与影音场景推荐", 60 * 60),
        Triple("2 小时", "长时续航，防止忘记关闭背夹", 2 * 60 * 60),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 112.dp),
    ) {
        if (!connected) {
            ColorOsNoticeBanner(
                text = "背夹未连接，定时关闭功能需在连接后启用。",
                tint = colors.warning,
                icon = ColorOsIconType.Timer,
                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
            )
        }

        // ColorOS 17 凝光倒计时环卡片
        ColorOsLuminousCard(
            title = "倒计时状态",
            trailingHeader = if (liveSeconds != null) "运行中" else "未启用",
            enabled = connected,
            enableTouchGlow = false,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier.size(176.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sw = 11.dp.toPx()
                        val pad = sw / 2f + 4.dp.toPx()
                        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                        val topLeft = Offset(pad, pad)

                        // 轨道底环
                        drawArc(
                            color = colors.sliderTrack,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = sw, cap = StrokeCap.Round),
                        )

                        if (progress > 0.005f) {
                            val sweep = 360f * progress
                            // 凝光进度弧
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(colors.primary, colors.iceAccent, colors.primaryBright, colors.primary),
                                ),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = sw, cap = StrokeCap.Round),
                            )

                            // 末端光点
                            val endRad = Math.toRadians((-90f + sweep).toDouble())
                            val r = arcSize.width / 2f
                            val tipX = size.width / 2f + (r * cos(endRad)).toFloat()
                            val tipY = size.height / 2f + (r * sin(endRad)).toFloat()
                            drawCircle(
                                color = Color.White,
                                radius = sw * 0.28f,
                                center = Offset(tipX, tipY),
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ColorOsText(
                            text = if (liveSeconds != null) "剩余时间" else "自动关闭",
                            style = ColorOs.typography.caption,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.height(4.dp))
                        if (liveSeconds != null) {
                            OdometerText(
                                text = timerLabel(liveSeconds),
                                fontSize = 26.sp,
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            ColorOsText(
                                text = "未开启",
                                style = ColorOs.typography.pageTitle.copy(fontSize = 22.sp),
                                color = colors.textTertiary,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                ColorOsText(
                    text = if (liveSeconds != null) {
                        "本地每秒平滑递减，并每 8 秒与背夹硬件校准"
                    } else {
                        "选择下方预设后，到时背夹将自动停止制冷"
                    },
                    style = ColorOs.typography.subtitle,
                    color = colors.textSecondary,
                )

                if (connected && liveSeconds != null) {
                    Spacer(Modifier.height(14.dp))
                    ColorOsPillButton(
                        text = "取消定时",
                        onClick = { onPick(null) },
                        style = ColorOsButtonStyle.Danger,
                        compact = true,
                    )
                }
            }
        }

        // 定时预设选项（修复原版倒计时 1 秒后即失去选中态的问题）
        ColorOsLuminousCard(
            title = "到时自动关闭",
            enabled = connected,
        ) {
            options.forEachIndexed { idx, (label, desc, seconds) ->
                if (idx > 0) ColorOsDivider()
                val isSelected = when {
                    !connected -> false
                    seconds == null -> liveSeconds == null
                    else -> liveSeconds != null && (state.timerTotalSeconds == seconds || liveSeconds == seconds)
                }
                ColorOsRadioRow(
                    title = label,
                    summary = desc,
                    selected = isSelected,
                    enabled = connected,
                    onClick = { onPick(seconds) },
                )
            }
        }
    }
}
