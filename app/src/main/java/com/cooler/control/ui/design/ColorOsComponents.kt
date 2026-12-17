package com.cooler.control.ui.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 统一文本渲染封装（替代 Miuix Text），自动遵循 ColorOS 17 字体与色彩体系。
 */
@Composable
fun ColorOsText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = ColorOs.typography.body,
    color: Color = ColorOs.colors.textPrimary,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textAlign: TextAlign = TextAlign.Start,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color, textAlign = textAlign),
        maxLines = maxLines,
        overflow = overflow,
    )
}

/**
 * ColorOS 17 凝光极光氛围底布：随背夹工作状态/制冷档位柔润流动变色。
 */
@Composable
fun ColorOsAmbientBackground(
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = ColorOs.colors
    val animatedPrimary by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(750),
        label = "ambientPrimary",
    )
    val animatedSecondary by animateColorAsState(
        targetValue = secondaryColor,
        animationSpec = tween(750),
        label = "ambientSecondary",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topAlpha = if (colors.isDark) 0.24f else 0.14f
            val subAlpha = if (colors.isDark) 0.14f else 0.09f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(animatedPrimary.copy(alpha = topAlpha), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.05f),
                    radius = size.width * 0.95f,
                ),
                radius = size.width * 0.95f,
                center = Offset(size.width * 0.22f, size.height * 0.05f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(animatedSecondary.copy(alpha = subAlpha), Color.Transparent),
                    center = Offset(size.width * 0.86f, size.height * 0.18f),
                    radius = size.width * 0.78f,
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * 0.86f, size.height * 0.18f),
            )
        }
        content()
    }
}

/**
 * ColorOS 17 顶栏：通透大标题风格 + 可选磨砂浮岛返回胶囊 + 右侧状态位。
 */
