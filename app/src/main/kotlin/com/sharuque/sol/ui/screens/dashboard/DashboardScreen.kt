package com.sharuque.sol.ui.screens.dashboard

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.sharuque.sol.domain.models.*
import com.sharuque.sol.memory.entities.Habit
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun DashboardScreen(
    onNavigateToConversation: () -> Unit,
    onNavigateToJournal: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val healthSnapshot by viewModel.healthSnapshot.collectAsState()
    val morningBrief by viewModel.morningBrief.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val activeHabits by viewModel.activeHabits.collectAsState()
    val uiState by viewModel.solUiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(24.dp))

        // Greeting
        GreetingSection(uiState = uiState, readiness = healthSnapshot?.readinessScore)

        Spacer(Modifier.height(24.dp))

        // Health vitals
        if (healthSnapshot != null) {
            HealthVitalsCard(snapshot = healthSnapshot!!)
            Spacer(Modifier.height(16.dp))
        }

        // SOL Insight card
        if (uiState.proactiveInsight != null) {
            InsightCard(insight = uiState.proactiveInsight!!)
            Spacer(Modifier.height(16.dp))
        } else if (!isLoading) {
            MorningBriefButton(onClick = viewModel::requestMorningBrief)
            Spacer(Modifier.height(16.dp))
        }

        // Active habits
        if (activeHabits.isNotEmpty()) {
            HabitsSection(habits = activeHabits)
            Spacer(Modifier.height(16.dp))
        }

        // Quick actions
        QuickActionsRow(
            onChatWithSol = onNavigateToConversation,
            onJournal = onNavigateToJournal
        )

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun GreetingSection(uiState: SolUiState, readiness: Int?) {
    val hour = LocalDateTime.now().hour
    val greeting = when {
        hour < 5 -> "Still up?"
        hour < 12 -> "Good morning."
        hour < 17 -> "Good afternoon."
        hour < 21 -> "Good evening."
        else -> "Winding down?"
    }

    val subtext = when {
        readiness != null && readiness >= 80 -> "Readiness $readiness — best day this week."
        readiness != null && readiness >= 60 -> "Readiness $readiness — solid baseline today."
        readiness != null -> "Readiness $readiness — take it easy today."
        else -> "SOL is loading your data..."
    }

    Column {
        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Light
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtext,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HealthVitalsCard(snapshot: HealthSnapshot) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                "Today's Vitals",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                VitalMetric(
                    label = "HRV",
                    value = snapshot.hrv?.let { "${it}ms" } ?: "—",
                    trend = when (snapshot.hrvTrend) {
                        HrvTrend.RISING -> "↑"
                        HrvTrend.FALLING -> "↓"
                        HrvTrend.STABLE -> "→"
                    }
                )
                VitalMetric(
                    label = "Sleep",
                    value = snapshot.sleepTotalMinutes?.let {
                        "${it / 60}h${it % 60}m"
                    } ?: "—"
                )
                VitalMetric(
                    label = "Steps",
                    value = snapshot.steps?.let { "${it / 1000}.${ (it % 1000) / 100}k" } ?: "—"
                )
                VitalMetric(
                    label = "Temp",
                    value = snapshot.bodyTempDelta?.let {
                        if (it >= 0) "+${"%.1f".format(it)}°" else "${"%.1f".format(it)}°"
                    } ?: "—"
                )
            }
        }
    }
}

@Composable
private fun VitalMetric(label: String, value: String, trend: String? = null) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
            trend?.let {
                Text(
                    text = " $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InsightCard(insight: Insight) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(
                            MaterialTheme.colorScheme.primary,
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "SOL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = insight.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
private fun MorningBriefButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text("Get morning brief from SOL")
    }
}

@Composable
private fun HabitsSection(habits: List<Habit>) {
    Column {
        Text(
            "Habits",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        habits.forEach { habit ->
            HabitRow(habit = habit)
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun HabitRow(habit: Habit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = habit.cue,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${habit.streakCurrent}d",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = habit.phase.name.lowercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuickActionsRow(
    onChatWithSol: () -> Unit,
    onJournal: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onChatWithSol,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Chat with SOL")
        }
        OutlinedButton(
            onClick = onJournal,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Journal")
        }
    }
}
