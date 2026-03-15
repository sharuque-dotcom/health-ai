package com.sharuque.sol.memory.dao

import androidx.room.*
import com.sharuque.sol.memory.entities.Habit
import com.sharuque.sol.memory.entities.HabitCompletion
import com.sharuque.sol.memory.entities.HabitPhase
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface HabitDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: Habit)

    @Update
    suspend fun updateHabit(habit: Habit)

    @Query("SELECT * FROM habits WHERE phase NOT IN ('RETIRED') ORDER BY createdDate DESC")
    fun observeActiveHabits(): Flow<List<Habit>>

    @Query("SELECT * FROM habits WHERE phase NOT IN ('RETIRED')")
    suspend fun getActiveHabits(): List<Habit>

    @Query("SELECT * FROM habits WHERE phase = 'SEEDING' OR phase = 'BUILDING'")
    suspend fun getInProgressHabits(): List<Habit>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getHabitById(id: String): Habit?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun logCompletion(completion: HabitCompletion)

    @Query("""
        SELECT * FROM habit_completions
        WHERE habitId = :habitId AND date >= :fromDate
        ORDER BY date DESC
    """)
    suspend fun getCompletionsSince(habitId: String, fromDate: LocalDate): List<HabitCompletion>

    @Query("""
        SELECT COUNT(*) FROM habit_completions
        WHERE habitId = :habitId AND date >= :fromDate AND date <= :toDate
    """)
    suspend fun countCompletions(habitId: String, fromDate: LocalDate, toDate: LocalDate): Int

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId ORDER BY date DESC")
    suspend fun getAllCompletions(habitId: String): List<HabitCompletion>

    @Query("UPDATE habits SET phase = :phase WHERE id = :id")
    suspend fun updatePhase(id: String, phase: String)

    @Query("UPDATE habits SET streakCurrent = :streak, streakBest = MAX(streakBest, :streak) WHERE id = :id")
    suspend fun updateStreak(id: String, streak: Int)
}
