package com.sharuque.sol.memory.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.time.LocalDate

@Entity(tableName = "habits")
@TypeConverters(HabitConverters::class)
data class Habit(
    @PrimaryKey val id: String,
    val name: String,
    val cue: String,                      // "After I pour my morning coffee"
    val behavior: String,                 // "I will do 2 minutes of sunlight exposure"
    val reward: String,                   // "SOL logs readiness boost"
    val phase: HabitPhase,
    val streakCurrent: Int = 0,
    val streakBest: Int = 0,
    val adherenceRate: Float = 0f,        // 0.0-1.0 over last 30 days
    val difficulty: Int = 1,              // 1-5
    val evidence: String,                 // Why this habit matters for this user
    val createdDate: LocalDate,
    val targetBehavior: String,           // The "big" habit this builds toward
    val lastLoggedDate: LocalDate? = null,
    val completionsJson: String = "[]"    // JSON list of LocalDate strings
)

enum class HabitPhase { SEEDING, BUILDING, LOCKED, PAUSED, RETIRED }

class HabitConverters {
    @TypeConverter
    fun fromHabitPhase(phase: HabitPhase): String = phase.name

    @TypeConverter
    fun toHabitPhase(value: String): HabitPhase = HabitPhase.valueOf(value)

    @TypeConverter
    fun fromDate(date: LocalDate?): String? = date?.toString()

    @TypeConverter
    fun toDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it) }
}

@Entity(tableName = "habit_completions")
data class HabitCompletion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: String,
    val date: LocalDate,
    val notes: String? = null,
    val feltDifficulty: Int? = null  // 1-5 user-reported
)

@Entity(tableName = "experiments")
@TypeConverters(ExperimentConverters::class)
data class ExperimentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val hypothesis: String,
    val protocol: String,
    val startDate: LocalDate,
    val durationDays: Int,
    val successMetric: String,
    val status: String = "ACTIVE",
    val baselineValue: Float? = null,
    val conclusion: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

class ExperimentConverters {
    @TypeConverter
    fun fromDate(date: LocalDate): String = date.toString()

    @TypeConverter
    fun toDate(value: String): LocalDate = LocalDate.parse(value)
}