@Composable
fun ColorOsTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = ColorOs.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .flexiblePress(interaction, pressedScale = 0.92f)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(listOf(colors.surfaceTop, colors.surfaceBottom)),
                    )
                    .border(
                        width = 0.9.dp,
                        brush = Brush.verticalGradient(listOf(colors.borderHighlight, colors.borderSubtle)),
                        shape = CircleShape,
                    )
                    .clickable(interactionSource = interaction, indication = null, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                ColorOsIcon(type = ColorOsIconType.Back, tint = colors.textPrimary, size = 19.dp)
            }
            Spacer(Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = title,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "topBarTitle",
            ) { t ->
                ColorOsText(
                    text = t,
                    style = if (onBack == null) ColorOs.typography.largeTitle else ColorOs.typography.pageTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                ColorOsText(
                    text = subtitle,
                    style = ColorOs.typography.subtitle,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
        }

        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

@Immutable
data class FloatingIslandTab(
    val id: Int,
    val label: String,
    val icon: ColorOsIconType,
    val showDot: Boolean = false,
    val dotColor: Color = Color(0xFF1677FF),
)

/**
 * ColorOS 17 标志性组件：全局浮岛式底部导航（Floating Island Navigation）。
 * 悬浮液态亚克力胶囊基底 + 弹簧滑动凝光选中胶囊 + 触觉反馈。
 */
@Composable
fun ColorOsFloatingIslandNav(
    tabs: List<FloatingIslandTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ColorOs.colors
    val haptic = LocalHapticFeedback.current
    val shape = ColorOs.shapes.island

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = if (colors.isDark) 20.dp else 16.dp,
                    shape = shape,
                    ambientColor = colors.shadowColor,
                    spotColor = colors.shadowColor,
                )
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.islandSurface,
                            colors.surfaceBottom.copy(alpha = if (colors.isDark) 0.94f else 0.96f),
                        ),
                    ),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(listOf(colors.borderHighlight, colors.borderSubtle)),
                    shape = shape,
                )
                .padding(5.dp),
        ) {
            val count = tabs.size.coerceAtLeast(1)
            val tabWidth = maxWidth / count
            val pillOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex.coerceIn(0, count - 1),
                animationSpec = ColorOsMotion.fluidSpring(),
                label = "islandPillOffset",
            )

            // 滑动凝光选中胶囊
            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(ColorOs.shapes.pill)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colors.islandActivePill.copy(alpha = if (colors.isDark) 0.34f else 0.18f),
                                colors.islandActivePill.copy(alpha = if (colors.isDark) 0.18f else 0.08f),
                            ),
                        ),
                    )
                    .border(
                        width = 0.8.dp,
                        color = colors.primary.copy(alpha = if (colors.isDark) 0.28f else 0.18f),
                        shape = ColorOs.shapes.pill,
                    ),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { idx, tab ->
                    val selected = idx == selectedIndex
                    val interaction = remember { MutableInteractionSource() }
                    val itemColor by animateColorAsState(
                        targetValue = if (selected) colors.primary else colors.textSecondary,
                        animationSpec = tween(200),
                        label = "tabColor_$idx",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .flexiblePress(interaction, pressedScale = 0.93f)
                            .clip(ColorOs.shapes.pill)
                            .clickable(interactionSource = interaction, indication = null) {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(idx)
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            ColorOsIcon(
                                type = tab.icon,
                                tint = itemColor,
                                size = 21.dp,
                                strokeWidth = if (selected) 2.1.dp else 1.75.dp,
                            )
                            if (tab.showDot) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = 4.dp, y = (-2).dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(tab.dotColor),
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        ColorOsText(
                            text = tab.label,
                            style = ColorOs.typography.caption.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = itemColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * ColorOS 17 分组标题栏。
 */
@Composable
fun ColorOsSectionHeader(
    title: String,
    trailingText: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = ColorOs.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ColorOsText(
            text = title,
            style = ColorOs.typography.sectionTitle,
            color = colors.textSecondary,
        )
        if (!trailingText.isNullOrBlank()) {
            ColorOsText(
                text = trailingText,
                style = ColorOs.typography.caption,
                color = colors.textTertiary,
            )
        }
    }
}

/**
 * ColorOS 17 凝光液态亚克力卡片：
 * - 连续曲率 24dp 圆角
 * - 顶亮底柔的光学玻璃渐变基底
 * - 深浅色自适应光感描边（Light Border）
 * - 支持触控跟随光晕与连接扫边凝光
 */
@Composable
fun ColorOsLuminousCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    trailingHeader: String? = null,
    enabled: Boolean = true,
    glowTrigger: Int = 0,
    glowColor: Color? = null,
    enableTouchGlow: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = ColorOs.colors
    val shape = ColorOs.shapes.card
    val cardAlpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.50f,
        animationSpec = tween(220),
        label = "cardAlpha",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(cardAlpha),
    ) {
        if (title != null) {
            ColorOsSectionHeader(title = title, trailingText = trailingHeader)
        } else {
            Spacer(Modifier.height(10.dp))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = if (colors.isDark) 10.dp else 8.dp,
                        shape = shape,
                        ambientColor = colors.shadowColor,
                        spotColor = colors.shadowColor,
                    )
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(listOf(colors.surfaceTop, colors.surfaceBottom)),
                    )
                    .border(
                        width = 0.9.dp,
                        brush = Brush.verticalGradient(listOf(colors.borderHighlight, colors.borderSubtle)),
                        shape = shape,
                    )
                    .luminousTouchGlow(
                        glowColor = glowColor?.copy(alpha = 0.22f) ?: colors.touchGlow,
                        enabled = enableTouchGlow && enabled,
                    ),
                content = content,
            )
            if (glowTrigger > 0) {
                ColorOsSweepGlowBorder(
                    trigger = glowTrigger,
                    color = glowColor ?: colors.primaryBright,
                    cornerRadius = 24.dp,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
    }
}

/**
 * 光学细分割线（内缩对齐文本区）。
 */
@Composable
fun ColorOsDivider(
    startIndent: Dp = 18.dp,
    endIndent: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startIndent, end = endIndent)
            .height(0.65.dp)
            .background(ColorOs.colors.divider),
    )
}

/**
 * ColorOS 17 标准设置/功能行：带柔性按压回弹、可选圆角凝光图标徽章、数值与右箭头。
 */
