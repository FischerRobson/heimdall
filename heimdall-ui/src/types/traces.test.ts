import { describe, expect, it } from 'vitest'
import { traceLink } from './traces'

describe('traceLink', () => {
  it('fills the trace id into the template', () => {
    expect(traceLink('https://jaeger/trace/{traceId}', 'abc')).toBe('https://jaeger/trace/abc')
  })
  it('needs both', () => {
    expect(traceLink(null, 'abc')).toBeNull()
    expect(traceLink('https://x/{traceId}', null)).toBeNull()
  })
})
