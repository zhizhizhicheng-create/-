package com.q2511.walletassistant.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.q2511.walletassistant.data.local.DefaultCategories
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.MerchantRuleEntity
import com.q2511.walletassistant.ui.components.PrimaryButton
import com.q2511.walletassistant.ui.components.SecondaryButton
import com.q2511.walletassistant.ui.theme.AppSpacing
import com.q2511.walletassistant.ui.theme.TextSecondary
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MerchantRuleScreen(
    activeRulesFlow: Flow<List<MerchantRuleEntity>>,
    categories: List<CategoryEntity> = DefaultCategories.items,
    onAddRule: suspend (MerchantRuleEntity) -> Unit,
    onDeleteRule: suspend (MerchantRuleEntity) -> Unit,
    onToggleRule: suspend (MerchantRuleEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rules by activeRulesFlow.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var showAddDialog by remember { mutableStateOf(false) }
    var newKeyword by remember { mutableStateOf("") }
    var selectedCategoryId by remember(categories) { mutableStateOf(categories.firstOrNull()?.id ?: DefaultCategories.items.first().id) }
    var deleteTarget by remember { mutableStateOf<MerchantRuleEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("商户规则") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("← 返回") }
                },
                actions = {
                    TextButton(onClick = { showAddDialog = true }) { Text("+ 添加") }
                }
            )
        }
    ) { padding ->
        if (rules.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "还没有自定义规则\n点击右上角 + 添加",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = AppSpacing.XL, vertical = AppSpacing.MD),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.SM)
            ) {
                items(rules, key = { it.id }) { rule ->
                    val category = categories.firstOrNull { it.id == rule.categoryId }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (rule.isEnabled)
                                MaterialTheme.colorScheme.surface
                            else
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(AppSpacing.LG),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.keyword,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = category?.name ?: "未知分类(${rule.categoryId})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = rule.isEnabled,
                                onCheckedChange = { enabled -> scope.launch { onToggleRule(rule.copy(isEnabled = enabled)) } }
                            )
                            TextButton(onClick = { deleteTarget = rule }) {
                                Text("删除", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    // 添加规则对话框
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("添加商户规则") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.MD)) {
                    OutlinedTextField(
                        value = newKeyword,
                        onValueChange = { newKeyword = it },
                        label = { Text("商户关键词") },
                        placeholder = { Text("例如：小鹿茶") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("选择分类", style = MaterialTheme.typography.labelMedium)
                    categories.forEach { category ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = selectedCategoryId == category.id,
                                onClick = { selectedCategoryId = category.id }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(category.name)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val keyword = newKeyword.trim()
                        if (keyword.isNotBlank()) {
                            scope.launch {
                                onAddRule(
                                    MerchantRuleEntity(
                                        keyword = keyword,
                                        categoryId = selectedCategoryId,
                                        createdAtMillis = System.currentTimeMillis()
                                    )
                                )
                            }
                            newKeyword = ""
                            showAddDialog = false
                        }
                    },
                    enabled = newKeyword.isNotBlank()
                ) {
                    Text("添加")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("取消") }
            }
        )
    }

    // 删除确认对话框
    deleteTarget?.let { rule ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除规则") },
            text = { Text("确定要删除「${rule.keyword}」的匹配规则吗？此操作不可撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch { onDeleteRule(rule) }
                        deleteTarget = null
                    }
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("取消") }
            }
        )
    }
}
