package com.q2511.walletassistant.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "merchant_rules")
data class MerchantRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** 匹配关键词 */
    val keyword: String,
    /** 对应分类 ID */
    val categoryId: Long,
    /** 是否启用 */
    val isEnabled: Boolean = true,
    /** 优先级：数字越大越优先，用户规则默认高于内置规则 */
    val priority: Int = 100,
    val createdAtMillis: Long,
    val updatedAtMillis: Long = createdAtMillis
)
