import { useEffect, useState } from 'react'
import { motion } from 'framer-motion'
import { ArrowLeft, TrendingUp, TrendingDown, Minus } from 'lucide-react'
import { useSolStore } from '../store/solStore'
import { getDailyReadiness, getDailySleep } from '../api/ouraClient'
import { computeThemeMode, themes } from '../theme/solTheme'

interface Props { onNavigate: (screen: string) => void }

interface DayData { date: string; hrv?: number; sleep?: number; readiness?: number }

export function Health({ onNavigate }: Props) {
  const { healthSnapshot } = useSolStore()
  const t = themes[computeThemeMode(healthSnapshot)]
  const [weekData, setWeekData] = useState<DayData[]>([])
  const [loading, setLoading] = useState(true)
  const [activeMetric, setActiveMetric] = useState<'hrv' | 'sleep' | 'readiness'>('hrv')

  useEffect(() => { loadWeekData() }, [])

  async function loadWeekData() {
    setLoading(true)
    const days: DayData[] = []
    for (let i = 6; i >= 0; i--) {
      const d = new Date()
      d.setDate(d.getDate() - i)
      const date = d.toISOString().split('T')[0]
      try {
        const [r, s] = await Promise.all([getDailyReadiness(date), getDailySleep(date)])
        days.push({ date, hrv: r?.contributors?.hrv_balance, sleep: s?.total_sleep_duration ? Math.round(s.total_sleep_duration / 3600 * 10) / 10 : undefined, readiness: r?.score })
      } catch { days.push({ date }) }
    }
    setWeekData(days)
    setLoading(false)
  }

  const snapshot = healthSnapshot
  const metric = activeMetric
  const values = weekData.map(d => d[metric] ?? null).filter(v => v !== null) as number[]
  const maxVal = values.length ? Math.max(...values) : 100
  const minVal = values.length ? Math.min(...values) : 0

  return (
    <div style={{ background: t.bg, minHeight: '100dvh', color: t.text, fontFamily: 'system-ui, sans-serif' }}>
      <div style={{
        display: 'flex', alignItems: 'center', justifyContent: 'space-between',
        padding: '16px 20px', paddingTop: 'calc(16px + env(safe-area-inset-top))',
        borderBottom: `1px solid ${t.border}`
      }}>
        <button onClick={() => onNavigate('dashboard')} style={{ background: 'none', border: 'none', color: t.textMuted, cursor: 'pointer', padding: 4 }}>
          <ArrowLeft size={20} />
        </button>
        <span style={{ fontWeight: 500 }}>Health Trends</span>
        <div style={{ width: 28 }} />
      </div>

      <div style={{ padding: '20px', maxWidth: 480, margin: '0 auto', paddingBottom: 40 }}>
        {/* Metric selector */}
        <div style={{ display: 'flex', gap: 8, marginBottom: 20 }}>
          {(['hrv', 'sleep', 'readiness'] as const).map(m => (
            <button key={m} onClick={() => setActiveMetric(m)} style={{
              padding: '6px 16px', borderRadius: 20, border: 'none', cursor: 'pointer', fontSize: 13, fontWeight: 500,
              background: activeMetric === m ? t.primary : t.surface,
              color: activeMetric === m ? '#000' : t.textMuted,
              transition: 'all 0.2s'
            }}>
              {m === 'hrv' ? 'HRV' : m === 'sleep' ? 'Sleep' : 'Readiness'}
            </button>
          ))}
        </div>

        {/* Chart */}
        <div style={{ background: t.surface, border: `1px solid ${t.border}`, borderRadius: 16, padding: 20, marginBottom: 20 }}>
          <p style={{ margin: '0 0 16px', fontSize: 11, fontWeight: 600, letterSpacing: 1, color: t.textMuted, textTransform: 'uppercase' }}>
            7-Day {activeMetric.toUpperCase()}
          </p>

          {loading ? (
            <div style={{ height: 120, display: 'flex', alignItems: 'center', justifyContent: 'center', color: t.textMuted, fontSize: 13 }}>
              Loading...
            </div>
          ) : (
            <div style={{ height: 120, display: 'flex', alignItems: 'flex-end', gap: 6, justifyContent: 'space-between' }}>
              {weekData.map((day, i) => {
                const val = day[metric]
                const height = val != null && maxVal !== minVal
                  ? ((val - minVal) / (maxVal - minVal)) * 90 + 10
                  : 10
                const isToday = i === weekData.length - 1
                const dayLabel = new Date(day.date).toLocaleDateString('en-US', { weekday: 'short' }).slice(0, 1)

                return (
                  <div key={day.date} style={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 6 }}>
                    <motion.div
                      initial={{ height: 0 }} animate={{ height: `${height}%` }}
                      transition={{ delay: i * 0.05 }}
                      style={{
                        width: '100%', borderRadius: 4, alignSelf: 'flex-end',
                        background: isToday ? t.primary : val != null ? `${t.primary}55` : t.border
                      }}
                    />
                    {val != null && (
                      <span style={{ fontSize: 10, color: isToday ? t.primary : t.textMuted, fontWeight: isToday ? 600 : 400 }}>
                        {metric === 'sleep' ? val?.toFixed(1) : Math.round(val ?? 0)}
                      </span>
                    )}
                    <span style={{ fontSize: 10, color: t.textMuted }}>{dayLabel}</span>
                  </div>
                )
              })}
            </div>
          )}
        </div>

        {/* Today's full stats */}
        {snapshot && (
          <div style={{ background: t.surface, border: `1px solid ${t.border}`, borderRadius: 16, padding: 20 }}>
            <p style={{ margin: '0 0 16px', fontSize: 11, fontWeight: 600, letterSpacing: 1, color: t.textMuted, textTransform: 'uppercase' }}>Today</p>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 16 }}>
              {[
                { label: 'Readiness', value: snapshot.readinessScore, unit: '/100' },
                { label: 'Sleep Score', value: snapshot.sleepScore, unit: '/100' },
                { label: 'HRV', value: snapshot.hrv, unit: 'ms' },
                { label: 'Resting HR', value: snapshot.restingHr, unit: 'bpm' },
                { label: 'Deep Sleep', value: snapshot.sleepDeepMinutes, unit: 'min' },
                { label: 'REM Sleep', value: snapshot.sleepRemMinutes, unit: 'min' },
                { label: 'Steps', value: snapshot.steps, unit: '' },
                { label: 'Temp Δ', value: snapshot.bodyTempDelta?.toFixed(1), unit: '°C' },
              ].map(({ label, value, unit }) => (
                <div key={label}>
                  <div style={{ fontSize: 13, color: t.textMuted }}>{label}</div>
                  <div style={{ fontSize: 20, fontWeight: 600, color: value != null ? t.text : t.border }}>
                    {value != null ? `${value}${unit}` : '—'}
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
