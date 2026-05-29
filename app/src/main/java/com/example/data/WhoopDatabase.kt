package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [WhoopRecord::class], version = 1, exportSchema = false)
abstract class WhoopDatabase : RoomDatabase() {
    abstract fun whoopDao(): WhoopDao

    companion object {
        @Volatile
        private var INSTANCE: WhoopDatabase? = null

        fun getDatabase(context: Context): WhoopDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WhoopDatabase::class.java,
                    "whoop_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
