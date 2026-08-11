package com.q2511.walletassistant.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.q2511.walletassistant.data.local.MerchantRuleEntity
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.NotificationDebugRecordEntity
import com.q2511.walletassistant.data.local.PendingTransactionEntity
import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.ui.components.AppCard
import com.q2511.walletassistant.ui.components.PrimaryButton
import com.q2511.walletassistant.ui.components.SecondaryButton
import com.q2511.walletassistant.ui.ocr.OcrScreen
import com.q2511.walletassistant.ui.theme.AppSpacing
import com.q2511.walletassistant.ui.theme.Brand
import com.q2511.walletassistant.ui.theme.StatusGreen
import com.q2511.walletassistant.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountManagementScreen(
    categories: List<CategoryEntity> = emptyList(),
    onAddCategory: (suspend (String) -> Result<Unit>)? = null,
    onDeleteCategory: (suspend (Long) -> Result<Unit>)? = null,
    onSavePendingTransaction: (suspend (PendingTransactionEntity) -> Long)? = null,
    onSaveTransaction: (suspend (TransactionEntity) -> Long)? = null,
    onExportCsv: (suspend () -> String)? = null,
    onExportBackup: (suspend () -> String)? = null,
    onRestoreBackup: (suspend (String) -> Unit)? = null,
    activeRulesFlow: kotlinx.coroutines.flow.Flow<List<MerchantRuleEntity>>? = null,
    onAddRule: (suspend (MerchantRuleEntity) -> Long)? = null,
    onDeleteRule: (suspend (MerchantRuleEntity) -> Unit)? = null,
    onToggleRule: (suspend (MerchantRuleEntity) -> Unit)? = null,
    debugRecordsFlow: kotlinx.coroutines.flow.Flow<List<NotificationDebugRecordEntity>>? = null,
    onClearDebugRecords: (suspend () -> Unit)? = null,
    modifier: Modifier = Modifier,
    nestedScreenModifier: Modifier = Modifier
) {
    var showOcr by remember { mutableStateOf(false) }
    var showMerchantRules by remember { mutableStateOf(false) }
    var showCategoryManagement by remember { mutableStateOf(false) }
    var showDebugHistory by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var backupExportMessage by remember { mutableStateOf<String?>(null) }
    var isExportingBackup by remember { mutableStateOf(false) }
    var backupRestoreMessage by remember { mutableStateOf<String?>(null) }
    var isRestoring by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var restoreFileContent by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val createDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri == null || onExportCsv == null) return@rememberLauncherForActivityResult
        isExporting = true; exportMessage = null
        coroutineScope.launch {
            runCatching {
                val csv = onExportCsv()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                        ?: throw IllegalStateException("无法写入文件")
                }
            }.onSuccess { exportMessage = "导出成功" }
                .onFailure { exportMessage = "导出失败：${it.localizedMessage ?: "未知错误"}" }
            isExporting = false
        }
    }

    val createBackupDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri == null || onExportBackup == null) return@rememberLauncherForActivityResult
        isExportingBackup = true; backupExportMessage = null
        coroutineScope.launch {
            runCatching {
                val json = onExportBackup()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        ?: throw IllegalStateException("无法写入文件")
                }
            }.onSuccess { backupExportMessage = "备份导出成功" }
                .onFailure { backupExportMessage = "备份导出失败：${it.localizedMessage ?: "未知错误"}" }
            isExportingBackup = false
        }
    }

    val openBackupDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null || onRestoreBackup == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { String(it.readBytes(), Charsets.UTF_8) }
                        ?: throw IllegalStateException("无法读取文件")
                }
            }.onSuccess { restoreFileContent = it; showRestoreConfirm = true }
                .onFailure { backupRestoreMessage = "读取备份文件失败：${it.localizedMessage ?: "未知错误"}" }
        }
    }

    // 恢复确认对话框
    if (showRestoreConfirm && restoreFileContent != null) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false; restoreFileContent = null },
            title = { Text("确认恢复备份") },
            text = { Text("恢复备份将替换当前全部数据。\n\n此操作不可撤销，建议先导出当前数据作为备份。\n\n是否继续？") },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreConfirm = false; isRestoring = true; backupRestoreMessage = null
                    val c = restoreFileContent ?: return@TextButton; val cb = onRestoreBackup ?: return@TextButton
                    restoreFileContent = null
                    coroutineScope.launch {
                        runCatching { cb(c) }.onSuccess { backupRestoreMessage = "备份恢复成功" }
                            .onFailure { backupRestoreMessage = "备份恢复失败：${it.localizedMessage ?: "未知错误"}" }
                        isRestoring = false
                    }
                }) { Text("确认恢复") }
            },
            dismissButton = { TextButton(onClick = { showRestoreConfirm = false; restoreFileContent = null }) { Text("取消") } }
        )
    }

    if (showOcr) {
        Column(modifier = modifier.fillMaxSize().padding(AppSpacing.XL), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton(text = "← 返回设置", onClick = { showOcr = false }, fullWidth = false)
            OcrScreen(onSavePendingTransaction = onSavePendingTransaction, onSaveTransaction = onSaveTransaction, modifier = Modifier.fillMaxSize())
        }
        return
    }

    if (showCategoryManagement && onAddCategory != null && onDeleteCategory != null) {
        CategoryManagementScreen(
            categories = categories,
            onAddCategory = onAddCategory,
            onDeleteCategory = onDeleteCategory,
            onBack = { showCategoryManagement = false },
            modifier = nestedScreenModifier
        )
        return
    }

    if (showMerchantRules && activeRulesFlow != null && onAddRule != null && onDeleteRule != null && onToggleRule != null) {
        val addRef = onAddRule
        val deleteRef = onDeleteRule
        val toggleRef = onToggleRule
        MerchantRuleScreen(
            activeRulesFlow = activeRulesFlow,
            categories = categories,
            onAddRule = { addRef(it) },
            onDeleteRule = { deleteRef(it) },
            onToggleRule = { toggleRef(it) },
            onBack = { showMerchantRules = false },
            modifier = nestedScreenModifier
        )
        return
    }

    if (showDebugHistory && debugRecordsFlow != null && onClearDebugRecords != null) {
        val clearRef = onClearDebugRecords
        NotificationDebugScreen(
            debugRecordsFlow = debugRecordsFlow,
            onClear = { clearRef() },
            onBack = { showDebugHistory = false }
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = AppSpacing.XL),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.SM)
    ) {
        item {
            Column(
                modifier = Modifier.padding(top = AppSpacing.SM, bottom = AppSpacing.SM)
            ) {
                Text(text = "设置", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "权限、规则和本地数据",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = AppSpacing.XS)
                )
            }
        }

        item { SectionTitle("自动识别") }
        item { NotificationAccessSection() }
        if (onAddCategory != null && onDeleteCategory != null) {
            item {
                SettingsRow(icon = "签", iconColor = Brand, title = "分类标签", subtitle = "添加自己需要的支出分类标签", action = {
                    PrimaryButton(text = "管理", onClick = { showCategoryManagement = true }, fullWidth = false)
                })
            }
        }
        if (activeRulesFlow != null) {
            item {
                SettingsRow(icon = "规", iconColor = Brand, title = "商户规则", subtitle = "自定义商户关键词对应的支出分类", action = {
                    PrimaryButton(text = "管理", onClick = { showMerchantRules = true }, fullWidth = false)
                })
            }
        }
        if (debugRecordsFlow != null) {
            item {
                SettingsRow(icon = "史", iconColor = Brand, title = "识别历史", subtitle = "查看通知识别的成功与失败记录", action = {
                    PrimaryButton(text = "查看", onClick = { showDebugHistory = true }, fullWidth = false)
                })
            }
        }

        // OCR
        item { SectionTitle("工具") }
        item {
            SettingsRow(icon = "识", iconColor = Brand, title = "OCR 图片识别", subtitle = "从支付截图或账单图片中识别文字", action = {
                PrimaryButton(text = "打开", onClick = { showOcr = true }, fullWidth = false)
            })
        }

        // 数据
        item { SectionTitle("数据") }
        if (onExportCsv != null) {
            item {
                SettingsRow(icon = "出", iconColor = TextSecondary, title = "导出 CSV", subtitle = "用于表格分析和长期留存", action = {
                    val exporting = isExporting
                    SecondaryButton(
                        text = if (exporting) "导出中" else "导出",
                        onClick = {
                            val d = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.getDefault()).format(Date())
                            createDocument.launch("钱包管理-导出-$d.csv")
                        },
                        enabled = !exporting,
                        fullWidth = false
                    )
                })
                exportMessage?.let { ItemMessage(it) }
            }
        }
        if (onExportBackup != null) {
            item {
                SettingsRow(icon = "备", iconColor = Brand, title = "本地备份", subtitle = "导出 .wabak 备份文件用于换机迁移", action = {
                    val expBackup = isExportingBackup
                    SecondaryButton(
                        text = if (expBackup) "导出中" else "导出",
                        onClick = {
                            val d = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.getDefault()).format(Date())
                            createBackupDocument.launch("钱包管理-备份-$d.wabak")
                        },
                        enabled = !expBackup,
                        fullWidth = false
                    )
                })
                backupExportMessage?.let { ItemMessage(it) }
            }
        }
        if (onRestoreBackup != null) {
            item {
                SettingsRow(icon = "恢", iconColor = TextSecondary, title = "恢复备份", subtitle = "从备份文件恢复全部数据，会替换当前数据", action = {
                    val restoring = isRestoring
                    SecondaryButton(
                        text = if (restoring) "恢复中" else "恢复",
                        onClick = { openBackupDocument.launch(arrayOf("application/octet-stream", "*/*")) },
                        enabled = !restoring,
                        fullWidth = false,
                        isDanger = true
                    )
                })
                backupRestoreMessage?.let { ItemMessage(it) }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.padding(top = AppSpacing.LG, bottom = AppSpacing.SM)
    )
}

@Composable
private fun SettingsRow(
    icon: String,
    iconColor: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    action: @Composable () -> Unit
) {
    AppCard(padding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(iconColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = icon, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = iconColor)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            action()
        }
    }
}

@Composable
private fun ItemMessage(msg: String) {
    Text(
        text = msg,
        style = MaterialTheme.typography.bodyMedium,
        color = if (msg.startsWith("导出成功") || msg.startsWith("备份导出成功") || msg.startsWith("备份恢复成功"))
            StatusGreen else MaterialTheme.colorScheme.error
    )
}
