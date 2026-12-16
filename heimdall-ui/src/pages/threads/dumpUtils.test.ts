import { describe, expect, it } from 'vitest'
import { diffDumps, toJstackText } from './dumpUtils'
import { ThreadDump, ThreadDumpEntry } from '../../types/threads'

function thread(id: number, state: string, extra: Partial<ThreadDumpEntry> = {}): ThreadDumpEntry {
  return {
    id, name: `t-${id}`, state, daemon: false, priority: 5,
    lockName: null, lockOwnerName: null, lockOwnerId: -1,
    inNative: false, suspended: false, deadlocked: false, stackTrace: [],
    ...extra,
  }
}

function dump(threads: ThreadDumpEntry[]): ThreadDump {
  return { id: 'd', timestamp: '2026-12-16T10:00:00Z', threadCount: threads.length, deadlockedThreadCount: 0, threads }
}

describe('diffDumps', () => {
  const base = dump([thread(1, 'RUNNABLE'), thread(2, 'WAITING'), thread(3, 'BLOCKED')])
  const current = dump([thread(1, 'BLOCKED'), thread(2, 'WAITING'), thread(4, 'RUNNABLE')])
  const diff = diffDumps(base, current)

  it('finds threads that appeared and disappeared, by id', () => {
    expect(diff.added.map(t => t.id)).toEqual([4])
    expect(diff.removed.map(t => t.id)).toEqual([3])
  })

  it('finds threads that changed state', () => {
    expect(diff.changed).toEqual([{ thread: current.threads[0], from: 'RUNNABLE' }])
  })

  it('counts every state on both sides, sorted', () => {
    expect(diff.stateDelta).toEqual([
      { state: 'BLOCKED', before: 1, after: 1 },
      { state: 'RUNNABLE', before: 1, after: 1 },
      { state: 'WAITING', before: 1, after: 1 },
    ])
  })

  it('is empty for the same dump', () => {
    const same = diffDumps(base, base)
    expect(same.added).toEqual([])
    expect(same.removed).toEqual([])
    expect(same.changed).toEqual([])
  })
})

describe('toJstackText', () => {
  it('writes threads the way jstack does', () => {
    const text = toJstackText(dump([
      thread(7, 'BLOCKED', {
        name: 'worker', daemon: true, deadlocked: true,
        stackTrace: ['a.B.c(B.java:1)'], lockName: 'java.lang.Object@1', lockOwnerName: 'other', lockOwnerId: 8,
      }),
    ]))
    expect(text).toContain('"worker" #7 daemon prio=5 DEADLOCKED')
    expect(text).toContain('   java.lang.Thread.State: BLOCKED')
    expect(text).toContain('\tat a.B.c(B.java:1)')
    expect(text).toContain('\t- waiting on <java.lang.Object@1> (owned by "other" #8)')
  })
})
