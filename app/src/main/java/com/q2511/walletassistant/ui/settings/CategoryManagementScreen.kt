package com.q2511.walletassistant.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.ui.components.AppCard
import com.q2511.walletassistant.ui.theme.AppSpacing
import kotlinx.coroutines.launch

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun CategoryManagementScreen(
    categories: List<CategoryEntity>,
    onAddCategory: suspend (String) -> Result<Unit>,
    onDeleteCategory: suspend (Long) -> Result<Unit>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var categoryName by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("分类标签") },
                navigationIcon = { TextButton(onClick = onBack) { Text("← 返回") } },
                actions = { TextButton(onClick = { showAddDialog = true }) { Text("+ 添加") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = AppSpacing.XL,
                top = padding.calculateTopPadding() + AppSpacing.MD,
                end = AppSpacing.XL,
                bottom = padding.calculateBottomPadding() + AppSpacing.XXL
            ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.SM)
        ) {
            item {
                Text(
                    text = "新增后可直接用于记一笔、预算和账单筛选。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(categories, key = { it.id }) { category ->
                AppCard(padding = AppSpacing.LG) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = category.name, style = MaterialTheme.typography.titleMedium)
                        if (category.isDefault) {
                            Text(
                                text = "默认",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            TextButton(onClick = { deleteTarget = category }) {
                                Text("删除", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
            message?.let { result ->
                item {
                    Text(
                        text = result,
                        color = if (result.startsWith("已添加") || result.startsWith("已删除")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("添加分类标签") },
            text = {
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = { categoryName = it.take(12) },
                    label = { Text("标签名称") },
                    placeholder = { Text("例如：宠物") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = categoryName.trim()
                        scope.launch {
                            onAddCategory(name).onSuccess {
                                message = "已添加「$name」"
                                categoryName = ""
                                showAddDialog = false
                            }.onFailure {
                                message = it.message ?: "添加失败，请稍后重试"
                            }
                        }
                    },
                    enabled = categoryName.trim().isNotBlank()
                ) { Text("添加") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("取消") } }
        )
    }

    deleteTarget?.let { category ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除分类标签") },
            text = { Text("确定删除「${category.name}」吗？仅未被账单、预算或商户规则使用的自定义标签可以删除。") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        onDeleteCategory(category.id).onSuccess {
                            message = "已删除「${category.name}」"
                            deleteTarget = null
                        }.onFailure {
                            message = it.message ?: "删除失败，请稍后重试"
                            deleteTarget = null
                        }
                    }
                }) { Text("确认删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("取消") } }
        )
    }
}
