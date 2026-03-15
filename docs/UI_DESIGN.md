# SOL — UI Design Specification

---

## Design Philosophy

SOL's UI is **alive**. It breathes, adapts, and responds to who you are right now — not who you were when you set up the app. It is the antithesis of the static dashboard.

**Principles:**
1. **State-Aware** — The UI knows your readiness, energy, and mood
2. **Minimal-by-default** — Show only what matters right now
3. **Agentic-visible** — When SOL's agents work, you can see them
4. **Conversational-first** — Everything starts from a conversation
5. **Beautiful but purposeful** — Visual excitement that serves meaning

---

## Navigation Structure

```
SOL App
├── Dashboard (Home)      ← State-aware daily overview
├── Conversation          ← Primary AI interaction
├── Journal               ← Daily reflection + night review
├── Health                ← Biometrics visualization
├── Habits                ← Habit tracking + experiments
└── Profile / Settings    ← User profile, sol.md viewer
```

---

## Screen Designs

### 1. Dashboard Screen

The main screen. Changes based on your state.

```
┌─────────────────────────────────────┐
│                                     │
│  Good morning, [Name].              │  ← Personalized greeting
│  Readiness: 87 — Best day this week │  ← SOL's top-line assessment
│                                     │
│  ┌─── Today's Vitals ──────────┐   │
│  │  HRV  68ms  ↑+17%           │   │  ← Animated ring visualization
│  │  Sleep 7h42m ████████░░     │   │
│  │  Steps 2.1k  ░░░░░░░░░░     │   │
│  └──────────────────────────────┘   │
│                                     │
│  ┌─── SOL's Insight ───────────┐   │  ← Proactive insight card
│  │  "Your HRV recovery is      │   │
│  │  complete. Green light for  │   │
│  │  your hardest workout of    │   │
│  │  the week."           [→]   │   │
│  └──────────────────────────────┘   │
│                                     │
│  ┌─── Active Habit ────────────┐   │
│  │  ☀ Morning sunlight         │   │
│  │  ████████████████░░  14d    │   │
│  └──────────────────────────────┘   │
│                                     │
│  ┌─── Quick Journal ───────────┐   │
│  │  "How did your morning go?" │   │
│  └──────────────────────────────┘   │
│                                     │
│  [Chat with SOL]  [Journal]         │  ← Primary CTAs
│                                     │
└─────────────────────────────────────┘
```

**Low Readiness State (same screen):**
```
┌─────────────────────────────────────┐
│                                     │
│  Hey. Take it easy today.           │  ← Softer tone
│  Readiness: 52 — Recovery day       │
│                                     │
│  [Muted colors, larger text,        │
│   fewer elements, calmer feel]      │
│                                     │
│  ┌─── SOL's Insight ───────────┐   │
│  │  "HRV is 12% below your     │   │
│  │  baseline. This is normal   │   │
│  │  after 3 hard days. Rest    │   │
│  │  isn't optional today."     │   │
│  └──────────────────────────────┘   │
│                                     │
└─────────────────────────────────────┘
```

---

### 2. Conversation Screen

The primary AI interaction surface. Feels like talking to someone who knows you deeply.

```
┌─────────────────────────────────────┐
│  ← SOL                    [Memory]  │
│─────────────────────────────────────│
│                                     │
│  ┌──────────────────────────────┐  │  ← SOL message bubble
│  │  Your readiness is 87 today. │  │    (contextual, not generic)
│  │  HRV is 68ms — 17% above    │  │
│  │  your baseline. This follows │  │
│  │  yesterday's full rest day.  │  │
│  │  What's on your mind?       │  │
│  └──────────────────────────────┘  │
│                        [You] ────┐  │  ← User bubble
│                    I've been     │  │
│                    feeling foggy │  │
│                    this week.    │  │
│                              └───┘  │
│                                     │
│  ┌─── SOL is thinking... ──────┐   │  ← Agent activity visualization
│  │  [●] HealthAgent  reading   │   │
│  │  [●] MemoryAgent  searching │   │
│  │  [◎] InsightAgent synth...  │   │
│  └──────────────────────────────┘   │
│                                     │
│  ┌──────────────────────────────┐  │
│  │  [Type to SOL...]        [→] │  │  ← Input
│  └──────────────────────────────┘  │
│                                     │
└─────────────────────────────────────┘
```

**Agent Activity Indicator:**
When SOL is thinking, show the agents at work. This is visually exciting and communicates that something meaningful is happening — not just a spinner.

```kotlin
@Composable
fun AgentActivityIndicator(activities: List<AgentActivity>) {
    // Animated list of agents with their current action
    // Each agent pulses as it activates
    // Fades out when complete, replaced by SOL's response
}
```

---

### 3. Journal Screen

Journaling made intelligent. SOL pre-populates context and asks meaningful questions.

