// Pure helpers of the thread dump page, kept apart so they can be unit-tested.
import { ThreadDump, ThreadDumpEntry } from '../../types/threads'

// jstack-like text, so the export can be opened by the usual thread dump analyzers
export function toJstackText(dump: ThreadDump) {
  const lines = [
    `Heimdall thread dump ${dump.timestamp}`,
    `${dump.threadCount} threads, ${dump.deadlockedThreadCount} deadlocked`,
    '',
  ]
  for (const t of dump.threads) {
    lines.push(`"${t.name}" #${t.id}${t.daemon ? ' daemon' : ''} prio=${t.priority}${t.deadlocked ? ' DEADLOCKED' : ''}`)
    lines.push(`   java.lang.Thread.State: ${t.state}`)
    for (const frame of t.stackTrace) lines.push(`\tat ${frame}`)
    if (t.lockName) {
      const owner = t.lockOwnerName ? ` (owned by "${t.lockOwnerName}" #${t.lockOwnerId})` : ''
      lines.push(`\t- waiting on <${t.lockName}>${owner}`)
    }
    lines.push('')
  }
  return lines.join('\n')
}

export interface DumpDiff {
  added: ThreadDumpEntry[]
  removed: ThreadDumpEntry[]
  changed: { thread: ThreadDumpEntry; from: string }[]
  stateDelta: { state: string; before: number; after: number }[]
}

// thread ids are never reused within a JVM's lifetime, so they identify a thread across dumps
export function diffDumps(base: ThreadDump, current: ThreadDump): DumpDiff {
  const baseById = new Map(base.threads.map(t => [t.id, t]))
  const currentById = new Map(current.threads.map(t => [t.id, t]))

  const added = current.threads.filter(t => !baseById.has(t.id))
  const removed = base.threads.filter(t => !currentById.has(t.id))
  const changed = current.threads
    .filter(t => baseById.has(t.id) && baseById.get(t.id)!.state !== t.state)
    .map(t => ({ thread: t, from: baseById.get(t.id)!.state }))

  const count = (d: ThreadDump) => d.threads.reduce<Record<string, number>>((acc, t) => {
    acc[t.state] = (acc[t.state] ?? 0) + 1
    return acc
  }, {})
  const before = count(base)
  const after = count(current)
  const states = [...new Set([...Object.keys(before), ...Object.keys(after)])].sort()
  const stateDelta = states.map(state => ({ state, before: before[state] ?? 0, after: after[state] ?? 0 }))

  return { added, removed, changed, stateDelta }
}
