package com.q2511.walletassistant.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.q2511.walletassistant.data.local.NotificationDebugRecordEntity
import com.q2511.walletassistant.ui.components.AppCard
import com.q2511.walletassistant.ui.theme.AppSpacing
import com.q2511.walletassistant.ui.theme.StatusGreen
import com.q2511.walletassistant.ui.theme.TextSecondary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 识别结果类型对应的颜色和中文名 */
private val resultTypeConfig = mapOf(
    "AutoSaved" to Triple("自动入账", StatusGreen, "✓"),
    "PendingConfirmation" to Triple("待确认", androidx.compose.ui.graphics.Color(0xFFFF9F0A), "?")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationDebugScreen(
    debugRecordsFlow: Flow<List<NotificationDebugRecordEntity>>,
    onClear: suspend () -> Unit,
    onBack: () -> Unit
) {
    val records by debugRecordsFlow.collectAsState(initial = emptyList())
    var showClearConfirm by remember { mutableStateOf(false) }
    var expandedId by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()

    // 统计
    val todayStart = remember {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        cal.timeInMillis
    }
    val todayRecords = records.filter { it.createdAtMillis >= todayStart }
    val autoSavedCount = todayRecords.count { it.resultType == "AutoSaved" }
    val pendingCount = todayRecords.count { it.resultType == "PendingConfirmation" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("识别历史") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("← 返回") }
                },
                actions = {
                    TextButton(onClick = { showClearConfirm = true }) { Text("清空") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 统计概览
            if (todayRecords.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.XL, vertical = AppSpacing.SM),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.LG),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatItem("今日自动入账", "$autoSavedCount 笔", StatusGreen)
                        StatItem("今日待确认", "$pendingCount 笔", androidx.compose.ui.graphics.Color(0xFFFF9F0A))
                    }
                }
            }

            if (records.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("还没有通知识别记录\n收到支付通知后将自动记录", color = TextSecondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = AppSpacing.XL, vertical = AppSpacing.SM),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.SM)
                ) {
                    items(records, key = { it.id }) { record ->
                        val config = resultTypeConfig[record.resultType] ?: Triple(record.resultType, TextSecondary, "-")
                        val isExpanded = expandedId == record.id

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedId = if (isExpanded) null else record.id },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(AppSpacing.LG)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(config.third, color = config.second, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                record.channel ?: "未知来源",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                formatTimeShort(record.createdAtMillis),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            config.first,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = config.second,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (record.amountCents != null) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                "¥${String.format("%.2f", record.amountCents / 100.0)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // 展开详情
                                if (isExpanded) {
                                    Spacer(modifier = Modifier.height(AppSpacing.SM))
                                    HorizontalDivider()
                                    Spacer(modifier = Modifier.height(AppSpacing.SM))
                                    DetailRow("商户", record.merchant ?: "未识别")
                                    record.orderNumber?.let { DetailRow("订单号", it) }
                                    DetailRow("原因", record.reason)
                                    record.rawTitle?.let { DetailRow("通知标题", it) }
                                    record.rawText?.let { DetailRow("通知正文", it) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 清空确认对话框
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空识别历史") },
            text = { Text("确定要清空所有通知识别记录吗？此操作不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { onClear() }
                    showClearConfirm = false
                }) { Text("清空", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun StatItem(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            "$label：",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.width(64.dp)
        )
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

private fun formatTimeShort(millis: Long): String {
    val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
}
