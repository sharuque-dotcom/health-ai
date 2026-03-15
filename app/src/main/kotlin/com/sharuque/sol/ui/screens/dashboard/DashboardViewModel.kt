package com.sharuque.sol.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sharuque.sol.agents.AgentOrchestrator
import com.sharuque.sol.data.oura.OuraApiClient
import com.sharuque.sol.domain.models.*
import com.sharuque.sol.memory.MemoryEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val ouraClient: OuraApiClient,
    private val memoryEngine: MemoryEngine,
    private val orchestrator: AgentOrchestrator
) : ViewModel() {

    private val _healthSnapshot = MutableStateFlow<HealthSnapshot?>(null)
    val healthSnapshot: StateFlow<HealthSnapshot?> = _healthSnapshot.asStateFlow()

    private val _morningBrief = MutableStateFlow<String?>(null)
    val morningBrief: StateFlow<String?> = _morningBrief.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _activeHabits = MutableStateFlow<List<com.sharuque.sol.memory.entities.Habit>>(emptyList())
    val activeHabits: StateFlow<List<com.sharuque.sol.memory.entities.Habit>> = _activeHabits.asStateFlow()

    // The master UI state that drives dynamic theming
    val solUiState: StateFlow<SolUiState> = combine(
        _healthSnapshot,
        _morningBrief
    ) { snapshot, brief ->
        computeUiState(snapshot, brief)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SolUiState()
    )

    init {
        loadDashboard()
    }

    private fun loadDashboard() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Load health data
                val snapshot = ouraClient.getTodaySnapshot()
                _healthSnapshot.value = snapshot

                // Load active habits
                _activeHabits.value = memoryEngine.getActiveHabits()

                // Update soul file with today's ring data
                memoryEngine.soulFileUpdate(snapshot)

            } catch (e: Exception) {
                // Health data unavailable — continue without it
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun requestMorningBrief() {
        viewModelScope.launch {
            try {
                val brief = orchestrator.generateMorningBrief()
                _morningBrief.value = brief
            } catch (e: Exception) {
                _morningBrief.value = null
            }
        }
    }

    fun refresh() = loadDashboard()

    private fun computeUiState(snapshot: HealthSnapshot?, brief: String?): SolUiState {
        val readiness = snapshot?.readinessScore
        val hrv = snapshot?.hrv

        val energyLevel = when {
            readiness == null -> EnergyLevel.MEDIUM
            readiness >= 75 -> EnergyLevel.HIGH
            readiness >= 50 -> EnergyLevel.MEDIUM
            else -> EnergyLevel.LOW
        }

        val cognitiveLoad = when {
            hrv == null -> CognitiveLoad.NORMAL
            hrv >= 65 -> CognitiveLoad.MINIMAL   // High HRV = more capacity
            hrv >= 45 -> CognitiveLoad.NORMAL
            else -> CognitiveLoad.HIGH             // Low HRV = taxed
        }

        val dayPhase = computeDayPhase()

        val proactiveInsight = if (brief != null) {
            Insight(
                id = "brief_${System.currentTimeMillis()}",
                type = InsightType.MORNING_BRIEF,
                title = "Today's Brief",
                body = brief,
                priority = InsightPriority.HIGH
            )
        } else if (snapshot != null) {
            generateQuickInsight(snapshot)
        } else null

        return SolUiState(
            energyLevel = energyLevel,
            cognitiveLoad = cognitiveLoad,
            dayPhase = dayPhase,
            readinessScore = readiness,
            proactiveInsight = proactiveInsight
        )
    }

    private fun computeDayPhase(): DayPhase {
        return when (LocalTime.now().hour) {
            in 5..7 -> DayPhase.EARLY_MORNING
            in 8..10 -> DayPhase.MORNING
            in 11..13 -> DayPhase.PEAK
            in 14..17 -> DayPhase.AFTERNOON
            in 18..21 -> DayPhase.EVENING
            else -> DayPhase.NIGHT
        }
    }

    private fun generateQuickInsight(snapshot: HealthSnapshot): Insight? {
        val readiness = snapshot.readinessScore ?: return null
        return when {
            readiness >= 85 -> Insight(
                id = "quick_${readiness}",
                type = InsightType.OPPORTUNITY,
                title = "Peak readiness",
                body = "Readiness $readiness — this is a green light day.",
                priority = InsightPriority.HIGH
            )
            readiness < 50 -> Insight(
                id = "quick_${readiness}",
                type = InsightType.PATTERN_ALERT,
                title = "Recovery day",
                body = "Readiness $readiness — your body is asking for rest.",
                priority = InsightPriority.MEDIUM
            )
            snapshot.hrvTrend == HrvTrend.FALLING -> Insight(
                id = "hrv_fall_${System.currentTimeMillis()}",
                type = InsightType.PATTERN_ALERT,
                title = "HRV declining",
                body = "Your HRV has been trending down. Watch for overtraining.",
                priority = InsightPriority.MEDIUM
            )
            else -> null
        }
    }
}

// Extension to update soul file from dashboard
private suspend fun MemoryEngine.soulFileUpdate(snapshot: HealthSnapshot) {
    // This would call soulFile.updateTodayRingData() via the soul file
    // Simplified here — full implementation goes through SoulFile directly
}
