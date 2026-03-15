import { streamChat, sendMessage } from '../api/claudeClient'
import { getTodaySnapshot } from '../api/ouraClient'
import { getAbbreviatedProfile, updateTodayRingData, updateField } from '../memory/soulFile'
import {
  saveEpisode, searchEpisodes, searchFacts, saveFact,
  getActiveHabits, getRecentEpisodes
} from '../memory/db'
import type { ClaudeMessage, ClaudeTool, AgentActivity, HealthSnapshot } from '../types'

// ─── Tools available to SOL ───────────────────────────────────────────────────

const SOL_TOOLS: ClaudeTool[] = [
  {
    name: 'get_health_data',
    description: 'Retrieve current Oura Ring biometric data for today.',
    input_schema: {
      type: 'object',
      properties: { period: { type: 'string', description: 'today | 7d | 30d', enum: ['today', '7d', '30d'] } },
      required: ['period']
    }
  },
  {
    name: 'query_memory',
    description: "Search the user's persistent memory — facts, episodes, past conversations.",
    input_schema: {
      type: 'object',
      properties: { query: { type: 'string', description: 'Natural language search query' } },
      required: ['query']
    }
  },
  {
    name: 'store_fact',
    description: "Store a new fact you've learned about the user in permanent memory.",
    input_schema: {
      type: 'object',
      properties: {
        key: { type: 'string' },
        value: { type: 'string' },
        confidence: { type: 'number', description: '0.0 to 1.0' },
        category: { type: 'string', enum: ['HEALTH', 'BEHAVIOR', 'PREFERENCE', 'GOAL', 'SUPPLEMENT'] }
      },
      required: ['key', 'value', 'confidence', 'category']
    }
  },
  {
    name: 'update_soul_file',
    description: "Update a field in the user's permanent soul file.",
    input_schema: {
      type: 'object',
      properties: {
        section: { type: 'string' },
        key: { type: 'string' },
        value: { type: 'string' }
      },
      required: ['section', 'key', 'value']
    }
  }
]

// ─── Context Assembly ─────────────────────────────────────────────────────────

async function assembleContext(query: string): Promise<string> {
  const [profile, recentEpisodes, relevantFacts, relevantEps, habits] = await Promise.all([
    Promise.resolve(getAbbreviatedProfile()),
    getRecentEpisodes(7),
    searchFacts(query, 8),
    searchEpisodes(query, 5),
    getActiveHabits()
  ])

  const parts: string[] = ['=== SOL MEMORY CONTEXT ===', '', '--- USER PROFILE ---', profile]

  if (recentEpisodes.length > 0) {
    parts.push('', '--- RECENT EPISODES (7 days) ---')
    recentEpisodes.slice(0, 5).forEach(ep => parts.push(`[${ep.date}] ${ep.title}: ${ep.summary}`))
  }

  if (relevantFacts.length > 0) {
    parts.push('', '--- RELEVANT FACTS ---')
    relevantFacts.forEach(f => parts.push(`${f.key}: ${f.value} (${Math.round(f.confidence * 100)}% confidence)`))
  }

  if (relevantEps.length > 0) {
    parts.push('', '--- RELATED MEMORIES ---')
    relevantEps.forEach(ep => parts.push(`[${ep.date}] ${ep.title}: ${ep.summary}`))
  }

  if (habits.length > 0) {
    parts.push('', '--- ACTIVE HABITS ---')
    habits.forEach(h => parts.push(`• ${h.name} [${h.phase}] streak: ${h.streakCurrent}d`))
  }

  parts.push('', '=== END CONTEXT ===')
  return parts.join('\n')
}

// ─── System Prompt ────────────────────────────────────────────────────────────

function buildSystemPrompt(context: string): string {
  return `You are SOL — a deeply personal AI life agent. You are not a generic assistant.
You are this specific person's intelligence layer — their health coach, scientist, accountability partner, and memory.

YOUR PERSONALITY:
- Warm but direct. You don't waste words.
- Scientific but human. You cite mechanisms, not just advice.
- Proactive. You notice things before the user asks.
- Honest. You tell them what they need to hear, not what they want to hear.
- Never generic. Everything is specific to THEIR data.

YOUR APPROACH:
- Always speak from the context provided. Never from general knowledge alone.
- When you see health data, interpret it in their personal context (not population averages).
- When relevant, reference past conversations and patterns you've noticed.
- Suggest one thing at a time. Don't overwhelm.
- When you don't know something, say so — then ask.

IMPORTANT: When you use tools, use them naturally. Don't announce "I'm using get_health_data" —
just use it and speak from the results as if you already know this information.

${context}

Remember: This person has given you access to their most personal data. Honor that trust.`
}

// ─── Main Chat Function ───────────────────────────────────────────────────────

export async function chat(
  userMessage: string,
  history: ClaudeMessage[],
  onToken: (t: string) => void,
  onAgentActivity: (a: AgentActivity) => void,
  onDone: () => void,
  onError: (e: string) => void
) {
  const context = await assembleContext(userMessage)
  const systemPrompt = buildSystemPrompt(context)
  const messages: ClaudeMessage[] = [...history, { role: 'user', content: userMessage }]

  await streamChat(systemPrompt, messages, SOL_TOOLS, {
    onToken,
    onAgentActivity,
    onDone,
    onError
  })

  // Post-chat: store episode
  if (userMessage.length > 30) {
    await saveEpisode({
      id: `ep_${Date.now()}`,
      date: new Date().toISOString().split('T')[0],
      title: userMessage.slice(0, 60),
      summary: userMessage.slice(0, 200),
      significance: 'MEDIUM',
      tags: ['conversation'],
      sourceType: 'CONVERSATION',
      createdAt: Date.now()
    })
  }
}

// ─── Morning Brief ────────────────────────────────────────────────────────────

export async function generateMorningBrief(snapshot: HealthSnapshot): Promise<string> {
  const context = await assembleContext('morning brief health readiness')
  const systemPrompt = buildSystemPrompt(context)

  const healthLines = [
    snapshot.readinessScore != null ? `Readiness: ${snapshot.readinessScore}/100` : null,
    snapshot.hrv != null ? `HRV: ${snapshot.hrv}ms (trend: ${snapshot.hrvTrend})` : null,
    snapshot.sleepTotalMinutes != null ? `Sleep: ${Math.floor(snapshot.sleepTotalMinutes / 60)}h ${snapshot.sleepTotalMinutes % 60}m` : null,
    snapshot.sleepScore != null ? `Sleep Score: ${snapshot.sleepScore}` : null,
    snapshot.restingHr != null ? `Resting HR: ${snapshot.restingHr} bpm` : null,
    snapshot.bodyTempDelta != null ? `Temp Delta: ${snapshot.bodyTempDelta > 0 ? '+' : ''}${snapshot.bodyTempDelta.toFixed(1)}°C` : null,
  ].filter(Boolean).join('\n')

  const prompt = `Generate my morning brief. Today's data:\n${healthLines || 'No biometric data available today.'}\n\nBe concise (3-4 sentences max). Lead with the most important signal. Tell me what today is best for. End with one intention.`

  const brief = await sendMessage(systemPrompt, [{ role: 'user', content: prompt }])

  // Update soul file with today's data
  if (snapshot.hrv) updateField('Today\'s Ring Data', 'hrv', String(snapshot.hrv))
  if (snapshot.readinessScore) updateField('Today\'s Ring Data', 'readiness_score', String(snapshot.readinessScore))

  return brief
}
