# SOL — Technical Architecture

---

## Overview

SOL is a fully agentic Android application built on Claude's API with a multi-layered memory system, agent orchestration, and a dynamic state-aware UI. The architecture is designed to be deeply personal, context-preserving, and proactively intelligent.

---

## System Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        SOL ANDROID APP                       │
│                                                              │
│  ┌─────────────────────────────────────────────────────┐    │
│  │                    PRESENTATION LAYER                 │    │
│  │   Jetpack Compose · Dynamic Theming · State-Aware UI  │    │
│  │   ConversationScreen · DashboardScreen · JournalScreen│    │
│  └──────────────────────────┬──────────────────────────┘    │
│                             │                                │
│  ┌──────────────────────────▼──────────────────────────┐    │
│  │                    DOMAIN LAYER                       │    │
│  │         Use Cases · Agent Orchestration               │    │
│  │                                                       │    │
│  │   ┌───────────┐  ┌──────────┐  ┌─────────────────┐  │    │
│  │   │ Health    │  │ Memory   │  │ Habit           │  │    │
│  │   │ Agent     │  │ Agent    │  │ Agent           │  │    │
│  │   └───────────┘  └──────────┘  └─────────────────┘  │    │
│  │   ┌───────────┐  ┌──────────┐  ┌─────────────────┐  │    │
│  │   │ Journal   │  │ Insight  │  │ Coach           │  │    │
│  │   │ Agent     │  │ Agent    │  │ Agent           │  │    │
│  │   └───────────┘  └──────────┘  └─────────────────┘  │    │
│  │                                                       │    │
│  │              AgentOrchestrator (Claude API)           │    │
│  └──────────────────────────┬──────────────────────────┘    │
│                             │                                │
│  ┌──────────────────────────▼──────────────────────────┐    │
│  │                     DATA LAYER                        │    │
│  │                                                       │    │
│  │  ┌────────────┐  ┌────────────┐  ┌───────────────┐  │    │
│  │  │ Room DB    │  │ sol.md     │  │ Oura API      │  │    │
│  │  │ (SQLite)   │  │ (Soul File)│  │ Client        │  │    │
│  │  └────────────┘  └────────────┘  └───────────────┘  │    │
│  │  ┌────────────┐  ┌────────────┐  ┌───────────────┐  │    │
│  │  │ Claude API │  │ File Store │  │ Prefs/DataStore│  │    │
│  │  │ Client     │  │ (Journal)  │  │ (Settings)    │  │    │
│  │  └────────────┘  └────────────┘  └───────────────┘  │    │
│  └─────────────────────────────────────────────────────┘    │
│                                                              │
└─────────────────────────────────────────────────────────────┘
```

---

## Tech Stack

| Layer | Technology | Why |
|---|---|---|
| Language | Kotlin | Modern, safe, concise |
| UI | Jetpack Compose | Declarative, dynamic theming |
| Architecture | MVVM + Clean Architecture | Separation of concerns |
| AI | Claude API (claude-sonnet-4-6) | Best-in-class reasoning + tool use |
| Local DB | Room (SQLite) | Reliable, queryable local persistence |
| Async | Kotlin Coroutines + Flow | Reactive, non-blocking |
| DI | Hilt | Compile-time DI |
| Networking | Retrofit + OkHttp | Oura API, Claude API |
| Serialization | Kotlinx.serialization | Type-safe JSON |
| Preferences | DataStore | Async preferences |
| Navigation | Navigation Compose | Type-safe navigation |
| Theme | Material Design 3 | Dynamic color + adaptive UI |

---

## Memory Architecture

The memory system is SOL's most critical component. It is **hierarchical, persistent, and never lossy**.

```
MEMORY HIERARCHY
================

IMMEDIATE MEMORY (RAM)
├── Current conversation context (last 20 turns)
├── Today's health data snapshot
└── Active UI state

EPISODIC MEMORY (Room DB — episodes table)
├── Significant events with timestamps
├── Journal entry summaries
├── Conversation summaries (daily roll-up)
└── Health anomalies and milestones

SEMANTIC MEMORY (Room DB — facts table)
├── Persistent facts about the user
├── Learned preferences and patterns
├── Verified health correlations
└── Goal states

