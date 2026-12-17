import { beforeEach, describe, expect, it } from 'vitest'
import { readTheme } from './useTheme'

describe('readTheme', () => {
  beforeEach(() => {
    const store = new Map<string, string>()
    Object.defineProperty(globalThis, 'localStorage', {
      configurable: true,
      value: { getItem: (k: string) => store.get(k) ?? null, setItem: (k: string, v: string) => store.set(k, v) },
    })
    Object.defineProperty(globalThis, 'window', { configurable: true, value: { matchMedia: () => ({ matches: false }) } })
  })

  it('uses the saved choice', () => {
    localStorage.setItem('heimdall.theme', 'light')
    expect(readTheme()).toBe('light')
  })

  it('falls back to dark without a saved choice or an OS preference', () => {
    expect(readTheme()).toBe('dark')
  })
})
