# SOL — Roadmap

---

## Guiding Principle
> *Don't build features. Build understanding.*

SOL earns the right to do more by first doing fewer things deeply. Each phase gates on the previous. SOL must genuinely KNOW you before it acts for you.

---

## Phase 0: Foundation — "SOL Wakes Up"
**Target: Week 1-2**

### Goals
- SOL exists as a working Android app
- Persistent memory established
- First conversation remembered forever
- Oura data flowing

### Deliverables
- [x] sol.md soul file structure
- [x] Product vision & architecture documented
- [ ] Android project skeleton (Kotlin + Jetpack Compose)
- [ ] Claude API integration with streaming
- [ ] Basic conversation UI
- [ ] Room DB with Episode, Fact, Habit entities
- [ ] Oura Ring API client
- [ ] Context assembly pipeline (basic)
- [ ] sol.md read/write from app
- [ ] Onboarding flow (name, age, basic profile)

### Definition of Done
> You can have a conversation with SOL, it remembers what you said, and it pulls your Oura data when you ask about it.

---

## Phase 1: Knowing — "SOL Learns Me"
**Target: Week 3-6**

### Goals
- SOL knows your full profile
- Journal processing is live
- First proactive insight delivered
- First habit seeded

### Deliverables
- [ ] Full onboarding: DNA upload, supplements stack, demographics
- [ ] DNA report parser (extract relevant variants)
- [ ] Supplements database + interaction checker
- [ ] JournalAgent live (process entries → episodes + facts)
- [ ] InsightAgent live (morning brief)
- [ ] MemoryAgent full implementation (search, update, write)
- [ ] HabitAgent v1 (seed 1 tiny habit)
- [ ] Dynamic UI themes v1 (high/low readiness)
- [ ] Background service for morning brief
- [ ] Context assembly v2 (relevance-matched)

### Definition of Done
> SOL delivers a meaningful morning brief that references your health data, past journal entries, and your active habit — without you asking.

---

## Phase 2: Intelligence — "SOL Understands Me"
**Target: Week 7-12**

### Goals
- Multi-agent orchestration visible in UI
- Pattern recognition across all data sources
- Experiment tracking system live
- Dynamic UI fully adaptive

### Deliverables
- [ ] AgentOrchestrator full implementation
- [ ] Agent activity visualization in UI
- [ ] Experiment creation + tracking
- [ ] HealthAgent: cross-metric correlation
- [ ] CoachAgent live
- [ ] Weekly synthesis reports
- [ ] Full dynamic color system
- [ ] Health visualization screen (HRV trends, sleep trends)
- [ ] Memory search UI ("SOL, remember when...")
- [ ] Context assembly v3 (semantic search)
- [ ] Habit v2: scale-up protocol + retire protocol

### Definition of Done
> You can ask SOL "what patterns have you noticed about me?" and get a multi-agent response that references months of data, correlates health metrics with journal entries, and suggests one experiment.

---

## Phase 3: Agency — "SOL Acts For Me"
**Target: Week 13-20**

### Goals
- SOL acts without being asked
- Predictive insights
- Voice interaction
- Long-range goal tracking

### Deliverables
- [ ] Predictive daily readiness model (your personal baseline)
- [ ] Proactive notification system (intelligent, not spammy)
- [ ] Voice input + voice response (TTS)
- [ ] Long-term goal tracking (weeks/months arcs)
- [ ] Supplement optimization suggestions (DNA + biometrics)
- [ ] Research digest (relevant papers to your profile)
- [ ] Widget (glanceable readiness + SOL insight)
- [ ] Export: PDF health report (monthly)
- [ ] Background agent runs (while phone is idle)

### Definition of Done
> SOL sends you a notification at 6:47am that says "Your body temperature spiked 0.4°C overnight. This is early signal for illness. I'd hold the hard workout today. Here's what I'd suggest instead." — without you asking.

---

## Phase 4: Symbiosis — "We Grow Together"
**Target: Month 6+**

### Goals
- SOL's model of you is the primary truth
- Longitudinal health trajectories
- SOL teaches, not just reports

### Deliverables
- [ ] Personal health almanac (your year in health)
- [ ] Longitudinal pattern recognition (seasonal, hormonal, etc.)
- [ ] Supplement stack evolution tracking (before/after HRV)
- [ ] Sol.md v2: fully structured knowledge graph
- [ ] "Ask the past" feature: query any date's health state
- [ ] Sleep optimization protocol (personalized)
- [ ] Recovery prediction model
- [ ] Habit archaeology: what habits changed your trajectory?

---

## Backlog (Future Ideas)

| Idea | Notes |
|---|---|
| CGM integration | Blood glucose + HRV correlation |
| Blood work import | Lab results → personalized insights |
| Calendar integration | Correlate schedule with energy patterns |
| Apple Health / Google Fit | Backup data source |
| Heart rate zones | Training load management |
| Circadian rhythm model | Personalized chronotype optimization |
| SOL web companion | Same memory, browser-based |
| Family mode | Shared health context for partners/family |

---

## What We Will NOT Build

SOL is focused. Here's what it intentionally excludes:

- No social features (this is private)
- No gamification for its own sake (no meaningless badges)
- No generic advice (everything is personalized)
- No meal tracking (too much friction for closed beta)
- No public sharing
- No advertising or monetization mechanics

---

*Document owner: SOL System*
*Last updated: 2026-03-15*
