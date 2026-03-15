package com.sharuque.sol.domain.models

import java.time.LocalDate
import java.time.LocalDateTime

// ─── Core UI State ────────────────────────────────────────────────────────────

data class SolUiState(
    val energyLevel: EnergyLevel = EnergyLevel.MEDIUM,
    val cognitiveLoad: CognitiveLoad = CognitiveLoad.NORMAL,
    val dayPhase: DayPhase = DayPhase.MORNING,
    val moodEstimate: Float = 0.5f,           // 0.0 to 1.0
    val readinessScore: Int? = null,
    val proactiveInsight: Insight? = null,
    val agentActivities: List<AgentActivity> = emptyList(),
    val isOnboarded: Boolean = false
)

enum class EnergyLevel { LOW, MEDIUM, HIGH }
enum class CognitiveLoad { MINIMAL, NORMAL, HIGH }
enum class DayPhase { EARLY_MORNING, MORNING, PEAK, AFTERNOON, EVENING, NIGHT }

// ─── Health Models ────────────────────────────────────────────────────────────

data class HealthSnapshot(
    val date: LocalDate = LocalDate.now(),
    val readinessScore: Int? = null,
    val sleepScore: Int? = null,
    val activityScore: Int? = null,
    val hrv: Int? = null,
    val restingHr: Int? = null,
    val steps: Int? = null,
    val activeCalories: Int? = null,
    val bodyTempDelta: Float? = null,
    val respiratoryRate: Float? = null,
    val sleepTotalMinutes: Int? = null,
    val sleepDeepMinutes: Int? = null,
    val sleepRemMinutes: Int? = null,
    val sleepEfficiency: Float? = null,
    val hrvBaseline: Float? = null,     // User's personal 30-day average
    val hrvTrend: HrvTrend = HrvTrend.STABLE
)

enum class HrvTrend { RISING, STABLE, FALLING }

// ─── Insights ─────────────────────────────────────────────────────────────────

data class Insight(
    val id: String,
    val type: InsightType,
    val title: String,
    val body: String,
    val actionLabel: String? = null,
    val priority: InsightPriority = InsightPriority.MEDIUM,
    val generatedAt: LocalDateTime = LocalDateTime.now(),
    val dataPoints: List<String> = emptyList()  // evidence that backed this insight
)

enum class InsightType {
    HEALTH_CORRELATION,
    PATTERN_ALERT,
    OPPORTUNITY,
    EXPERIMENT_RESULT,
    HABIT_INSIGHT,
    ANOMALY,
    OPTIMIZATION,
    MORNING_BRIEF
}

enum class InsightPriority { LOW, MEDIUM, HIGH, URGENT }

// ─── Experiments ──────────────────────────────────────────────────────────────

data class Experiment(
    val id: String,
    val name: String,
    val hypothesis: String,
    val protocol: String,
    val startDate: LocalDate,
    val durationDays: Int,
    val successMetric: String,
    val status: ExperimentStatus = ExperimentStatus.ACTIVE,
    val baselineValue: Float? = null,
    val currentValue: Float? = null,
    val dataPoints: List<ExperimentDataPoint> = emptyList(),
    val conclusion: String? = null
)

data class ExperimentDataPoint(
    val date: LocalDate,
    val value: Float,
    val notes: String? = null
)

enum class ExperimentStatus { ACTIVE, COMPLETED, PAUSED, INCONCLUSIVE }

// ─── Agent Activity (visible in UI) ───────────────────────────────────────────

data class AgentActivity(
    val agentName: String,
    val action: String,
    val state: AgentState = AgentState.IDLE
)

enum class AgentState { IDLE, WORKING, COMPLETE }

// ─── Conversation ─────────────────────────────────────────────────────────────

data class ConversationMessage(
    val id: String,
    val role: MessageRole,
    val content: String,
    val timestamp: LocalDateTime = LocalDateTime.now(),
    val agentActivities: List<AgentActivity> = emptyList()
)

enum class MessageRole { USER, ASSISTANT }
