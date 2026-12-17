package com.cooler.control.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cooler.control.ui.design.ColorOs
import com.cooler.control.ui.design.ColorOsButtonStyle
import com.cooler.control.ui.design.ColorOsDivider
import com.cooler.control.ui.design.ColorOsIcon
import com.cooler.control.ui.design.ColorOsIconType
import com.cooler.control.ui.design.ColorOsListRow
import com.cooler.control.ui.design.ColorOsLuminousCard
import com.cooler.control.ui.design.ColorOsPillButton
import com.cooler.control.ui.design.ColorOsStatusBadge
import com.cooler.control.ui.design.ColorOsText

data class PermissionItem(
    val title: String,
    val desc: String,
    val icon: ColorOsIconType,
    val granted: Boolean,
)

/**
 * ColorOS 17 权限引导与管理页：
 * - 返回系统设置后自动通过 Lifecycle ON_RESUME 刷新授权状态
 * - 提供直接跳转「系统应用设置」按钮，解决拒绝不再询问后的操作断点
 */
@Composable
fun PermissionScreen(
    items: List<PermissionItem>,
    firstRun: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onDone: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ColorOs.colors
    val allGranted = items.all { it.granted }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 40.dp),
    ) {
        // 顶部通透徽标引导区
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(colors.primary.copy(alpha = 0.22f), colors.iceAccent.copy(alpha = 0.14f)),
                        ),
                    )
                    .border(0.9.dp, colors.primary.copy(alpha = 0.32f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                ColorOsIcon(type = ColorOsIconType.Shield, tint = colors.primary, size = 26.dp)
            }
            Spacer(Modifier.height(14.dp))
            ColorOsText(
                text = if (firstRun) "开始前需要几项权限" else "应用权限管理",
                style = ColorOs.typography.largeTitle.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(6.dp))
            ColorOsText(
                text = "所有权限仅用于本地扫描、连接小米冰封散热背夹以及展示状态栏温度与流体云，不会采集或上传任何个人数据。",
                style = ColorOs.typography.subtitle,
                color = colors.textSecondary,
            )
        }

        ColorOsLuminousCard(
            title = "需要的权限",
            trailingHeader = if (allGranted) "已全部允许" else "${items.count { it.granted }}/${items.size}",
        ) {
            items.forEachIndexed { idx, item ->
                if (idx > 0) ColorOsDivider(startIndent = 68.dp)
                ColorOsListRow(
                    title = item.title,
                    summary = item.desc,
                    leadingIcon = item.icon,
                    leadingTint = if (item.granted) colors.success else colors.primary,
                    trailing = {
                        ColorOsStatusBadge(
                            text = if (item.granted) "已允许" else "未允许",
                            dotColor = if (item.granted) colors.success else colors.warning,
                        )
                    },
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
        ) {
            ColorOsPillButton(
                text = if (allGranted) "开始使用" else "一键授予权限",
                onClick = if (allGranted) onDone else onRequest,
                style = ColorOsButtonStyle.Primary,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!allGranted) {
                Spacer(Modifier.height(10.dp))
                ColorOsPillButton(
                    text = "前往系统设置手动开启",
                    onClick = onOpenSettings,
                    style = ColorOsButtonStyle.Glass,
                    leadingIcon = ColorOsIconType.Settings,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                ColorOsPillButton(
                    text = if (firstRun) "暂不授予，先看看" else "返回",
                    onClick = if (firstRun) onSkip else onDone,
                    style = ColorOsButtonStyle.Tonal,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(14.dp))
            ColorOsText(
                text = "提示：若系统不再弹出授权框（已拒绝且不再询问），点击「前往系统设置手动开启」，授权后返回会自动刷新。",
                style = ColorOs.typography.subtitle,
                color = colors.textTertiary,
            )
        }
    }
}
