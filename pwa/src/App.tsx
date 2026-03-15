import { useEffect, useState } from 'react'
import { AnimatePresence, motion } from 'framer-motion'
import { Home, MessageCircle, BookOpen, Heart, FileText } from 'lucide-react'
import { useSolStore } from './store/solStore'
import { computeThemeMode, themes } from './theme/solTheme'
import { Dashboard } from './screens/Dashboard'
import { Chat } from './screens/Chat'
import { Journal } from './screens/Journal'
import { Health } from './screens/Health'
import { SolFileScreen } from './screens/SolFile'

type Screen = 'dashboard' | 'chat' | 'journal' | 'health' | 'solfile'

const NAV_ITEMS: { id: Screen; icon: typeof Home; label: string }[] = [
  { id: 'dashboard', icon: Home, label: 'Home' },
  { id: 'chat', icon: MessageCircle, label: 'SOL' },
  { id: 'journal', icon: BookOpen, label: 'Journal' },
  { id: 'health', icon: Heart, label: 'Health' },
  { id: 'solfile', icon: FileText, label: 'Soul' },
]

export default function App() {
  const [screen, setScreen] = useState<Screen>('dashboard')
  const { healthSnapshot, setServerConnected } = useSolStore()
  const t = themes[computeThemeMode(healthSnapshot)]

  useEffect(() => {
    checkServer()
    const interval = setInterval(checkServer, 30_000)
    return () => clearInterval(interval)
  }, [])

  async function checkServer() {
    try {
      const res = await fetch('/api/health', { signal: AbortSignal.timeout(3000) })
      setServerConnected(res.ok)
    } catch {
      setServerConnected(false)
    }
  }

  const navigate = (s: string) => setScreen(s as Screen)
  const screenProps = { onNavigate: navigate }

  return (
    <div style={{
      background: t.bg, minHeight: '100dvh', maxWidth: 480,
      margin: '0 auto', position: 'relative', overflow: 'hidden'
    }}>
      <AnimatePresence mode="wait">
        <motion.div
          key={screen}
          initial={{ opacity: 0, x: 16 }}
          animate={{ opacity: 1, x: 0 }}
          exit={{ opacity: 0, x: -16 }}
          transition={{ duration: 0.15 }}
          style={{ paddingBottom: screen === 'chat' ? 0 : 72 }}
        >
          {screen === 'dashboard' && <Dashboard {...screenProps} />}
          {screen === 'chat' && <Chat {...screenProps} />}
          {screen === 'journal' && <Journal {...screenProps} />}
          {screen === 'health' && <Health {...screenProps} />}
          {screen === 'solfile' && <SolFileScreen {...screenProps} />}
        </motion.div>
      </AnimatePresence>

      {/* Bottom nav — hidden on full-screen chat */}
      {screen !== 'chat' && (
        <nav style={{
          position: 'fixed', bottom: 0, left: '50%', transform: 'translateX(-50%)',
          width: '100%', maxWidth: 480,
          background: t.surface, borderTop: `1px solid ${t.border}`,
          display: 'flex', paddingBottom: 'env(safe-area-inset-bottom)',
          zIndex: 100
        }}>
          {NAV_ITEMS.map(({ id, icon: Icon, label }) => {
            const active = screen === id
            return (
              <button key={id} onClick={() => setScreen(id)} style={{
                flex: 1, padding: '10px 0 8px', background: 'none', border: 'none',
                cursor: 'pointer', display: 'flex', flexDirection: 'column',
                alignItems: 'center', gap: 3, color: active ? t.primary : t.textMuted,
                transition: 'color 0.2s', position: 'relative'
              }}>
                <Icon size={20} />
                <span style={{ fontSize: 10, fontFamily: 'system-ui', fontWeight: active ? 600 : 400 }}>
                  {label}
                </span>
                {active && (
                  <motion.div layoutId="nav-dot"
                    style={{ width: 3, height: 3, borderRadius: '50%', background: t.primary, position: 'absolute', bottom: 4 }}
                  />
                )}
              </button>
            )
          })}
        </nav>
      )}

      {/* Server status dot — top right */}
      <ServerDot />
    </div>
  )
}

function ServerDot() {
  const { serverConnected } = useSolStore()
  return (
    <div title={serverConnected ? 'SOL server connected' : 'SOL server offline — run: npm run server'}
      style={{
        position: 'fixed', top: 'calc(14px + env(safe-area-inset-top))', right: 16,
        width: 7, height: 7, borderRadius: '50%', zIndex: 200,
        background: serverConnected ? '#22C55E' : '#EF4444'
      }}
    />
  )
}
