package com.q2511.walletassistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.q2511.walletassistant.data.local.DefaultCategories
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.ui.theme.AppSpacing

/**
 * 交易列表行组件。
 *
 * 布局：左侧颜色圆点 42dp → 中间商户/分类/时间 → 右侧金额右对齐。
 */
@Composable
fun TransactionRow(
    transaction: TransactionEntity,
    categories: List<CategoryEntity> = DefaultCategories.items,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val category = transaction.categoryId?.let { id ->
        categories.firstOrNull { it.id == id }
    }
    val colorHex = category?.colorHex ?: TextSubtleHex
    val categoryName = category?.name ?: "未分类"
    val categoryColor = try {
        Color(android.graphics.Color.parseColor(colorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val amountText = formatAmountYuan(transaction.amountCents)

    val rowModifier = if (onClick != null) {
        modifier.fillMaxWidth().clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }

    Row(
        modifier = rowModifier.padding(vertical = AppSpacing.SM),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.MD),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左侧颜色圆点
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(categoryColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = categoryName.take(1),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }

        // 中间内容
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = transaction.merchant ?: "未填写商户",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$categoryName · ${transaction.source} · ${formatTransactionTime(transaction.occurredAtMillis)}",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 右侧金额
        Text(
            text = amountText,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.End
        )
    }
}

private const val TextSubtleHex = "#9A9AA0"

/** Re-export the formatters for convenience within this package. */
private fun formatAmountYuan(cents: Long): String =
    com.q2511.walletassistant.ui.transactions.formatAmountYuan(cents)

private fun formatTransactionTime(millis: Long): String =
    com.q2511.walletassistant.ui.transactions.formatTransactionTime(millis)
