package com.cooler.control.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.cooler.control.protocol.LightColor
import com.cooler.control.protocol.LightMode
import kotlin.math.PI
import kotlin.math.sin

/**
 * 唯一灯效取色引擎：主页风扇灯盘与灯效预览页共用同一套算法与色板，
 * 消除此前 FanMotor 与 LightEffect 配色不一致的问题。
 */
object LightEffect {

    /** 返回 (色相颜色, 局部亮度 0..1) */
    fun sample(
        mode: LightMode,
        scheme: LightColor,
        t: Float,
        phase: Float,
    ): Pair<Color, Float> = when (mode) {
        LightMode.OFF -> Color.Transparent to 0f
        LightMode.ALWAYS_ON -> schemeColor(scheme, t) to 1f
        LightMode.BREATH -> {
            val breath = 0.22f + 0.78f * (0.5f + 0.5f * sin(phase * 2.0 * PI).toFloat())
            schemeColor(scheme, t) to breath
        }
        LightMode.FLOW -> {
            val dist = (phase - t + 1f) % 1f
            val tail = (1f - dist).coerceIn(0f, 1f)
            val intensity = 0.16f + 0.84f * (tail * tail * tail)
            val flowHue = ((t * 0.40f + phase) % 1f) * 360f
            val base = schemeColor(scheme, t)
            lerp(Color.hsv(flowHue, 0.86f, 1f), base, 0.38f) to intensity
        }
        LightMode.RAINBOW -> {
            val hue = ((t + phase) % 1f) * 360f
            Color.hsv(hue, 0.90f, 1f) to 1f
        }
    }

    /** 预览条使用的合成色（已乘亮度） */
    fun previewColorAt(mode: LightMode, scheme: LightColor, t: Float, phase: Float): Color {
        if (mode == LightMode.OFF) return Color.Transparent
        val (base, intensity) = sample(mode, scheme, t, phase)
        return Color(
            red = base.red * intensity,
            green = base.green * intensity,
            blue = base.blue * intensity,
            alpha = 1f,
        )
    }

    /** 配色：单色（ColorOS 冰川蓝）/ 三色（流光三原色）/ 彩色（全光谱） */
    fun schemeColor(scheme: LightColor, t: Float): Color = when (scheme) {
        LightColor.SINGLE -> Color(0xFF1E96FF)
        LightColor.THREE -> when ((t * 3f).toInt().coerceIn(0, 2)) {
            0 -> Color(0xFFFF3B6B)
            1 -> Color(0xFF00E096)
            else -> Color(0xFF2B8DFF)
        }
        LightColor.COLORFUL -> Color.hsv((t % 1f) * 360f, 0.86f, 1f)
    }

    /** 仅动态灯效需要持续帧驱动，静态模式（关闭 / 常亮）零帧耗电 */
    fun isAnimated(mode: LightMode): Boolean = when (mode) {
        LightMode.FLOW, LightMode.RAINBOW, LightMode.BREATH -> true
        LightMode.OFF, LightMode.ALWAYS_ON -> false
    }

    fun cycleDurationMs(mode: LightMode): Int = when (mode) {
        LightMode.FLOW -> 1900
        LightMode.RAINBOW -> 3600
        LightMode.BREATH -> 2800
        LightMode.OFF, LightMode.ALWAYS_ON -> 3000
    }
}

/**
 * 按需驱动的灯效相位状态：静态灯效下不启动 InfiniteTransition，避免无谓重绘与耗电。
 */
@Composable
fun rememberLightPhase(mode: LightMode): State<Float> {
    if (!LightEffect.isAnimated(mode)) {
        return remember { mutableFloatStateOf(0f) }
    }
    val transition = rememberInfiniteTransition(label = "rgbPhase")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = LightEffect.cycleDurationMs(mode), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "lightPhase",
    )
}