```
┌─────────────────────────────────────┐
│  Today's Journal          Mar 15    │
│─────────────────────────────────────│
│                                     │
│  ┌─── SOL's Prompt ────────────┐   │  ← Context-aware prompt
│  │  "Your readiness was 87     │   │
│  │  today — how did you use    │   │
│  │  that energy?"              │   │
│  └──────────────────────────────┘   │
│                                     │
│  ┌─────────────────────────────┐   │
│  │                             │   │  ← Free-form text area
│  │  [Write anything...]        │   │
│  │                             │   │
│  └─────────────────────────────┘   │
│                                     │
│  ┌─── Quick Tags ──────────────┐   │
│  │  [Energy: ●●●●○]            │   │  ← Optional quick captures
│  │  [Focus: ●●●●●]             │   │
│  │  [Mood: ●●●●○]              │   │
│  └──────────────────────────────┘   │
│                                     │
│  [Save & Let SOL Analyze]           │  ← Triggers JournalAgent
│                                     │
└─────────────────────────────────────┘
```

---

### 4. Health Screen

Your biometrics, visualized with SOL's interpretation.

```
┌─────────────────────────────────────┐
│  Health                   7d │ 30d  │
│─────────────────────────────────────│
│                                     │
│  ┌─── HRV Trend ───────────────┐   │
│  │   75                        │   │
│  │   65  ●━━━●━●               │   │
│  │   55       ●━━●━●━━●        │   │
│  │   45  Mon Tue Wed Thu Fri   │   │
│  │  ─ Baseline (58ms)          │   │
│  └──────────────────────────────┘   │
│                                     │
│  ┌─── SOL's Interpretation ────┐   │
│  │  "Your HRV dipped midweek   │   │
│  │  after 2 hard training days │   │
│  │  then recovered fully. This │   │
│  │  is your normal pattern."   │   │
│  └──────────────────────────────┘   │
│                                     │
│  Sleep  Activity  Temperature       │
│  [●──────────────────────────]      │
│                                     │
└─────────────────────────────────────┘
```

---

### 5. Habits Screen

Habit tracking that understands behavior science, not just streaks.

```
┌─────────────────────────────────────┐
│  Habits                             │
│─────────────────────────────────────│
│                                     │
│  ┌─── Active (1/1) ────────────┐   │  ← SOL limits to 1 habit at a time
│  │  ☀ Morning sunlight         │   │
│  │  "After coffee → 10min out" │   │
│  │  ████████████████░░  14d   │   │
│  │  Adherence: 93%   [Log]    │   │
│  │  "Ready to scale up?"  [→] │   │
│  └──────────────────────────────┘   │
│                                     │
│  ┌─── Active Experiments ──────┐   │
│  │  🧪 Magnesium HRV test      │   │
│  │  Day 18/30 — Tracking HRV  │   │
│  │  Baseline: 54ms             │   │
│  │  Current: 61ms (+13%)      │   │
│  │  📈 Trending positive       │   │
│  └──────────────────────────────┘   │
│                                     │
│  ┌─── Habit Queue (waiting) ───┐   │
│  │  SOL is watching before     │   │
│  │  adding your next habit.    │   │
│  │  [3 candidates ready]       │   │
│  └──────────────────────────────┘   │
│                                     │
└─────────────────────────────────────┘
```

---

## Dynamic Color System

### Color Adaptation Algorithm

```kotlin
fun computeDynamicColorScheme(uiState: SolUiState): ColorScheme {
    return when {
        uiState.energyLevel == HIGH && uiState.dayPhase == MORNING ->
            highEnergyMorningScheme  // Warm amber + deep teal

        uiState.energyLevel == LOW ->
            recoveryScheme           // Soft blue + lavender

        uiState.dayPhase == NIGHT ->
            nightScheme              // Dark warm, minimal blue light

        uiState.cognitiveLoad == HIGH ->
            focusScheme              // High contrast, minimal decoration

        else ->
            defaultScheme            // Balanced warm neutrals
    }
}
```

### Color Palettes

| State | Primary | Secondary | Background | Feel |
|---|---|---|---|---|
| High Readiness | Amber #F59E0B | Teal #0D9488 | Dark #111827 | Energized |
| Recovery | Lavender #8B5CF6 | Blue #3B82F6 | Dark #0F172A | Calm |
| Night Mode | Warm Red #DC2626 | Orange #EA580C | Near-black #0A0A0A | Sleep-safe |
| Focus Mode | White #FFFFFF | Minimal | Black #000000 | Sharp |
| Default | Indigo #6366F1 | Emerald #10B981 | Gray #111827 | Balanced |

---

## Animation Language

| Interaction | Animation |
|---|---|
| SOL thinking | Flowing particle wave, agent names pulsing |
| Insight appears | Soft fade-in + gentle scale |
| Habit completion | Satisfying ripple + subtle haptic |
| Data loading | Breathing skeleton (not spinning) |
| Navigation | Shared element transitions |
| High readiness UI | Subtle ambient motion |
| Low readiness UI | No motion — static calm |

---

## Typography

```kotlin
val SolTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = GeistFontFamily,   // Clean, modern, technical
        fontWeight = FontWeight.Light,
        fontSize = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    labelSmall = TextStyle(
        fontFamily = GeistMonoFontFamily, // Monospace for data values
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp
    )
)
```

---

*Document owner: SOL System*
*Last updated: 2026-03-15*
