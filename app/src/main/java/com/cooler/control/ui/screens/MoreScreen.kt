package com.cooler.control.ui.screens

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cooler.control.BuildConfig
import com.cooler.control.ble.ConnectionState
import com.cooler.control.ble.CoolerState
import com.cooler.control.update.UpdateChecker
import com.cooler.control.update.UpdateResult
import com.cooler.control.ui.design.ColorOs
import com.cooler.control.ui.design.ColorOsDivider
import com.cooler.control.ui.design.ColorOsIconType
import com.cooler.control.ui.design.ColorOsListRow
import com.cooler.control.ui.design.ColorOsLuminousCard
import com.cooler.control.ui.design.ColorOsStatusBadge

private const val REPO_URL = "https://github.com/mingzun09/CoolerControl"

@Composable
fun MoreScreen(
    state: CoolerState,
    permissionsReady: Boolean,
    resumeTick: Int,
    onOpenPermission: () -> Unit,
    update: UpdateResult?,
    onCheckUpdate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = ColorOs.colors
    val connected = state.connection == ConnectionState.CONNECTED
    val liveTimerSeconds = rememberLiveTimerSeconds(state, connected)

    // 显式依赖 resumeTick，保证从系统通知设置返回后流体云开关状态即时刷新
    @Suppress("UNUSED_EXPRESSION") resumeTick
    val liveUpdateOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
            ?.canPostPromotedNotifications() == true
    } else {
        false
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 112.dp),
    ) {
        ColorOsLuminousCard(
            title = "设备遥测",
            trailingHeader = if (connected) "实时在线" else "未连接",
        ) {
            ColorOsListRow(
                title = "设备名称",
                value = state.deviceName ?: "—",
                leadingIcon = ColorOsIconType.Device,
                leadingTint = colors.primary,
            )
            ColorOsDivider(startIndent = 68.dp)
            ColorOsListRow(
                title = "蓝牙地址",
                value = state.address ?: "—",
                leadingIcon = ColorOsIconType.Bluetooth,
                leadingTint = colors.iceAccent,
            )
            ColorOsDivider(startIndent = 68.dp)
            ColorOsListRow(
                title = "当前温度",
                value = state.temperature?.let { "$it ℃" } ?: "—",
                valueColor = if (state.temperature != null) colors.primary else null,
                leadingIcon = ColorOsIconType.Snowflake,
                leadingTint = colors.primaryBright,
            )
            ColorOsDivider(startIndent = 68.dp)
            ColorOsListRow(
                title = "散热模式",
                value = state.mode?.label ?: "—",
                leadingIcon = ColorOsIconType.Fan,
                leadingTint = colors.success,
            )
            ColorOsDivider(startIndent = 68.dp)
            ColorOsListRow(
                title = "定时关闭",
                value = if (connected) timerLabel(liveTimerSeconds) else "—",
                leadingIcon = ColorOsIconType.Timer,
                leadingTint = colors.warning,
            )
        }

        ColorOsLuminousCard(title = "系统与流体云") {
            ColorOsListRow(
                title = "权限管理",
                summary = if (permissionsReady) "蓝牙与通知权限均已就绪" else "缺少必需权限，点击前往授权",
                leadingIcon = ColorOsIconType.Shield,
                leadingTint = if (permissionsReady) colors.success else colors.warning,
                showArrow = true,
                trailing = {
                    ColorOsStatusBadge(
                        text = if (permissionsReady) "已就绪" else "待授权",
                        dotColor = if (permissionsReady) colors.success else colors.warning,
                    )
                },
                onClick = onOpenPermission,
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                ColorOsDivider(startIndent = 68.dp)
                ColorOsListRow(
                    title = "流体云 / 实时更新",
                    summary = if (liveUpdateOn) "已开启，连接后状态栏以胶囊显示背夹温度"
                    else "未开启，前往系统通知设置允许“实时更新”",
                    leadingIcon = ColorOsIconType.FluidCloud,
                    leadingTint = colors.primary,
                    showArrow = true,
                    trailing = {
                        ColorOsStatusBadge(
                            text = if (liveUpdateOn) "已开启" else "未开启",
                            dotColor = if (liveUpdateOn) colors.success else colors.textTertiary,
                        )
                    },
                    onClick = { openNotificationSettings(context) },
                )
            }
        }

        ColorOsLuminousCard(title = "版本更新") {
            ColorOsListRow(
                title = "检查更新",
                summary = when (update) {
                    null -> "查询 GitHub Releases 最新稳定版本"
                    UpdateResult.Checking -> "正在连接 GitHub 检查最新版本…"
                    is UpdateResult.Failed -> "检查失败：${update.reason}"
                    is UpdateResult.UpToDate -> "当前已是最新版本（${update.latest}）"
                    is UpdateResult.Available -> "发现新版本 ${update.info.version}"
                },
                leadingIcon = ColorOsIconType.Update,
                leadingTint = if (update is UpdateResult.Available) colors.success else colors.primary,
                showArrow = update !is UpdateResult.Checking,
                enabled = update !is UpdateResult.Checking,
                trailing = when (update) {
                    UpdateResult.Checking -> {
                        { ColorOsStatusBadge(text = "检查中", dotColor = colors.primary, pulsing = true) }
                    }
                    is UpdateResult.UpToDate -> {
                        { ColorOsStatusBadge(text = "最新", dotColor = colors.success) }
                    }
                    is UpdateResult.Available -> {
                        { ColorOsStatusBadge(text = "可更新", dotColor = colors.warning, pulsing = true) }
                    }
                    else -> null
                },
                onClick = onCheckUpdate,
            )
            (update as? UpdateResult.Available)?.let { result ->
                ColorOsDivider(startIndent = 68.dp)
                ColorOsListRow(
                    title = "下载 v${result.info.version}",
                    summary = result.info.notes.takeIf { it.isNotBlank() }?.lineSequence()?.firstOrNull()
                        ?: "在浏览器中安全打开 GitHub 发布页",
                    leadingIcon = ColorOsIconType.ExternalLink,
                    leadingTint = colors.success,
                    showArrow = true,
                    onClick = {
                        val url = result.info.apkUrl ?: result.info.pageUrl
                        UpdateChecker.openTrustedUrl(context, url)
                    },
                )
            }
        }

        ColorOsLuminousCard(title = "开源与关于") {
            ColorOsListRow(
                title = "GitHub 仓库",
                summary = "github.com/mingzun09/CoolerControl",
                leadingIcon = ColorOsIconType.ExternalLink,
                leadingTint = colors.textSecondary,
                showArrow = true,
                onClick = { UpdateChecker.openTrustedUrl(context, REPO_URL) },
            )
            ColorOsDivider(startIndent = 68.dp)
            ColorOsListRow(
                title = "问题反馈",
                summary = "提交 Bug 报告或功能建议",
                showArrow = true,
                onClick = { UpdateChecker.openTrustedUrl(context, "$REPO_URL/issues") },
            )
            ColorOsDivider(startIndent = 68.dp)
            ColorOsListRow(
                title = "更新日志",
                summary = "CHANGELOG.md",
                showArrow = true,
                onClick = { UpdateChecker.openTrustedUrl(context, "$REPO_URL/blob/main/CHANGELOG.md") },
            )
            ColorOsDivider()
            ColorOsListRow(
                title = "协议通道",
                summary = "小米背夹私有 BLE GATT（AF00 / AF07 / AF08）",
            )
            ColorOsDivider()
            ColorOsListRow(
                title = "设计语言",
                value = "ColorOS 17 流体设计",
            )
            ColorOsDivider()
            ColorOsListRow(
                title = "当前版本",
                value = "v${BuildConfig.VERSION_NAME}",
            )
            ColorOsDivider()
            ColorOsListRow(
                title = "免责说明",
                summary = "第三方开源控制客户端，与小米官方无关",
            )
        }
    }
}

private fun openNotificationSettings(context: Context) {
    val intents = listOf(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", context.packageName, null)),
    )
    for (i in intents) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(i) }.isSuccess) return
    }
}
