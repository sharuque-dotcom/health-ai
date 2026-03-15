# SOL — Soul of the System
> *This file is the living memory of SOL. It grows with every conversation, every health event, every insight. Never delete — only append and evolve.*

---

## Identity

```yaml
owner: "[User — to be filled on first launch]"
app_name: SOL
version: 0.1.0-alpha
created: 2026-03-15
last_updated: 2026-03-15
phase: closed-beta
```

---

## Who I Am (User Profile)

### Demographics
```yaml
# To be populated on first conversation
name: ~
age: ~
gender: ~
timezone: ~
location_city: ~
```

### Physical Baseline
```yaml
# Populated from Oura + manual input
height_cm: ~
weight_kg: ~
resting_heart_rate_avg: ~
hrv_avg: ~
sleep_avg_hours: ~
vo2_max: ~
body_fat_pct: ~
```

### DNA Insights
```yaml
# Populated from DNA report import
source: ~  # e.g. 23andMe, AncestryDNA, Nebula
genetic_variants_of_note: []
predispositions: []
ancestry: []
methylation_markers: []
# Raw data path: data/dna/report.json
```

### Supplements Stack
```yaml
# Living list — updated as stack changes
current_stack: []
# Example entry:
# - name: Magnesium Glycinate
#   dose: 400mg
#   timing: before_sleep
#   reason: sleep_quality, muscle_recovery
#   started: ~
#   source: ~
past_stack: []
```

### Health Conditions & Goals
```yaml
conditions: []
medications: []
allergies: []
primary_goals:
  - []
secondary_goals:
  - []
```

---

## Ring Data (Oura / Wearable)

### Today's Stats
```yaml
date: ~
readiness_score: ~
sleep_score: ~
activity_score: ~
hrv: ~
resting_hr: ~
steps: ~
active_calories: ~
body_temperature_delta: ~
respiratory_rate: ~
sleep_stages:
  deep_min: ~
  rem_min: ~
  light_min: ~
  awake_min: ~
  total_min: ~
```

### Trends (Auto-updated)
```yaml
# 7-day rolling averages
hrv_7d_avg: ~
sleep_7d_avg: ~
readiness_7d_avg: ~
steps_7d_avg: ~
# 30-day rolling averages
hrv_30d_avg: ~
sleep_30d_avg: ~
```

---

## Memory Bank

### Episodic Memory
> Key moments and events SOL should never forget.
```yaml
episodes: []
# Example:
# - date: 2026-03-15
#   event: "First conversation with SOL"
#   significance: high
#   tags: [milestone, onboarding]
#   summary: "User set up SOL for the first time..."
```

### Semantic Memory
> Facts I know about the user that don't change often.
```yaml
facts: []
# - fact: "User prefers mornings for deep work"
#   confidence: high
#   sources: [journal_entries, conversation_2026-03-15]
```

### Preferences & Patterns
```yaml
communication_style: ~  # e.g. direct, conversational, data-driven
preferred_check_in_time: ~
energy_peak_time: ~
preferred_workout_time: ~
diet_approach: ~
stress_triggers: []
recovery_patterns: []
```

---

## Journal History

### Entries Index
```yaml
# entries stored in data/journal/YYYY-MM-DD.md
total_entries: 0
last_entry_date: ~
mood_trend_7d: ~
recurring_themes: []
```

---

## Agent Interaction Log

### Conversation Summaries
```yaml
# Full transcripts in data/conversations/YYYY-MM-DD-HH.json
total_conversations: 0
last_conversation: ~
key_decisions_made: []
ongoing_experiments: []
# Example experiment:
# - name: "Ashwagandha for HRV improvement"
#   started: ~
#   hypothesis: "500mg daily will raise HRV by 5ms in 30 days"
#   status: active
#   data_points: []
```

---

## Active Habits & Experiments

### Habits
```yaml
habits: []
# - id: habit_001
#   name: "Morning sunlight exposure"
#   trigger: "wake up"
#   behavior: "10 min outside within 30min of wake"
#   reward: "energy score tracked by SOL"
#   streak_current: 0
#   streak_best: 0
#   cue_type: time
#   difficulty: 1  # 1-5
#   phase: building  # seeding | building | locked | paused
```

### Experiments
```yaml
experiments: []
```

---

## SOL's Understanding of Me

> This section is written by SOL — its evolving model of who I am.
> Updated after every significant interaction.

```yaml
persona_summary: "To be written after first conversation."
strengths_observed: []
growth_edges_observed: []
what_motivates_me: []
what_drains_me: []
current_life_chapter: ~
north_star_goal: ~
```

---

## System Config

```yaml
memory_strategy: hierarchical  # immediate | episodic | semantic | procedural
context_window_strategy: rolling_summary
sol_personality: warm_direct_scientific
proactivity_level: high  # low | medium | high | adaptive
notification_style: intelligent  # silent | minimal | intelligent | rich
data_sync_frequency: realtime
sol_version_model: claude-sonnet-4-6
```

---

## Changelog

```
2026-03-15  v0.1.0  Initial soul file created. SOL awakens.
```
