package com.q2511.walletassistant.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.q2511.walletassistant.ui.theme.AppRadius

/**
 * 带颜色状态的预算进度条。
 *
 * 状态规则（来自设计文档 §10.6）：
 * - 0%–79%：正常（绿）
 * - 80%–99%：接近预算（橙）
 * - 100%+：超预算（红）
 */
@Composable
fun BudgetProgressBar(
    categoryName: String,
    spentCents: Long,
    budgetCents: Long,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    animated: Boolean = true
) {
    val progress = if (budgetCents <= 0) 0f
    else (spentCents.toFloat() / budgetCents).coerceIn(0f, 1.5f)

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = if (animated) 250 else 0),
        label = "budget-progress"
    )

    val trackColor = when {
        progress >= 1.0f -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
        progress >= 0.8f -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    }

    val indicatorColor = when {
        progress >= 1.0f -> MaterialTheme.colorScheme.error
        progress >= 0.8f -> MaterialTheme.colorScheme.tertiary
        else -> com.q2511.walletassistant.ui.theme.StatusGreen
    }

    val remainingCents = budgetCents - spentCents
    val percentText = if (budgetCents <= 0) "0%"
    else "${(progress * 100).toInt()}%"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (categoryName.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = categoryName,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = percentText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = indicatorColor
                )
            }
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(AppRadius.XS)),
            color = indicatorColor,
            trackColor = trackColor,
            strokeCap = StrokeCap.Round
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "已花 ${formatAmountYuan(spentCents)}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = if (remainingCents >= 0) {
                    "剩余 ${formatAmountYuan(remainingCents)}"
                } else {
                    "超支 ${formatAmountYuan(-remainingCents)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (remainingCents < 0) MaterialTheme.colorScheme.error
                else Color.Unspecified
            )
        }
    }
}

private fun formatAmountYuan(cents: Long): String =
    com.q2511.walletassistant.ui.transactions.formatAmountYuan(cents)
