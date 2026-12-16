import { describe, expect, it } from 'vitest'
import { placeMarkers } from './markers'

const points = [
  { time: 'a', ts: 1000 },
  { time: 'b', ts: 2000 },
  { time: 'c', ts: 3000 },
]
const event = (timestamp: number) => ({ seq: timestamp, timestamp, type: 'gc', message: 'x' })

describe('placeMarkers', () => {
  it('puts an event on the first point at or after it', () => {
    expect(placeMarkers(points, [event(1500), event(2000)]).map(m => m.x)).toEqual(['b', 'b'])
  })

  it('drops events off the chart', () => {
    expect(placeMarkers(points, [event(-500), event(3500)])).toEqual([])
    expect(placeMarkers(points, [event(500)]).map(m => m.x)).toEqual(['a'])
  })

  it('needs points', () => {
    expect(placeMarkers([], [event(1)])).toEqual([])
  })
})
