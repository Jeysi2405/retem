package com.retem.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [BillingCycleEntity::class, MeterReadingEntity::class],
    version = 1,
    exportSchema = false
)
abstract class RetemDatabase : RoomDatabase() {
    abstract fun retemDao(): RetemDao

    companion object {
        @Volatile
        private var INSTANCE: RetemDatabase? = null

        fun getInstance(context: Context): RetemDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RetemDatabase::class.java,
                    "retem_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
