package com.example.data.database

import android.content.Context
import androidx.room.*
import com.example.data.dao.RoutineDao
import com.example.data.model.Routine
import com.example.data.model.RoutineCompletion

@Database(entities = [Routine::class, RoutineCompletion::class], version = 1, exportSchema = false)
abstract class RoutineDatabase : RoomDatabase() {
    abstract val routineDao: RoutineDao

    companion object {
        @Volatile
        private var INSTANCE: RoutineDatabase? = null

        fun getDatabase(context: Context): RoutineDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RoutineDatabase::class.java,
                    "routine_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
