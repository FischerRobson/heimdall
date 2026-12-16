import { describe, expect, it } from 'vitest'
import { derive, formatNumber, meterKey, modesFor } from './series'

const at = (t: number, values: Record<string, number | null>) => ({ t, values })

describe('derive', () => {
  it('reads a gauge as is', () => {
    expect(derive('gauge', 'value', at(0, { value: 7 }))).toBe(7)
  })

  it('turns a cumulative count into a rate per second', () => {
    expect(derive('counter', 'rate', at(3000, { count: 40 }), at(1000, { count: 10 }))).toBe(15)
  })

  it('has no rate on the first read or after a reset', () => {
    expect(derive('counter', 'rate', at(1000, { count: 10 }))).toBeNull()
    expect(derive('counter', 'rate', at(2000, { count: 2 }), at(1000, { count: 10 }))).toBeNull()
  })

  it('takes a timer mean over the interval only', () => {
    const prev = at(0, { count: 10, totalMs: 1000, maxMs: 300 })
    const curr = at(3000, { count: 14, totalMs: 1800, maxMs: 500 })
    expect(derive('timer', 'mean', curr, prev)).toBe(200)
    expect(derive('timer', 'max', curr, prev)).toBe(500)
  })

  it('gives a mean of 0 when nothing happened', () => {
    expect(derive('timer', 'mean', at(3000, { count: 5, totalMs: 50 }), at(0, { count: 5, totalMs: 50 }))).toBe(0)
  })

  it('uses total for a distribution summary', () => {
    expect(derive('summary', 'mean', at(1000, { count: 4, total: 100 }), at(0, { count: 2, total: 20 }))).toBe(40)
  })
})

describe('modesFor', () => {
  it('starts timers on their mean', () => {
    expect(modesFor('timer')[0]).toBe('mean')
    expect(modesFor('counter')).toEqual(['rate'])
  })
})

describe('meterKey', () => {
  it('orders tags', () => {
    expect(meterKey({ name: 'http', tags: { uri: '/a', method: 'GET' } })).toBe('http{method=GET,uri=/a}')
    expect(meterKey({ name: 'q', tags: {} })).toBe('q')
  })
})

describe('formatNumber', () => {
  it('shortens', () => {
    expect(formatNumber(1_500_000)).toBe('1.50M')
    expect(formatNumber(12_345)).toBe('12.3k')
    expect(formatNumber(3.14159)).toBe('3.14')
    expect(formatNumber(0)).toBe('0')
  })
})
