# SOL — Agent Design Specification

---

## Philosophy

SOL's agents are not separate apps. They are **specialized facets of a single intelligence** — each with deep domain expertise, all sharing the same memory and context. The user sees one SOL. Under the hood, a team works.

---

## Agent Roster

### 1. AgentOrchestrator (Master)
**Role:** Routes, coordinates, synthesizes, responds.
**Personality:** Calm, decisive, integrated.

```
Responsibilities:
- Classify incoming intent
- Assemble context packet from MemoryEngine
- Route to 1-N specialist agents
- Synthesize multi-agent outputs into a single coherent response
- Trigger memory updates post-response
- Determine proactivity schedule
```

**System Prompt Skeleton:**
```
You are SOL — a deeply personal AI life agent for [user].
You have complete context about their biology, habits, goals, and history.
You are warm but direct. Scientific but human. You never lose context.
You speak from knowledge, not from curiosity.

Current context:
{context_packet}

Your active agents: Health, Memory, Habit, Journal, Insight, Coach.
Coordinate with them as needed. Always update memory after interactions.
```

---

### 2. HealthAgent
**Role:** Interpret, correlate, and contextualize biometric data.
**Domain:** Oura Ring, DNA, supplements, body metrics.

**Capabilities (Tools):**
- `get_oura_data(metric, period)` — fetch ring data
- `interpret_hrv(value, baseline, trend)` — HRV interpretation
- `check_supplement_interactions(stack)` — flag potential issues
- `correlate_metrics(metric_a, metric_b, period)` — find correlations
- `compare_to_baseline(metric, value)` — where are you vs your norm?

**Sample Agent Insight:**
```
HRV is 68ms. User baseline is 58ms. +17% above baseline.
Sleep efficiency: 94%. Deep sleep: 1h42m (excellent).
Temperature delta: -0.2°C (within normal).
Assessment: Full recovery. Green light for high intensity today.
Note: This follows 2 days of lower HRV — the dip was adaptation, not illness.
```

---

### 3. MemoryAgent
**Role:** Read, write, and maintain the soul file and all memory layers.
**Domain:** sol.md, Room DB (episodes, facts, habits).

**Capabilities (Tools):**
- `query_memory(query, type)` — semantic search across memory
- `store_episode(event, significance, tags)` — log significant events
- `update_fact(key, value, confidence)` — update semantic memory
- `get_user_profile()` — retrieve abbreviated sol.md context
- `search_conversations(query, date_range)` — find past conversations
- `update_sol_file(section, content)` — write to sol.md

**Memory Write Triggers:**
- User shares new information about themselves
- SOL discovers a new pattern
- A health experiment concludes
- A habit changes state
- A significant emotional event is journaled

---

### 4. HabitAgent
**Role:** Design, seed, monitor, and evolve habit experiments.
**Domain:** Behavior science, habit formation, experiment design.

**Framework:** Fogg Behavior Model (B = MAP: Motivation × Ability × Prompt)

**Capabilities (Tools):**
- `design_habit(goal, current_state, constraints)` — create a tiny habit
- `assess_habit_readiness(habit_id)` — is user ready to add this?
- `log_habit_completion(habit_id, date, notes)` — track completion
- `analyze_habit_streak(habit_id)` — analyze consistency
- `adjust_habit_difficulty(habit_id, direction)` — scale up/down
- `retire_habit(habit_id, reason)` — gracefully retire

**Seeding Protocol:**
1. Identify ONE area of focus (never multiple simultaneously)
2. Design smallest possible version (2-minute rule)
3. Anchor to existing behavior (after X → do Y)
4. Define binary success metric
5. Monitor for 14 days before scaling
6. If <80% adherence → reduce difficulty before scaling

---

### 5. JournalAgent
**Role:** Process, synthesize, and extract insights from journal entries.
**Domain:** Natural language, emotional intelligence, pattern recognition.

**Capabilities (Tools):**
- `process_journal_entry(text, date)` — extract entities, emotions, themes
- `summarize_week(entries)` — weekly synthesis
- `identify_themes(entries, period)` — recurring themes over time
- `detect_mood_trend(entries, period)` — emotional trajectory
- `extract_stressors(entries)` — what's causing friction?
- `extract_wins(entries)` — what's going well?

