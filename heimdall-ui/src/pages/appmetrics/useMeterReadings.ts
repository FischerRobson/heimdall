import { useEffect, useRef, useState } from 'react'
import { MeterInfo, MeterValue } from '../../types/appmetrics'
import { getJson } from '../../utils/api'
import { Reading, meterKey } from './series'

const POLL_MS = 3000
const MAX_READINGS = 100

function valuePath(meter: MeterInfo) {
  const params = new URLSearchParams({ name: meter.name })
  Object.entries(meter.tags).forEach(([key, value]) => params.append('tag', `${key}:${value}`))
  return `api/app-metrics/value?${params}`
}

export function useMeterReadings(meters: MeterInfo[]): Record<string, Reading[]> {
  const [readings, setReadings] = useState<Record<string, Reading[]>>({})
  const current = useRef(meters)

  useEffect(() => {
    current.current = meters
  })

  useEffect(() => {
    const read = (meter: MeterInfo) => {
      const key = meterKey(meter)
      getJson<MeterValue[]>(valuePath(meter))
        .then(values => {
          const exact = values.find(value => meterKey(value) === key) ?? values[0]
          if (!exact) return
          setReadings(prev => ({ ...prev, [key]: [...(prev[key] ?? []), { t: Date.now(), values: exact.values }].slice(-MAX_READINGS) }))
        })
        .catch(() => undefined)
    }
    const poll = () => current.current.forEach(read)
    poll()
    const interval = setInterval(poll, POLL_MS)
    return () => clearInterval(interval)
  }, [meters.length])

  return readings
}
