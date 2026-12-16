import { describe, expect, it } from 'vitest'
import { newlyFiring } from './useAlerts'
import { Alert } from '../types/alerts'

const alert = (id: string, status: Alert['status']): Alert => ({
  id, status, rule: 'heap', subject: '', value: 95, threshold: 90, unit: '%', message: id,
  startedAt: 0, firedAt: 0, resolvedAt: 0,
})

describe('newlyFiring', () => {
  it('reports nothing on the first poll', () => {
    expect(newlyFiring(null, [alert('a', 'firing')])).toEqual([])
  })

  it('reports alerts that started firing since the previous poll', () => {
    const fresh = newlyFiring(new Set(['a']), [alert('a', 'firing'), alert('b', 'firing'), alert('c', 'pending')])
    expect(fresh.map(a => a.id)).toEqual(['b'])
  })
})
