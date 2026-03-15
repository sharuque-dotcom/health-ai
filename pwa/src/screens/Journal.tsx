import { useEffect, useState } from 'react'
import { motion } from 'framer-motion'
import { ArrowLeft, Save, Loader } from 'lucide-react'
import { useSolStore } from '../store/solStore'
import { saveJournalEntry, getTodayJournalEntry, getJournalEntries } from '../memory/db'
import { saveEpisode } from '../memory/db'
import { sendMessage } from '../api/claudeClient'
import { getAbbreviatedProfile } from '../memory/soulFile'
import { computeThemeMode, themes } from '../theme/solTheme'
import type { JournalEntry } from '../types'

interface Props { onNavigate: (screen: string) => void }

export function Journal({ onNavigate }: Props) {
  const { healthSnapshot, serverConnected } = useSolStore()
  const t = themes[computeThemeMode(healthSnapshot)]

  const [entry, setEntry] = useState('')
  const [mood, setMood] = useState(3)
  const [energy, setEnergy] = useState(3)
  const [focus, setFocus] = useState(3)
  const [saving, setSaving] = useState(false)
  const [saved, setSaved] = useState(false)
  const [solAnalysis, setSolAnalysis] = useState<string | null>(null)
  const [pastEntries, setPastEntries] = useState<JournalEntry[]>([])
  const [view, setView] = useState<'write' | 'history'>('write')

  const today = new Date().toISOString().split('T')[0]

  // SOL's context-aware journal prompt
  const prompt = healthSnapshot?.readinessScore != null
    ? healthSnapshot.readinessScore >= 75
      ? `Your readiness was ${healthSnapshot.readinessScore} today — how did you use that energy?`
      : healthSnapshot.readinessScore < 50
      ? `Today was a recovery day (readiness ${healthSnapshot.readinessScore}). How did you honor that?`
      : `How did today go? What stood out?`
    : `How did today go? What's worth remembering?`

  useEffect(() => {
    loadExisting()
    getJournalEntries(30).then(setPastEntries)
  }, [])

  async function loadExisting() {
    const existing = await getTodayJournalEntry()
    if (existing) {
      setEntry(existing.content)
      if (existing.mood) setMood(existing.mood)
      if (existing.energy) setEnergy(existing.energy)
      if (existing.focus) setFocus(existing.focus)
      if (existing.solAnalysis) setSolAnalysis(existing.solAnalysis)
    }
  }

  async function handleSave() {
    if (!entry.trim()) return
    setSaving(true)

    let analysis: string | undefined

    // Ask SOL to analyze the entry
    if (serverConnected) {
      try {
        const profile = getAbbreviatedProfile()
        const healthContext = healthSnapshot
          ? `Today's readiness: ${healthSnapshot.readinessScore ?? 'unknown'}, HRV: ${healthSnapshot.hrv ?? 'unknown'}ms`
          : ''
        analysis = await sendMessage(
          `You are SOL analyzing a journal entry. User profile:\n${profile}\n${healthContext}`,
          [{
            role: 'user',
            content: `Analyze this journal entry in 2-3 sentences. Note mood, energy, themes, and any health correlations. Be concise and personal.\n\nJournal: ${entry}`
          }]
        )
        setSolAnalysis(analysis)
      } catch { /* analysis optional */ }
    }

    const journalEntry: JournalEntry = {
      id: `journal_${today}`,
      date: today,
      content: entry,
      mood, energy, focus,
      tags: extractTags(entry),
      solAnalysis: analysis,
      createdAt: Date.now()
    }

    await saveJournalEntry(journalEntry)

    // Create memory episode for significant entries
    if (entry.length > 100) {
      await saveEpisode({
        id: `ep_journal_${today}`,
        date: today,
        title: `Journal: ${entry.slice(0, 50)}...`,
        summary: analysis || entry.slice(0, 200),
        significance: 'MEDIUM',
        tags: ['journal', ...extractTags(entry)],
        sourceType: 'JOURNAL',
        createdAt: Date.now()
      })
    }

    setSaving(false)
    setSaved(true)
    setTimeout(() => setSaved(false), 2000)

    // Refresh history
    getJournalEntries(30).then(setPastEntries)
  }

  return (
    <div style={{ background: t.bg, minHeight: '100dvh', color: t.text, fontFamily: 'system-ui, sans-serif' }}>
      {/* Header */}
      <div style={{
        display: 'flex', alignItems: 'center', justifyContent: 'space-between',
        padding: '16px 20px', paddingTop: 'calc(16px + env(safe-area-inset-top))',
        borderBottom: `1px solid ${t.border}`
      }}>
        <button onClick={() => onNavigate('dashboard')} style={{ background: 'none', border: 'none', color: t.textMuted, cursor: 'pointer', padding: 4 }}>
          <ArrowLeft size={20} />
        </button>
        <div style={{ display: 'flex', gap: 16 }}>
          {['write', 'history'].map(v => (
            <button key={v} onClick={() => setView(v as any)} style={{
              background: 'none', border: 'none', color: view === v ? t.primary : t.textMuted,
              cursor: 'pointer', fontSize: 14, fontWeight: view === v ? 600 : 400,
              borderBottom: view === v ? `2px solid ${t.primary}` : 'none', paddingBottom: 2
            }}>
              {v === 'write' ? 'Today' : 'History'}
            </button>
          ))}
        </div>
        <div style={{ width: 28 }} />
      </div>

      {view === 'write' ? (
        <div style={{ padding: '20px', maxWidth: 480, margin: '0 auto', paddingBottom: 40 }}>
          {/* Date */}
          <p style={{ color: t.textMuted, fontSize: 12, fontWeight: 600, letterSpacing: 1, textTransform: 'uppercase', margin: '0 0 16px' }}>
            {new Date().toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric' })}
          </p>

          {/* SOL's prompt */}
          <div style={{
            background: t.insightBg, border: `1px solid ${t.primary}33`,
            borderRadius: 12, padding: '12px 16px', marginBottom: 16
          }}>
            <p style={{ margin: 0, fontSize: 14, color: t.textMuted, fontStyle: 'italic' }}>"{prompt}"</p>
          </div>

          {/* Text area */}
          <textarea
            value={entry}
            onChange={e => setEntry(e.target.value)}
            placeholder="Write anything..."
            style={{
              width: '100%', background: t.surface, border: `1px solid ${t.border}`,
              borderRadius: 12, padding: 16, color: t.text, fontSize: 15,
              lineHeight: 1.7, resize: 'none', outline: 'none', fontFamily: 'inherit',
              minHeight: 160, boxSizing: 'border-box'
            }}
          />

          {/* Quick metrics */}
          <div style={{
            background: t.surface, border: `1px solid ${t.border}`,
            borderRadius: 12, padding: 16, marginTop: 12
          }}>
            <p style={{ margin: '0 0 12px', fontSize: 12, color: t.textMuted, fontWeight: 600, letterSpacing: 1, textTransform: 'uppercase' }}>Quick Capture</p>
            {[
              { label: 'Energy', value: energy, set: setEnergy },
              { label: 'Focus', value: focus, set: setFocus },
              { label: 'Mood', value: mood, set: setMood },
            ].map(({ label, value, set }) => (
              <div key={label} style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 10 }}>
                <span style={{ fontSize: 13, color: t.textMuted }}>{label}</span>
                <div style={{ display: 'flex', gap: 6 }}>
                  {[1, 2, 3, 4, 5].map(n => (
                    <button key={n} onClick={() => set(n)} style={{
                      width: 24, height: 24, borderRadius: '50%', border: 'none', cursor: 'pointer',
                      background: n <= value ? t.primary : t.border
                    }} />
                  ))}
                </div>
              </div>
            ))}
          </div>

          {/* Save button */}
          <button
            onClick={handleSave}
            disabled={!entry.trim() || saving}
            style={{
              width: '100%', marginTop: 16, padding: '14px 0',
              background: saved ? '#22C55E' : t.primary,
              border: 'none', borderRadius: 12,
              color: '#000', fontWeight: 600, fontSize: 14, cursor: 'pointer',
              transition: 'background 0.3s', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 8
            }}
          >
            {saving ? <><Loader size={16} style={{ animation: 'spin 1s linear infinite' }} /> Saving...</>
              : saved ? 'Saved ✓'
              : <><Save size={16} /> Save & Let SOL Analyze</>}
          </button>

          {/* SOL's analysis */}
          {solAnalysis && (
            <motion.div initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }}
              style={{ marginTop: 16, background: t.insightBg, border: `1px solid ${t.primary}33`, borderRadius: 12, padding: 16 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 8 }}>
                <div style={{ width: 5, height: 5, borderRadius: '50%', background: t.primary }} />
                <span style={{ fontSize: 11, fontWeight: 600, letterSpacing: 1, color: t.primary, textTransform: 'uppercase' }}>SOL's Analysis</span>
              </div>
              <p style={{ margin: 0, fontSize: 13, lineHeight: 1.6, color: t.text }}>{solAnalysis}</p>
            </motion.div>
          )}
        </div>
      ) : (
        /* History view */
        <div style={{ padding: '20px', maxWidth: 480, margin: '0 auto', paddingBottom: 40 }}>
          {pastEntries.length === 0
            ? <p style={{ color: t.textMuted, textAlign: 'center', marginTop: 60 }}>No journal entries yet.</p>
            : pastEntries.map(e => (
              <div key={e.id} style={{
                background: t.surface, border: `1px solid ${t.border}`,
                borderRadius: 12, padding: 16, marginBottom: 12
              }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 8 }}>
                  <span style={{ fontSize: 12, fontWeight: 600, color: t.primary }}>{e.date}</span>
                  {e.mood && <span style={{ fontSize: 12, color: t.textMuted }}>mood: {e.mood}/5</span>}
                </div>
                <p style={{ margin: 0, fontSize: 13, lineHeight: 1.6, color: t.textMuted }}>
                  {e.content.slice(0, 120)}{e.content.length > 120 ? '...' : ''}
                </p>
              </div>
            ))
          }
        </div>
      )}
    </div>
  )
}

function extractTags(text: string): string[] {
  const keywords = ['sleep', 'workout', 'stress', 'energy', 'focus', 'recovery', 'meditation', 'training', 'tired', 'sharp', 'foggy']
  return keywords.filter(k => text.toLowerCase().includes(k))
}
