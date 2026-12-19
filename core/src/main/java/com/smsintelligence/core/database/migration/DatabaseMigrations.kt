package com.smsintelligence.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room database migrations for SMS Intelligence Collector.
 * Future migrations should be added here.
 */
object DatabaseMigrations {

    /**
     * Version 2 adds the engagement (action-based / advertising) dimension.
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "ALTER TABLE sms_messages ADD COLUMN engagement_type TEXT NOT NULL DEFAULT 'UNKNOWN'"
            )
        }
    }

    fun getAllMigrations(): Array<Migration> {
        return arrayOf(MIGRATION_1_2)
    }
}