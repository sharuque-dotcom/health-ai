package com.sharuque.sol.memory

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.sharuque.sol.memory.dao.EpisodeDao
import com.sharuque.sol.memory.dao.FactDao
import com.sharuque.sol.memory.dao.HabitDao
import com.sharuque.sol.memory.entities.*

@Database(
    entities = [
        Episode::class,
        Fact::class,
        Habit::class,
        HabitCompletion::class,
        ExperimentEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(
    EpisodeConverters::class,
    FactConverters::class,
    HabitConverters::class,
    ExperimentConverters::class
)
abstract class SolDatabase : RoomDatabase() {

    abstract fun episodeDao(): EpisodeDao
    abstract fun factDao(): FactDao
    abstract fun habitDao(): HabitDao

    companion object {
        private const val DB_NAME = "sol_memory.db"

        fun create(context: Context): SolDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                SolDatabase::class.java,
                DB_NAME
            )
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
