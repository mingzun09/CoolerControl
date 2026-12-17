package com.cooler.control.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cooler.control.ble.CoolerState
import com.cooler.control.protocol.CoolerMode
import com.cooler.control.protocol.TempFeeling
import com.cooler.control.ui.design.ColorOs
import com.cooler.control.ui.design.ColorOsIcon
import com.cooler.control.ui.design.ColorOsIconType
import com.cooler.control.ui.design.ColorOsMotion
import com.cooler.control.ui.design.ColorOsText
import com.cooler.control.ui.design.flexiblePress

/**
 * ColorOS 17 流体云（Fluid Cloud）连接胶囊：
 * - 连接成功时从顶部以弹性凝光胶囊形态滑入
 * - 实时呈现背夹温度、体感状态，并内置「切模式」快捷胶囊按钮
 */
@Composable
fun ConnectFluidCloud(
    visible: Boolean,
    state: CoolerState,
    onCycleMode: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(ColorOsMotion.fluidSpring()) { -it } +
                fadeIn(tween(200)) +
                scaleIn(ColorOsMotion.fluidSpring(), initialScale = 0.88f),
            exit = slideOutVertically(tween(220)) { -it / 2 } +
                fadeOut(tween(170)) +
                scaleOut(tween(200), targetScale = 0.94f),
        ) {
            FluidCloudCard(state = state, onCycleMode = onCycleMode, onDismiss = onDismiss)
        }
    }
}

@Composable
private fun FluidCloudCard(
    state: CoolerState,
    onCycleMode: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ColorOs.colors
    val temp = state.temperature
    val modeColor = when (state.mode) {
        CoolerMode.ICE -> colors.iceAccent
        CoolerMode.SILENT -> colors.success
        else -> colors.primary
    }
    val shape = ColorOs.shapes.island
    val cardInteraction = remember { MutableInteractionSource() }
    val chipInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .flexiblePress(cardInteraction, pressedScale = 0.985f)
            .shadow(
                elevation = if (colors.isDark) 24.dp else 18.dp,
                shape = shape,
                ambientColor = colors.shadowColor,
                spotColor = colors.shadowColor,
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(colors.surfaceElevated, colors.islandSurface)),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(colors.borderHighlight, modeColor.copy(alpha = 0.28f))),
                shape = shape,
            )
            .clickable(interactionSource = cardInteraction, indication = null, onClick = onDismiss)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 左侧凝光雪花徽标
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.linearGradient(
                        listOf(modeColor.copy(alpha = 0.24f), colors.primaryBright.copy(alpha = 0.12f)),
                    ),
                )
                .border(0.75.dp, modeColor.copy(alpha = 0.35f), RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center,
        ) {
            ColorOsIcon(type = ColorOsIconType.Snowflake, tint = modeColor, size = 20.dp)
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            ColorOsText(
                text = state.deviceName ?: "小米冰封散热背夹",
                style = ColorOs.typography.cardTitle.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
            )
            ColorOsText(
                text = listOfNotNull(
                    "已连接",
                    state.mode?.label,
                    temp?.let { TempFeeling.of(it) },
                ).joinToString(" · "),
                style = ColorOs.typography.subtitle.copy(fontSize = 12.sp),
                color = colors.textSecondary,
                maxLines = 1,
            )
        }

        Spacer(Modifier.width(8.dp))

        // 实时温度
        Row(verticalAlignment = Alignment.Bottom) {
            ColorOsText(
                text = temp?.toString() ?: "--",
                style = ColorOs.typography.metricValue.copy(fontSize = 24.sp, lineHeight = 26.sp),
                color = modeColor,
            )
            ColorOsText(
                text = "℃",
                style = ColorOs.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = modeColor,
                modifier = Modifier.padding(start = 1.dp, bottom = 3.dp),
            )
        }

        Spacer(Modifier.width(10.dp))

        // 流体云内嵌快捷切模式胶囊
        Box(
            modifier = Modifier
                .flexiblePress(chipInteraction, pressedScale = 0.92f)
                .clip(ColorOs.shapes.pill)
                .background(modeColor.copy(alpha = if (colors.isDark) 0.22f else 0.14f))
                .border(0.75.dp, modeColor.copy(alpha = 0.32f), ColorOs.shapes.pill)
                .clickable(interactionSource = chipInteraction, indication = null, onClick = onCycleMode)
                .padding(horizontal = 11.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            ColorOsText(
                text = "切模式",
                style = ColorOs.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = modeColor,
            )
        }
    }
}
