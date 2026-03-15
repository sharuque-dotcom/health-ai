package com.sharuque.sol.memory

import com.sharuque.sol.memory.dao.EpisodeDao
import com.sharuque.sol.memory.dao.FactDao
import com.sharuque.sol.memory.dao.HabitDao
import com.sharuque.sol.memory.entities.*
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * MemoryEngine is the central coordinator for all memory operations.
 * It is used by the MemoryAgent and other agents to read/write the
 * persistent knowledge base.
 */
@Singleton
class MemoryEngine @Inject constructor(
    private val episodeDao: EpisodeDao,
    private val factDao: FactDao,
    private val habitDao: HabitDao,
    private val soulFile: SoulFile
) {
    // ─── Episodes ─────────────────────────────────────────────────────────────

    suspend fun storeEpisode(
        title: String,
        summary: String,
        significance: Significance,
        tags: List<String>,
        sourceType: EpisodeSource,
        healthContext: String? = null,
        date: LocalDate = LocalDate.now()
    ) {
        val episode = Episode(
            id = "ep_${System.currentTimeMillis()}",
            date = date,
            title = title,
            summary = summary,
            significance = significance,
            tags = tags,
            healthContext = healthContext,
            sourceType = sourceType
        )
        episodeDao.insert(episode)

        // High significance episodes also update sol.md
        if (significance == Significance.HIGH || significance == Significance.MILESTONE) {
            soulFile.appendToList(
                "Memory Bank",
                "episodes",
                "{ date: $date, event: \"$title\", significance: ${significance.name} }"
            )
        }
    }

    suspend fun getRecentEpisodes(days: Int = 7): List<Episode> {
        val fromDate = LocalDate.now().minusDays(days.toLong())
        return episodeDao.getSince(fromDate)
    }

    suspend fun searchEpisodes(query: String, limit: Int = 10): List<Episode> {
        return episodeDao.search(query, limit)
    }

    // ─── Facts ────────────────────────────────────────────────────────────────

    suspend fun storeFact(
        key: String,
        value: String,
        confidence: Float,
        category: FactCategory,
        sources: List<String> = emptyList()
    ) {
        val existing = factDao.getByKey(key)
        if (existing != null) {
            // Update existing fact with Bayesian confidence update
            val newConfidence = bayesianConfidenceUpdate(existing.confidence, confidence)
            val updatedFact = existing.copy(
                value = value,
                confidence = newConfidence,
                lastConfirmed = LocalDate.now(),
                sources = (existing.sources + sources).distinct()
            )
            factDao.update(updatedFact)
        } else {
            factDao.insert(
                Fact(
                    id = "fact_${UUID.randomUUID()}",
                    key = key,
                    value = value,
                    confidence = confidence,
                    sources = sources,
                    firstObserved = LocalDate.now(),
                    lastConfirmed = LocalDate.now(),
                    category = category
                )
            )
        }

        // High confidence facts propagate to sol.md
        if (confidence >= 0.7f) {
            soulFile.updateField("Preferences & Patterns", key, value, confidence)
        }
    }

    suspend fun getFact(key: String): Fact? = factDao.getByKey(key)

    suspend fun searchFacts(query: String, limit: Int = 10): List<Fact> =
        factDao.search(query, limit)

    suspend fun getHighConfidenceFacts(): List<Fact> = factDao.getHighConfidence(0.7f)

    suspend fun confirmFact(factId: String) {
        val fact = factDao.getAllActive().firstOrNull { it.id == factId } ?: return
        val newConfidence = bayesianConfidenceUpdate(fact.confidence, 1.0f)
        factDao.updateConfidence(factId, newConfidence, LocalDate.now().toString())
    }

    suspend fun contradictFact(factId: String) {
        val fact = factDao.getAllActive().firstOrNull { it.id == factId } ?: return
        val newConfidence = fact.confidence * 0.5f
        if (newConfidence < 0.1f) {
            factDao.updateConfidence(factId, 0f, LocalDate.now().toString())
        } else {
            factDao.updateConfidence(factId, newConfidence, LocalDate.now().toString())
        }
    }

    // ─── Habits ───────────────────────────────────────────────────────────────

    suspend fun getActiveHabits(): List<Habit> = habitDao.getActiveHabits()

    suspend fun createHabit(
        name: String,
        cue: String,
        behavior: String,
        reward: String,
        evidence: String,
        targetBehavior: String,
        difficulty: Int = 1
    ): Habit {
        val habit = Habit(
            id = "habit_${System.currentTimeMillis()}",
            name = name,
            cue = cue,
            behavior = behavior,
            reward = reward,
            phase = HabitPhase.SEEDING,
            evidence = evidence,
            createdDate = LocalDate.now(),
            targetBehavior = targetBehavior,
            difficulty = difficulty
        )
        habitDao.insertHabit(habit)
        return habit
    }

    suspend fun logHabitCompletion(habitId: String, notes: String? = null) {
        habitDao.logCompletion(
            HabitCompletion(
                habitId = habitId,
                date = LocalDate.now(),
                notes = notes
            )
        )
        updateHabitStreak(habitId)
    }

    private suspend fun updateHabitStreak(habitId: String) {
        val habit = habitDao.getHabitById(habitId) ?: return
        val completions = habitDao.getAllCompletions(habitId)
            .map { it.date }
            .sortedDescending()

        var streak = 0
        var checkDate = LocalDate.now()
        for (date in completions) {
            if (date == checkDate) {
                streak++
                checkDate = checkDate.minusDays(1)
            } else break
        }

        habitDao.updateStreak(habitId, streak)

        // Auto-advance phase based on adherence
        val last30Days = habitDao.countCompletions(
            habitId,
            LocalDate.now().minusDays(30),
            LocalDate.now()
        )
        val adherence = last30Days / 30f

        when {
            adherence >= 0.93f && habit.phase == HabitPhase.SEEDING ->
                habitDao.updatePhase(habitId, HabitPhase.BUILDING.name)
            adherence >= 0.87f && habit.phase == HabitPhase.BUILDING ->
                habitDao.updatePhase(habitId, HabitPhase.LOCKED.name)
        }
    }

    // ─── Context Assembly ─────────────────────────────────────────────────────

    /**
     * Assembles a compact context string for injecting into Claude API calls.
     * Respects token budget by prioritizing most relevant information.
     */
    suspend fun assembleContext(userQuery: String): String {
        val profile = soulFile.getAbbreviatedProfile()
        val recentEpisodes = getRecentEpisodes(7).take(5)
        val relevantFacts = searchFacts(userQuery, 8)
        val activeHabits = getActiveHabits()

        return buildString {
            appendLine("=== SOL MEMORY CONTEXT ===")
            appendLine()
            appendLine("--- USER PROFILE ---")
            appendLine(profile)
            appendLine()
            if (recentEpisodes.isNotEmpty()) {
                appendLine("--- RECENT EPISODES (7 days) ---")
                recentEpisodes.forEach { ep ->
                    appendLine("[${ep.date}] ${ep.title}: ${ep.summary}")
                }
                appendLine()
            }
            if (relevantFacts.isNotEmpty()) {
                appendLine("--- RELEVANT FACTS ---")
                relevantFacts.forEach { fact ->
                    appendLine("${fact.key}: ${fact.value} (confidence: ${"%.0f".format(fact.confidence * 100)}%)")
                }
                appendLine()
            }
            if (activeHabits.isNotEmpty()) {
                appendLine("--- ACTIVE HABITS ---")
                activeHabits.forEach { habit ->
                    appendLine("• ${habit.name} [${habit.phase}] streak: ${habit.streakCurrent} days")
                }
            }
            appendLine("=== END CONTEXT ===")
        }
    }

    // ─── Private Helpers ──────────────────────────────────────────────────────

    private fun bayesianConfidenceUpdate(prior: Float, evidence: Float): Float {
        // Simple weighted update toward evidence
        return prior + (evidence - prior) * 0.2f
    }
}
