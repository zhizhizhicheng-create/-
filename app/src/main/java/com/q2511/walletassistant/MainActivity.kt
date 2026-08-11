package com.q2511.walletassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import com.q2511.walletassistant.data.local.BudgetEntity
import com.q2511.walletassistant.data.local.CategoryEntity
import com.q2511.walletassistant.data.local.DefaultCategories
import com.q2511.walletassistant.data.local.MerchantRuleEntity
import com.q2511.walletassistant.data.local.NotificationDebugRecordEntity
import com.q2511.walletassistant.data.local.PendingTransactionEntity
import com.q2511.walletassistant.data.local.TransactionEntity
import com.q2511.walletassistant.data.local.BackupData
import com.q2511.walletassistant.data.local.WalletDatabaseProvider
import com.q2511.walletassistant.service.export.BackupExporter
import com.q2511.walletassistant.service.export.CsvExporter
import com.q2511.walletassistant.ui.add.AddTransactionScreen
import com.q2511.walletassistant.ui.budget.BudgetScreen
import com.q2511.walletassistant.ui.components.AppBottomNavigation
import com.q2511.walletassistant.ui.home.HomeScreen
import com.q2511.walletassistant.ui.settings.AccountManagementScreen
import com.q2511.walletassistant.ui.theme.WalletAssistantTheme
import com.q2511.walletassistant.ui.transactions.TransactionListScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val database = WalletDatabaseProvider.getDatabase(this)
        val transactionDao = database.transactionDao()
        val budgetDao = database.budgetDao()
        val categoryDao = database.categoryDao()
        val pendingTransactionDao = database.pendingTransactionDao()
        val merchantRuleDao = database.merchantRuleDao()
        val debugDao = database.notificationDebugRecordDao()
        lifecycleScope.launch {
            categoryDao.insertAllIfAbsent(DefaultCategories.items)
        }
        setContent {
            WalletAssistantTheme {
                WalletAssistantApp(
                    onSaveTransaction = transactionDao::insert,
                    onUpdateTransaction = transactionDao::update,
                    onDeleteTransaction = transactionDao::delete,
                    onSaveBudget = budgetDao::upsert,
                    onSavePendingTransaction = pendingTransactionDao::insert,
                    onConfirmPending = { transaction, pending ->
                        database.confirmPendingTransaction(transaction, pending.id)
                    },
                    onIgnorePending = { pending ->
                        pendingTransactionDao.update(pending.copy(isResolved = true))
                    },
                    onUndoIgnore = pendingTransactionDao::insert,
                    onUndoDelete = transactionDao::insert,
                    onExportCsv = {
                        val transactions = transactionDao.getAll()
                        val categoryNames = categoryDao.getAll().associate { it.id to it.name }
                        CsvExporter.export(transactions, categoryNames)
                    },
                    onExportBackup = {
                        val data = BackupData(
                            transactions = transactionDao.getAll(),
                            categories = categoryDao.getAll(),
                            budgets = budgetDao.getAll(),
                            pendingTransactions = pendingTransactionDao.getAll(),
                            merchantRules = merchantRuleDao.getAll()
                        )
                        BackupExporter.export(data)
                    },
                    onRestoreBackup = { json ->
                        val data = BackupExporter.parse(json)
                        database.replaceAll(data)
                    },
                    observeBudgetsByMonth = budgetDao::observeByMonth,
                    categoriesFlow = categoryDao.observeActiveCategories(),
                    onAddCategory = { name ->
                        runCatching {
                            val normalizedName = name.trim()
                            require(normalizedName.isNotBlank()) { "请输入分类标签名称" }
                            categoryDao.insertAllIfAbsent(DefaultCategories.items)
                            require(categoryDao.getAll().none { it.name.equals(normalizedName, ignoreCase = true) }) {
                                "该分类标签已存在"
                            }
                            val id = categoryDao.nextId()
                            categoryDao.insert(
                                CategoryEntity(
                                    id = id,
                                    name = normalizedName,
                                    iconText = normalizedName.take(1),
                                    colorHex = CustomCategoryColors[(id % CustomCategoryColors.size).toInt()],
                                    sortOrder = id.toInt() * 10,
                                    isDefault = false
                                )
                            )
                            Unit
                        }
                    },
                    onDeleteCategory = { categoryId ->
                        runCatching {
                            val category = requireNotNull(categoryDao.getAll().firstOrNull { it.id == categoryId }) {
                                "分类标签不存在"
                            }
                            require(!category.isDefault) { "默认分类不能删除" }
                            val references = transactionDao.countByCategoryId(categoryId) +
                                budgetDao.countByCategoryId(categoryId) +
                                merchantRuleDao.countByCategoryId(categoryId)
                            require(references == 0) { "该标签仍被账单、预算或商户规则使用，无法删除" }
                            categoryDao.deleteById(categoryId)
                            Unit
                        }
                    },
                    pendingTransactionsFlow = pendingTransactionDao.observePending(),
                    transactionsFlow = transactionDao.observeAllByLatest(),
                    activeRulesFlow = merchantRuleDao.observeAllRules(),
                    onAddRule = merchantRuleDao::insert,
                    onDeleteRule = merchantRuleDao::delete,
                    onToggleRule = merchantRuleDao::update,
                    debugRecordsFlow = debugDao.observeRecent(),
                    onClearDebugRecords = debugDao::clear
                )
            }
        }
    }
}

