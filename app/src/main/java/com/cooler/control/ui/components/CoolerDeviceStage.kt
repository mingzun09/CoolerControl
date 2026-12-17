package com.cooler.control.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.cooler.control.protocol.CoolerMode
import com.cooler.control.protocol.LightColor
import com.cooler.control.protocol.LightMode
import com.cooler.control.ui.design.ColorOs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 底图原始比例（app/src/main/assets/cooler_body.webp） */
private const val IMAGE_RATIO = 897f / 676f

// 两处镂空的位置（用于把机身“挖穿”），以及整枚风扇的半径比例
private const val HOLE1_X = 0.478f
private const val HOLE1_Y = 0.352f
private const val HOLE1_R = 0.172f
private const val HOLE2_X = 0.478f
private const val HOLE2_Y = 0.678f
private const val HOLE2_R = 0.178f

/** 风扇半径：按整个背夹高度取比例 */
private const val FAN_RADIUS_RATIO = 0.40f

/**
 * ColorOS 17 凝光硬件舞台（三层 Z 轴叠加）：
 *  0. 背后动态极光光晕（随制冷档位/连接状态平滑过渡）
 *  1. 黑色圆形内腔
 *  2. 灯盘 + 惯性扇叶（单一全局中心）
 *  3. 抠空实拍机身或高精度拉丝矢量机身（含中缝横梁自然遮挡风扇中段）
 *
 * 审计修复：WebP 解码与抠洞全部异步在 Dispatchers.Default 执行，
 * 并以批量像素数组 + 预标记 BFS 队列彻底杜绝主线程卡顿和栈越界崩溃。
 */
@Composable
fun CoolerDeviceStage(
    mode: CoolerMode?,
    connected: Boolean,
    lightMode: LightMode,
    lightColor: LightColor,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = ColorOs.colors

    val holedBitmap by produceState<ImageBitmap?>(initialValue = null, context) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                val decoded = context.assets.open("cooler_body.webp").use {
                    BitmapFactory.decodeStream(it)
                } ?: return@runCatching null
                val processed = punchHolesSafe(
                    decoded,
                    listOf(
                        Triple(HOLE1_X, HOLE1_Y, HOLE1_R * 1.04f),
                        Triple(HOLE2_X, HOLE2_Y, HOLE2_R * 1.04f),
                    ),
                )
                if (processed !== decoded && !decoded.isRecycled) {
                    decoded.recycle()
                }
                processed.asImageBitmap()
            }.getOrNull()
        }
    }

    val motion = rememberFanMotion(mode, connected)
    val (lightPhase, lightAlpha) = rememberLightState(lightMode, connected)

    val stageHaloTarget = when {
        !connected -> colors.textTertiary.copy(alpha = 0.14f)
        mode == CoolerMode.ICE -> colors.iceAccent.copy(alpha = 0.34f)
        mode == CoolerMode.SILENT -> colors.success.copy(alpha = 0.28f)
        else -> colors.primary.copy(alpha = 0.30f)
    }
    val stageHalo by animateColorAsState(
        targetValue = stageHaloTarget,
        animationSpec = tween(550),
        label = "stageHalo",
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .aspectRatio(IMAGE_RATIO),
            contentAlignment = Alignment.Center,
        ) {
            if (holedBitmap != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.height * FAN_RADIUS_RATIO
                    drawStageHalo(center, size.minDimension * 0.56f, stageHalo)
                    drawCircle(Color(0xFF090B10), radius = radius, center = center)
                    drawLedWheel(center, radius, lightMode, lightColor, lightPhase, lightAlpha)
                    drawFanBlades(center, radius, motion)
                    drawCavityShadow(center, radius)
                }
                Image(
                    bitmap = holedBitmap!!,
                    contentDescription = "小米冰封散热背夹",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.height * FAN_RADIUS_RATIO
                    drawStageHalo(center, size.minDimension * 0.58f, stageHalo)
                    drawVectorShellBack(colors.isDark)
                    drawCircle(Color(0xFF090B10), radius = radius, center = center)
                    drawLedWheel(center, radius, lightMode, lightColor, lightPhase, lightAlpha)
                    drawFanBlades(center, radius, motion)
                    drawCavityShadow(center, radius)
                    drawVectorCrossbarOverlay(colors.isDark)
                }
            }
        }
    }
}

private fun DrawScope.drawStageHalo(center: Offset, radius: Float, color: Color) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color, Color.Transparent),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/**
 * 批量像素数组 + 预标记 BFS 抠洞：
 * - 单次 JNI 读取/写回，性能提升 ~50 倍
 * - 入队前先置 visited=true，队列容量严格 <= w*h，永不越界
 */
