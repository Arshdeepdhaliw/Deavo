package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CategoryEntity::class,
        ProfileEntity::class,
        JobEntity::class,
        OfferEntity::class,
        WorkerEntity::class,
        PaymentEntity::class,
        EscrowLedgerEntity::class,
        MessageEntity::class,
        ReviewEntity::class,
        DisputeEntity::class,
        NotificationEntity::class,
        PayoutEntity::class,
        PlatformSettingsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MadadgarDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun profileDao(): ProfileDao
    abstract fun marketplaceDao(): MarketplaceDao

    companion object {
        @Volatile
        private var INSTANCE: MadadgarDatabase? = null

        fun getInstance(context: Context): MadadgarDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MadadgarDatabase::class.java,
                    "madadgar_cache.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