@Composable
fun WalletAssistantApp(
    onSaveTransaction: suspend (TransactionEntity) -> Long,
    onUpdateTransaction: suspend (TransactionEntity) -> Unit,
    onDeleteTransaction: suspend (TransactionEntity) -> Unit,
    onSaveBudget: suspend (BudgetEntity) -> Unit,
    onSavePendingTransaction: suspend (PendingTransactionEntity) -> Long,
    onConfirmPending: suspend (TransactionEntity, PendingTransactionEntity) -> Unit,
    onIgnorePending: suspend (PendingTransactionEntity) -> Unit,
    onUndoIgnore: (suspend (PendingTransactionEntity) -> Long)? = null,
    onUndoDelete: (suspend (TransactionEntity) -> Long)? = null,
    onExportCsv: (suspend () -> String)? = null,
    onExportBackup: (suspend () -> String)? = null,
    onRestoreBackup: (suspend (String) -> Unit)? = null,
    observeBudgetsByMonth: (String) -> Flow<List<BudgetEntity>>,
    categoriesFlow: Flow<List<CategoryEntity>> = flowOf(DefaultCategories.items),
    onAddCategory: (suspend (String) -> Result<Unit>)? = null,
    onDeleteCategory: (suspend (Long) -> Result<Unit>)? = null,
    pendingTransactionsFlow: Flow<List<PendingTransactionEntity>>,
    transactionsFlow: Flow<List<TransactionEntity>>,
    activeRulesFlow: Flow<List<MerchantRuleEntity>> = flowOf(emptyList()),
    onAddRule: (suspend (MerchantRuleEntity) -> Long)? = null,
    onDeleteRule: (suspend (MerchantRuleEntity) -> Unit)? = null,
    onToggleRule: (suspend (MerchantRuleEntity) -> Unit)? = null,
    debugRecordsFlow: Flow<List<NotificationDebugRecordEntity>> = flowOf(emptyList()),
    onClearDebugRecords: (suspend () -> Unit)? = null
) {
    var selectedScreen by remember { mutableStateOf(AppScreen.Home) }
    var transactionCategoryFilter by remember { mutableStateOf<Long?>(null) }
    val savedCategories by categoriesFlow.collectAsState(initial = emptyList())
    val categories = savedCategories.ifEmpty { DefaultCategories.items }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            AppBottomNavigation {
                AppScreen.entries.forEach { screen ->
                    NavigationBarItem(
                        selected = selectedScreen == screen,
                        onClick = {
                            selectedScreen = screen
                            if (screen == AppScreen.Transactions) transactionCategoryFilter = null
                        },
                        icon = {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = screen.title
                            )
                        },
                        label = { Text(text = screen.title) },
                        alwaysShowLabel = true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedScreen) {
            AppScreen.Home -> {
                HomeScreen(
                    observeBudgetsByMonth = observeBudgetsByMonth,
                    transactionsFlow = transactionsFlow,
                    pendingTransactionsFlow = pendingTransactionsFlow,
                    categories = categories,
                    onConfirmPending = onConfirmPending,
                    onIgnorePending = onIgnorePending,
                    onUndoIgnore = onUndoIgnore,
                    onSaveRule = onAddRule,
                    onNavigateToTransactions = { selectedScreen = AppScreen.Transactions },
                    onNavigateToTransactionsForCategory = { categoryId ->
                        transactionCategoryFilter = categoryId
                        selectedScreen = AppScreen.Transactions
                    },
                    onNavigateToAdd = { selectedScreen = AppScreen.Add },
                    modifier = Modifier.padding(innerPadding)
                )
            }

            AppScreen.Add -> {
                AddTransactionScreen(
                    onSaveTransaction = onSaveTransaction,
                    categories = categories,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            AppScreen.Transactions -> {
                TransactionListScreen(
                    transactionsFlow = transactionsFlow,
                    categories = categories,
                    selectedCategoryId = transactionCategoryFilter,
                    onSelectedCategoryChange = { transactionCategoryFilter = it },
                    onUpdateTransaction = onUpdateTransaction,
                    onDeleteTransaction = onDeleteTransaction,
                    onUndoDelete = onUndoDelete,
                    onNavigateToAdd = { selectedScreen = AppScreen.Add },
                    modifier = Modifier.padding(innerPadding)
                )
            }

            AppScreen.Budget -> {
                BudgetScreen(
                    onSaveBudget = onSaveBudget,
                    observeBudgetsByMonth = observeBudgetsByMonth,
                    transactionsFlow = transactionsFlow,
                    categories = categories,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            AppScreen.Settings -> {
                AccountManagementScreen(
                    categories = categories,
                    onAddCategory = onAddCategory,
                    onDeleteCategory = onDeleteCategory,
                    onSavePendingTransaction = onSavePendingTransaction,
                    onSaveTransaction = onSaveTransaction,
                    onExportCsv = onExportCsv,
                    onExportBackup = onExportBackup,
                    onRestoreBackup = onRestoreBackup,
                    activeRulesFlow = activeRulesFlow,
                    onAddRule = onAddRule,
                    onDeleteRule = onDeleteRule,
                    onToggleRule = onToggleRule,
                    debugRecordsFlow = debugRecordsFlow,
                    onClearDebugRecords = onClearDebugRecords,
                    modifier = Modifier.padding(innerPadding),
                    nestedScreenModifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                )
            }
        }
    }
}

private val CustomCategoryColors = listOf(
    "#007AFF", "#5856D6", "#FF2D55", "#FF9500", "#34C759", "#00C7BE"
)

private enum class AppScreen(
    val title: String,
    val icon: ImageVector,
    val description: String
) {
    Home("首页", Icons.Outlined.Home, "查看本月预算与消费概览"),
    Add("记一笔", Icons.Outlined.AddCircleOutline, "快速记录一笔支出"),
    Transactions("账单", Icons.Outlined.ReceiptLong, "查看历史交易记录"),
    Budget("预算", Icons.Outlined.DonutLarge, "管理每月分类预算"),
    Settings("设置", Icons.Outlined.Settings, "管理权限、备份和规则")
}

@Preview(showBackground = true)
@Composable
fun WalletAssistantAppPreview() {
    WalletAssistantTheme {
        WalletAssistantApp(
            onSaveTransaction = { 1L },
            onUpdateTransaction = {},
            onDeleteTransaction = {},
            onSaveBudget = {},
            onSavePendingTransaction = { 1L },
            onConfirmPending = { _, _ -> },
            onIgnorePending = { },
            onUndoIgnore = { 1L },
            onUndoDelete = { 1L },
            onExportCsv = { "日期,金额(元),分类,商户,备注,来源\n" },
            onExportBackup = { "{}" },
            onRestoreBackup = { },
            observeBudgetsByMonth = { flowOf(emptyList()) },
            pendingTransactionsFlow = flowOf(emptyList()),
            transactionsFlow = flowOf(emptyList()),
            activeRulesFlow = flowOf(emptyList()),
            onAddRule = { 1L },
            onDeleteRule = {},
            onToggleRule = {}
        )
    }
}
