# SOL — Memory System Design

---

## Core Principle

**SOL never forgets. SOL never loses context. SOL gets smarter over time.**

The memory system is the heart of what makes SOL different from every other AI app. Most AI apps lose everything when the session ends. SOL builds a permanent, structured, searchable knowledge base about you — and injects the right context into every single interaction.

---

## Memory Layers

### Layer 1: Immediate Context (RAM / ViewModel State)
**Duration:** Current session
**Purpose:** Keep the last N conversation turns in active context

```kotlin
data class ImmediateContext(
    val conversationHistory: List<Message>,  // Last 20 turns
    val currentHealthSnapshot: HealthSnapshot,  // Today's Oura data
    val activeAgents: List<AgentActivity>,
    val pendingInsights: List<Insight>
)
```

### Layer 2: Episodic Memory (Room DB)
**Duration:** Permanent
**Purpose:** Significant events, moments, milestones

```kotlin
@Entity(tableName = "episodes")
data class Episode(
    @PrimaryKey val id: String,
    val date: LocalDate,
    val title: String,
    val summary: String,
    val significance: Significance,  // LOW | MEDIUM | HIGH | MILESTONE
    val tags: List<String>,
    val healthContext: String?,      // HRV, sleep etc. at the time
    val sourceType: EpisodeSource,   // JOURNAL | CONVERSATION | HEALTH_EVENT
    val embedding: FloatArray?       // For semantic search (future)
)
```

**Auto-trigger conditions:**
- HRV above/below 2 standard deviations from baseline
- User explicitly says something is important
- Habit streak milestones (7, 14, 30, 90 days)
- Experiment conclusions
- Emotional entries with high magnitude

### Layer 3: Semantic Memory (Room DB)
**Duration:** Permanent, updated with confidence scores
**Purpose:** Facts about the user that are generally true

```kotlin
@Entity(tableName = "facts")
data class Fact(
    @PrimaryKey val id: String,
    val key: String,           // e.g. "cognitive_peak_time"
    val value: String,         // e.g. "10am-12pm"
    val confidence: Float,     // 0.0-1.0
    val sources: List<String>, // episode IDs, conversation IDs
    val firstObserved: LocalDate,
    val lastConfirmed: LocalDate,
    val category: FactCategory // HEALTH | BEHAVIOR | PREFERENCE | GOAL | RELATIONSHIP
)
```

**Examples of semantic facts:**
- `cognitive_peak_hrv_threshold: ">65ms" (confidence: 0.87)`
- `best_sleep_trigger: "no screens after 9pm" (confidence: 0.73)`
- `supplement_timing_preference: "morning with food" (confidence: 0.95)`
- `workout_peak_time: "10am" (confidence: 0.81)`
- `stress_pattern: "increases mid-week, peaks Thursday" (confidence: 0.68)`

### Layer 4: Procedural Memory (Room DB)
**Duration:** Permanent, version-tracked
**Purpose:** How the user does things — habits, routines, protocols

```kotlin
@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey val id: String,
    val name: String,
    val cue: String,           // "After I pour my morning coffee"
    val behavior: String,      // "I will do 2 minutes of sunlight exposure"
    val reward: String,        // "SOL logs my readiness boost"
    val phase: HabitPhase,     // SEEDING | BUILDING | LOCKED | PAUSED | RETIRED
    val streakCurrent: Int,
    val streakBest: Int,
    val adherenceRate: Float,  // 0.0-1.0 over last 30 days
    val difficulty: Int,       // 1-5
    val evidence: String,      // Why this habit matters for this user
    val createdDate: LocalDate,
    val targetBehavior: String // The "big" habit this is building toward
)
```

### Layer 5: Soul File (sol.md — File System)
**Duration:** Permanent
**Purpose:** Human-readable, SOL-writable knowledge base

The soul file serves two purposes:
1. **Machine:** Injected as system context for every Claude API call
2. **Human:** You can read it anytime and understand what SOL knows about you

**Update Protocol:**
- MemoryAgent writes to sol.md after every significant interaction
- Changes are append-first (nothing deleted, only evolved)
- Each update includes a timestamp and confidence marker
- Weekly: Full re-synthesis to keep it current

---

## Context Assembly

