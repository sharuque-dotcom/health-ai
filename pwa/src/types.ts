// ─── Health ───────────────────────────────────────────────────────────────────

export interface HealthSnapshot {
  date: string
  readinessScore?: number
  sleepScore?: number
  activityScore?: number
  hrv?: number
  restingHr?: number
  steps?: number
  activeCalories?: number
  bodyTempDelta?: number
  respiratoryRate?: number
  sleepTotalMinutes?: number
  sleepDeepMinutes?: number
  sleepRemMinutes?: number
  sleepEfficiency?: number
  hrvTrend: 'RISING' | 'STABLE' | 'FALLING'
}

// ─── Memory ───────────────────────────────────────────────────────────────────

export interface Episode {
  id: string
  date: string
  title: string
  summary: string
  significance: 'LOW' | 'MEDIUM' | 'HIGH' | 'MILESTONE'
  tags: string[]
  healthContext?: string
  sourceType: 'JOURNAL' | 'CONVERSATION' | 'HEALTH_EVENT' | 'HABIT_MILESTONE' | 'EXPERIMENT'
  createdAt: number
}

export interface Fact {
  id: string
  key: string
  value: string
  confidence: number
  sources: string[]
  firstObserved: string
  lastConfirmed: string
  category: 'HEALTH' | 'BEHAVIOR' | 'PREFERENCE' | 'GOAL' | 'SUPPLEMENT' | 'GENETIC'
  isRetracted: boolean
}

export interface Habit {
  id: string
  name: string
  cue: string
  behavior: string
  reward: string
  phase: 'SEEDING' | 'BUILDING' | 'LOCKED' | 'PAUSED' | 'RETIRED'
  streakCurrent: number
  streakBest: number
  adherenceRate: number
  difficulty: number
  evidence: string
  createdDate: string
  targetBehavior: string
  completions: string[]  // ISO date strings
}

export interface JournalEntry {
  id: string
  date: string
  content: string
  mood?: number
  energy?: number
  focus?: number
  tags: string[]
  solAnalysis?: string
  createdAt: number
}

// ─── Conversation ─────────────────────────────────────────────────────────────

export interface Message {
  id: string
  role: 'user' | 'assistant'
  content: string
  timestamp: number
  agentActivities?: AgentActivity[]
}

export interface AgentActivity {
  agentName: string
  action: string
  state: 'IDLE' | 'WORKING' | 'COMPLETE'
}

// ─── UI State ─────────────────────────────────────────────────────────────────

export type EnergyLevel = 'LOW' | 'MEDIUM' | 'HIGH'
export type DayPhase = 'EARLY_MORNING' | 'MORNING' | 'PEAK' | 'AFTERNOON' | 'EVENING' | 'NIGHT'

export interface SolUiState {
  energyLevel: EnergyLevel
  dayPhase: DayPhase
  readinessScore?: number
  proactiveInsight?: Insight
  agentActivities: AgentActivity[]
}

export interface Insight {
  id: string
  type: 'HEALTH_CORRELATION' | 'PATTERN_ALERT' | 'OPPORTUNITY' | 'HABIT_INSIGHT' | 'ANOMALY' | 'MORNING_BRIEF'
  title: string
  body: string
  priority: 'LOW' | 'MEDIUM' | 'HIGH'
  generatedAt: number
}

// ─── Claude API ───────────────────────────────────────────────────────────────

export interface ClaudeMessage {
  role: 'user' | 'assistant'
  content: string
}

export interface ClaudeTool {
  name: string
  description: string
  input_schema: {
    type: 'object'
    properties: Record<string, { type: string; description?: string; enum?: string[] }>
    required?: string[]
  }
}
