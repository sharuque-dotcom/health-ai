import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import type { Message, AgentActivity, HealthSnapshot, Insight, Habit } from '../types'

interface SolStore {
  // Conversation
  messages: Message[]
  isThinking: boolean
  agentActivities: AgentActivity[]
  addMessage: (msg: Message) => void
  updateLastMessage: (content: string) => void
  setThinking: (v: boolean) => void
  setAgentActivities: (activities: AgentActivity[]) => void
  addAgentActivity: (activity: AgentActivity) => void
  clearConversation: () => void

  // Health
  healthSnapshot: HealthSnapshot | null
  setHealthSnapshot: (s: HealthSnapshot | null) => void

  // UI State
  proactiveInsight: Insight | null
  setProactiveInsight: (i: Insight | null) => void
  morningBrief: string | null
  setMorningBrief: (b: string | null) => void

  // Habits (for display)
  activeHabits: Habit[]
  setActiveHabits: (h: Habit[]) => void

  // Onboarding
  isOnboarded: boolean
  setOnboarded: (v: boolean) => void

  // Server connectivity
  serverConnected: boolean
  setServerConnected: (v: boolean) => void
}

export const useSolStore = create<SolStore>()(
  persist(
    (set) => ({
      // Conversation
      messages: [],
      isThinking: false,
      agentActivities: [],

      addMessage: (msg) => set(s => ({ messages: [...s.messages, msg] })),

      updateLastMessage: (content) => set(s => {
        const msgs = [...s.messages]
        if (msgs.length > 0) msgs[msgs.length - 1] = { ...msgs[msgs.length - 1], content }
        return { messages: msgs }
      }),

      setThinking: (v) => set({ isThinking: v }),
      setAgentActivities: (activities) => set({ agentActivities: activities }),
      addAgentActivity: (activity) => set(s => ({
        agentActivities: [
          ...s.agentActivities.filter(a => a.agentName !== activity.agentName),
          activity
        ]
      })),
      clearConversation: () => set({ messages: [], agentActivities: [] }),

      // Health
      healthSnapshot: null,
      setHealthSnapshot: (s) => set({ healthSnapshot: s }),

      // UI
      proactiveInsight: null,
      setProactiveInsight: (i) => set({ proactiveInsight: i }),
      morningBrief: null,
      setMorningBrief: (b) => set({ morningBrief: b }),

      activeHabits: [],
      setActiveHabits: (h) => set({ activeHabits: h }),

      // Onboarding
      isOnboarded: false,
      setOnboarded: (v) => set({ isOnboarded: v }),

      // Server
      serverConnected: false,
      setServerConnected: (v) => set({ serverConnected: v })
    }),
    {
      name: 'sol-store',
      partialize: (state) => ({
        isOnboarded: state.isOnboarded,
        morningBrief: state.morningBrief,
        // Don't persist messages — they rebuild from IndexedDB
      })
    }
  )
)
