package com.smsintelligence.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.smsintelligence.core.database.dao.*
import com.smsintelligence.core.database.entity.*

@Database(
    entities = [
        SmsMessage::class,
        SmsSender::class,
        ExtractedUrl::class,
        SenderOrganizationMapping::class,
        MessageCategory::class,
        CollectionStatistics::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SmsDatabase : RoomDatabase() {

    abstract fun smsMessageDao(): SmsMessageDao
    abstract fun smsSenderDao(): SmsSenderDao
    abstract fun extractedUrlDao(): ExtractedUrlDao
    abstract fun senderOrganizationMappingDao(): SenderOrganizationMappingDao
    abstract fun messageCategoryDao(): MessageCategoryDao
    abstract fun collectionStatisticsDao(): CollectionStatisticsDao

    companion object {
        const val DATABASE_NAME = "sms_intelligence.db"
    }
}