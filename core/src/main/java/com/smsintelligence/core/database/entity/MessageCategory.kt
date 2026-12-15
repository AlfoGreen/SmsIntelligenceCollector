package com.smsintelligence.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "message_categories",
    indices = [
        Index(value = ["parent_category_id"]),
        Index(value = ["is_enabled"])
    ]
)
data class MessageCategory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "name_fa")
    val nameFa: String,

    @ColumnInfo(name = "parent_category_id")
    val parentCategoryId: Long? = null,

    @ColumnInfo(name = "keywords")
    val keywords: String = "",

    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean = true,

    @ColumnInfo(name = "priority")
    val priority: Int = 0,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)