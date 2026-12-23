package com.retem.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [BillingCycleEntity::class, MeterReadingEntity::class],
    version = 2,
    exportSchema = false
)
abstract class RetemDatabase : RoomDatabase() {
    abstract fun retemDao(): RetemDao

    companion object {
        @Volatile
        private var INSTANCE: RetemDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE billing_cycles ADD COLUMN waterReceiptEffectiveRate REAL")
                db.execSQL("ALTER TABLE billing_cycles ADD COLUMN receiptLearnedNote TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): RetemDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RetemDatabase::class.java,
                    "retem_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