@Composable
fun ColorOsListRow(
    title: String,
    summary: String? = null,
    value: String? = null,
    valueColor: Color? = null,
    leadingIcon: ColorOsIconType? = null,
    leadingTint: Color? = null,
    showArrow: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = ColorOs.colors
    val interaction = remember { MutableInteractionSource() }
    val clickable = onClick != null && enabled

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .flexiblePress(interaction, pressedScale = 0.984f, enabled = clickable)
            .then(
                if (onClick != null && enabled) {
                    Modifier.clickable(interactionSource = interaction, indication = null) { onClick() }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            val badgeTint = leadingTint ?: colors.primary
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeTint.copy(alpha = if (colors.isDark) 0.18f else 0.12f))
                    .border(
                        width = 0.6.dp,
                        color = badgeTint.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(12.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                ColorOsIcon(type = leadingIcon, tint = badgeTint, size = 18.dp)
            }
            Spacer(Modifier.width(14.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            ColorOsText(
                text = title,
                style = ColorOs.typography.cardTitle,
                color = colors.textPrimary,
                maxLines = 1,
            )
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                ColorOsText(
                    text = summary,
                    style = ColorOs.typography.subtitle,
                    color = colors.textSecondary,
                    maxLines = 2,
                )
            }
        }

        if (!value.isNullOrBlank()) {
            Spacer(Modifier.width(10.dp))
            ColorOsText(
                text = value,
                style = ColorOs.typography.body.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = valueColor ?: colors.textSecondary,
                maxLines = 1,
            )
        }

        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        } else if (showArrow) {
            Spacer(Modifier.width(6.dp))
            ColorOsIcon(
                type = ColorOsIconType.ChevronRight,
                tint = colors.textTertiary,
                size = 16.dp,
                strokeWidth = 1.9.dp,
            )
        }
    }
}

/**
 * ColorOS 17 单选行：右侧为弹性圆环勾选徽章，选中态带柔和凝光底色。
 */
@Composable
fun ColorOsRadioRow(
    title: String,
    summary: String? = null,
    selected: Boolean,
    enabled: Boolean = true,
    accentColor: Color? = null,
    onClick: () -> Unit,
) {
    val colors = ColorOs.colors
    val accent = accentColor ?: colors.primary
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = ColorOsMotion.snappySpring(),
        label = "radioScale",
    )
    val rowBg by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = if (colors.isDark) 0.11f else 0.06f) else Color.Transparent,
        animationSpec = tween(200),
        label = "radioBg",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .flexiblePress(interaction, pressedScale = 0.985f, enabled = enabled)
            .then(
                if (enabled) {
                    Modifier.clickable(interactionSource = interaction, indication = null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            ColorOsText(
                text = title,
                style = ColorOs.typography.cardTitle.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (selected) accent else colors.textPrimary,
            )
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                ColorOsText(
                    text = summary,
                    style = ColorOs.typography.subtitle,
                    color = colors.textSecondary,
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 0.dp else 1.5.dp,
                    color = if (selected) Color.Transparent else colors.textTertiary.copy(alpha = 0.55f),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checkScale > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(accent, colors.primaryBright)),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    ColorOsIcon(
                        type = ColorOsIconType.Check,
                        tint = colors.onPrimary,
                        size = 13.dp,
                        strokeWidth = 2.3.dp,
                    )
                }
            }
        }
    }
}

enum class ColorOsButtonStyle { Primary, Tonal, Danger, Glass }

/**
 * ColorOS 17 胶囊按钮（支持主凝光渐变 / 柔和磨砂 / 警示珊瑚红 / 玻璃描边四种材质）。
 */
