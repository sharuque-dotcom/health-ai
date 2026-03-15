/**
 * SoulFile — browser-side sol.md management.
 * Stored in localStorage as structured text, readable/writable by agents.
 */

const SOUL_KEY = 'sol_soul_file'
const today = () => new Date().toISOString().split('T')[0]

const INITIAL_SOUL = `# SOL — Soul of the System
> This file is the living memory of SOL. It grows with every conversation.

## Who I Am (User Profile)

\`\`\`yaml
name: ~
age: ~
timezone: ~
location_city: ~
\`\`\`

## Physical Baseline

\`\`\`yaml
resting_heart_rate_avg: ~
hrv_avg: ~
sleep_avg_hours: ~
\`\`\`

## Supplements Stack

\`\`\`yaml
current_stack: []
\`\`\`

## SOL's Understanding of Me

\`\`\`yaml
persona_summary: "Still learning..."
north_star_goal: ~
what_motivates_me: []
what_drains_me: []
\`\`\`

## Today's Ring Data

\`\`\`yaml
date: ~
readiness_score: ~
hrv: ~
sleep_score: ~
steps: ~
\`\`\`

## Preferences & Patterns

\`\`\`yaml
cognitive_peak_time: ~
best_workout_time: ~
stress_triggers: []
recovery_patterns: []
\`\`\`

## Changelog

\`\`\`
${today()}  SOL initialized on web (PWA).
\`\`\`
`

export function getSoulFile(): string {
  return localStorage.getItem(SOUL_KEY) || INITIAL_SOUL
}

export function saveSoulFile(content: string) {
  localStorage.setItem(SOUL_KEY, content)
}

export function getAbbreviatedProfile(): string {
  const soul = getSoulFile()
  // Extract the most important sections for context injection
  const sections = ['Who I Am', 'Physical Baseline', "SOL's Understanding", 'Supplements Stack', 'Preferences & Patterns']
  return sections
    .map(name => extractSection(soul, name))
    .filter(Boolean)
    .join('\n\n')
    .slice(0, 3000) // Keep under ~750 tokens
}

export function updateTodayRingData(snapshot: Partial<{
  readiness_score: number
  hrv: number
  sleep_score: number
  steps: number
  body_temp_delta: number
  sleep_total_minutes: number
}>) {
  let soul = getSoulFile()
  const fields = { date: today(), ...snapshot }
  Object.entries(fields).forEach(([key, value]) => {
    const regex = new RegExp(`^(\\s*)(${key}:\\s*).*$`, 'm')
    if (soul.match(regex)) {
      soul = soul.replace(regex, `$1${key}: ${value}`)
    }
  })
  soul = appendChangelog(soul, `Updated today's ring data`)
  saveSoulFile(soul)
}

export function updateField(section: string, key: string, value: string) {
  let soul = getSoulFile()
  const regex = new RegExp(`^(\\s*)(${key}:\\s*).*$`, 'm')
  if (soul.match(regex)) {
    soul = soul.replace(regex, `$1${key}: ${value}`)
  } else {
    // Append near end
    soul = soul.replace('## Changelog', `  ${key}: ${value}\n\n## Changelog`)
  }
  soul = appendChangelog(soul, `Updated ${key} = ${value}`)
  saveSoulFile(soul)
}

function extractSection(content: string, sectionName: string): string {
  const lines = content.split('\n')
  const startIdx = lines.findIndex(l => l.includes(sectionName))
  if (startIdx === -1) return ''
  const endIdx = lines.slice(startIdx + 1).findIndex(l => l.startsWith('## '))
  const end = endIdx === -1 ? lines.length : startIdx + 1 + endIdx
  return lines.slice(startIdx, end).join('\n')
}

function appendChangelog(soul: string, entry: string): string {
  const timestamp = new Date().toISOString().replace('T', ' ').slice(0, 16)
  return soul.replace(
    /(\`\`\`\n)([\s\S]*?)(^```)$/m,
    (match) => {
      // Only replace the last ```block (changelog)
      return match
    }
  ).replace(
    /(## Changelog\n\n```\n)/,
    `$1${timestamp}  ${entry}\n`
  )
}
