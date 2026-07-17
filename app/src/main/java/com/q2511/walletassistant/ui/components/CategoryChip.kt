package com.q2511.walletassistant.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.q2511.walletassistant.data.local.CategoryEntity

/**
 * 分类 Chip 列表。
 *
 * 选中：品牌蓝底 + 白字。未选中：浅灰底 + 次级文字。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryChipGroup(
    categories: List<CategoryEntity>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(com.q2511.walletassistant.ui.theme.AppSpacing.SM),
        verticalArrangement = Arrangement.spacedBy(com.q2511.walletassistant.ui.theme.AppSpacing.SM)
    ) {
        categories.forEach { category ->
            FilterChip(
                selected = selectedId == category.id,
                onClick = { onSelect(category.id) },
                label = {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    }
}
