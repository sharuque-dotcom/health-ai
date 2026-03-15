import { useState } from 'react'
import { ArrowLeft, Save } from 'lucide-react'
import { useSolStore } from '../store/solStore'
import { getSoulFile, saveSoulFile } from '../memory/soulFile'
import { computeThemeMode, themes } from '../theme/solTheme'

interface Props { onNavigate: (screen: string) => void }

export function SolFileScreen({ onNavigate }: Props) {
  const { healthSnapshot } = useSolStore()
  const t = themes[computeThemeMode(healthSnapshot)]
  const [content, setContent] = useState(getSoulFile)
  const [saved, setSaved] = useState(false)

  function handleSave() {
    saveSoulFile(content)
    setSaved(true)
    setTimeout(() => setSaved(false), 2000)
  }

  return (
    <div style={{ background: t.bg, minHeight: '100dvh', color: t.text, fontFamily: 'monospace, system-ui' }}>
      <div style={{
        display: 'flex', alignItems: 'center', justifyContent: 'space-between',
        padding: '16px 20px', paddingTop: 'calc(16px + env(safe-area-inset-top))',
        borderBottom: `1px solid ${t.border}`
      }}>
        <button onClick={() => onNavigate('dashboard')} style={{ background: 'none', border: 'none', color: t.textMuted, cursor: 'pointer', padding: 4 }}>
          <ArrowLeft size={20} />
        </button>
        <span style={{ fontWeight: 500, fontFamily: 'system-ui' }}>sol.md</span>
        <button onClick={handleSave} style={{
          background: saved ? '#22C55E' : t.primary, border: 'none', borderRadius: 8,
          padding: '6px 12px', color: '#000', cursor: 'pointer', fontSize: 13,
          display: 'flex', alignItems: 'center', gap: 6, fontWeight: 600
        }}>
          <Save size={14} /> {saved ? 'Saved!' : 'Save'}
        </button>
      </div>

      <div style={{ padding: '16px' }}>
        <p style={{ fontSize: 11, color: t.textMuted, fontFamily: 'system-ui', marginBottom: 12 }}>
          This is your soul file — the living knowledge base SOL reads before every conversation.
          Edit it directly to update your profile, supplements, goals, and more.
        </p>
        <textarea
          value={content}
          onChange={e => setContent(e.target.value)}
          style={{
            width: '100%', background: t.surface, border: `1px solid ${t.border}`,
            borderRadius: 10, padding: 16, color: t.text, fontSize: 12,
            lineHeight: 1.7, resize: 'none', outline: 'none', fontFamily: 'monospace',
            minHeight: 'calc(100dvh - 160px)', boxSizing: 'border-box'
          }}
        />
      </div>
    </div>
  )
}
