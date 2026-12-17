import { describe, expect, it } from 'vitest'
import { dashboardUrl, worstIndex } from './hub'

describe('hub helpers', () => {
  it('builds the dashboard link', () => {
    expect(dashboardUrl({ url: 'http://orders:8080/' })).toBe('http://orders:8080/heimdall/')
  })
  it('finds the worst of at least two values', () => {
    expect(worstIndex([10, null, 30, 20])).toBe(2)
    expect(worstIndex([10, null])).toBeNull()
    expect(worstIndex([])).toBeNull()
  })
})
