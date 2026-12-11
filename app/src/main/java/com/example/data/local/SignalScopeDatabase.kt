package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SignalLogEntity::class], version = 1, exportSchema = false)
abstract class SignalScopeDatabase : RoomDatabase() {
    abstract fun signalLogDao(): SignalLogDao

    companion object {
        @Volatile
        private var INSTANCE: SignalScopeDatabase? = null

        fun getDatabase(context: Context): SignalScopeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SignalScopeDatabase::class.java,
                    "signal_scope_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
