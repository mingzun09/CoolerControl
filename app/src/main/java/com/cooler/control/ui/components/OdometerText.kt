package com.cooler.control.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.cooler.control.ui.design.ColorOsMotion

/**
 * ColorOS 17 弹性数字滚轮：
 * - 按“右对齐位权（个/十/百位）”键控槽位，解决 10→9 或 -→15 时的错位跳动隐患
 * - 采用流体弹簧曲线滚动，非数字字符静态居中显示
 */
@Composable
fun OdometerText(
    text: String,
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight = FontWeight.SemiBold,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val style = remember(fontSize, color, fontWeight) {
        TextStyle(color = color, fontSize = fontSize, fontWeight = fontWeight)
    }
    val metric = remember(style) { measurer.measure("0", style) }
    val density = LocalDensity.current
    val rowHeightDp = with(density) { metric.size.height.toDp() }
    val colWidthDp = with(density) { metric.size.width.toDp() } * 1.04f

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        val len = text.length
        text.forEachIndexed { idx, ch ->
            // 从右侧计算位权作为 key：数字位数变化时个位槽位稳定不漂移
            val slotKey = if (ch.isDigit()) "digit_${len - 1 - idx}" else "sym_${idx}_$ch"
            key(slotKey) {
                if (ch.isDigit()) {
                    DigitWheel(
                        digit = ch.digitToInt(),
                        rowHeightDp = rowHeightDp,
                        colWidthDp = colWidthDp,
                        style = style,
                        measurer = measurer,
                    )
                } else {
                    Box(
                        modifier = Modifier.height(rowHeightDp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(text = ch.toString(), style = style)
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitWheel(
    digit: Int,
    rowHeightDp: Dp,
    colWidthDp: Dp,
    style: TextStyle,
    measurer: TextMeasurer,
) {
    val density = LocalDensity.current
    val rowHeightPx = with(density) { rowHeightDp.toPx() }
    val colWidthPx = with(density) { colWidthDp.toPx() }
    val digits = remember(style) { (0..9).map { measurer.measure(it.toString(), style) } }

    val anim = remember { Animatable(digit.toFloat()) }
    LaunchedEffect(digit) {
        anim.animateTo(
            targetValue = digit.toFloat(),
            animationSpec = ColorOsMotion.fluidSpring(),
        )
    }

    Canvas(
        modifier = Modifier
            .width(colWidthDp)
            .height(rowHeightDp)
            .clipToBounds(),
    ) {
        val offsetY = -anim.value * rowHeightPx
        digits.forEachIndexed { i, layout ->
            val top = offsetY + i * rowHeightPx + (rowHeightPx - layout.size.height) / 2f
            if (top + layout.size.height >= 0f && top <= size.height) {
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset((colWidthPx - layout.size.width) / 2f, top),
                )
            }
        }
    }
}
