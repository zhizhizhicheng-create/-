package com.q2511.walletassistant.ui.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.DefaultCategories
import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.ui.components.AppCard
import com.q2511.walletassistant.ui.components.AppScreenHeader
import com.q2511.walletassistant.ui.components.AppTextField
import com.q2511.walletassistant.ui.components.CategoryChipGroup
import com.q2511.walletassistant.ui.components.PrimaryButton
import com.q2511.walletassistant.ui.theme.AppSpacing
import kotlinx.coroutines.launch

@Composable
fun AddTransactionScreen(
    onSaveTransaction: suspend (TransactionEntity) -> Long,
    categories: List<CategoryEntity> = DefaultCategories.items,
    modifier: Modifier = Modifier
) {
    var amountText by remember { mutableStateOf("") }
    var merchantText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var selectedCategoryId by remember(categories) { mutableStateOf(categories.firstOrNull()?.id) }
    var message by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AppSpacing.XL),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.LG)
    ) {
        AppScreenHeader(
            title = "记一笔",
            eyebrow = "快速记录"
        )

        AppCard(
            padding = AppSpacing.LG
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AppTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = "金额",
                    placeholder = "¥ 0.00",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.ExtraBold
                    )
                )

                // 分类
                Text(
                    text = "分类",
                    style = MaterialTheme.typography.headlineMedium
                )
                CategoryChipGroup(
                    categories = categories,
                    selectedId = selectedCategoryId,
                    onSelect = { selectedCategoryId = it }
                )

                AppTextField(
                    value = merchantText,
                    onValueChange = { merchantText = it },
                    label = "商户",
                    placeholder = "例如 瑞幸咖啡"
                )

                AppTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = "备注",
                    placeholder = "可选"
                )

                // 保存按钮
                PrimaryButton(
                    text = if (isSaving) "保存中" else "保存支出",
                    enabled = !isSaving,
                    onClick = {
                        val amountCents = parseAmountCents(amountText)
                        if (amountCents == null) {
                            message = "金额格式不正确，请输入正确的金额"
                            return@PrimaryButton
                        }

                        isSaving = true
                        message = null
                        coroutineScope.launch {
                            runCatching {
                                onSaveTransaction(
                                    TransactionEntity(
                                        amountCents = amountCents,
                                        categoryId = selectedCategoryId,
                                        merchant = merchantText.trim().ifBlank { null },
                                        note = noteText.trim().ifBlank { null },
                                        occurredAtMillis = System.currentTimeMillis(),
                                        source = "manual"
                                    )
                                )
                            }.onSuccess {
                                amountText = ""
                                merchantText = ""
                                noteText = ""
                                selectedCategoryId = categories.firstOrNull()?.id
                                message = "已保存这笔支出"
                            }.onFailure {
                                message = "保存失败，请稍后重试"
                            }
                            isSaving = false
                        }
                    }
                )
            }
        }

        // 消息提示
        message?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = if (it.startsWith("已保存"))
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.error
            )
        }
    }
}
