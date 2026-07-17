package com.q2511.walletassistant.data.local

/**
 * 备份数据的内存结构，对应数据库当前全部 4 张表。
 *
 * - 导出时：由 MainActivity 从各 DAO 的 getAll() 组装。
 * - 恢复时：由 BackupExporter 解析 JSON 得到，再交给 WalletDatabase.replaceAll() 覆盖写入。
 *
 * 四张表分别对应：交易、分类、预算、待确认交易。
 */
data class BackupData(
    val transactions: List<TransactionEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val pendingTransactions: List<PendingTransactionEntity> = emptyList(),
    val merchantRules: List<MerchantRuleEntity> = emptyList()
)
