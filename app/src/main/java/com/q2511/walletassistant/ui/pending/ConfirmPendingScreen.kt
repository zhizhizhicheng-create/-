package com.q2511.walletassistant.ui.pending

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.MerchantRuleEntity
import com.q2511.walletassistant.data.local.PendingTransactionEntity
import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.ui.components.AppCard
import com.q2511.walletassistant.ui.components.CategoryChipGroup
import com.q2511.walletassistant.ui.components.PrimaryButton
import com.q2511.walletassistant.ui.components.SecondaryButton
import com.q2511.walletassistant.ui.theme.AppSpacing
import com.q2511.walletassistant.ui.transactions.formatAmountYuan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ConfirmPendingScreen(
    pendingTransaction: PendingTransactionEntity,
    categories: List<CategoryEntity>,
    onConfirm: suspend (TransactionEntity, PendingTransactionEntity) -> Unit,
    onIgnore: suspend (PendingTransactionEntity) -> Unit,
    onUndoIgnore: (suspend (PendingTransactionEntity) -> Long)? = null,
    onCancel: () -> Unit,
    onSaveRule: (suspend (MerchantRuleEntity) -> Long)? = null,
    modifier: Modifier = Modifier
) {
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var noteText by remember { mutableStateOf("") }
    var showIgnoreConfirm by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var isIgnored by remember { mutableStateOf(false) }
    var rememberRule by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    shape = MaterialTheme.shapes.medium
                )
            }
        },
        modifier = modifier
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(scaffoldPadding)
                .padding(horizontal = AppSpacing.XL),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.LG)
        ) {
            // 顶部
            Text(
                text = "自动识别",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 返回
            SecondaryButton(text = "← 返回首页", onClick = onCancel, fullWidth = false)

            // 交易详情卡片
            AppCard(padding = AppSpacing.LG) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = formatAmountYuan(pendingTransaction.amountCents),
                        style = MaterialTheme.typography.displayLarge
                    )
                    Text(
                        text = pendingTransaction.merchant ?: "未知商户",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = pendingTransaction.channel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 通知原文
            val rawContent = listOfNotNull(pendingTransaction.rawTitle, pendingTransaction.rawText)
                .joinToString("\n").trim()
            if (rawContent.isNotBlank()) {
                AppCard(padding = AppSpacing.LG) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = "通知原文", style = MaterialTheme.typography.titleMedium)
                        Text(text = rawContent, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 分类选择
            AppCard(padding = AppSpacing.LG) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.MD)) {
                    Text(text = "选择分类", style = MaterialTheme.typography.headlineMedium)
                    CategoryChipGroup(
                        categories = categories,
                        selectedId = selectedCategoryId,
                        onSelect = { selectedCategoryId = it }
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("备注（可选）") },
                        placeholder = { Text("例如：自动识别，分类已确认") },
                        singleLine = true,
                        enabled = !isProcessing && !isIgnored
                    )
                    // 记住该商户：仅在商户名存在且有 onSaveRule 回调时显示
                    if (pendingTransaction.merchant != null && onSaveRule != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = rememberRule,
                                onCheckedChange = { rememberRule = it },
                                enabled = !isProcessing && !isIgnored
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "记住「${pendingTransaction.merchant}」的分类",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // 操作按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SecondaryButton(
                    text = "忽略",
                    enabled = !isProcessing && !isIgnored,
                    onClick = { showIgnoreConfirm = true },
                    modifier = Modifier.weight(1f)
                )
                PrimaryButton(
                    text = if (isProcessing) "保存中" else "确认入账",
                    enabled = selectedCategoryId != null && !isProcessing && !isIgnored,
                    onClick = {
                        val catId = selectedCategoryId ?: return@PrimaryButton
                        val merchant = pendingTransaction.merchant
                        isProcessing = true; message = null
                        coroutineScope.launch {
                            runCatching {
                                onConfirm(
                                    TransactionEntity(
                                        amountCents = pendingTransaction.amountCents,
                                        categoryId = catId,
                                        merchant = merchant,
                                        note = noteText.trim().ifBlank { "由待确认交易确认入账" },
                                        occurredAtMillis = pendingTransaction.notificationPostTimeMillis,
                                        source = "notification:confirmed:${pendingTransaction.channel}",
                                        createdAtMillis = System.currentTimeMillis()
                                    ),
                                    pendingTransaction
                                )
                                // 记住该商户的分类：确认入账后自动创建规则
                                if (rememberRule && merchant != null && onSaveRule != null) {
                                    runCatching {
                                        onSaveRule(
                                            MerchantRuleEntity(
                                                keyword = merchant,
                                                categoryId = catId,
                                                createdAtMillis = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                }
                            }.onSuccess { onCancel() }
                                .onFailure { message = "确认入账失败，请稍后重试"; isProcessing = false }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // 忽略确认
            if (showIgnoreConfirm) {
                AlertDialog(
                    onDismissRequest = { showIgnoreConfirm = false },
                    title = { Text("确认忽略") },
                    text = { Text("忽略可撤销。\n\n金额：${formatAmountYuan(pendingTransaction.amountCents)}\n商户：${pendingTransaction.merchant ?: "未知商户"}") },
                    confirmButton = {
                        TextButton(onClick = {
                            showIgnoreConfirm = false; isProcessing = true; message = null
                            coroutineScope.launch {
                                runCatching { onIgnore(pendingTransaction) }
                                    .onSuccess {
                                        isIgnored = true
                                        isProcessing = false
                                        // 显示 Snackbar 供撤销
                                        val job = launch {
                                            val actionLabel = if (onUndoIgnore != null) "撤销" else "知道了"
                                            val result = snackbarHostState.showSnackbar(
                                                message = "已忽略",
                                                actionLabel = actionLabel,
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed && onUndoIgnore != null) {
                                                runCatching {
                                                    onUndoIgnore(pendingTransaction)
                                                }.onSuccess {
                                                    isIgnored = false
                                                }.onFailure {
                                                    message = "撤销失败，请稍后重试"
                                                }
                                            }
                                        }
                                        delay(5000)
                                        job.cancel()
                                        if (isIgnored) onCancel()
                                    }
                                    .onFailure { message = "操作失败，请稍后重试"; isProcessing = false }
                            }
                        }) { Text("确认忽略", color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = { TextButton(onClick = { showIgnoreConfirm = false }) { Text("取消") } }
                )
            }

            message?.let {
                Text(text = it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            Spacer(modifier = Modifier.height(AppSpacing.XXL))
        }
    }
}