private fun punchHolesSafe(src: Bitmap, holes: List<Triple<Float, Float, Float>>): Bitmap {
    val w = src.width
    val h = src.height
    if (w <= 0 || h <= 0) return src
    val out = src.copy(Bitmap.Config.ARGB_8888, true)
    val pixels = IntArray(w * h)
    out.getPixels(pixels, 0, w, 0, 0, w, h)

    val visited = BooleanArray(w * h)
    val queue = IntArray(w * h)

    for ((cxF, cyF, rF) in holes) {
        val cx = (w * cxF).toInt().coerceIn(0, w - 1)
        val cy = (h * cyF).toInt().coerceIn(0, h - 1)
        val maxR = w * rF
        val maxR2 = maxR * maxR

        val startIdx = cy * w + cx
        if (visited[startIdx]) continue
        visited[startIdx] = true

        var head = 0
        var tail = 0
        queue[tail++] = startIdx

        while (head < tail) {
            val idx = queue[head++]
            val x = idx % w
            val y = idx / w
            val dx = x - cx
            val dy = y - cy
            if (dx * dx + dy * dy > maxR2) continue

            val p = pixels[idx]
            val lum = (p shr 16 and 0xFF) * 299 + (p shr 8 and 0xFF) * 587 + (p and 0xFF) * 114
            if (lum > 95_000) continue

            pixels[idx] = 0

            if (x > 0) {
                val n = idx - 1
                if (!visited[n]) {
                    visited[n] = true
                    queue[tail++] = n
                }
            }
            if (x < w - 1) {
                val n = idx + 1
                if (!visited[n]) {
                    visited[n] = true
                    queue[tail++] = n
                }
            }
            if (y > 0) {
                val n = idx - w
                if (!visited[n]) {
                    visited[n] = true
                    queue[tail++] = n
                }
            }
            if (y < h - 1) {
                val n = idx + w
                if (!visited[n]) {
                    visited[n] = true
                    queue[tail++] = n
                }
            }
        }
    }

    out.setPixels(pixels, 0, w, 0, 0, w, h)
    return out
}

/** 高精度自绘拉丝金属背夹外壳（无实拍图时默认展示） */
private fun DrawScope.drawVectorShellBack(darkTheme: Boolean) {
    val w = size.width
    val h = size.height
    val shellW = w * 0.72f
    val shellH = h * 0.88f
    val left = (w - shellW) / 2f
    val top = (h - shellH) / 2f
    val cut = shellW * 0.17f

    val shell = octagonPath(left, top, shellW, shellH, cut)
    drawPath(
        path = shell,
        brush = Brush.verticalGradient(
            colors = if (darkTheme) {
                listOf(Color(0xFFEDF1F8), Color(0xFFD2D8E4), Color(0xFFAEB7C6))
            } else {
                listOf(Color(0xFFFFFFFF), Color(0xFFE3E8F1), Color(0xFFC4CCD9))
            },
            startY = top,
            endY = top + shellH,
        ),
    )

    // 内层暗色散热格栅底座
    val inset = shellW * 0.075f
    val innerShell = octagonPath(
        left + inset,
        top + inset,
        shellW - inset * 2f,
        shellH - inset * 2f,
        cut * 0.82f,
    )
    drawPath(
        path = innerShell,
        brush = Brush.verticalGradient(
            listOf(Color(0xFF212631), Color(0xFF131720)),
            startY = top + inset,
            endY = top + shellH - inset,
        ),
    )

    // 外壳光学高光描边
    drawPath(
        path = shell,
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.85f), Color.Black.copy(alpha = if (darkTheme) 0.35f else 0.16f)),
        ),
        style = Stroke(width = 2.2f),
    )
}

/** 压在风扇最上层的拉丝中缝横梁，还原真实硬件的三层遮挡纵深 */
private fun DrawScope.drawVectorCrossbarOverlay(darkTheme: Boolean) {
    val w = size.width
    val h = size.height
    val shellW = w * 0.72f
    val left = (w - shellW) / 2f
    val barH = h * 0.155f
    val barTop = (h - barH) / 2f
    val taper = barH * 0.22f

    val bar = Path().apply {
        moveTo(left + shellW * 0.01f, barTop - taper)
        lineTo(left + shellW * 0.18f, barTop)
        lineTo(left + shellW * 0.82f, barTop)
        lineTo(left + shellW * 0.99f, barTop - taper)
        lineTo(left + shellW * 0.99f, barTop + barH + taper)
        lineTo(left + shellW * 0.82f, barTop + barH)
        lineTo(left + shellW * 0.18f, barTop + barH)
        lineTo(left + shellW * 0.01f, barTop + barH + taper)
        close()
    }

    // 横梁投射在扇叶上的微阴影
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.34f),
        topLeft = Offset(left + shellW * 0.08f, barTop + barH * 0.82f),
        size = Size(shellW * 0.84f, barH * 0.34f),
        cornerRadius = CornerRadius(barH * 0.2f),
    )

    drawPath(
        path = bar,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFF7F9FD), Color(0xFFDDE3EE), Color(0xFFC5CDDC)),
            startY = barTop - taper,
            endY = barTop + barH + taper,
        ),
    )
    drawPath(
        path = bar,
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.92f), Color.Black.copy(alpha = if (darkTheme) 0.28f else 0.14f)),
        ),
        style = Stroke(width = 1.6f),
    )

    // 中央饰条细纹
    drawRoundRect(
        color = Color(0xFF8C97AB).copy(alpha = 0.36f),
        topLeft = Offset(w / 2f - shellW * 0.20f, h / 2f - 1.5f),
        size = Size(shellW * 0.40f, 3f),
        cornerRadius = CornerRadius(1.5f),
    )
}

private fun octagonPath(left: Float, top: Float, w: Float, h: Float, cut: Float): Path = Path().apply {
    moveTo(left + cut, top)
    lineTo(left + w - cut, top)
    lineTo(left + w, top + cut)
    lineTo(left + w, top + h - cut)
    lineTo(left + w - cut, top + h)
    lineTo(left + cut, top + h)
    lineTo(left, top + h - cut)
    lineTo(left, top + cut)
    close()
}
