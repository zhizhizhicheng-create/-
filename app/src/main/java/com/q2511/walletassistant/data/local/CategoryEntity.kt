package com.q2511.walletassistant.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey
    val id: Long,
    val name: String,
    val parentId: Long? = null,
    val iconText: String,
    val colorHex: String,
    val sortOrder: Int,
    val isDefault: Boolean = true,
    val isActive: Boolean = true
)
