package com.cooler.control.ui.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * ColorOS 17「流体动效 + 柔性反馈」物理阻尼参数。
 */
object ColorOsMotion {
    /** 柔性按压回弹（按钮、卡片、列表项） */
    fun <T> flexibleSpring() = spring<T>(
        dampingRatio = 0.58f,
        stiffness = 520f,
    )

    /** 流体形态过渡（浮岛指示器、状态切换、流体云展开） */
    fun <T> fluidSpring() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = 380f,
    )

    /** 轻盈微回弹（开关、单选勾） */
    fun <T> snappySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = 620f,
    )
}

/**
 * ColorOS 17 柔性按压反馈：按下时微缩并带阻尼回弹，强化触控确认感。
 */
fun Modifier.flexiblePress(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.972f,
    enabled: Boolean = true,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = ColorOsMotion.flexibleSpring(),
        label = "flexibleScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * ColorOS 17 凝光触控跟随效果：指尖落下处绽放柔和径向光晕，抬手后自然弥散消散。
 */
fun Modifier.luminousTouchGlow(
    glowColor: Color? = null,
    enabled: Boolean = true,
): Modifier = composed {
    if (!enabled) return@composed this
    val resolvedColor = glowColor ?: ColorOs.colors.touchGlow
    var touchPoint by remember { mutableStateOf(Offset.Unspecified) }
    val alphaAnim = remember { Animatable(0f) }
    val radiusFactor = remember { Animatable(0.45f) }
    val scope = rememberCoroutineScope()

    this
        .pointerInput(enabled) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                touchPoint = down.position
                scope.launch {
                    alphaAnim.snapTo(0.85f)
                    radiusFactor.snapTo(0.35f)
                    radiusFactor.animateTo(1.05f, tween(280))
                }
                waitForUpOrCancellation()
                scope.launch {
                    alphaAnim.animateTo(0f, tween(340))
                }
            }
        }
        .drawWithContent {
            drawContent()
            val a = alphaAnim.value
            if (a > 0.01f && touchPoint != Offset.Unspecified) {
                val r = (size.maxDimension * 0.65f * radiusFactor.value).coerceAtLeast(1f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            resolvedColor.copy(alpha = resolvedColor.alpha * a),
                            Color.Transparent,
                        ),
                        center = touchPoint,
                        radius = r,
                    ),
                )
            }
        }
}

/**
 * 卡片入场交错动效（仅首屏入场一次，阻尼流体上浮）。
 */
@Composable
fun ColorOsStaggeredEntrance(
    index: Int,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (index > 0) delay(36L * index)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)) + slideInVertically(
            animationSpec = ColorOsMotion.fluidSpring(),
            initialOffsetY = { it / 12 },
        ),
    ) {
        content()
    }
}

/**
 * 凝光扫边动效：trigger 递增时沿圆角边框流光扫过一次（用于设备连接成功时刻）。
 */
@Composable
fun ColorOsSweepGlowBorder(
    trigger: Int,
    color: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            anim.snapTo(0f)
            anim.animateTo(1f, tween(durationMillis = 920, easing = LinearEasing))
        }
    }
    val progress = anim.value
    if (progress <= 0f || progress >= 1f) return

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val x = -w * 0.7f + progress * w * 2.4f
        val brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, color.copy(alpha = 0.92f), Color.Transparent),
            start = Offset(x, 0f),
            end = Offset(x + w * 0.65f, h),
        )
        drawRoundRect(
            brush = brush,
            cornerRadius = CornerRadius(cornerRadius.toPx()),
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}
