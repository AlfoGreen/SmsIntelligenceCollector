package com.smsintelligence.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room database migrations for SMS Intelligence Collector.
 * Future migrations should be added here.
 */
object DatabaseMigrations {

    /**
     * Migration from version 1 to 2 (placeholder for future use).
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Future schema changes
        }
    }

    fun getAllMigrations(): Array<Migration> {
        return arrayOf(MIGRATION_1_2)
    }
}