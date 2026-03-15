/**
 * SOL IndexedDB layer — persistent browser storage for all memory.
 * Uses the `idb` library for a clean Promise-based API.
 */
import { openDB, type DBSchema, type IDBPDatabase } from 'idb'
import type { Episode, Fact, Habit, JournalEntry } from '../types'

interface SolDB extends DBSchema {
  episodes: { key: string; value: Episode; indexes: { 'by-date': string } }
  facts: { key: string; value: Fact; indexes: { 'by-key': string; 'by-category': string } }
  habits: { key: string; value: Habit }
  journal: { key: string; value: JournalEntry; indexes: { 'by-date': string } }
}

let db: IDBPDatabase<SolDB> | null = null

export async function getSolDB(): Promise<IDBPDatabase<SolDB>> {
  if (db) return db
  db = await openDB<SolDB>('sol-memory', 1, {
    upgrade(database) {
      const episodes = database.createObjectStore('episodes', { keyPath: 'id' })
      episodes.createIndex('by-date', 'date')

      const facts = database.createObjectStore('facts', { keyPath: 'id' })
      facts.createIndex('by-key', 'key')
      facts.createIndex('by-category', 'category')

      database.createObjectStore('habits', { keyPath: 'id' })

      const journal = database.createObjectStore('journal', { keyPath: 'id' })
      journal.createIndex('by-date', 'date')
    }
  })
  return db
}

// ─── Episodes ─────────────────────────────────────────────────────────────────

export async function saveEpisode(ep: Episode) {
  const db = await getSolDB()
  await db.put('episodes', ep)
}

export async function getRecentEpisodes(days = 7): Promise<Episode[]> {
  const db = await getSolDB()
  const all = await db.getAllFromIndex('episodes', 'by-date')
  const cutoff = new Date()
  cutoff.setDate(cutoff.getDate() - days)
  const cutoffStr = cutoff.toISOString().split('T')[0]
  return all.filter(e => e.date >= cutoffStr).sort((a, b) => b.date.localeCompare(a.date))
}

export async function searchEpisodes(query: string, limit = 10): Promise<Episode[]> {
  const db = await getSolDB()
  const all = await db.getAll('episodes')
  const q = query.toLowerCase()
  return all
    .filter(e => e.title.toLowerCase().includes(q) || e.summary.toLowerCase().includes(q) || e.tags.some(t => t.includes(q)))
    .sort((a, b) => b.date.localeCompare(a.date))
    .slice(0, limit)
}

// ─── Facts ────────────────────────────────────────────────────────────────────

export async function saveFact(fact: Fact) {
  const db = await getSolDB()
  await db.put('facts', fact)
}

export async function getFactByKey(key: string): Promise<Fact | undefined> {
  const db = await getSolDB()
  const results = await db.getAllFromIndex('facts', 'by-key', key)
  return results.find(f => !f.isRetracted)
}

export async function getAllFacts(): Promise<Fact[]> {
  const db = await getSolDB()
  const all = await db.getAll('facts')
  return all.filter(f => !f.isRetracted).sort((a, b) => b.confidence - a.confidence)
}

export async function searchFacts(query: string, limit = 10): Promise<Fact[]> {
  const db = await getSolDB()
  const all = await db.getAll('facts')
  const q = query.toLowerCase()
  return all
    .filter(f => !f.isRetracted && (f.key.toLowerCase().includes(q) || f.value.toLowerCase().includes(q)))
    .sort((a, b) => b.confidence - a.confidence)
    .slice(0, limit)
}

// ─── Habits ───────────────────────────────────────────────────────────────────

export async function saveHabit(habit: Habit) {
  const db = await getSolDB()
  await db.put('habits', habit)
}

export async function getActiveHabits(): Promise<Habit[]> {
  const db = await getSolDB()
  const all = await db.getAll('habits')
  return all.filter(h => h.phase !== 'RETIRED')
}

// ─── Journal ──────────────────────────────────────────────────────────────────

export async function saveJournalEntry(entry: JournalEntry) {
  const db = await getSolDB()
  await db.put('journal', entry)
}

export async function getJournalEntries(days = 30): Promise<JournalEntry[]> {
  const db = await getSolDB()
  const all = await db.getAllFromIndex('journal', 'by-date')
  const cutoff = new Date()
  cutoff.setDate(cutoff.getDate() - days)
  const cutoffStr = cutoff.toISOString().split('T')[0]
  return all.filter(e => e.date >= cutoffStr).sort((a, b) => b.date.localeCompare(a.date))
}

export async function getTodayJournalEntry(): Promise<JournalEntry | undefined> {
  const db = await getSolDB()
  const today = new Date().toISOString().split('T')[0]
  const all = await db.getAllFromIndex('journal', 'by-date', today)
  return all[0]
}
