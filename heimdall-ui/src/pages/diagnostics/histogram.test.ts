import { describe, expect, it } from 'vitest'
import { compareHistograms, growing } from './histogram'
import { ClassHistogram } from '../../types/diagnostics'

const capture = (top: [string, number, number][]): ClassHistogram => ({
  live: false, tookMs: 1, classes: top.length, totalInstances: 0, totalBytes: 0,
  top: top.map(([className, instances, bytes]) => ({ className, module: null, instances, bytes })),
})

describe('compareHistograms', () => {
  it('adds the change since the previous capture', () => {
    const rows = compareHistograms(
      capture([['a.Leak', 200, 2000], ['b.Stable', 10, 100], ['c.New', 5, 50]]),
      capture([['a.Leak', 100, 1000], ['b.Stable', 10, 100]]))
    expect(rows[0]).toMatchObject({ className: 'a.Leak', deltaBytes: 1000, deltaInstances: 100 })
    expect(rows[1].deltaBytes).toBe(0)
    expect(rows[2].deltaBytes).toBeNull()
  })

  it('has no deltas without a previous capture', () => {
    expect(compareHistograms(capture([['a', 1, 1]]), null)[0].deltaBytes).toBeNull()
  })
})

describe('growing', () => {
  it('lists only growth, biggest first', () => {
    const rows = compareHistograms(
      capture([['a', 1, 150], ['b', 1, 500], ['c', 1, 10]]),
      capture([['a', 1, 100], ['b', 1, 100], ['c', 1, 20]]))
    expect(growing(rows).map(r => r.className)).toEqual(['b', 'a'])
  })
})
