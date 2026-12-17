package com.cooler.control.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.cooler.control.ble.ConnectionState
import com.cooler.control.ble.CoolerState
import com.cooler.control.protocol.LightColor
import com.cooler.control.protocol.LightMode
import com.cooler.control.ui.components.LightStripPreview
import com.cooler.control.ui.design.ColorOs
import com.cooler.control.ui.design.ColorOsDivider
import com.cooler.control.ui.design.ColorOsIconType
import com.cooler.control.ui.design.ColorOsLuminousCard
import com.cooler.control.ui.design.ColorOsNoticeBanner
import com.cooler.control.ui.design.ColorOsRadioRow
import com.cooler.control.ui.design.ColorOsSegmentedControl
import com.cooler.control.ui.design.ColorOsStatusBadge
import com.cooler.control.ui.design.ColorOsText

@Composable
fun LightScreen(
    state: CoolerState,
    onPick: (LightMode, LightColor) -> Unit,
    modifier: Modifier = Modifier,
) {
    val connected = state.connection == ConnectionState.CONNECTED
    var localPreviewMode by remember { mutableStateOf(state.lightMode ?: LightMode.RAINBOW) }
    var localPreviewColor by remember { mutableStateOf(state.lightColor ?: LightColor.COLORFUL) }

    val mode = if (connected) (state.lightMode ?: LightMode.ALWAYS_ON) else localPreviewMode
    val color = if (connected) (state.lightColor ?: LightColor.SINGLE) else localPreviewColor

    // 切换灯效时预览卡片执行 ColorOS 17 弹性呼吸缩放
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(mode, color) {
        pulse.snapTo(1f)
        pulse.animateTo(1.035f, tween(110))
        pulse.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 460f))
    }

    val modeDescriptions = remember {
        mapOf(
            LightMode.ALWAYS_ON to "灯环稳定常亮，清晰呈现所选配色",
            LightMode.BREATH to "柔和周期明暗呼吸，氛围内敛",
            LightMode.FLOW to "光珠依次拖尾流转，科技感更强",
            LightMode.RAINBOW to "全光谱循环渐变，多彩流光",
            LightMode.OFF to "完全关闭背夹 RGB 灯光，降低夜间打扰",
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 112.dp),
    ) {
        if (!connected) {
            ColorOsNoticeBanner(
                text = "背夹未连接，当前可自由预览灯效动画，连接后点击即同步至硬件。",
                tint = ColorOs.colors.primary,
                icon = ColorOsIconType.Sparkles,
                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
            )
        }

        ColorOsLuminousCard(
            title = "实时光谱预览",
            trailingHeader = if (mode == LightMode.OFF) "已关闭" else "${mode.label} · ${color.label}",
            enableTouchGlow = false,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = pulse.value
                            scaleY = pulse.value
                        },
                ) {
                    LightStripPreview(mode = mode, color = color)
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ColorOsText(
                        text = modeDescriptions[mode].orEmpty(),
                        style = ColorOs.typography.subtitle,
                        color = ColorOs.colors.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    ColorOsStatusBadge(
                        text = if (connected) "硬件同步" else "仅预览",
                        dotColor = if (connected) ColorOs.colors.success else ColorOs.colors.primary,
                    )
                }
            }
        }

        // ColorOS 17 滑动玻璃分段器：配色方案
        val colorOrder = LightColor.displayOrder
        val selectedColorIdx = colorOrder.indexOf(color).coerceAtLeast(0)
        ColorOsLuminousCard(
            title = "配色方案",
            trailingHeader = if (mode == LightMode.OFF) "灯效已关闭" else null,
            enabled = mode != LightMode.OFF,
            enableTouchGlow = false,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                ColorOsSegmentedControl(
                    options = colorOrder.map { it.label },
                    selectedIndex = selectedColorIdx,
                    enabled = mode != LightMode.OFF,
                    onSelect = { idx ->
                        val picked = colorOrder[idx]
                        if (connected) onPick(mode, picked) else localPreviewColor = picked
                    },
                )
            }
        }

        // 灯效模式列表
        ColorOsLuminousCard(title = "灯效模式") {
            LightMode.displayOrder.forEachIndexed { idx, m ->
                if (idx > 0) ColorOsDivider()
                ColorOsRadioRow(
                    title = m.label,
                    summary = modeDescriptions[m],
                    selected = mode == m,
                    onClick = {
                        if (connected) onPick(m, color) else localPreviewMode = m
                    },
                )
            }
        }
    }
}
