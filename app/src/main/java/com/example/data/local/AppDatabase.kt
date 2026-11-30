// Casaceram POS
package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProductEntity::class,
        InvoiceEntity::class,
        CustomerEntity::class,
        SupplierEntity::class,
        SupplierMovementEntity::class,
        CaisseMovementEntity::class,
        DailyCaisseCountEntity::class,
        StaffUserEntity::class,
        RolePolicyEntity::class,
        NotificationEntity::class,
        AppKvEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun posDao(): PosDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN pricingUnit TEXT NOT NULL DEFAULT 'carton'")
                db.execSQL("ALTER TABLE products ADD COLUMN prixPiece REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE invoices ADD COLUMN vendeurTel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE invoices ADD COLUMN hidePrices INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE invoices ADD COLUMN whatsappSentBeforePrint INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE staff_users ADD COLUMN phone TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE staff_users ADD COLUMN canViewPrixAchat INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE staff_users ADD COLUMN canModifyPrices INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE staff_users SET canViewPrixAchat = 1, canModifyPrices = 1 WHERE role IN ('admin', 'gerant')")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `role_policies` (
                        `roleId` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `canViewPrixAchat` INTEGER NOT NULL,
                        `canModifyPrices` INTEGER NOT NULL,
                        `canModifyStock` INTEGER NOT NULL,
                        `canEditInvoices` INTEGER NOT NULL,
                        `canDeleteInvoices` INTEGER NOT NULL,
                        `canViewSuppliers` INTEGER NOT NULL,
                        `canViewCaisse` INTEGER NOT NULL,
                        `canManageUsers` INTEGER NOT NULL,
                        `allowedTabsJson` TEXT NOT NULL,
                        PRIMARY KEY(`roleId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE invoices ADD COLUMN hideDetails INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN bain TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN calibre TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN prixGros REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE customers ADD COLUMN tier TEXT NOT NULL DEFAULT 'Particulier'")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_date` ON `invoices` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_reference` ON `invoices` (`reference`)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN unitsPerPalette INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN hasDuoTone INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE products ADD COLUMN tone1Name TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN tone1Hex TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN tone2Name TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN tone2Hex TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE customers ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kader_ceramic_pos.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
