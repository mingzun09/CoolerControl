package com.cooler.control.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cooler.control.protocol.LightColor
import com.cooler.control.protocol.LightMode
import com.cooler.control.ui.design.ColorOs

/**
 * ColorOS 17 凝光灯效光谱预览器：
 * - 深邃光学腔体基底 + 24 段发光胶囊灯珠 + 底部柔光倒影
 * - 与主页风扇灯盘共用同一套 LightEffect 取色引擎
 */
@Composable
fun LightStripPreview(
    mode: LightMode,
    color: LightColor,
    modifier: Modifier = Modifier,
) {
    val phase by rememberLightPhase(mode)
    val colors = ColorOs.colors
    val shape = ColorOs.shapes.cardInner

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E121B), Color(0xFF090C12)),
                ),
            )
            .border(
                width = 0.8.dp,
                color = if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f),
                shape = shape,
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        val segments = 24
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gap = 4.dp.toPx()
            val segW = (size.width - gap * (segments - 1)) / segments
            val barH = size.height * 0.78f
            val topY = (size.height - barH) / 2f

            // 柔光环境光晕层
            if (mode != LightMode.OFF) {
                val (midColor, midInt) = LightEffect.sample(mode, color, 0.5f, phase)
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(midColor.copy(alpha = 0.28f * midInt), Color.Transparent),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.width * 0.65f,
                    ),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    blendMode = BlendMode.Plus,
                )
            }

            for (i in 0 until segments) {
                val x = i * (segW + gap)
                val t = i / (segments - 1f)
                val c = if (mode == LightMode.OFF) {
                    Color(0xFF232834)
                } else {
                    LightEffect.previewColorAt(mode, color, t, phase)
                }
                // 外扩散柔晕
                if (mode != LightMode.OFF) {
                    drawRoundRect(
                        color = c.copy(alpha = 0.28f),
                        topLeft = Offset(x - 1.5.dp.toPx(), topY - 3.dp.toPx()),
                        size = Size(segW + 3.dp.toPx(), barH + 6.dp.toPx()),
                        cornerRadius = CornerRadius((segW + 3.dp.toPx()) / 2f),
                        blendMode = BlendMode.Plus,
                    )
                }
                // 实体灯柱
                drawRoundRect(
                    color = c,
                    topLeft = Offset(x, topY),
                    size = Size(segW, barH),
                    cornerRadius = CornerRadius(segW / 2f),
                )
                // 内部高光细丝
                if (mode != LightMode.OFF) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.25f),
                        topLeft = Offset(x + segW * 0.28f, topY + barH * 0.12f),
                        size = Size(segW * 0.44f, barH * 0.76f),
                        cornerRadius = CornerRadius(segW * 0.22f),
                    )
                }
            }
        }
    }
}
