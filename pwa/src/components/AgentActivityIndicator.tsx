import { motion, AnimatePresence } from 'framer-motion'
import type { AgentActivity } from '../types'

interface Props {
  activities: AgentActivity[]
  theme: { primary: string; surface: string; textMuted: string; border: string }
}

export function AgentActivityIndicator({ activities, theme }: Props) {
  return (
    <AnimatePresence>
      {activities.length > 0 && (
        <motion.div
          initial={{ opacity: 0, height: 0 }}
          animate={{ opacity: 1, height: 'auto' }}
          exit={{ opacity: 0, height: 0 }}
          transition={{ duration: 0.2 }}
          style={{
            background: theme.surface,
            border: `1px solid ${theme.border}`,
            borderRadius: 12,
            padding: '10px 14px',
            marginBottom: 8,
            overflow: 'hidden'
          }}
        >
          <div style={{ color: theme.textMuted, fontSize: 11, marginBottom: 6, fontFamily: 'monospace' }}>
            SOL is thinking...
          </div>
          {activities.map(activity => (
            <AgentRow key={activity.agentName} activity={activity} theme={theme} />
          ))}
        </motion.div>
      )}
    </AnimatePresence>
  )
}

function AgentRow({ activity, theme }: { activity: AgentActivity; theme: { primary: string; textMuted: string } }) {
  return (
    <motion.div
      initial={{ opacity: 0, x: -8 }}
      animate={{ opacity: 1, x: 0 }}
      style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 4 }}
    >
      <PulsingDot color={theme.primary} active={activity.state === 'WORKING'} />
      <span style={{
        fontFamily: 'monospace',
        fontSize: 11,
        color: theme.primary,
        width: 100,
        flexShrink: 0
      }}>
        {activity.agentName}
      </span>
      <span style={{ fontFamily: 'monospace', fontSize: 11, color: theme.textMuted }}>
        → {activity.action}
      </span>
    </motion.div>
  )
}

function PulsingDot({ color, active }: { color: string; active: boolean }) {
  return (
    <motion.div
      animate={active ? { opacity: [0.3, 1, 0.3] } : { opacity: 1 }}
      transition={active ? { duration: 1, repeat: Infinity } : {}}
      style={{
        width: 6,
        height: 6,
        borderRadius: '50%',
        backgroundColor: active ? color : '#22C55E',
        flexShrink: 0
      }}
    />
  )
}

export function ThinkingDots({ color }: { color: string }) {
  return (
    <div style={{ display: 'flex', gap: 4, alignItems: 'center', padding: '8px 0' }}>
      {[0, 1, 2].map(i => (
        <motion.div
          key={i}
          animate={{ scale: [0.5, 1, 0.5] }}
          transition={{ duration: 0.8, repeat: Infinity, delay: i * 0.2 }}
          style={{ width: 6, height: 6, borderRadius: '50%', backgroundColor: color }}
        />
      ))}
    </div>
  )
}