Every Claude API call receives an assembled context packet. The ContextAssembler decides what to include based on:
1. **Recency** — recent data always included
2. **Relevance** — semantic match to current topic
3. **Significance** — high-significance episodes prioritized
4. **Token budget** — stays within 60% of context window to leave room for response

```kotlin
class ContextAssembler @Inject constructor(
    private val memoryEngine: MemoryEngine,
    private val ouraRepository: OuraRepository,
    private val soulFile: SoulFile
) {
    suspend fun assemble(
        userInput: String,
        tokenBudget: Int = 8000
    ): ContextPacket {

        // Always include
        val profile = soulFile.getAbbreviatedProfile()         // ~500 tokens
        val todayHealth = ouraRepository.getTodaySnapshot()    // ~200 tokens
        val recentEpisodes = memoryEngine.getRecentEpisodes(7) // ~300 tokens

        // Relevance-matched
        val relevantFacts = memoryEngine.searchFacts(userInput, limit = 10)  // ~300 tokens
        val relevantEpisodes = memoryEngine.searchEpisodes(userInput, limit = 5) // ~400 tokens

        // Active context
        val activeHabits = memoryEngine.getActiveHabits()      // ~200 tokens
        val activeExperiments = memoryEngine.getActiveExperiments() // ~200 tokens

        return ContextPacket(
            profile = profile,
            todayHealth = todayHealth,
            recentEpisodes = recentEpisodes + relevantEpisodes,
            relevantFacts = relevantFacts,
            activeHabits = activeHabits,
            activeExperiments = activeExperiments
        )
    }
}
```

---

## Conversation Persistence

Every conversation is stored in full and summarized:

```
data/conversations/
├── 2026-03-15-07.json    # Morning check-in
├── 2026-03-15-14.json    # Afternoon conversation
└── 2026-03-15-21.json    # Evening journal
```

**Conversation JSON Structure:**
```json
{
  "id": "conv_20260315_07",
  "date": "2026-03-15",
  "hour": 7,
  "messages": [...],
  "summary": "User discussed recovery from hard training week. HRV discussion. Decided to take active recovery today. SOL suggested adding 10min walk habit.",
  "episodes_created": ["ep_20260315_recovery"],
  "facts_updated": ["workout_recovery_pattern"],
  "habits_modified": [],
  "key_decisions": ["active_recovery_today"],
  "mood_estimate": 0.72,
  "topics": ["recovery", "training", "habits"]
}
```

**Daily Roll-Up (every midnight):**
All conversations from the day are synthesized into:
1. A daily episode stored in Room DB
2. An update to relevant facts with new confidence scores
3. Updates to sol.md's journal history section

---

## Memory Decay & Confidence

Facts don't decay — they get more or less confident based on evidence.

```kotlin
fun updateFactConfidence(factId: String, confirmed: Boolean) {
    val fact = getFactById(factId)
    val newConfidence = if (confirmed) {
        // Bayesian update toward 1.0
        fact.confidence + (1.0f - fact.confidence) * 0.15f
    } else {
        // Bayesian update toward 0.0
        fact.confidence * 0.75f
    }
    updateFact(fact.copy(confidence = newConfidence, lastConfirmed = today()))
}
```

Facts with confidence < 0.2 are flagged for review but never deleted.

---

## The Sol.md Write Protocol

```
TRIGGER: Significant information learned
AGENT: MemoryAgent
PROCESS:
  1. Identify which section of sol.md needs updating
  2. Generate new content (append or replace specific field)
  3. Add confidence marker and timestamp
  4. Validate change doesn't contradict high-confidence facts
  5. Write to sol.md
  6. Log change to changelog section

EXAMPLE:
Before: "preferred_workout_time: ~"
After:  "preferred_workout_time: 10am  # confidence: 0.73, sources: journal_20x, conversation_5x"
```

---

## Search & Retrieval

For now: SQL full-text search on Room DB.
Future: Local embedding-based semantic search (on-device ML model).

```kotlin
interface MemorySearchEngine {
    suspend fun searchEpisodes(query: String, limit: Int): List<Episode>
    suspend fun searchFacts(query: String, limit: Int): List<Fact>
    suspend fun searchConversations(query: String, dateRange: DateRange): List<ConversationSummary>
    suspend fun findRelatedMemories(topic: String): RelatedMemories
}
```

---

*Document owner: SOL System*
*Last updated: 2026-03-15*
