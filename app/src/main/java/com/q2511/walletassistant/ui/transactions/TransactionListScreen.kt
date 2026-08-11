package com.q2511.walletassistant.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.q2511.walletassistant.data.local.DefaultCategories
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.ui.components.AppCard
import com.q2511.walletassistant.ui.components.AppTextField
import com.q2511.walletassistant.ui.components.TransactionRow
import com.q2511.walletassistant.ui.theme.AppSpacing
import com.q2511.walletassistant.ui.theme.Brand
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionListScreen(
    transactionsFlow: Flow<List<TransactionEntity>>,
    categories: List<CategoryEntity> = DefaultCategories.items,
    selectedCategoryId: Long? = null,
    onSelectedCategoryChange: (Long?) -> Unit = {},
    onUpdateTransaction: suspend (TransactionEntity) -> Unit,
    onDeleteTransaction: suspend (TransactionEntity) -> Unit,
    onUndoDelete: (suspend (TransactionEntity) -> Long)? = null,
    onNavigateToAdd: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val transactions by transactionsFlow.collectAsState(initial = emptyList())
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var selectedMonth by remember { mutableStateOf(YearMonth.now()) }
    var searchQuery by remember { mutableStateOf("") }

    editingTransaction?.let { transaction ->
        EditTransactionScreen(
            transaction = transaction,
            categories = categories,
            onUpdateTransaction = onUpdateTransaction,
            onDeleteTransaction = onDeleteTransaction,
            onUndoDelete = onUndoDelete,
            onCancel = { editingTransaction = null },
            modifier = modifier
        )
        return
    }

    val monthTransactions = remember(transactions, selectedMonth) {
        transactions.filter { tx ->
            val ym = YearMonth.from(
                java.time.Instant.ofEpochMilli(tx.occurredAtMillis)
                    .atZone(ZoneId.systemDefault()).toLocalDate()
            )
            ym == selectedMonth
        }
    }

    val categoryFiltered = remember(monthTransactions, selectedCategoryId) {
        if (selectedCategoryId == null) monthTransactions
        else monthTransactions.filter { it.categoryId == selectedCategoryId }
    }

    val filtered = remember(categoryFiltered, searchQuery) {
        if (searchQuery.isBlank()) categoryFiltered
        else categoryFiltered.filter { tx ->
            (tx.merchant ?: "").contains(searchQuery, ignoreCase = true) ||
            (tx.note ?: "").contains(searchQuery, ignoreCase = true)
        }
    }

    val monthTotalCents = remember(monthTransactions) { monthTransactions.sumOf { it.amountCents } }
    val dailyAverage = if (selectedMonth.lengthOfMonth() > 0)
        monthTotalCents / selectedMonth.lengthOfMonth() else 0L
    val maxTx = monthTransactions.maxByOrNull { it.amountCents }

    // 按日期分组
    val groupedByDay = remember(filtered) {
        filtered.groupBy { tx ->
            java.time.Instant.ofEpochMilli(tx.occurredAtMillis)
                .atZone(ZoneId.systemDefault()).toLocalDate()
        }.toSortedMap(reverseOrder())
    }

    // 日期标签
    val today = LocalDate.now()
    val yesterday = today.minusDays(1)
    fun dayLabel(date: LocalDate): String = when (date) {
        today -> "今天"
        yesterday -> "昨天"
        else -> "${date.monthValue}月${date.dayOfMonth}日"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = AppSpacing.XL),
    ) {
        item {
            Column(
                modifier = Modifier.padding(top = AppSpacing.SM, bottom = AppSpacing.SM)
            ) {
                Text(text = "账单", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "按月份查看每一笔支出",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = AppSpacing.XS)
                )
            }
        }

        // 月份导航
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = { selectedMonth = selectedMonth.minusMonths(1) }) {
                    Text("←")
                }
                Text(
                    text = "${selectedMonth.year} 年 ${selectedMonth.monthValue} 月",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                OutlinedButton(
                    onClick = {
                        val next = selectedMonth.plusMonths(1)
                        if (!next.isAfter(YearMonth.now())) selectedMonth = next
                    }
                ) {
                    Text("→")
                }
            }
        }

        // Hero 汇总卡片
        item {
            AppCard(padding = 18.dp) {
                Text(
                    text = "本月支出",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatAmountYuan(monthTotalCents),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricChip(label = "共 ${monthTransactions.size} 笔", value = "日均 ${formatAmountYuan(dailyAverage)}", modifier = Modifier.weight(1f))
                    MetricChip(label = "最大支出", value = maxTx?.let { formatAmountYuan(it.amountCents) } ?: "—", modifier = Modifier.weight(1f))
                }
            }
        }

        // 搜索
        item {
            AppTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "搜索",
                placeholder = "搜索商户、备注或金额",
                modifier = Modifier.padding(vertical = AppSpacing.SM),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
            )
        }

        // 分类筛选
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.SM)
            ) {
                FilterChip(
                    selected = selectedCategoryId == null,
                    onClick = { onSelectedCategoryChange(null) },
                    label = { Text("全部", style = MaterialTheme.typography.bodySmall) }
                )
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = {
                            onSelectedCategoryChange(if (selectedCategoryId == cat.id) null else cat.id)
                        },
                        label = { Text(cat.name, style = MaterialTheme.typography.bodySmall) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(AppSpacing.SM))
        }

        // 按天分组交易列表
        if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (monthTransactions.isEmpty()) "还没有支出记录，先记一笔吧。" else "没有匹配的交易，试试调整筛选条件。",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    if (monthTransactions.isEmpty() && onNavigateToAdd != null) {
                        Box(
                            modifier = Modifier
                                .padding(top = AppSpacing.LG)
                                .clip(RoundedCornerShape(AppSpacing.MD.value))
                                .background(Brand)
                                .clickable(onClick = onNavigateToAdd)
                                .padding(horizontal = 24.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "记一笔",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }
            }
        } else {
            groupedByDay.forEach { (date, txs) ->
                val dayTotal = txs.sumOf { it.amountCents }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = AppSpacing.LG, bottom = AppSpacing.SM),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dayLabel(date),
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = formatAmountYuan(dayTotal),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(txs, key = { it.id }) { tx ->
                    AppCard(
                        modifier = Modifier.padding(vertical = 4.dp),
                        padding = AppSpacing.LG
                    ) {
                        TransactionRow(
                            transaction = tx,
                            categories = categories,
                            onClick = { editingTransaction = tx }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MetricChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(color = MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