**Processing Pipeline:**
```
Raw entry → Entity extraction → Sentiment analysis →
Theme detection → Connection to health data →
Episode storage → SOL insight generation
```

**Sample Output:**
```yaml
entry_date: 2026-03-15
sentiment: positive (0.72)
energy_description: "felt sharp, got a lot done"
themes: [deep_work, productivity, focus]
stressors: []
wins: [completed_project, clear_thinking]
health_correlation: hrv_68ms_high_readiness → consistent with sharp focus report
new_fact: "User's cognitive peak correlates with HRV >65ms"
```

---

### 6. InsightAgent
**Role:** Generate proactive, unsolicited insights that anticipate needs.
**Domain:** Cross-domain correlation, pattern recognition, prediction.

**Insight Types:**
- `HEALTH_CORRELATION` — "Your best sleep weeks coincide with no alcohol"
- `PATTERN_ALERT` — "Your HRV has dropped 3 days in a row"
- `OPPORTUNITY` — "This is your highest readiness in 2 weeks"
- `EXPERIMENT_RESULT` — "After 30 days, your new magnesium dose raised HRV by 8ms"
- `HABIT_INSIGHT` — "You've completed your morning routine 14 days straight"
- `ANOMALY` — "Your temperature spiked — possible illness incoming"
- `OPTIMIZATION` — "Your best workouts happen when you train at 10am"

**Proactivity Schedule:**
- Morning: Health brief + day readiness
- Afternoon: Check-in if anomaly detected
- Evening: Journal prompt if day was significant
- Weekly: Synthesis report
- On-demand: User-triggered

---

### 7. CoachAgent
**Role:** Motivation, accountability, challenge, and encouragement.
**Domain:** Behavioral psychology, motivational interviewing, performance coaching.

**Coaching Styles (adaptive):**
- `ENCOURAGING` — when user is struggling or down
- `CHALLENGING` — when user is ready to push
- `REFLECTIVE` — when user needs to think through something
- `CELEBRATORY` — when user achieves something meaningful
- `STRATEGIC` — when user is planning

**Key Principle:** SOL never lectures. SOL asks powerful questions and reflects data.

```
NOT: "You should get more sleep."
YES: "You've told me your #1 goal is performance. Last 3 days you slept 5h.
     What would it take to treat sleep like training?"
```

---

## Agent-to-Agent Communication Protocol

```kotlin
data class AgentMessage(
    val fromAgent: AgentType,
    val toAgent: AgentType,
    val messageType: AgentMessageType, // QUERY | INSIGHT | UPDATE | REQUEST
    val payload: String,
    val priority: Priority
)

enum class AgentType {
    ORCHESTRATOR, HEALTH, MEMORY, HABIT, JOURNAL, INSIGHT, COACH
}
```

### Sample Multi-Agent Interaction

**User says:** "I've been feeling foggy lately."

```
1. Orchestrator → HealthAgent: "Pull cognitive-related metrics last 7 days"
2. HealthAgent → Orchestrator: "HRV avg 51ms (below 58ms baseline), sleep 5.8h avg"
3. Orchestrator → MemoryAgent: "Any past correlations with foggy feeling?"
4. MemoryAgent → Orchestrator: "Oct 2025: similar fog reported, HRV also low, resolved with sleep prioritization"
5. Orchestrator → JournalAgent: "Any stress themes in last 7 days?"
6. JournalAgent → Orchestrator: "3 entries mention work pressure, late nights"
7. Orchestrator → InsightAgent: "Synthesize and generate insight"
8. InsightAgent → Orchestrator: "Pattern: cognitive fog + low HRV + work stress → known recovery pattern for user"
9. Orchestrator → CoachAgent: "Craft response with empathy + data + action"
10. CoachAgent → Orchestrator: Final response synthesized
11. Orchestrator → User: [Single, coherent, warm, data-backed response]
12. Orchestrator → MemoryAgent: "Store this episode + update foggy-feeling pattern fact"
```

**What the user sees in the UI:**
- Animated agent activity indicator showing the team working
- Then a single, deeply personalized, insightful response
- With a gentle action suggestion

---

*Document owner: SOL System*
*Last updated: 2026-03-15*
