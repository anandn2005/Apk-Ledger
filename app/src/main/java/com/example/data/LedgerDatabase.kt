package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

@Database(
    entities = [
        CustomerEntity::class,
        TransactionEntity::class,
        InvoiceEntity::class,
        AuditLogEntity::class,
        RateItemEntity::class,
        PriceHistoryEntity::class,
        NoteEntity::class
    ],
    version = 13,
    exportSchema = false
)
abstract class LedgerDatabase : RoomDatabase() {

    abstract fun ledgerDao(): LedgerDao

    companion object {
        @Volatile
        private var INSTANCE: LedgerDatabase? = null

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
                } catch (e: Exception) {
                    com.example.crashlytics.AppCrashlytics.recordNonFatal(e, "db_migration")
                }
                try {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN archivedAt INTEGER NOT NULL DEFAULT 0")
                } catch (e: Exception) {
                    com.example.crashlytics.AppCrashlytics.recordNonFatal(e, "db_migration")
                }
                try {
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_isArchived` ON `transactions` (`isArchived`)")
                } catch (e: Exception) {
                    com.example.crashlytics.AppCrashlytics.recordNonFatal(e, "db_migration")
                }
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN isMerged INTEGER NOT NULL DEFAULT 0")
                } catch (e: Exception) {
                    com.example.crashlytics.AppCrashlytics.recordNonFatal(e, "db_migration")
                }
                try {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN mergedChildrenJson TEXT NOT NULL DEFAULT '[]'")
                } catch (e: Exception) {
                    com.example.crashlytics.AppCrashlytics.recordNonFatal(e, "db_migration")
                }
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `notes` (
                            `id` TEXT NOT NULL,
                            `text` TEXT NOT NULL DEFAULT '',
                            `label` TEXT NOT NULL DEFAULT 'General',
                            `isChecklist` INTEGER NOT NULL DEFAULT 0,
                            `checklistJson` TEXT NOT NULL DEFAULT '[]',
                            `isPinned` INTEGER NOT NULL DEFAULT 0,
                            `isDone` INTEGER NOT NULL DEFAULT 0,
                            `linkedCustomerId` TEXT NOT NULL DEFAULT '',
                            `linkedCustomerName` TEXT NOT NULL DEFAULT '',
                            `reminderTime` INTEGER NOT NULL DEFAULT 0,
                            `createdAt` INTEGER NOT NULL DEFAULT 0,
                            `updatedAt` INTEGER NOT NULL DEFAULT 0,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_updatedAt` ON `notes` (`updatedAt`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_label` ON `notes` (`label`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_isPinned` ON `notes` (`isPinned`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_isDone` ON `notes` (`isDone`)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_linkedCustomerId` ON `notes` (`linkedCustomerId`)")
                } catch (e: Exception) {
                    com.example.crashlytics.AppCrashlytics.recordNonFatal(e, "db_migration")
                }
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE customers ADD COLUMN area TEXT NOT NULL DEFAULT ''")
                } catch (e: Exception) {
                    com.example.crashlytics.AppCrashlytics.recordNonFatal(e, "db_migration")
                }
                try {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN dueDate INTEGER NOT NULL DEFAULT 0")
                } catch (e: Exception) {
                    com.example.crashlytics.AppCrashlytics.recordNonFatal(e, "db_migration")
                }
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE rate_items ADD COLUMN hasMultipleVariants INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("ALTER TABLE rate_items ADD COLUMN variantsJson TEXT NOT NULL DEFAULT '[]'")
                } catch (e: Exception) {
                    com.example.crashlytics.AppCrashlytics.recordNonFatal(e, "db_migration")
                }
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN quantity REAL NOT NULL DEFAULT 1.0")
                    db.execSQL("ALTER TABLE transactions ADD COLUMN rate REAL NOT NULL DEFAULT 0.0")
                    db.execSQL("ALTER TABLE transactions ADD COLUMN subtotal REAL NOT NULL DEFAULT 0.0")
                } catch (e: Exception) {
                    com.example.crashlytics.AppCrashlytics.recordNonFatal(e, "db_migration")
                }
            }
        }
        
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE customers ADD COLUMN lastUpdated INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("UPDATE customers SET lastUpdated = createdAt WHERE lastUpdated = 0")
                } catch (e: Exception) {
                    com.example.crashlytics.AppCrashlytics.recordNonFatal(e, "db_migration")
                }
                try {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN lastUpdated INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("UPDATE transactions SET lastUpdated = date WHERE lastUpdated = 0")
                } catch (e: Exception) {
                    com.example.crashlytics.AppCrashlytics.recordNonFatal(e, "db_migration")
                }
                try {
                    db.execSQL("ALTER TABLE invoices ADD COLUMN lastUpdated INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("UPDATE invoices SET lastUpdated = issueDate WHERE lastUpdated = 0")
                } catch (e: Exception) {
                    com.example.crashlytics.AppCrashlytics.recordNonFatal(e, "db_migration")
                }
            }
        }

        fun getDatabase(context: Context, scope: CoroutineScope = CoroutineScope(Dispatchers.IO)): LedgerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LedgerDatabase::class.java,
                    "ledgermate_database"
                )
                    .addMigrations(
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
