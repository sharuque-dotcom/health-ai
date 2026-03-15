import type { ClaudeMessage, ClaudeTool, AgentActivity } from '../types'

export interface StreamCallbacks {
  onToken: (text: string) => void
  onAgentActivity: (activity: AgentActivity) => void
  onDone: () => void
  onError: (err: string) => void
}

const TOOL_TO_AGENT: Record<string, string> = {
  get_health_data: 'HealthAgent',
  query_memory: 'MemoryAgent',
  store_fact: 'MemoryAgent',
  update_soul_file: 'MemoryAgent',
  create_habit: 'HabitAgent',
  log_journal: 'JournalAgent',
  generate_insight: 'InsightAgent',
}

export async function streamChat(
  systemPrompt: string,
  messages: ClaudeMessage[],
  tools: ClaudeTool[],
  callbacks: StreamCallbacks
) {
  let response: Response
  try {
    response = await fetch('/api/claude/stream', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ system: systemPrompt, messages, tools: tools.length > 0 ? tools : undefined })
    })
  } catch (e) {
    callbacks.onError('Cannot connect to SOL server. Is it running?')
    return
  }

  if (!response.ok || !response.body) {
    callbacks.onError(`Server error: ${response.status}`)
    return
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''

  while (true) {
    const { value, done } = await reader.read()
    if (done) break

    buffer += decoder.decode(value, { stream: true })
    const lines = buffer.split('\n')
    buffer = lines.pop() ?? ''

    for (const line of lines) {
      if (!line.startsWith('data: ')) continue
      const data = line.slice(6).trim()
      if (data === '[DONE]') { callbacks.onDone(); return }

      try {
        const chunk = JSON.parse(data)
        if (chunk.error) { callbacks.onError(chunk.error); return }

        if (chunk.type === 'content_block_delta' && chunk.delta?.text) {
          callbacks.onToken(chunk.delta.text)
        }
        if (chunk.type === 'content_block_start' && chunk.content_block?.type === 'tool_use') {
          const toolName = chunk.content_block.name as string
          callbacks.onAgentActivity({
            agentName: TOOL_TO_AGENT[toolName] ?? 'Agent',
            action: `calling ${toolName}`,
            state: 'WORKING'
          })
        }
      } catch { /* skip malformed */ }
    }
  }
  callbacks.onDone()
}

export async function sendMessage(
  systemPrompt: string,
  messages: ClaudeMessage[],
  tools: ClaudeTool[] = []
): Promise<string> {
  const res = await fetch('/api/claude/message', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ system: systemPrompt, messages, tools: tools.length > 0 ? tools : undefined })
  })
  if (!res.ok) throw new Error(`Claude error: ${res.status}`)
  const data = await res.json()
  return data.content?.[0]?.text ?? ''
}
