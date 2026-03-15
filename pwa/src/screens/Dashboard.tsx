import { useEffect, useState } from 'react'
import { motion } from 'framer-motion'
import { Activity, Zap, Moon, Thermometer, TrendingUp, TrendingDown, Minus } from 'lucide-react'
import { useSolStore } from '../store/solStore'
import { getTodaySnapshot } from '../api/ouraClient'
import { generateMorningBrief } from '../agents/orchestrator'
import { getActiveHabits } from '../memory/db'
import { computeThemeMode, themes } from '../theme/solTheme'
import type { ThemeMode } from '../theme/solTheme'

interface Props {
  onNavigate: (screen: string) => void
}

export function Dashboard({ onNavigate }: Props) {
  const { healthSnapshot, setHealthSnapshot, morningBrief, setMorningBrief,
    activeHabits, setActiveHabits, serverConnected } = useSolStore()
  const [loading, setLoading] = useState(false)
  const [briefLoading, setBriefLoading] = useState(false)

  const themeMode = computeThemeMode(healthSnapshot)
  const t = themes[themeMode]

  const hour = new Date().getHours()
  const greeting = hour < 5 ? 'Still up?' : hour < 12 ? 'Good morning.' : hour < 17 ? 'Good afternoon.' : hour < 21 ? 'Good evening.' : 'Winding down.'

  useEffect(() => {
    loadData()
  }, [])

  async function loadData() {
    setLoading(true)
    try {
      const [snapshot, habits] = await Promise.all([
        getTodaySnapshot(),
        getActiveHabits()
      ])
      setHealthSnapshot(snapshot)
      setActiveHabits(habits)
    } catch { /* silent fail */ } finally {
      setLoading(false)
    }
  }

  async function handleGetBrief() {
    if (!healthSnapshot) return
    setBriefLoading(true)
    try {
      const brief = await generateMorningBrief(healthSnapshot)
      setMorningBrief(brief)
    } catch (e) {
      setMorningBrief('Could not reach SOL server. Make sure it\'s running.')
    } finally {
      setBriefLoading(false)
    }
  }

  const readiness = healthSnapshot?.readinessScore
  const subtext = readiness == null
    ? (serverConnected ? 'Loading your data...' : 'Start the SOL server to connect.')
    : readiness >= 80 ? `Readiness ${readiness} — best day this week.`
    : readiness >= 60 ? `Readiness ${readiness} — solid baseline today.`
    : `Readiness ${readiness} — take it easy today.`

  return (
    <div style={{ background: t.bg, minHeight: '100vh', color: t.text, fontFamily: 'system-ui, sans-serif' }}>
      {/* Background gradient */}
      <div style={{
        position: 'fixed', inset: 0, zIndex: 0,
        background: `radial-gradient(ellipse at 20% 20%, ${t.gradientFrom} 0%, transparent 60%),
                     radial-gradient(ellipse at 80% 80%, ${t.gradientTo} 0%, transparent 60%)`
      }} />

      <div style={{ position: 'relative', zIndex: 1, padding: '56px 20px 100px', maxWidth: 480, margin: '0 auto' }}>

        {/* Greeting */}
        <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.1 }}>
          <h1 style={{ fontSize: 32, fontWeight: 300, margin: '0 0 4px', letterSpacing: -0.5 }}>{greeting}</h1>
          <p style={{ color: t.textMuted, margin: 0, fontSize: 15 }}>{subtext}</p>
        </motion.div>

        {/* Vitals Card */}
        {healthSnapshot && (
          <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.2 }}
            style={{ background: t.surface, border: `1px solid ${t.border}`, borderRadius: 16, padding: 20, marginTop: 24 }}>
            <p style={{ fontSize: 11, fontWeight: 600, letterSpacing: 1, color: t.textMuted, margin: '0 0 16px', textTransform: 'uppercase' }}>
              Today's Vitals
            </p>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 12 }}>
              <VitalMetric
                label="HRV" icon={<Activity size={14} />}
                value={healthSnapshot.hrv ? `${healthSnapshot.hrv}ms` : '—'}
                trend={healthSnapshot.hrvTrend} primary={t.primary}
              />
              <VitalMetric
                label="Sleep" icon={<Moon size={14} />}
                value={healthSnapshot.sleepTotalMinutes
                  ? `${Math.floor(healthSnapshot.sleepTotalMinutes / 60)}h${healthSnapshot.sleepTotalMinutes % 60}m`
                  : '—'}
                primary={t.primary}
              />
              <VitalMetric
                label="Steps" icon={<Zap size={14} />}
                value={healthSnapshot.steps
                  ? `${(healthSnapshot.steps / 1000).toFixed(1)}k`
                  : '—'}
                primary={t.primary}
              />
              <VitalMetric
                label="Temp" icon={<Thermometer size={14} />}
                value={healthSnapshot.bodyTempDelta != null
                  ? `${healthSnapshot.bodyTempDelta >= 0 ? '+' : ''}${healthSnapshot.bodyTempDelta.toFixed(1)}°`
                  : '—'}
                primary={t.primary}
              />
            </div>

            {/* Readiness bar */}
            {readiness != null && (
              <div style={{ marginTop: 16 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 6 }}>
                  <span style={{ fontSize: 12, color: t.textMuted }}>Readiness</span>
                  <span style={{ fontSize: 12, color: t.primary, fontWeight: 600 }}>{readiness}</span>
                </div>
                <div style={{ height: 4, background: t.border, borderRadius: 2 }}>
                  <motion.div
                    initial={{ width: 0 }} animate={{ width: `${readiness}%` }} transition={{ delay: 0.5, duration: 1 }}
                    style={{ height: '100%', background: t.primary, borderRadius: 2 }}
                  />
                </div>
              </div>
            )}
          </motion.div>
        )}

        {/* SOL Insight / Morning Brief */}
        <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.3 }}
          style={{ marginTop: 16 }}>
          {morningBrief ? (
            <div style={{
              background: t.insightBg, border: `1px solid ${t.primary}44`,
              borderRadius: 16, padding: 20
            }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 10 }}>
                <div style={{ width: 6, height: 6, borderRadius: '50%', background: t.primary }} />
                <span style={{ fontSize: 11, fontWeight: 600, letterSpacing: 1, color: t.primary, textTransform: 'uppercase' }}>SOL</span>
              </div>
              <p style={{ margin: 0, fontSize: 14, lineHeight: 1.6, color: t.text }}>{morningBrief}</p>
            </div>
          ) : (
            <button
              onClick={handleGetBrief}
              disabled={briefLoading || !serverConnected}
              style={{
                width: '100%', background: 'transparent',
                border: `1px solid ${t.border}`, borderRadius: 12,
                padding: '14px 20px', color: briefLoading ? t.textMuted : t.text,
                fontSize: 14, cursor: briefLoading ? 'not-allowed' : 'pointer',
                transition: 'border-color 0.2s'
              }}
            >
              {briefLoading ? 'SOL is thinking...' : 'Get morning brief from SOL →'}
            </button>
          )}
        </motion.div>

        {/* Active Habits */}
        {activeHabits.length > 0 && (
          <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.4 }}>
            <p style={{ fontSize: 11, fontWeight: 600, letterSpacing: 1, color: t.textMuted, margin: '24px 0 10px', textTransform: 'uppercase' }}>Active Habits</p>
            {activeHabits.map(habit => (
              <div key={habit.id} style={{
                background: t.surface, border: `1px solid ${t.border}`,
                borderRadius: 12, padding: '14px 16px', marginBottom: 8,
                display: 'flex', justifyContent: 'space-between', alignItems: 'center'
              }}>
                <div>
                  <div style={{ fontSize: 14, fontWeight: 500 }}>{habit.name}</div>
                  <div style={{ fontSize: 12, color: t.textMuted, marginTop: 2 }}>{habit.cue}</div>
                </div>
                <div style={{ textAlign: 'right' }}>
                  <div style={{ fontSize: 16, fontWeight: 600, color: t.primary }}>{habit.streakCurrent}d</div>
                  <div style={{ fontSize: 11, color: t.textMuted }}>{habit.phase.toLowerCase()}</div>
                </div>
              </div>
            ))}
          </motion.div>
        )}

        {/* Quick Actions */}
        <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.5 }}
          style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12, marginTop: 24 }}>
          <button onClick={() => onNavigate('chat')} style={{
            background: t.primary, border: 'none', borderRadius: 12, padding: '14px 0',
            color: '#000', fontWeight: 600, fontSize: 14, cursor: 'pointer'
          }}>
            Chat with SOL
          </button>
          <button onClick={() => onNavigate('journal')} style={{
            background: 'transparent', border: `1px solid ${t.border}`, borderRadius: 12,
            padding: '14px 0', color: t.text, fontSize: 14, cursor: 'pointer'
          }}>
            Journal
          </button>
        </motion.div>

        {/* Server status */}
        {!serverConnected && (
          <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} transition={{ delay: 0.6 }}
            style={{
              marginTop: 24, padding: '12px 16px',
              background: '#1A0F00', border: '1px solid #F59E0B44',
              borderRadius: 10, fontSize: 12, color: '#F59E0B'
            }}>
            <strong>SOL server not running.</strong>
            <br />Start it with: <code style={{ fontFamily: 'monospace' }}>npm run server</code>
            <br />Then add your API keys to <code style={{ fontFamily: 'monospace' }}>pwa/.env</code>
          </motion.div>
        )}
      </div>
    </div>
  )
}

function VitalMetric({ label, icon, value, trend, primary }: {
  label: string; icon: React.ReactNode; value: string
  trend?: string; primary: string
}) {
  const TrendIcon = trend === 'RISING' ? TrendingUp : trend === 'FALLING' ? TrendingDown : Minus
  const trendColor = trend === 'RISING' ? '#22C55E' : trend === 'FALLING' ? '#EF4444' : '#6B7280'

  return (
    <div style={{ textAlign: 'center' }}>
      <div style={{ color: '#6B7280', marginBottom: 6, display: 'flex', justifyContent: 'center' }}>{icon}</div>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 2 }}>
        <span style={{ fontSize: 14, fontWeight: 600 }}>{value}</span>
        {trend && <TrendIcon size={10} color={trendColor} />}
      </div>
      <div style={{ fontSize: 11, color: '#6B7280', marginTop: 2 }}>{label}</div>
    </div>
  )
}
