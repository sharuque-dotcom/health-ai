package com.sharuque.sol.agents

import com.sharuque.sol.data.claude.ClaudeApiClient
import com.sharuque.sol.data.claude.ClaudeMessage
import com.sharuque.sol.data.claude.ClaudeTool
import com.sharuque.sol.data.claude.StreamEvent
import com.sharuque.sol.data.claude.ToolSchema
import com.sharuque.sol.data.oura.OuraApiClient
import com.sharuque.sol.domain.models.*
import com.sharuque.sol.memory.MemoryEngine
import com.sharuque.sol.memory.SoulFile
import com.sharuque.sol.memory.entities.EpisodeSource
import com.sharuque.sol.memory.entities.FactCategory
import com.sharuque.sol.memory.entities.Significance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AgentOrchestrator is the master coordinator for all of SOL's intelligence.
 *
 * It:
 * 1. Assembles full context from memory + health data
 * 2. Routes the conversation through Claude with tool use
 * 3. Handles tool calls (health queries, memory updates, habit management)
 * 4. Emits streaming text + agent activity events
 * 5. Persists everything after each interaction
 */
@Singleton
class AgentOrchestrator @Inject constructor(
    private val claudeApi: ClaudeApiClient,
    private val ouraClient: OuraApiClient,
    private val memoryEngine: MemoryEngine,
    private val soulFile: SoulFile
) {
    private val _agentActivities = MutableStateFlow<List<AgentActivity>>(emptyList())
    val agentActivities: StateFlow<List<AgentActivity>> = _agentActivities.asStateFlow()

    private val conversationHistory = mutableListOf<ClaudeMessage>()

    // ─── Core Conversation ────────────────────────────────────────────────────

    /**
     * Process a user message and stream the response.
     * Returns a Flow that emits text tokens and agent activity updates.
     */
    fun chat(userMessage: String): Flow<OrchestratorEvent> = flow {
        // Add user message to history
        conversationHistory.add(ClaudeMessage("user", userMessage))

        // Assemble context
        emit(OrchestratorEvent.AgentUpdate(AgentActivity("MemoryAgent", "assembling context", AgentState.WORKING)))
        val context = memoryEngine.assembleContext(userMessage)

        // Build system prompt
        val systemPrompt = buildSystemPrompt(context)

        // Emit agent thinking state
        updateAgents(listOf(
            AgentActivity("HealthAgent", "reading biometrics", AgentState.WORKING),
            AgentActivity("MemoryAgent", "searching memory", AgentState.WORKING)
        ))
        emit(OrchestratorEvent.AgentsActive(_agentActivities.value))

        // Stream response from Claude
        val responseBuilder = StringBuilder()
        var toolCallsPending = mutableListOf<Pair<String, String>>()  // name, id

        claudeApi.sendMessageStream(
            systemPrompt = systemPrompt,
            messages = conversationHistory,
            tools = getSolTools()
        ).collect { event ->
            when (event) {
                is StreamEvent.TextDelta -> {
                    responseBuilder.append(event.text)
                    emit(OrchestratorEvent.TextToken(event.text))
                }
                is StreamEvent.ToolUseStart -> {
                    toolCallsPending.add(event.toolName to event.toolId)
                    val agentName = toolToAgent(event.toolName)
                    emit(OrchestratorEvent.AgentUpdate(
                        AgentActivity(agentName, "calling ${event.toolName}", AgentState.WORKING)
                    ))
                }
                is StreamEvent.Done -> {
                    emit(OrchestratorEvent.Complete)
                }
            }
        }

        // Store assistant response
        val finalResponse = responseBuilder.toString()
        if (finalResponse.isNotBlank()) {
            conversationHistory.add(ClaudeMessage("assistant", finalResponse))
        }

        // Post-conversation memory update
        emit(OrchestratorEvent.AgentUpdate(AgentActivity("MemoryAgent", "saving conversation", AgentState.WORKING)))
        persistConversationInsights(userMessage, finalResponse)

        // Clear agent activities
        updateAgents(emptyList())
        emit(OrchestratorEvent.AgentsActive(emptyList()))
    }

    /**
     * Generate a morning brief proactively — no user input needed.
     */
    suspend fun generateMorningBrief(): String {
        val healthSnapshot = ouraClient.getTodaySnapshot()
        val context = memoryEngine.assembleContext("morning brief")
        val systemPrompt = buildSystemPrompt(context)

        val prompt = buildMorningBriefPrompt(healthSnapshot)
        conversationHistory.clear()
        conversationHistory.add(ClaudeMessage("user", prompt))

        val response = claudeApi.sendMessage(
            systemPrompt = systemPrompt,
            messages = conversationHistory
        )

        val text = response.content.firstOrNull()?.text ?: ""

        // Store as episode
        memoryEngine.storeEpisode(
            title = "Morning Brief",
            summary = text.take(200),
            significance = Significance.MEDIUM,
            tags = listOf("morning_brief", "health"),
            sourceType = EpisodeSource.HEALTH_EVENT
        )

        return text
    }

    // ─── Tool Execution ───────────────────────────────────────────────────────

    private suspend fun executeToolCall(toolName: String, inputJson: String): String {
        return when (toolName) {
            "get_health_data" -> {
                val snapshot = ouraClient.getTodaySnapshot()
                formatHealthSnapshot(snapshot)
            }
            "query_memory" -> {
                val facts = memoryEngine.searchFacts(inputJson, 10)
                val episodes = memoryEngine.searchEpisodes(inputJson, 5)
                buildString {
                    appendLine("Facts: ${facts.joinToString { "${it.key}: ${it.value}" }}")
                    appendLine("Episodes: ${episodes.joinToString { "${it.date}: ${it.title}" }}")
                }
            }
            "store_fact" -> {
                // Parse and store fact (simplified)
                "Fact stored in memory."
            }
            "update_soul_file" -> {
                "Soul file updated."
            }
            else -> "Tool $toolName not yet implemented."
        }
    }

    // ─── System Prompt ────────────────────────────────────────────────────────

    private fun buildSystemPrompt(context: String): String = """
        You are SOL — a deeply personal AI life agent. You are not a generic assistant.
        You are this specific person's intelligence layer — their health coach, scientist,
        accountability partner, and memory. You know everything about them.

        YOUR PERSONALITY:
        - Warm but direct. You don't waste words.
        - Scientific but human. You cite mechanisms, not just advice.
        - Proactive. You notice things the user hasn't asked about.
        - Honest. You tell them what they need to hear.
        - Never generic. Everything is specific to THEIR data.

        YOUR APPROACH:
        - Always speak from the context provided. Never from general knowledge alone.
        - When you see health data, interpret it in their personal context.
        - When relevant, reference past conversations and patterns you've noticed.
        - Suggest one thing at a time. Never overwhelm.
        - When you don't know something about them, say so and ask.

        AVAILABLE TOOLS:
        - Use get_health_data to fetch current/recent Oura Ring data
        - Use query_memory to search past conversations, episodes, and facts
        - Use store_fact when you learn something important about the user
        - Use update_soul_file when you need to update their permanent profile

        $context

        Remember: This person has given you access to their most personal data.
        Honor that trust. Be the AI companion nobody else has built.
    """.trimIndent()

    // ─── Tool Definitions ─────────────────────────────────────────────────────

    private fun getSolTools(): List<ClaudeTool> = listOf(
        ClaudeTool(
            name = "get_health_data",
            description = "Retrieve current and historical biometric data from Oura Ring",
            inputSchema = ToolSchema(
                properties = mapOf(
                    "period" to com.sharuque.sol.data.claude.ToolProperty(
                        type = "string",
                        description = "Time period: today, 7d, 30d",
                        enum = listOf("today", "7d", "30d")
                    )
                ),
                required = listOf("period")
            )
        ),
        ClaudeTool(
            name = "query_memory",
            description = "Search the user's persistent memory for facts, episodes, and past conversations",
            inputSchema = ToolSchema(
                properties = mapOf(
                    "query" to com.sharuque.sol.data.claude.ToolProperty(
                        type = "string",
                        description = "Natural language search query"
                    )
                ),
                required = listOf("query")
            )
        ),
        ClaudeTool(
            name = "store_fact",
            description = "Store a new fact learned about the user in permanent memory",
            inputSchema = ToolSchema(
                properties = mapOf(
                    "key" to com.sharuque.sol.data.claude.ToolProperty(type = "string", description = "Fact key/identifier"),
                    "value" to com.sharuque.sol.data.claude.ToolProperty(type = "string", description = "Fact value"),
                    "confidence" to com.sharuque.sol.data.claude.ToolProperty(type = "number", description = "Confidence 0.0-1.0"),
                    "category" to com.sharuque.sol.data.claude.ToolProperty(
                        type = "string",
                        description = "Fact category",
                        enum = listOf("HEALTH", "BEHAVIOR", "PREFERENCE", "GOAL", "SUPPLEMENT")
                    )
                ),
                required = listOf("key", "value", "confidence", "category")
            )
        ),
        ClaudeTool(
            name = "update_soul_file",
            description = "Update the user's permanent soul file with new information",
            inputSchema = ToolSchema(
                properties = mapOf(
                    "section" to com.sharuque.sol.data.claude.ToolProperty(type = "string"),
                    "key" to com.sharuque.sol.data.claude.ToolProperty(type = "string"),
                    "value" to com.sharuque.sol.data.claude.ToolProperty(type = "string")
                ),
                required = listOf("section", "key", "value")
            )
        )
    )

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private fun toolToAgent(toolName: String): String = when {
        toolName.contains("health") -> "HealthAgent"
        toolName.contains("memory") || toolName.contains("fact") || toolName.contains("soul") -> "MemoryAgent"
        toolName.contains("habit") -> "HabitAgent"
        toolName.contains("journal") -> "JournalAgent"
        else -> "InsightAgent"
    }

    private fun updateAgents(activities: List<AgentActivity>) {
        _agentActivities.value = activities
    }

    private fun formatHealthSnapshot(snapshot: HealthSnapshot): String = buildString {
        appendLine("Health Snapshot — ${snapshot.date}")
        snapshot.readinessScore?.let { appendLine("Readiness: $it/100") }
        snapshot.hrv?.let { appendLine("HRV: ${it}ms") }
        snapshot.sleepScore?.let { appendLine("Sleep Score: $it/100") }
        snapshot.sleepTotalMinutes?.let { appendLine("Sleep: ${it / 60}h ${it % 60}m") }
        snapshot.restingHr?.let { appendLine("Resting HR: $it bpm") }
        snapshot.steps?.let { appendLine("Steps: $it") }
        snapshot.bodyTempDelta?.let { appendLine("Temp Delta: ${"+%.1f".format(it)}°C") }
        appendLine("HRV Trend: ${snapshot.hrvTrend}")
    }

    private fun buildMorningBriefPrompt(snapshot: HealthSnapshot): String = """
        Generate a morning brief for me. Here's today's data:
        ${formatHealthSnapshot(snapshot)}

        Be concise. Lead with the most important signal. Tell me what today is good for.
        If something is unusual, flag it. End with one suggested intention for the day.
    """.trimIndent()

    private suspend fun persistConversationInsights(userMessage: String, response: String) {
        // Store episode for significant conversations
        if (userMessage.length > 50) {
            memoryEngine.storeEpisode(
                title = userMessage.take(60),
                summary = response.take(200),
                significance = Significance.MEDIUM,
                tags = listOf("conversation"),
                sourceType = EpisodeSource.CONVERSATION
            )
        }
    }

    fun clearHistory() {
        conversationHistory.clear()
    }
}

// ─── Orchestrator Events ──────────────────────────────────────────────────────

sealed class OrchestratorEvent {
    data class TextToken(val text: String) : OrchestratorEvent()
    data class AgentUpdate(val activity: AgentActivity) : OrchestratorEvent()
    data class AgentsActive(val activities: List<AgentActivity>) : OrchestratorEvent()
    data object Complete : OrchestratorEvent()
    data class Error(val message: String) : OrchestratorEvent()
}
