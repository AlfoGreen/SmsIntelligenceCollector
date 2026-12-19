package com.smsintelligence.core.database.dao

import androidx.room.*
import com.smsintelligence.core.database.entity.SenderOrganizationMapping
import kotlinx.coroutines.flow.Flow

@Dao
interface SenderOrganizationMappingDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(mapping: SenderOrganizationMapping): Long

    @Update
    suspend fun update(mapping: SenderOrganizationMapping)

    @Query("SELECT * FROM sender_organization_mappings WHERE sender_id = :senderId")
    suspend fun getMappingsBySenderId(senderId: Long): List<SenderOrganizationMapping>

    @Query("SELECT * FROM sender_organization_mappings ORDER BY id")
    suspend fun getAllMappingsOnce(): List<SenderOrganizationMapping>

    @Query("SELECT * FROM sender_organization_mappings WHERE organization_name = :orgName")
    fun getMappingsByOrganization(orgName: String): Flow<List<SenderOrganizationMapping>>

    @Query("SELECT * FROM sender_organization_mappings WHERE verification_status = :status")
    fun getMappingsByVerificationStatus(status: String): Flow<List<SenderOrganizationMapping>>

    @Query("DELETE FROM sender_organization_mappings WHERE sender_id = :senderId")
    suspend fun deleteBySenderId(senderId: Long)

    @Query("DELETE FROM sender_organization_mappings")
    suspend fun deleteAll()
}

data class OrganizationMappingWithSender(
    val organization_name: String,
    val brand_name: String,
    val sender_address_normalized: String,
    val relationship_type: String,
    val confidence_score: Float,
    val verification_status: String
)
