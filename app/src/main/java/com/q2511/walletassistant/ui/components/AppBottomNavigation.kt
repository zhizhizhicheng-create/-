package com.q2511.walletassistant.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.q2511.walletassistant.ui.theme.AppRadius
import com.q2511.walletassistant.ui.theme.AppSpacing

/**
 * 圆角悬浮底部导航容器。
 *
 * 包装 M3 NavigationBar，加上圆角悬浮效果和品牌蓝浅底选中态。
 */
@Composable
fun AppBottomNavigation(
    modifier: Modifier = Modifier,
    content: @Composable (androidx.compose.foundation.layout.RowScope.() -> Unit)
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.LG, vertical = AppSpacing.SM)
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(AppRadius.XL),
                clip = false
            )
            .clip(RoundedCornerShape(AppRadius.XL)),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = AppSpacing.XS),
            content = content
        )
    }
}
