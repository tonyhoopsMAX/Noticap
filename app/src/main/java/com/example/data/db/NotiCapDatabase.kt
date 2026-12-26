package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [AppRuleEntity::class, NotificationEventEntity::class, ChannelCapEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class NotiCapDatabase : RoomDatabase() {
    abstract fun notiCapDao(): NotiCapDao

    companion object {
        @Volatile
        private var INSTANCE: NotiCapDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `app_rules` ADD COLUMN `tempPassUntilMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `app_rules` ADD COLUMN `repeatBreakthroughEnabled` INTEGER NOT NULL DEFAULT 1")

                db.execSQL("ALTER TABLE `notification_events` ADD COLUMN `holdReason` TEXT")
                db.execSQL("ALTER TABLE `notification_events` ADD COLUMN `isPinned` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `notification_events` ADD COLUMN `isRead` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `notification_events` ADD COLUMN `snoozedUntilMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `notification_events` ADD COLUMN `duplicateCount` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `notification_events` ADD COLUMN `duplicateTimestampsCsv` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `notification_events` ADD COLUMN `channelTag` TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `channel_caps` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `channelName` TEXT NOT NULL,
                        `limitCount` INTEGER NOT NULL,
                        `windowName` TEXT NOT NULL,
                        `modeName` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_channel_caps_packageName` ON `channel_caps` (`packageName`)")
            }
        }

        fun getInstance(context: Context): NotiCapDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NotiCapDatabase::class.java,
                    "noticap_local.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
