package com.q2511.walletassistant.ui.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.q2511.walletassistant.data.local.DefaultCategories
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.ui.add.parseAmountCents
import com.q2511.walletassistant.ui.components.AppCard
import com.q2511.walletassistant.ui.components.CategoryChipGroup
import com.q2511.walletassistant.ui.components.PrimaryButton
import com.q2511.walletassistant.ui.components.SecondaryButton
import com.q2511.walletassistant.ui.theme.AppSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun EditTransactionScreen(
    transaction: TransactionEntity,
    categories: List<CategoryEntity> = DefaultCategories.items,
    onUpdateTransaction: suspend (TransactionEntity) -> Unit,
    onDeleteTransaction: suspend (TransactionEntity) -> Unit,
    onUndoDelete: (suspend (TransactionEntity) -> Long)? = null,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var amountText by remember(transaction.id) { mutableStateOf(formatAmountYuan(transaction.amountCents)) }
    var merchantText by remember(transaction.id) { mutableStateOf(transaction.merchant.orEmpty()) }
    var noteText by remember(transaction.id) { mutableStateOf(transaction.note.orEmpty()) }
    var selectedCategoryId by remember(transaction.id) {
        mutableStateOf(transaction.categoryId ?: categories.first().id)
    }
    var message by remember(transaction.id) { mutableStateOf<String?>(null) }
    var isSaving by remember(transaction.id) { mutableStateOf(false) }
    var isDeleting by remember(transaction.id) { mutableStateOf(false) }
    var showDeleteConfirm by remember(transaction.id) { mutableStateOf(false) }
    var isDeleted by remember(transaction.id) { mutableStateOf(false) }
    val snackbarHostState = remember(transaction.id) { SnackbarHostState() }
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
            Text(
                text = "编辑支出",
                style = MaterialTheme.typography.headlineMedium
            )

            AppCard(padding = AppSpacing.LG) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.MD)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("金额") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                        enabled = !isDeleted
                    )

                    Text(text = "分类", style = MaterialTheme.typography.headlineMedium)
                    CategoryChipGroup(
                        categories = categories,
                        selectedId = selectedCategoryId,
                        onSelect = { selectedCategoryId = it }
                    )

                    OutlinedTextField(
                        value = merchantText,
                        onValueChange = { merchantText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("商户") },
                        singleLine = true,
                        enabled = !isDeleted
                    )

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("备注") },
                        enabled = !isDeleted
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryButton(
                            text = "取消",
                            onClick = onCancel,
                            enabled = !isSaving && !isDeleting,
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = if (isSaving) "保存中" else "保存修改",
                            enabled = !isSaving && !isDeleting && !isDeleted,
                            onClick = {
                                val amountCents = parseAmountCents(amountText)
                                if (amountCents == null) {
                                    message = "金额格式不正确，请输入正确的金额"
                                    return@PrimaryButton
                                }
                                isSaving = true; message = null
                                coroutineScope.launch {
                                    runCatching {
                                        onUpdateTransaction(
                                            transaction.copy(
                                                amountCents = amountCents,
                                                categoryId = selectedCategoryId,
                                                merchant = merchantText.trim().ifBlank { null },
                                                note = noteText.trim().ifBlank { null },
                                                updatedAtMillis = System.currentTimeMillis()
                                            )
                                        )
                                    }.onSuccess { onCancel() }
                                        .onFailure { message = "保存失败，请稍后重试" }
                                    isSaving = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    SecondaryButton(
                        text = if (isDeleting) "删除中" else "删除这笔",
                        enabled = !isSaving && !isDeleting && !isDeleted,
                        onClick = { showDeleteConfirm = true },
                        isDanger = true
                    )
                }
            }

            if (showDeleteConfirm) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = { Text("确认删除") },
                    text = { Text("删除后可以撤销。\n\n金额：${formatAmountYuan(transaction.amountCents)}\n商户：${transaction.merchant ?: "未填写"}") },
                    confirmButton = {
                        TextButton(onClick = {
                            showDeleteConfirm = false; isDeleting = true; message = null
                            coroutineScope.launch {
                                runCatching { onDeleteTransaction(transaction) }
                                    .onSuccess {
                                        isDeleted = true
                                        isDeleting = false
                                        // 显示 Snackbar 供撤销
                                        val job = launch {
                                            val actionLabel = if (onUndoDelete != null) "撤销" else "知道了"
                                            val result = snackbarHostState.showSnackbar(
                                                message = "已删除",
                                                actionLabel = actionLabel,
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed && onUndoDelete != null) {
                                                // 用户点击了撤销
                                                runCatching {
                                                    onUndoDelete(transaction)
                                                }.onSuccess {
                                                    isDeleted = false
                                                }.onFailure {
                                                    message = "撤销失败，请稍后重试"
                                                }
                                            }
                                        }
                                        // 5 秒后自动返回列表（给用户留出撤销时间）
                                        delay(5000)
                                        job.cancel()
                                        if (isDeleted) onCancel()
                                    }
                                    .onFailure {
                                        message = "删除失败，请稍后重试"
                                        isDeleting = false
                                    }
                            }
                        }) { Text("确认删除", color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") } }
                )
            }

            message?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (it.startsWith("已保存") || it.startsWith("保存"))
                        MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
