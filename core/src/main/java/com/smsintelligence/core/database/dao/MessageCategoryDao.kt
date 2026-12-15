package com.smsintelligence.core.database.dao

import androidx.room.*
import com.smsintelligence.core.database.entity.MessageCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageCategoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<MessageCategory>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: MessageCategory): Long

    @Update
    suspend fun update(category: MessageCategory)

    @Query("SELECT * FROM message_categories WHERE parent_category_id IS NULL AND is_enabled = 1 ORDER BY priority")
    fun getMainCategories(): Flow<List<MessageCategory>>

    @Query("SELECT * FROM message_categories WHERE parent_category_id = :parentId AND is_enabled = 1 ORDER BY priority")
    fun getSubCategories(parentId: Long): Flow<List<MessageCategory>>

    @Query("SELECT * FROM message_categories WHERE is_enabled = 1 ORDER BY priority")
    fun getAllEnabled(): Flow<List<MessageCategory>>

    @Query("SELECT * FROM message_categories WHERE id = :id")
    suspend fun getById(id: Long): MessageCategory?

    @Query("SELECT * FROM message_categories")
    suspend fun getAll(): List<MessageCategory>

    @Query("DELETE FROM message_categories")
    suspend fun deleteAll()
}