package com.q2511.walletassistant.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * PocketPilot 浅色主题。
 *
 * 设计原则：
 * - 大面积使用中性色（浅灰背景 + 白卡片），不铺品牌蓝。
 * - 品牌蓝 #007AFF 只用于主按钮、选中态、链接。
 * - 红色只用于超预算和删除。
 * - 不使用 Material You 动态色（与品牌规范冲突）。
 * - 深色模式暂不做（v1）。
 */
private val PocketPilotLightColorScheme = lightColorScheme(
    primary = Brand,
    onPrimary = CardBackground,
    primaryContainer = BrandSoft,
    onPrimaryContainer = Brand,
    secondary = TextSecondary,
    onSecondary = CardBackground,
    secondaryContainer = SurfaceSoft,
    onSecondaryContainer = TextPrimary,
    tertiary = StatusOrange,
    tertiaryContainer = StatusOrangeSoft,
    background = PageBackground,
    onBackground = TextPrimary,
    surface = CardBackground,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSoft,
    onSurfaceVariant = TextSecondary,
    outline = Divider,
    outlineVariant = DividerStrong,
    error = StatusRed,
    errorContainer = StatusRedSoft,
    onError = CardBackground,
    onErrorContainer = StatusRed
)

@Composable
fun WalletAssistantTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // v1 只做浅色。深色模式下也回退到浅色主题。
    MaterialTheme(
        colorScheme = PocketPilotLightColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
