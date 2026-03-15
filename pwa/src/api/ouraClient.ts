import type { HealthSnapshot } from '../types'

async function get(path: string, params: Record<string, string> = {}) {
  const query = new URLSearchParams(params).toString()
  const url = `/api/oura/${path}${query ? '?' + query : ''}`
  const res = await fetch(url)
  if (!res.ok) throw new Error(`Oura API error: ${res.status}`)
  return res.json()
}

function todayStr() { return new Date().toISOString().split('T')[0] }
function daysAgoStr(n: number) {
  const d = new Date()
  d.setDate(d.getDate() - n)
  return d.toISOString().split('T')[0]
}

export async function getDailyReadiness(date = todayStr()) {
  try {
    const data = await get('daily_readiness', { start_date: date, end_date: date })
    return data.data?.[0] ?? null
  } catch { return null }
}

export async function getDailySleep(date = todayStr()) {
  try {
    const data = await get('daily_sleep', { start_date: date, end_date: date })
    return data.data?.[0] ?? null
  } catch { return null }
}

export async function getDailyActivity(date = todayStr()) {
  try {
    const data = await get('daily_activity', { start_date: date, end_date: date })
    return data.data?.[0] ?? null
  } catch { return null }
}

export async function getTodaySnapshot(): Promise<HealthSnapshot> {
  const [readiness, sleep, activity] = await Promise.all([
    getDailyReadiness(),
    getDailySleep(),
    getDailyActivity()
  ])

  // HRV trend from last 7 days
  let hrvTrend: HealthSnapshot['hrvTrend'] = 'STABLE'
  try {
    const weekData = await get('daily_readiness', { start_date: daysAgoStr(7), end_date: todayStr() })
    const vals: number[] = (weekData.data ?? []).map((d: any) => d.contributors?.hrv_balance).filter(Boolean)
    if (vals.length >= 4) {
      const recent = vals.slice(0, 3).reduce((a: number, b: number) => a + b, 0) / 3
      const older = vals.slice(3).reduce((a: number, b: number) => a + b, 0) / (vals.length - 3)
      hrvTrend = recent > older * 1.05 ? 'RISING' : recent < older * 0.95 ? 'FALLING' : 'STABLE'
    }
  } catch { /* keep STABLE */ }

  return {
    date: todayStr(),
    readinessScore: readiness?.score ?? undefined,
    sleepScore: sleep?.score ?? undefined,
    activityScore: activity?.score ?? undefined,
    hrv: readiness?.contributors?.hrv_balance ?? undefined,
    restingHr: readiness?.contributors?.resting_heart_rate ?? undefined,
    steps: activity?.steps ?? undefined,
    activeCalories: activity?.active_calories ?? undefined,
    bodyTempDelta: readiness?.temperature_deviation ?? undefined,
    respiratoryRate: sleep?.average_breath ?? undefined,
    sleepTotalMinutes: sleep?.total_sleep_duration ? Math.round(sleep.total_sleep_duration / 60) : undefined,
    sleepDeepMinutes: sleep?.contributors?.deep_sleep ?? undefined,
    sleepRemMinutes: sleep?.contributors?.rem_sleep ?? undefined,
    sleepEfficiency: sleep?.efficiency ?? undefined,
    hrvTrend
  }
}
