package com.q2511.walletassistant.data.local

import android.content.Context
import androidx.room.Room

object WalletDatabaseProvider {
    @Volatile
    private var database: WalletDatabase? = null

    fun getDatabase(context: Context): WalletDatabase {
        return database ?: synchronized(this) {
            database ?: Room.databaseBuilder(
                context.applicationContext,
                WalletDatabase::class.java,
                WalletDatabase.DATABASE_NAME
            )
                .addMigrations(
                    WalletMigrations.MIGRATION_2_3,
                    WalletMigrations.MIGRATION_3_4,
                    WalletMigrations.MIGRATION_4_5,
                    WalletMigrations.MIGRATION_5_6,
                    WalletMigrations.MIGRATION_6_7,
                    WalletMigrations.MIGRATION_7_8,
                    WalletMigrations.MIGRATION_8_9,
                    WalletMigrations.MIGRATION_9_10,
                    WalletMigrations.MIGRATION_10_11
                )
                .build()
                .also { database = it }
        }
    }
}