@Composable
fun ColorOsPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ColorOsButtonStyle = ColorOsButtonStyle.Primary,
    enabled: Boolean = true,
    compact: Boolean = false,
    leadingIcon: ColorOsIconType? = null,
) {
    val colors = ColorOs.colors
    val interaction = remember { MutableInteractionSource() }
    val shape = ColorOs.shapes.pill
    val haptic = LocalHapticFeedback.current

    val textColor = when (style) {
        ColorOsButtonStyle.Primary -> colors.onPrimary
        ColorOsButtonStyle.Tonal -> colors.primary
        ColorOsButtonStyle.Danger -> colors.danger
        ColorOsButtonStyle.Glass -> colors.textPrimary
    }

    val bgModifier = when (style) {
        ColorOsButtonStyle.Primary -> Modifier.background(
            Brush.horizontalGradient(listOf(colors.primary, colors.primaryBright)),
        )
        ColorOsButtonStyle.Tonal -> Modifier.background(colors.primarySoft)
        ColorOsButtonStyle.Danger -> Modifier.background(colors.dangerSoft)
        ColorOsButtonStyle.Glass -> Modifier
            .background(Brush.verticalGradient(listOf(colors.surfaceTop, colors.surfaceBottom)))
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(listOf(colors.borderHighlight, colors.borderSubtle)),
                shape = shape,
            )
    }

    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .flexiblePress(interaction, pressedScale = 0.955f, enabled = enabled)
            .clip(shape)
            .then(bgModifier)
            .then(
                if (enabled) {
                    Modifier.clickable(interactionSource = interaction, indication = null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else {
                    Modifier
                },
            )
            .padding(
                horizontal = if (compact) 16.dp else 22.dp,
                vertical = if (compact) 9.dp else 13.dp,
            ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            ColorOsIcon(
                type = leadingIcon,
                tint = textColor,
                size = if (compact) 15.dp else 17.dp,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.width(6.dp))
        }
        ColorOsText(
            text = text,
            style = if (compact) {
                ColorOs.typography.button.copy(fontSize = 13.5.sp)
            } else {
                ColorOs.typography.button
            },
            color = textColor,
            maxLines = 1,
        )
    }
}

/**
 * ColorOS 17 流体胶囊开关（带弹性滑块位移与柔和背光）。
 */
@Composable
fun ColorOsSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = ColorOs.colors
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.sliderTrack,
        animationSpec = tween(220),
        label = "switchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = ColorOsMotion.snappySpring(),
        label = "switchThumb",
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .flexiblePress(interaction, pressedScale = 0.94f, enabled = enabled)
            .clip(ColorOs.shapes.pill)
            .background(trackColor)
            .then(
                if (enabled) {
                    Modifier.clickable(interactionSource = interaction, indication = null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCheckedChange(!checked)
                    }
                } else {
                    Modifier
                },
            )
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

/**
 * ColorOS 17 控制中心风格「凝光流体分段滑块」：
 * - 56dp 厚润胶囊轨道，发光填充渐变条 + 内嵌白色指示条
 * - 支持直接点击或连续拖动，磁吸吸附档位并触发触觉反馈
 * - 内置拖动中防覆盖状态，防止后台 8 秒轮询回包把滑块拽回
 */