PROCEDURAL MEMORY (Room DB — habits table)
├── Active habits with triggers/rewards
├── Experiment protocols
└── Routines and schedules

SOUL FILE (sol.md — File System)
├── Human-readable knowledge base
├── The "source of truth" for the user's profile
├── Updated after every significant interaction
└── Structured YAML + Markdown for readability
```

### Context Injection Strategy

Every Claude API call is prefaced with an **assembled context packet**:

```kotlin
data class ContextPacket(
    val solProfile: String,        // Abbreviated sol.md
    val todayHealth: HealthSnapshot,  // Oura stats
    val recentEpisodes: List<Episode>, // Last 7 days
    val activeHabits: List<Habit>,
    val currentConversation: List<Message>,
    val proactiveInsights: List<Insight> // Pre-computed
)
```

This ensures SOL **always speaks from context**, never from scratch.

---

## Agent Orchestration

### AgentOrchestrator

The central coordinator. Receives user input + context, routes to appropriate agents, synthesizes responses.

```
User Input
    │
    ▼
AgentOrchestrator
    ├── Intent Classification (What does this need?)
    ├── Context Assembly (What does SOL already know?)
    ├── Agent Routing (Which agents should respond?)
    │   ├── HealthAgent     (if health data relevant)
    │   ├── MemoryAgent     (always — for retrieval + storage)
    │   ├── HabitAgent      (if habit discussion)
    │   ├── JournalAgent    (if journaling)
    │   ├── InsightAgent    (proactive mode)
    │   └── CoachAgent      (motivation/accountability)
    ├── Response Synthesis (Combine agent outputs)
    └── Memory Update (Store what was learned)
