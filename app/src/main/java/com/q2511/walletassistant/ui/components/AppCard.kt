package com.q2511.walletassistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.q2511.walletassistant.ui.theme.AppRadius
import com.q2511.walletassistant.ui.theme.AppSpacing

/**
 * 通用内容卡片。
 *
 * 白底、22dp 圆角、轻阴影、可选边框。
 * 用于首页主卡片、预算卡片、列表容器、设置项。
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    elevation: Dp = 2.dp,
    padding: Dp = AppSpacing.LG,
    showBorder: Boolean = false,
    content: @Composable (androidx.compose.foundation.layout.ColumnScope.() -> Unit)
) {
    val shape = RoundedCornerShape(AppRadius.LG)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .background(color = MaterialTheme.colorScheme.surface)
            .then(
                if (showBorder) {
                    Modifier.border(width = 0.5.dp, color = MaterialTheme.colorScheme.outline, shape = shape)
                } else {
                    Modifier
                }
            )
            .padding(padding),
        content = content
    )
}
