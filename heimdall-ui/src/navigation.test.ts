import { describe, expect, it } from 'vitest'
import { Availability, isVisible } from './navigation'

const everything: Availability = { agent: true, jfr: true, database: true, checks: true, kubernetes: true, instances: true, flags: {} }

describe('isVisible', () => {
  it('hides a page a backend switched off', () => {
    expect(isVisible('conns', { ...everything, flags: { 'page.conns': false } })).toBe(false)
  })

  it('hides the pages that need Heimdall inside the JVM in the standalone', () => {
    expect(isVisible('trace', { ...everything, agent: false })).toBe(false)
    expect(isVisible('jvms', { ...everything, agent: false })).toBe(true)
    expect(isVisible('jvms', everything)).toBe(false)
  })

  it('hides optional modules that are not there', () => {
    expect(isVisible('database', { ...everything, database: false })).toBe(false)
    expect(isVisible('profiling', { ...everything, jfr: false })).toBe(false)
    expect(isVisible('memory', { ...everything, database: false })).toBe(true)
  })
})
