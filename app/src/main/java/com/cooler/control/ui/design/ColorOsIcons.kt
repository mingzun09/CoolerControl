package com.cooler.control.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class ColorOsIconType {
    Back,
    ChevronRight,
    Check,
    Snowflake,
    Fan,
    Sparkles,
    Timer,
    Device,
    Bluetooth,
    Shield,
    FluidCloud,
    Update,
    ExternalLink,
    Warning,
    Settings,
    Refresh,
    Power,
}

/**
 * 极简圆润光学线性图标（ColorOS 17 圆头均匀描边体系，零额外图标库体积开销）。
 */
@Composable
fun ColorOsIcon(
    type: ColorOsIconType,
    tint: Color = ColorOs.colors.textPrimary,
    size: Dp = 20.dp,
    strokeWidth: Dp = 1.85.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val sw = strokeWidth.toPx()
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (type) {
            ColorOsIconType.Back -> drawBack(tint, stroke)
            ColorOsIconType.ChevronRight -> drawChevronRight(tint, stroke)
            ColorOsIconType.Check -> drawCheck(tint, stroke)
            ColorOsIconType.Snowflake -> drawSnowflake(tint, stroke)
            ColorOsIconType.Fan -> drawFan(tint, stroke)
            ColorOsIconType.Sparkles -> drawSparkles(tint, stroke)
            ColorOsIconType.Timer -> drawTimer(tint, stroke)
            ColorOsIconType.Device -> drawDevice(tint, stroke)
            ColorOsIconType.Bluetooth -> drawBluetooth(tint, stroke)
            ColorOsIconType.Shield -> drawShield(tint, stroke)
            ColorOsIconType.FluidCloud -> drawFluidCloud(tint, stroke)
            ColorOsIconType.Update -> drawUpdate(tint, stroke)
            ColorOsIconType.ExternalLink -> drawExternalLink(tint, stroke)
            ColorOsIconType.Warning -> drawWarning(tint, stroke)
            ColorOsIconType.Settings -> drawSettings(tint, stroke)
            ColorOsIconType.Refresh -> drawRefresh(tint, stroke)
            ColorOsIconType.Power -> drawPower(tint, stroke)
        }
    }
}

private fun DrawScope.drawBack(color: Color, stroke: Stroke) {
    val p = Path().apply {
        moveTo(size.width * 0.62f, size.height * 0.22f)
        lineTo(size.width * 0.34f, size.height * 0.50f)
        lineTo(size.width * 0.62f, size.height * 0.78f)
    }
    drawPath(p, color, style = stroke)
}

private fun DrawScope.drawChevronRight(color: Color, stroke: Stroke) {
    val p = Path().apply {
        moveTo(size.width * 0.38f, size.height * 0.24f)
        lineTo(size.width * 0.64f, size.height * 0.50f)
        lineTo(size.width * 0.38f, size.height * 0.76f)
    }
    drawPath(p, color, style = stroke)
}

private fun DrawScope.drawCheck(color: Color, stroke: Stroke) {
    val p = Path().apply {
        moveTo(size.width * 0.22f, size.height * 0.52f)
        lineTo(size.width * 0.42f, size.height * 0.72f)
        lineTo(size.width * 0.78f, size.height * 0.30f)
    }
    drawPath(p, color, style = stroke)
}

