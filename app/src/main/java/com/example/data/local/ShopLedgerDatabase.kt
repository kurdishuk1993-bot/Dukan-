package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.InitialExcelSeed

@Database(
    entities = [
        AppStateEntity::class,
        LedgerConfigEntity::class,
        DayRecordEntity::class,
        CigaretteItemEntity::class,
        CigaretteBatchEntity::class,
        FixedExpenseEntity::class,
        RecycleBinEntryEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class ShopLedgerDatabase : RoomDatabase() {
    abstract fun shopLedgerDao(): ShopLedgerDao

    companion object {
        @Volatile
        private var INSTANCE: ShopLedgerDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cigarette_batches` (
                        `id` TEXT NOT NULL,
                        `cigaretteId` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `label` TEXT NOT NULL,
                        `quantity` REAL NOT NULL,
                        `note` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cigarette_batches_cigaretteId` ON `cigarette_batches` (`cigaretteId`)"
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `cigarette_batches` (`id`, `cigaretteId`, `sortOrder`, `label`, `quantity`, `note`)
                    SELECT `id` || '_b1', `id`, 1, 'هێنراو ١', `q1`, '' FROM `cigarettes` WHERE `q1` > 0
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `cigarette_batches` (`id`, `cigaretteId`, `sortOrder`, `label`, `quantity`, `note`)
                    SELECT `id` || '_b2', `id`, 2, 'هێنراو ٢', `q2`, '' FROM `cigarettes` WHERE `q2` > 0
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val defaultId = InitialExcelSeed.LEDGER_ID
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_state` (
                        `id` INTEGER NOT NULL,
                        `activeLedgerId` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "INSERT OR IGNORE INTO `app_state` (`id`, `activeLedgerId`) VALUES (1, '$defaultId')"
                )

                db.execSQL(
                    "ALTER TABLE `day_records` ADD COLUMN `ledgerId` TEXT NOT NULL DEFAULT '$defaultId'"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_day_records_ledgerId` ON `day_records` (`ledgerId`)"
                )

                db.execSQL(
                    "ALTER TABLE `cigarettes` ADD COLUMN `ledgerId` TEXT NOT NULL DEFAULT '$defaultId'"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cigarettes_ledgerId` ON `cigarettes` (`ledgerId`)"
                )

                db.execSQL(
                    "ALTER TABLE `cigarette_batches` ADD COLUMN `ledgerId` TEXT NOT NULL DEFAULT '$defaultId'"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cigarette_batches_ledgerId` ON `cigarette_batches` (`ledgerId`)"
                )

                db.execSQL(
                    "ALTER TABLE `fixed_expenses` ADD COLUMN `ledgerId` TEXT NOT NULL DEFAULT '$defaultId'"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_fixed_expenses_ledgerId` ON `fixed_expenses` (`ledgerId`)"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recycle_bin` (
                        `id` TEXT NOT NULL,
                        `scopeType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `activeLedgerId` TEXT NOT NULL,
                        `deletedAtMillis` INTEGER NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ShopLedgerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShopLedgerDatabase::class.java,
                    "hisabati_dukan_db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
