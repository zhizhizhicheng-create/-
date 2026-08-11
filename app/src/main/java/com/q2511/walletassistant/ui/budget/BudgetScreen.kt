package com.q2511.walletassistant.ui.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.q2511.walletassistant.data.local.BudgetEntity
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.DefaultCategories
import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.ui.add.parseAmountCents
import com.q2511.walletassistant.ui.components.AppCard
import com.q2511.walletassistant.ui.components.AppScreenHeader
import com.q2511.walletassistant.ui.components.AppTextField
import com.q2511.walletassistant.ui.components.BudgetProgressBar
import com.q2511.walletassistant.ui.components.CategoryChipGroup
import com.q2511.walletassistant.ui.components.PrimaryButton
import com.q2511.walletassistant.ui.theme.AppSpacing
import com.q2511.walletassistant.ui.transactions.formatAmountYuan
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Composable
fun BudgetScreen(
    onSaveBudget: suspend (BudgetEntity) -> Unit,
    observeBudgetsByMonth: (String) -> Flow<List<BudgetEntity>>,
    transactionsFlow: Flow<List<TransactionEntity>>,
    categories: List<CategoryEntity> = DefaultCategories.items,
    modifier: Modifier = Modifier
) {
    val currentMonth = remember { YearMonth.now().toString() }
    var monthText by remember { mutableStateOf(currentMonth) }
    var amountText by remember { mutableStateOf("") }
    var selectedCategoryId by remember(categories) {
        mutableStateOf(categories.firstOrNull()?.id ?: DefaultCategories.items.first().id)
    }
    var message by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val normalizedMonth = monthText.trim()
    val isValid = remember(normalizedMonth) { isValidMonth(normalizedMonth) }
    val budgetsFlow = remember(normalizedMonth) {
        if (isValid) observeBudgetsByMonth(normalizedMonth) else flowOf(emptyList())
    }
    val budgets by budgetsFlow.collectAsState(initial = emptyList())
    val transactions by transactionsFlow.collectAsState(initial = emptyList())
    val progressItems = remember(budgets, transactions, normalizedMonth, categories) {
        if (isValid) buildBudgetProgressItems(month = normalizedMonth, budgets = budgets, transactions = transactions, categories = categories)
        else emptyList()
    }

    val totalBudgetCents = budgets.sumOf { it.amountCents }
    val totalSpent = progressItems.sumOf { it.spentCents }
    val remainingCents = (totalBudgetCents - totalSpent).coerceAtLeast(0)
    val overallProgress = if (totalBudgetCents > 0) totalSpent.toFloat() / totalBudgetCents else 0f

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AppSpacing.XL),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.LG)
    ) {
        AppScreenHeader(
            title = "预算",
            eyebrow = "$currentMonth 预算管理"
        )

        // Hero 卡片：总预算概览
        AppCard(padding = AppSpacing.XL) {
            // 简单环形进度替代
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    text = "总预算使用",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(overallProgress * 100).toInt()}%",
                    maxLines = 1,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = when {
                            overallProgress >= 1f -> MaterialTheme.colorScheme.error
                            overallProgress >= 0.8f -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricChip(label = "月预算", amount = totalBudgetCents, modifier = Modifier.weight(1f))
                MetricChip(label = "剩余预算", amount = remainingCents, modifier = Modifier.weight(1f))
            }
        }

        // 设置预算表单
        AppCard(padding = AppSpacing.LG) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.MD)) {
                AppTextField(
                    value = monthText,
                    onValueChange = { monthText = it },
                    label = "月份",
                    placeholder = "例如 2026-06"
                )
                Text(text = "分类", style = MaterialTheme.typography.headlineMedium)
                CategoryChipGroup(
                    categories = categories,
                    selectedId = selectedCategoryId,
                    onSelect = { selectedCategoryId = it }
                )
                AppTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = "预算金额",
                    placeholder = "例如 1500",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                PrimaryButton(
                    text = if (isSaving) "保存中" else "保存预算",
                    enabled = !isSaving,
                    onClick = {
                        val amountCents = parseAmountCents(amountText)
                        if (!isValid) { message = "请输入正确的月份，例如 2026-06"; return@PrimaryButton }
                        if (amountCents == null) { message = "请输入正确的预算金额"; return@PrimaryButton }
                        isSaving = true; message = null
                        coroutineScope.launch {
                            runCatching {
                                onSaveBudget(BudgetEntity(
                                    month = normalizedMonth,
                                    categoryId = selectedCategoryId,
                                    amountCents = amountCents,
                                    updatedAtMillis = System.currentTimeMillis()
                                ))
                            }.onSuccess { message = "预算已更新"; amountText = "" }
                                .onFailure { message = "保存失败，请稍后重试" }
                            isSaving = false
                        }
                    }
                )
                message?.let {
                    Text(text = it, style = MaterialTheme.typography.bodyMedium,
                        color = if (it.startsWith("预算已更新")) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error)
                }
            }
        }

        // 分类预算进度
        if (isValid && progressItems.isNotEmpty()) {
            Text(
                text = "分类预算",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = AppSpacing.SM)
            )
            progressItems.forEach { item ->
                val daysInMonth = YearMonth.parse(normalizedMonth).lengthOfMonth()
                val dailyHint = if (item.remainingCents > 0 && daysInMonth > 0) {
                    "每天还能花 ${formatAmountYuan(item.remainingCents / daysInMonth)}"
                } else {
                    "已超预算 ${formatAmountYuan(-item.remainingCents)}"
                }
                AppCard(
                    modifier = Modifier.padding(vertical = 5.dp),
                    padding = 15.dp
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(text = item.categoryName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = dailyHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.remainingCents < 0) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${formatAmountYuan(item.remainingCents)} 剩余",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        BudgetProgressBar(
                            categoryName = "", // name already shown above
                            spentCents = item.spentCents,
                            budgetCents = item.budgetCents,
                            animated = false
                        )
                    }
                }
            }
        } else if (isValid) {
            Text(
                text = "这个月还没有设置分类预算",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(AppSpacing.XXL))
    }
}

@Composable
private fun MetricChip(label: String, amount: Long, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(color = MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(
            text = formatAmountYuan(amount),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun isValidMonth(month: String): Boolean =
    runCatching { YearMonth.parse(month) }.isSuccess
