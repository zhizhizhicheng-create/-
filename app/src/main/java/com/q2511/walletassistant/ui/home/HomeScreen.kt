package com.q2511.walletassistant.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.q2511.walletassistant.data.local.BudgetEntity
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.MerchantRuleEntity
import com.q2511.walletassistant.data.local.PendingTransactionEntity
import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.ui.budget.buildBudgetProgressItems
import com.q2511.walletassistant.ui.components.AppCard
import com.q2511.walletassistant.ui.components.BudgetProgressBar
import com.q2511.walletassistant.ui.components.TransactionRow
import com.q2511.walletassistant.ui.pending.ConfirmPendingScreen
import com.q2511.walletassistant.ui.theme.AppSpacing
import com.q2511.walletassistant.ui.theme.Brand
import com.q2511.walletassistant.ui.transactions.formatAmountYuan
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow

@Composable
fun HomeScreen(
    observeBudgetsByMonth: (String) -> Flow<List<BudgetEntity>>,
    transactionsFlow: Flow<List<TransactionEntity>>,
    pendingTransactionsFlow: Flow<List<PendingTransactionEntity>>,
    categories: List<CategoryEntity>,
    onConfirmPending: suspend (TransactionEntity, PendingTransactionEntity) -> Unit,
    onIgnorePending: suspend (PendingTransactionEntity) -> Unit,
    onUndoIgnore: (suspend (PendingTransactionEntity) -> Long)? = null,
    onSaveRule: (suspend (MerchantRuleEntity) -> Long)? = null,
    onNavigateToTransactions: (() -> Unit)? = null,
    onNavigateToTransactionsForCategory: ((Long) -> Unit)? = null,
    onNavigateToAdd: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val currentMonth = remember { YearMonth.now().toString() }
    val yearMonth = remember { YearMonth.now() }
    val budgets by observeBudgetsByMonth(currentMonth).collectAsState(initial = emptyList())
    val transactions by transactionsFlow.collectAsState(initial = emptyList())
    val pendingTransactions by pendingTransactionsFlow.collectAsState(initial = emptyList())
    val unresolvedPendings = remember(pendingTransactions) {
        pendingTransactions.filter { !it.isResolved }
    }

    val budgetProgressItems = remember(budgets, transactions, currentMonth, categories) {
        buildBudgetProgressItems(month = currentMonth, budgets = budgets, transactions = transactions, categories = categories)
    }
    val monthlySummary = remember(transactions, budgets, categories, currentMonth) {
        buildMonthlySummary(
            month = currentMonth,
            transactions = transactions,
            budgets = budgets,
            categories = categories
        )
    }

    // 建议可用额度 = 剩余预算 / 本月剩余天数
    val totalBudgetCents = budgets.sumOf { it.amountCents }
    val totalSpentCents = monthlySummary.totalSpentCents
    val remainingBudgetCents = (totalBudgetCents - totalSpentCents).coerceAtLeast(0)
    val hasAnyBudget = totalBudgetCents > 0
    val daysRemaining = (yearMonth.lengthOfMonth() - java.time.LocalDate.now().dayOfMonth + 1).coerceAtLeast(1)
    val dailyAvailableCents = if (hasAnyBudget) remainingBudgetCents / daysRemaining else totalSpentCents

    var selectedPending by remember { mutableStateOf<PendingTransactionEntity?>(null) }

    // 待确认交易详情页
    selectedPending?.let { pending ->
        ConfirmPendingScreen(
            pendingTransaction = pending,
            categories = categories,
            onConfirm = onConfirmPending,
            onIgnore = onIgnorePending,
            onUndoIgnore = onUndoIgnore,
            onCancel = { selectedPending = null },
            onSaveRule = onSaveRule,
            modifier = modifier
        )
        return
    }

    // ── 首页 ──────────────────────────────────────────────────

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        // 顶部标题
        Column(
            modifier = Modifier.padding(
                start = AppSpacing.XL,
                end = AppSpacing.XL,
                top = AppSpacing.SM,
                bottom = AppSpacing.LG
            )
        ) {
            Text(
                text = "${yearMonth.monthValue} 月预算",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "今天还能花",
                    style = MaterialTheme.typography.headlineLarge
                )
                if (onNavigateToAdd != null) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable(onClick = onNavigateToAdd),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "＋",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Hero 卡片：建议可用额度（核心：回答「今天还能花多少钱？」）
        AppCard(
            modifier = Modifier.padding(horizontal = AppSpacing.LG),
            padding = AppSpacing.XL
        ) {
            Text(
                text = if (hasAnyBudget) "建议可用额度" else "本月已花",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatAmountYuan(if (hasAnyBudget) dailyAvailableCents else totalSpentCents),
                style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
                maxLines = 1,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricBox(
                    label = "本月已花",
                    amount = totalSpentCents,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = if (hasAnyBudget) "剩余预算" else "本月结余",
                    amount = if (hasAnyBudget) remainingBudgetCents else 0L,
                    modifier = Modifier.weight(1f)
                )
            }
            if (!hasAnyBudget) {
                Text(
                    text = "设置预算后，这里会显示每日可用额度",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }

        // 待确认交易提示
        if (unresolvedPendings.isNotEmpty()) {
            AppCard(
                modifier = Modifier
                    .padding(start = AppSpacing.LG, end = AppSpacing.LG, top = 12.dp)
                    .clickable { if (unresolvedPendings.isNotEmpty()) selectedPending = unresolvedPendings.first() },
                padding = AppSpacing.LG
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.MD)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Brand),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${unresolvedPendings.size}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                    }
                    Column {
                        Text(
                            text = "有 ${unresolvedPendings.size} 笔交易需要确认",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "自动识别到通知，但分类还需要你看一眼。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 空状态引导：无交易且无预算时，引导用户开始使用
        if (transactions.isEmpty() && budgetProgressItems.isEmpty()) {
            AppCard(
                modifier = Modifier.padding(start = AppSpacing.LG, end = AppSpacing.LG, top = 14.dp),
                padding = AppSpacing.XL
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "开始记账吧",
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "先记一笔支出，再给常用分类设置预算，\n这里就会显示你的每日可用额度。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    if (onNavigateToAdd != null) {
                        Row(
                            modifier = Modifier.padding(top = AppSpacing.LG),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(AppSpacing.MD.value))
                                    .background(Brand)
                                    .clickable(onClick = onNavigateToAdd)
                                    .padding(horizontal = 20.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = "记一笔",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                            }
                            if (onNavigateToTransactions != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(AppSpacing.MD.value))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable(onClick = onNavigateToTransactions)
                                        .padding(horizontal = 20.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = "设置预算",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 重点预算
        if (budgetProgressItems.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = AppSpacing.XL,
                        end = AppSpacing.XL,
                        top = AppSpacing.XL,
                        bottom = AppSpacing.SM
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "重点预算",
                    style = MaterialTheme.typography.headlineMedium
                )
                if (onNavigateToTransactions != null) {
                    Text(
                        text = "全部",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = Brand
                        ),
                        modifier = Modifier.clickable(onClick = onNavigateToTransactions)
                    )
                }
            }
            budgetProgressItems
                .sortedByDescending { it.progress }
                .take(3)
                .forEach { item ->
                    AppCard(
                        modifier = Modifier
                            .padding(horizontal = AppSpacing.LG, vertical = 5.dp)
                            .then(
                                if (onNavigateToTransactionsForCategory != null) {
                                    Modifier.clickable { onNavigateToTransactionsForCategory(item.categoryId) }
                                } else {
                                    Modifier
                                }
                            ),
                        padding = 15.dp
                    ) {
                        BudgetProgressBar(
                            categoryName = item.categoryName,
                            spentCents = item.spentCents,
                            budgetCents = item.budgetCents
                        )
                    }
                }
        }

        // 最近交易
        if (transactions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = AppSpacing.XL,
                        end = AppSpacing.XL,
                        top = AppSpacing.XL,
                        bottom = AppSpacing.SM
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "最近交易",
                    style = MaterialTheme.typography.headlineMedium
                )
                if (onNavigateToTransactions != null) {
                    Text(
                        text = "账单",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = Brand
                        ),
                        modifier = Modifier.clickable(onClick = onNavigateToTransactions)
                    )
                }
            }
            transactions.take(2).forEach { transaction ->
                AppCard(
                    modifier = Modifier.padding(horizontal = AppSpacing.LG, vertical = 5.dp),
                    padding = AppSpacing.LG
                ) {
                    TransactionRow(transaction = transaction, categories = categories)
                }
            }
        }

        // 底部留白
        Spacer(modifier = Modifier.height(AppSpacing.XXL))
    }
}

@Composable
private fun MetricBox(
    label: String,
    amount: Long,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = formatAmountYuan(amount),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