```

### Agent Tool Definitions (Claude Tool Use)

Each agent is defined as a Claude tool:

```json
{
  "name": "query_health_data",
  "description": "Retrieve and interpret current and historical health data from Oura Ring",
  "input_schema": {
    "type": "object",
    "properties": {
      "metric": { "type": "string", "enum": ["hrv", "sleep", "readiness", "activity", "temperature"] },
      "period": { "type": "string", "enum": ["today", "7d", "30d", "custom"] },
      "interpret": { "type": "boolean" }
    }
  }
}
```

```json
{
  "name": "update_soul_file",
  "description": "Update the sol.md soul file with new knowledge about the user",
  "input_schema": {
    "type": "object",
    "properties": {
      "section": { "type": "string" },
      "key": { "type": "string" },
      "value": {},
      "confidence": { "type": "number", "minimum": 0, "maximum": 1 }
    }
  }
}
```

```json
{
  "name": "create_experiment",
  "description": "Create a new health/habit experiment with hypothesis and tracking protocol",
  "input_schema": {
    "type": "object",
    "properties": {
      "name": { "type": "string" },
      "hypothesis": { "type": "string" },
      "protocol": { "type": "string" },
      "duration_days": { "type": "integer" },
      "success_metric": { "type": "string" }
    }
  }
}
```

---

## Dynamic UI System

The UI is **state-aware** — it responds to the user's physiological and cognitive state.

### UI State Model

```kotlin
data class SolUiState(
    val energyLevel: EnergyLevel,      // derived from readiness + time of day
    val cognitiveLoad: CognitiveLoad,  // derived from HRV + sleep
    val dayPhase: DayPhase,            // morning | peak | afternoon | evening | night
    val mood: MoodEstimate,            // derived from journal + conversation sentiment
    val proactiveInsight: Insight?,    // SOL's top insight for right now
    val agentActivity: List<AgentActivity> // visible agent-to-agent interactions
)
```

### UI Themes

| State | Visual Style | Interaction Mode |
|---|---|---|
| High Readiness | Vibrant, high-contrast, energetic | Rich, detailed, challenging |
| Medium Readiness | Balanced, warm | Normal |
| Low Readiness | Muted, calm, minimal | Gentle, supportive, simple |
| Recovery Day | Soft blues/greens | Encouragement only |
| Peak Flow | Amber/gold, focused | Task-focused, distraction-free |

### Agent Activity Visualization

When agents interact, the UI shows this visually — a subtle animated indicator showing which agents are thinking, what tools they're calling, and what they discovered. This makes the agentic nature **visible and satisfying**.

```
┌─────────────────────────────────────┐
│  SOL is thinking...                 │
│                                     │
│  [●] HealthAgent  → reading HRV     │
│  [●] MemoryAgent  → checking history│
│  [◎] InsightAgent → synthesizing    │
│                                     │
└─────────────────────────────────────┘
```

---

## Data Flow: Morning Check-In

```
07:00 AM — SOL wakes up (background service)
    │
    ├── Pull Oura data (last night's sleep, HRV, readiness)
    ├── Load sol.md context
    ├── Check active experiments (any data to log?)
    ├── Run InsightAgent (what's interesting today?)
    │   └── "HRV is +12ms from baseline → recovery complete"
    ├── Update sol.md with today's stats
    ├── Prepare morning brief
    │
    └── Notification: "Good morning. Your readiness is 87.
                       Best day this week for hard training."
```

---

## File Structure

```
health-ai/
├── sol.md                           # Soul file (living knowledge base)
├── PRODUCT_VISION.md
├── ARCHITECTURE.md
├── docs/
│   ├── ROADMAP.md
│   ├── AGENT_DESIGN.md
│   ├── MEMORY_SYSTEM.md
│   └── UI_DESIGN.md
├── data/
│   ├── dna/                         # DNA report files
│   ├── journal/                     # YYYY-MM-DD.md journal entries
│   └── conversations/               # YYYY-MM-DD-HH.json transcripts
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       └── kotlin/com/sharuque/sol/
│           ├── SolApplication.kt
│           ├── MainActivity.kt
│           ├── agents/
│           │   ├── AgentOrchestrator.kt
│           │   ├── HealthAgent.kt
│           │   ├── MemoryAgent.kt
│           │   ├── HabitAgent.kt
│           │   ├── JournalAgent.kt
│           │   ├── InsightAgent.kt
│           │   └── CoachAgent.kt
│           ├── memory/
│           │   ├── SoulFile.kt
│           │   ├── MemoryEngine.kt
│           │   ├── SolDatabase.kt
│           │   └── entities/
│           │       ├── Episode.kt
│           │       ├── Fact.kt
│           │       └── Habit.kt
│           ├── data/
│           │   ├── oura/
│           │   │   ├── OuraApiClient.kt
│           │   │   └── OuraRepository.kt
│           │   ├── claude/
│           │   │   ├── ClaudeApiClient.kt
│           │   │   └── ClaudeRepository.kt
│           │   └── UserRepository.kt
│           ├── domain/
│           │   ├── models/
│           │   │   ├── HealthSnapshot.kt
│           │   │   ├── Insight.kt
│           │   │   ├── Experiment.kt
│           │   │   └── SolUiState.kt
│           │   └── usecases/
│           │       ├── GetMorningBriefUseCase.kt
│           │       ├── ProcessJournalEntryUseCase.kt
│           │       ├── SeedHabitUseCase.kt
│           │       └── GenerateInsightUseCase.kt
│           └── ui/
│               ├── theme/
│               │   ├── SolTheme.kt
│               │   ├── DynamicColorScheme.kt
│               │   └── Typography.kt
│               ├── screens/
│               │   ├── dashboard/
│               │   │   ├── DashboardScreen.kt
│               │   │   └── DashboardViewModel.kt
│               │   ├── conversation/
│               │   │   ├── ConversationScreen.kt
│               │   │   └── ConversationViewModel.kt
│               │   ├── journal/
│               │   │   ├── JournalScreen.kt
│               │   │   └── JournalViewModel.kt
│               │   └── onboarding/
│               │       ├── OnboardingScreen.kt
│               │       └── OnboardingViewModel.kt
│               └── components/
│                   ├── AgentActivityIndicator.kt
│                   ├── HealthRingWidget.kt
│                   ├── InsightCard.kt
│                   ├── HabitTracker.kt
│                   └── SolChatBubble.kt
├── build.gradle.kts
└── settings.gradle.kts
```

---

## Security & Privacy

Since this is a single-user personal system:
- API keys stored in Android Keystore
- All biometric data stays local-first
- sol.md encrypted at rest
- No analytics. No telemetry. No third-party tracking.
- Claude API calls use minimum necessary context (no full data dumps)

---

*Document owner: SOL System*
*Last updated: 2026-03-15*