@Composable
fun ColorOsFluidSlider(
    labels: List<String>,
    selectedIndex: Int,
    enabled: Boolean,
    accentStart: Color = ColorOs.colors.primary,
    accentEnd: Color = ColorOs.colors.primaryBright,
    onPreviewIndex: (Int?) -> Unit,
    onCommitIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ColorOs.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val count = labels.size.coerceAtLeast(2)
    val lastIdx = count - 1
    val safeSelected = selectedIndex.coerceIn(0, lastIdx)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(safeSelected.toFloat() / lastIdx) }
    var lastDetent by remember { mutableIntStateOf(safeSelected) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    val targetFraction = if (isDragging) dragFraction else (safeSelected.toFloat() / lastIdx)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction.coerceIn(0f, 1f),
        animationSpec = if (isDragging) tween(25) else ColorOsMotion.fluidSpring(),
        label = "fluidSliderFill",
    )

    val activeIndex = (targetFraction * lastIdx).roundToInt().coerceIn(0, lastIdx)

    fun mapOffsetToMagneticFraction(xPx: Float): Pair<Float, Int> {
        val padPx = with(density) { 24.dp.toPx() }
        val usable = (trackWidthPx - padPx * 2f).coerceAtLeast(1f)
        val raw = ((xPx - padPx) / usable).coerceIn(0f, 1f)
        val scaled = raw * lastIdx
        val nearest = scaled.roundToInt().coerceIn(0, lastIdx)
        val snapped = if (abs(scaled - nearest) <= 0.22f) nearest.toFloat() / lastIdx else raw
        return snapped to nearest
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(ColorOs.shapes.slider)
                .background(colors.sliderTrack)
                .border(
                    width = 0.85.dp,
                    brush = Brush.verticalGradient(listOf(colors.borderHighlight, colors.borderSubtle)),
                    shape = ColorOs.shapes.slider,
                )
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .then(
                    if (enabled) {
                        Modifier
                            .pointerInput(count, enabled) {
                                detectTapGestures { offset ->
                                    val (snapped, idx) = mapOffsetToMagneticFraction(offset.x)
                                    dragFraction = snapped
                                    lastDetent = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCommitIndex(idx)
                                    onPreviewIndex(null)
                                }
                            }
                            .pointerInput(count, enabled) {
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        isDragging = true
                                        val (snapped, idx) = mapOffsetToMagneticFraction(offset.x)
                                        dragFraction = snapped
                                        lastDetent = idx
                                        onPreviewIndex(idx)
                                    },
                                    onDragCancel = {
                                        isDragging = false
                                        onPreviewIndex(null)
                                    },
                                    onDragEnd = {
                                        val commitIdx = (dragFraction * lastIdx).roundToInt().coerceIn(0, lastIdx)
                                        isDragging = false
                                        dragFraction = commitIdx.toFloat() / lastIdx
                                        onCommitIndex(commitIdx)
                                        onPreviewIndex(null)
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        val (snapped, idx) = mapOffsetToMagneticFraction(change.position.x)
                                        dragFraction = snapped
                                        if (idx != lastDetent) {
                                            lastDetent = idx
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        onPreviewIndex(idx)
                                    },
                                )
                            }
                    } else {
                        Modifier
                    },
                ),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = CornerRadius(22.dp.toPx())
                val minPillW = size.height
                val fillW = if (enabled) {
                    minPillW + (size.width - minPillW) * animatedFraction
                } else {
                    minPillW
                }

                // 发光渐变进度胶囊
                if (enabled) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(accentStart, accentEnd),
                            startX = 0f,
                            endX = fillW.coerceAtLeast(1f),
                        ),
                        topLeft = Offset.Zero,
                        size = Size(fillW, size.height),
                        cornerRadius = radius,
                    )
                    // 顶部玻璃柔光高光带
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.45f,
                        ),
                        topLeft = Offset(2.dp.toPx(), 1.dp.toPx()),
                        size = Size((fillW - 4.dp.toPx()).coerceAtLeast(0f), size.height * 0.42f),
                        cornerRadius = CornerRadius(20.dp.toPx()),
                    )
                }

                // 磁吸档位刻度圆点
                val padPx = 24.dp.toPx()
                val usable = (size.width - padPx * 2f).coerceAtLeast(1f)
                for (i in 0 until count) {
                    val cx = padPx + usable * (i.toFloat() / lastIdx)
                    val covered = enabled && cx <= fillW - 14.dp.toPx()
                    val isCurrent = enabled && i == activeIndex
                    if (!isCurrent) {
                        drawCircle(
                            color = if (covered) Color.White.copy(alpha = 0.55f) else colors.sliderTick,
                            radius = 3.2.dp.toPx(),
                            center = Offset(cx, size.height / 2f),
                        )
                    }
                }

                // ColorOS 17 控制中心风格：滑块末端竖向磨砂发光指示条
                val handleX = (fillW - size.height * 0.34f).coerceIn(size.height * 0.35f, size.width - size.height * 0.34f)
                val barW = 4.2.dp.toPx()
                val barH = size.height * 0.40f
                drawRoundRect(
                    color = if (enabled) Color.White.copy(alpha = 0.96f) else colors.textTertiary.copy(alpha = 0.45f),
                    topLeft = Offset(handleX - barW / 2f, (size.height - barH) / 2f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f),
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            labels.forEachIndexed { i, label ->
                val isCurrent = enabled && i == activeIndex
                val labelColor by animateColorAsState(
                    targetValue = if (isCurrent) accentStart else colors.textSecondary,
                    animationSpec = tween(180),
                    label = "sliderLabel_$i",
                )
                ColorOsText(
                    text = label,
                    style = ColorOs.typography.caption.copy(
                        fontSize = 12.5.sp,
                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = labelColor,
                    textAlign = when (i) {
                        0 -> TextAlign.Start
                        lastIdx -> TextAlign.End
                        else -> TextAlign.Center
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * ColorOS 17 滑动玻璃分段选择器（用于灯效配色 / 快速档位选择）。
 */
@Composable
fun ColorOsSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colors = ColorOs.colors
    val haptic = LocalHapticFeedback.current
    val count = options.size.coerceAtLeast(1)
    val safeIdx = selectedIndex.coerceIn(0, count - 1)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(ColorOs.shapes.pill)
            .background(colors.sliderTrack)
            .border(
                width = 0.8.dp,
                color = colors.borderSubtle,
                shape = ColorOs.shapes.pill,
            )
            .padding(4.dp),
    ) {
        val segW = maxWidth / count
        val thumbOffset by animateDpAsState(
            targetValue = segW * safeIdx,
            animationSpec = ColorOsMotion.fluidSpring(),
            label = "segOffset",
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segW)
                .fillMaxHeight()
                .shadow(if (colors.isDark) 6.dp else 4.dp, ColorOs.shapes.pill, ambientColor = colors.shadowColor)
                .clip(ColorOs.shapes.pill)
                .background(Brush.verticalGradient(listOf(colors.surfaceElevated, colors.surfaceBottom)))
                .border(
                    width = 0.8.dp,
                    brush = Brush.verticalGradient(listOf(colors.borderHighlight, colors.borderSubtle)),
                    shape = ColorOs.shapes.pill,
                ),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val active = idx == safeIdx
                val interaction = remember { MutableInteractionSource() }
                val textColor by animateColorAsState(
                    targetValue = if (active) colors.primary else colors.textSecondary,
                    animationSpec = tween(180),
                    label = "segText_$idx",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(ColorOs.shapes.pill)
                        .then(
                            if (enabled) {
                                Modifier.clickable(interactionSource = interaction, indication = null) {
                                    if (!active) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(idx)
                                    }
                                }
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    ColorOsText(
                        text = label,
                        style = ColorOs.typography.button.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * ColorOS 17 实时呼吸状态胶囊（流体云微缩语义）。
 */
@Composable
fun ColorOsStatusBadge(
    text: String,
    dotColor: Color,
    pulsing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = ColorOs.colors
    val pulseAlpha = if (pulsing) {
        val transition = rememberInfiniteTransition(label = "statusDot")
        val a by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(950, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dotAlpha",
        )
        a
    } else {
        1f
    }

    Row(
        modifier = modifier
            .clip(ColorOs.shapes.pill)
            .background(dotColor.copy(alpha = if (colors.isDark) 0.16f else 0.11f))
            .border(
                width = 0.75.dp,
                color = dotColor.copy(alpha = 0.28f),
                shape = ColorOs.shapes.pill,
            )
            .padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .alpha(pulseAlpha)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(Modifier.width(6.dp))
        ColorOsText(
            text = text,
            style = ColorOs.typography.caption.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            color = dotColor,
            maxLines = 1,
        )
    }
}

/**
 * ColorOS 17 柔光通知/提示横幅（用于错误反馈、预览模式提示、快捷操作）。
 */
@Composable
fun ColorOsNoticeBanner(
    text: String,
    tint: Color = ColorOs.colors.warning,
    icon: ColorOsIconType = ColorOsIconType.Warning,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = ColorOs.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(ColorOs.shapes.cardInner)
            .background(tint.copy(alpha = if (colors.isDark) 0.15f else 0.10f))
            .border(
                width = 0.85.dp,
                color = tint.copy(alpha = 0.28f),
                shape = ColorOs.shapes.cardInner,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorOsIcon(type = icon, tint = tint, size = 18.dp)
        Spacer(Modifier.width(10.dp))
        ColorOsText(
            text = text,
            style = ColorOs.typography.subtitle.copy(fontSize = 13.sp),
            color = colors.textPrimary,
            maxLines = 3,
            modifier = Modifier.weight(1f),
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(Modifier.width(8.dp))
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .flexiblePress(interaction, pressedScale = 0.94f)
                    .clip(ColorOs.shapes.pill)
                    .background(tint.copy(alpha = 0.20f))
                    .clickable(interactionSource = interaction, indication = null, onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                ColorOsText(
                    text = actionLabel,
                    style = ColorOs.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = tint,
                )
            }
        }
    }
}
