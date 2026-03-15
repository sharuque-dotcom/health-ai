import { useRef, useEffect, useState } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import { Send, ArrowLeft, Trash2 } from 'lucide-react'
import { useSolStore } from '../store/solStore'
import { chat } from '../agents/orchestrator'
import { computeThemeMode, themes } from '../theme/solTheme'
import { AgentActivityIndicator, ThinkingDots } from '../components/AgentActivityIndicator'
import type { Message, ClaudeMessage, AgentActivity } from '../types'

interface Props { onNavigate: (screen: string) => void }

export function Chat({ onNavigate }: Props) {
  const {
    messages, addMessage, updateLastMessage, isThinking, setThinking,
    agentActivities, setAgentActivities, addAgentActivity, clearConversation,
    healthSnapshot
  } = useSolStore()

  const [input, setInput] = useState('')
  const bottomRef = useRef<HTMLDivElement>(null)
  const inputRef = useRef<HTMLTextAreaElement>(null)
  const t = themes[computeThemeMode(healthSnapshot)]

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages, isThinking])

  // Build Claude conversation history from messages
  const buildHistory = (): ClaudeMessage[] => {
    return messages
      .filter(m => m.content.trim())
      .map(m => ({ role: m.role, content: m.content }))
  }

  async function handleSend() {
    const text = input.trim()
    if (!text || isThinking) return
    setInput('')

    const userMsg: Message = {
      id: `msg_${Date.now()}`,
      role: 'user',
      content: text,
      timestamp: Date.now()
    }
    addMessage(userMsg)

    const assistantMsg: Message = {
      id: `msg_${Date.now() + 1}`,
      role: 'assistant',
      content: '',
      timestamp: Date.now()
    }
    addMessage(assistantMsg)
    setThinking(true)
    setAgentActivities([
      { agentName: 'MemoryAgent', action: 'loading context', state: 'WORKING' },
      { agentName: 'HealthAgent', action: 'reading biometrics', state: 'WORKING' }
    ])

    const history = buildHistory().slice(0, -1) // exclude the empty assistant msg

    await chat(
      text,
      history,
      (token) => {
        updateLastMessage((messages.find(m => m.id === assistantMsg.id)?.content ?? '') + token)
        useSolStore.getState().updateLastMessage(
          (useSolStore.getState().messages.find(m => m.id === assistantMsg.id)?.content ?? '') + token
        )
      },
      (activity: AgentActivity) => {
        addAgentActivity(activity)
      },
      () => {
        setThinking(false)
        setAgentActivities([])
      },
      (err) => {
        setThinking(false)
        setAgentActivities([])
        useSolStore.getState().updateLastMessage(`Error: ${err}`)
      }
    )
  }

  function handleKeyDown(e: React.KeyboardEvent) {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      handleSend()
    }
  }

  return (
    <div style={{
      background: t.bg, height: '100dvh', display: 'flex', flexDirection: 'column',
      color: t.text, fontFamily: 'system-ui, sans-serif'
    }}>
      {/* Header */}
      <div style={{
        display: 'flex', alignItems: 'center', justifyContent: 'space-between',
        padding: '16px 20px', paddingTop: 'calc(16px + env(safe-area-inset-top))',
        borderBottom: `1px solid ${t.border}`, background: t.bg
      }}>
        <button onClick={() => onNavigate('dashboard')} style={{ background: 'none', border: 'none', color: t.textMuted, cursor: 'pointer', padding: 4 }}>
          <ArrowLeft size={20} />
        </button>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <motion.div
            animate={{ scale: [1, 1.2, 1] }} transition={{ duration: 2, repeat: Infinity }}
            style={{ width: 8, height: 8, borderRadius: '50%', background: t.primary }}
          />
          <span style={{ fontWeight: 500 }}>SOL</span>
        </div>
        <button onClick={clearConversation} style={{ background: 'none', border: 'none', color: t.textMuted, cursor: 'pointer', padding: 4 }}>
          <Trash2 size={16} />
        </button>
      </div>

      {/* Messages */}
      <div style={{ flex: 1, overflowY: 'auto', padding: '16px 16px 8px' }}>
        {messages.length === 0 && (
          <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} transition={{ delay: 0.3 }}
            style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', height: '60%', gap: 12 }}>
            <motion.div
              animate={{ scale: [1, 1.15, 1] }} transition={{ duration: 3, repeat: Infinity }}
              style={{ width: 48, height: 48, borderRadius: '50%', background: `${t.primary}22`, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
              <div style={{ width: 16, height: 16, borderRadius: '50%', background: t.primary }} />
            </motion.div>
            <p style={{ color: t.text, fontSize: 20, fontWeight: 300, margin: 0 }}>What's on your mind?</p>
            <p style={{ color: t.textMuted, fontSize: 14, margin: 0, textAlign: 'center', maxWidth: 260 }}>SOL knows your context. Just start talking.</p>
          </motion.div>
        )}

        <AnimatePresence initial={false}>
          {messages.map((msg) => (
            <MessageBubble key={msg.id} message={msg} t={t} isStreaming={isThinking && msg === messages[messages.length - 1] && msg.role === 'assistant'} />
          ))}
        </AnimatePresence>
        <div ref={bottomRef} />
      </div>

      {/* Agent activity */}
      <div style={{ padding: '0 16px' }}>
        <AgentActivityIndicator activities={agentActivities} theme={{ primary: t.primary, surface: t.surface, textMuted: t.textMuted, border: t.border }} />
      </div>

      {/* Input */}
      <div style={{
        padding: '8px 16px',
        paddingBottom: 'calc(8px + env(safe-area-inset-bottom))',
        borderTop: `1px solid ${t.border}`, background: t.surface
      }}>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
          <textarea
            ref={inputRef}
            value={input}
            onChange={e => setInput(e.target.value)}
            onKeyDown={handleKeyDown}
            placeholder="Tell SOL..."
            disabled={isThinking}
            rows={1}
            style={{
              flex: 1, background: t.bg, border: `1px solid ${t.border}`,
              borderRadius: 20, padding: '10px 16px', color: t.text,
              fontSize: 15, resize: 'none', outline: 'none', fontFamily: 'inherit',
              maxHeight: 120, lineHeight: 1.5
            }}
            onInput={(e) => {
              const el = e.currentTarget
              el.style.height = 'auto'
              el.style.height = `${Math.min(el.scrollHeight, 120)}px`
            }}
          />
          <button
            onClick={handleSend}
            disabled={!input.trim() || isThinking}
            style={{
              width: 44, height: 44, borderRadius: '50%',
              background: input.trim() && !isThinking ? t.primary : t.border,
              border: 'none', cursor: input.trim() && !isThinking ? 'pointer' : 'not-allowed',
              display: 'flex', alignItems: 'center', justifyContent: 'center',
              flexShrink: 0, transition: 'background 0.2s'
            }}
          >
            <Send size={16} color={input.trim() && !isThinking ? '#000' : t.textMuted} />
          </button>
        </div>
      </div>
    </div>
  )
}

function MessageBubble({ message, t, isStreaming }: {
  message: Message
  t: typeof themes[keyof typeof themes]
  isStreaming: boolean
}) {
  const isUser = message.role === 'user'
  return (
    <motion.div
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      style={{ display: 'flex', justifyContent: isUser ? 'flex-end' : 'flex-start', marginBottom: 12 }}
    >
      <div style={{
        maxWidth: '80%',
        background: isUser ? t.primary : t.surface,
        borderRadius: isUser ? '16px 4px 16px 16px' : '4px 16px 16px 16px',
        padding: '10px 14px',
        border: isUser ? 'none' : `1px solid ${t.border}`
      }}>
        {message.content === '' && isStreaming
          ? <ThinkingDots color={t.primary} />
          : <p style={{
              margin: 0, fontSize: 14, lineHeight: 1.6,
              color: isUser ? '#000' : t.text,
              whiteSpace: 'pre-wrap', wordBreak: 'break-word'
            }}>{message.content}</p>
        }
      </div>
    </motion.div>
  )
}
