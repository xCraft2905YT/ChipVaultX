package com.afrtzsrg.chipvaultx.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.afrtzsrg.chipvaultx.data.local.dao.PlayerDao
import com.afrtzsrg.chipvaultx.data.local.dao.TransactionDao
import com.afrtzsrg.chipvaultx.data.local.entity.PlayerEntity
import com.afrtzsrg.chipvaultx.data.local.entity.TransactionEntity

@Database(
    entities = [
        PlayerEntity::class,
        TransactionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ChipVaultDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        const val DATABASE_NAME = "chipvaultx.db"

        @Volatile
        private var instance: ChipVaultDatabase? = null

        fun getInstance(context: Context): ChipVaultDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChipVaultDatabase::class.java,
                    DATABASE_NAME
                )
                    .build()
                    .also { instance = it }
            }
        }
    }
}
