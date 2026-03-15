import type { HealthSnapshot } from '../types'

export type ThemeMode = 'high_energy' | 'recovery' | 'night' | 'focus' | 'default'

export function computeThemeMode(snapshot: HealthSnapshot | null): ThemeMode {
  const hour = new Date().getHours()
  if (hour >= 22 || hour < 5) return 'night'

  const readiness = snapshot?.readinessScore
  if (!readiness) return 'default'
  if (readiness >= 75) return 'high_energy'
  if (readiness < 50) return 'recovery'
  return 'default'
}

export const themes: Record<ThemeMode, {
  bg: string
  surface: string
  primary: string
  secondary: string
  text: string
  textMuted: string
  border: string
  gradientFrom: string
  gradientTo: string
  insightBg: string
  label: string
}> = {
  high_energy: {
    bg: '#0D1117',
    surface: '#161B22',
    primary: '#F59E0B',
    secondary: '#0D9488',
    text: '#E6EDF3',
    textMuted: '#7C8FA6',
    border: '#30363D',
    gradientFrom: '#F59E0B22',
    gradientTo: '#0D948822',
    insightBg: '#1F1500',
    label: 'High Readiness'
  },
  recovery: {
    bg: '#0A0F1A',
    surface: '#111827',
    primary: '#8B5CF6',
    secondary: '#3B82F6',
    text: '#D1D5DB',
    textMuted: '#6B7280',
    border: '#1F2937',
    gradientFrom: '#8B5CF622',
    gradientTo: '#3B82F622',
    insightBg: '#0D0820',
    label: 'Recovery'
  },
  night: {
    bg: '#0A0A08',
    surface: '#0F0F0D',
    primary: '#DC2626',
    secondary: '#EA580C',
    text: '#E5C9A8',
    textMuted: '#8B7355',
    border: '#1A1A14',
    gradientFrom: '#DC262622',
    gradientTo: '#EA580C22',
    insightBg: '#1A0800',
    label: 'Night'
  },
  focus: {
    bg: '#000000',
    surface: '#0A0A0A',
    primary: '#FFFFFF',
    secondary: '#CCCCCC',
    text: '#FFFFFF',
    textMuted: '#999999',
    border: '#222222',
    gradientFrom: '#FFFFFF11',
    gradientTo: '#FFFFFF08',
    insightBg: '#111111',
    label: 'Focus'
  },
  default: {
    bg: '#0D1117',
    surface: '#161B22',
    primary: '#6366F1',
    secondary: '#10B981',
    text: '#E6EDF3',
    textMuted: '#8B949E',
    border: '#30363D',
    gradientFrom: '#6366F122',
    gradientTo: '#10B98122',
    insightBg: '#0F0F2E',
    label: 'SOL'
  }
}