private fun DrawScope.drawSnowflake(color: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.38f
    for (i in 0 until 3) {
        rotate(i * 60f, Offset(cx, cy)) {
            drawLine(color, Offset(cx, cy - r), Offset(cx, cy + r), stroke.width, StrokeCap.Round)
            val b = r * 0.32f
            drawLine(color, Offset(cx, cy - r * 0.62f), Offset(cx - b * 0.7f, cy - r * 0.85f), stroke.width * 0.85f, StrokeCap.Round)
            drawLine(color, Offset(cx, cy - r * 0.62f), Offset(cx + b * 0.7f, cy - r * 0.85f), stroke.width * 0.85f, StrokeCap.Round)
            drawLine(color, Offset(cx, cy + r * 0.62f), Offset(cx - b * 0.7f, cy + r * 0.85f), stroke.width * 0.85f, StrokeCap.Round)
            drawLine(color, Offset(cx, cy + r * 0.62f), Offset(cx + b * 0.7f, cy + r * 0.85f), stroke.width * 0.85f, StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawFan(color: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.40f
    drawCircle(color, r * 0.24f, Offset(cx, cy), style = stroke)
    for (i in 0 until 4) {
        rotate(i * 90f, Offset(cx, cy)) {
            val blade = Path().apply {
                moveTo(cx, cy - r * 0.24f)
                cubicTo(cx - r * 0.38f, cy - r * 0.75f, cx + r * 0.12f, cy - r * 1.05f, cx + r * 0.34f, cy - r * 0.68f)
                cubicTo(cx + r * 0.45f, cy - r * 0.48f, cx + r * 0.22f, cy - r * 0.26f, cx + r * 0.20f, cy - r * 0.14f)
            }
            drawPath(blade, color, style = stroke)
        }
    }
}

private fun DrawScope.drawSparkles(color: Color, stroke: Stroke) {
    val cx = size.width * 0.46f
    val cy = size.height * 0.52f
    val r = size.minDimension * 0.34f
    val star = Path().apply {
        moveTo(cx, cy - r)
        quadraticTo(cx, cy, cx + r, cy)
        quadraticTo(cx, cy, cx, cy + r)
        quadraticTo(cx, cy, cx - r, cy)
        quadraticTo(cx, cy, cx, cy - r)
        close()
    }
    drawPath(star, color, style = stroke)
    val sx = size.width * 0.78f
    val sy = size.height * 0.24f
    val sr = size.minDimension * 0.12f
    drawLine(color, Offset(sx, sy - sr), Offset(sx, sy + sr), stroke.width * 0.9f, StrokeCap.Round)
    drawLine(color, Offset(sx - sr, sy), Offset(sx + sr, sy), stroke.width * 0.9f, StrokeCap.Round)
}

private fun DrawScope.drawTimer(color: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height * 0.55f
    val r = size.minDimension * 0.34f
    drawCircle(color, r, Offset(cx, cy), style = stroke)
    drawLine(color, Offset(cx - r * 0.38f, size.height * 0.14f), Offset(cx + r * 0.38f, size.height * 0.14f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(cx, cy), Offset(cx, cy - r * 0.52f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(cx, cy), Offset(cx + r * 0.38f, cy + r * 0.22f), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawDevice(color: Color, stroke: Stroke) {
    val padX = size.width * 0.20f
    val padY = size.height * 0.14f
    val w = size.width - padX * 2f
    val h = size.height - padY * 2f
    drawRoundRect(
        color = color,
        topLeft = Offset(padX, padY),
        size = Size(w, h),
        cornerRadius = CornerRadius(size.minDimension * 0.18f),
        style = stroke,
    )
    drawCircle(color, size.minDimension * 0.12f, Offset(size.width / 2f, size.height * 0.44f), style = stroke)
    drawLine(
        color,
        Offset(size.width * 0.38f, size.height * 0.72f),
        Offset(size.width * 0.62f, size.height * 0.72f),
        stroke.width,
        StrokeCap.Round,
    )
}

private fun DrawScope.drawBluetooth(color: Color, stroke: Stroke) {
    val cx = size.width * 0.48f
    val top = size.height * 0.16f
    val bot = size.height * 0.84f
    val mid = size.height * 0.50f
    val right = size.width * 0.74f
    val left = size.width * 0.26f
    val p = Path().apply {
        moveTo(left, size.height * 0.34f)
        lineTo(right, size.height * 0.66f)
        lineTo(cx, bot)
        lineTo(cx, top)
        lineTo(right, size.height * 0.34f)
        lineTo(left, size.height * 0.66f)
    }
    drawPath(p, color, style = stroke)
    // center anchor
    drawCircle(color, stroke.width * 0.3f, Offset(cx, mid))
}

private fun DrawScope.drawShield(color: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val p = Path().apply {
        moveTo(cx, size.height * 0.14f)
        lineTo(size.width * 0.82f, size.height * 0.26f)
        lineTo(size.width * 0.82f, size.height * 0.50f)
        cubicTo(size.width * 0.82f, size.height * 0.70f, cx + size.width * 0.16f, size.height * 0.82f, cx, size.height * 0.88f)
        cubicTo(cx - size.width * 0.16f, size.height * 0.82f, size.width * 0.18f, size.height * 0.70f, size.width * 0.18f, size.height * 0.50f)
        lineTo(size.width * 0.18f, size.height * 0.26f)
        close()
    }
    drawPath(p, color, style = stroke)
    val check = Path().apply {
        moveTo(size.width * 0.36f, size.height * 0.50f)
        lineTo(size.width * 0.47f, size.height * 0.61f)
        lineTo(size.width * 0.66f, size.height * 0.40f)
    }
    drawPath(check, color, style = stroke)
}

private fun DrawScope.drawFluidCloud(color: Color, stroke: Stroke) {
    val w = size.width * 0.78f
    val h = size.height * 0.38f
    val left = (size.width - w) / 2f
    val top = (size.height - h) / 2f
    drawRoundRect(
        color = color,
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(h / 2f),
        style = stroke,
    )
    drawCircle(color, h * 0.20f, Offset(left + h * 0.52f, size.height / 2f))
    drawLine(
        color,
        Offset(left + h * 0.95f, size.height / 2f),
        Offset(left + w - h * 0.45f, size.height / 2f),
        stroke.width,
        StrokeCap.Round,
    )
}

private fun DrawScope.drawUpdate(color: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val p = Path().apply {
        moveTo(cx, size.height * 0.72f)
        lineTo(cx, size.height * 0.20f)
        moveTo(size.width * 0.30f, size.height * 0.40f)
        lineTo(cx, size.height * 0.20f)
        lineTo(size.width * 0.70f, size.height * 0.40f)
    }
    drawPath(p, color, style = stroke)
    drawLine(
        color,
        Offset(size.width * 0.24f, size.height * 0.82f),
        Offset(size.width * 0.76f, size.height * 0.82f),
        stroke.width,
        StrokeCap.Round,
    )
}

private fun DrawScope.drawExternalLink(color: Color, stroke: Stroke) {
    val p = Path().apply {
        moveTo(size.width * 0.54f, size.height * 0.20f)
        lineTo(size.width * 0.80f, size.height * 0.20f)
        lineTo(size.width * 0.80f, size.height * 0.46f)
        moveTo(size.width * 0.80f, size.height * 0.20f)
        lineTo(size.width * 0.44f, size.height * 0.56f)
    }
    drawPath(p, color, style = stroke)
    val box = Path().apply {
        moveTo(size.width * 0.72f, size.height * 0.58f)
        lineTo(size.width * 0.72f, size.height * 0.78f)
        lineTo(size.width * 0.22f, size.height * 0.78f)
        lineTo(size.width * 0.22f, size.height * 0.28f)
        lineTo(size.width * 0.42f, size.height * 0.28f)
    }
    drawPath(box, color, style = stroke)
}

private fun DrawScope.drawWarning(color: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val p = Path().apply {
        moveTo(cx, size.height * 0.16f)
        lineTo(size.width * 0.86f, size.height * 0.82f)
        lineTo(size.width * 0.14f, size.height * 0.82f)
        close()
    }
    drawPath(p, color, style = stroke)
    drawLine(color, Offset(cx, size.height * 0.42f), Offset(cx, size.height * 0.60f), stroke.width, StrokeCap.Round)
    drawCircle(color, stroke.width * 0.65f, Offset(cx, size.height * 0.71f))
}

private fun DrawScope.drawSettings(color: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.18f
    drawCircle(color, r, Offset(cx, cy), style = stroke)
    val outer = size.minDimension * 0.36f
    for (i in 0 until 6) {
        val a = i * (PI / 3.0)
        val x1 = cx + (outer * 0.72f * cos(a)).toFloat()
        val y1 = cy + (outer * 0.72f * sin(a)).toFloat()
        val x2 = cx + (outer * cos(a)).toFloat()
        val y2 = cy + (outer * sin(a)).toFloat()
        drawLine(color, Offset(x1, y1), Offset(x2, y2), stroke.width, StrokeCap.Round)
    }
}

private fun DrawScope.drawRefresh(color: Color, stroke: Stroke) {
    val pad = size.minDimension * 0.20f
    drawArc(
        color = color,
        startAngle = -50f,
        sweepAngle = 290f,
        useCenter = false,
        topLeft = Offset(pad, pad),
        size = Size(size.width - pad * 2f, size.height - pad * 2f),
        style = stroke,
    )
    val arrow = Path().apply {
        moveTo(size.width * 0.68f, size.height * 0.16f)
        lineTo(size.width * 0.82f, size.height * 0.30f)
        lineTo(size.width * 0.64f, size.height * 0.34f)
    }
    drawPath(arrow, color, style = stroke)
}

private fun DrawScope.drawPower(color: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val pad = size.minDimension * 0.20f
    drawArc(
        color = color,
        startAngle = -55f,
        sweepAngle = 290f,
        useCenter = false,
        topLeft = Offset(pad, pad),
        size = Size(size.width - pad * 2f, size.height - pad * 2f),
        style = stroke,
    )
    drawLine(
        color,
        Offset(cx, size.height * 0.14f),
        Offset(cx, size.height * 0.46f),
        stroke.width,
        StrokeCap.Round,
    )
}
