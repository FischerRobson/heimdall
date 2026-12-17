import { useMemo, useState } from 'react'
import { useResource } from '../../hooks/useResource'
import { MeterInfo, MeterList } from '../../types/appmetrics'
import { meterKey } from './series'

const JVM_PREFIX = /^(jvm|process|system|executor|netty)\./

function matches(meter: MeterInfo, needle: string) {
  return !needle || meterKey(meter).toLowerCase().includes(needle) || meter.description?.toLowerCase().includes(needle)
}

export function useMeters() {
  const { data, error, reload } = useResource<MeterList>('api/app-metrics')
  const [filter, setFilter] = useState('')
  const [showJvm, setShowJvm] = useState(false)

  const shown = useMemo(() => {
    const needle = filter.trim().toLowerCase()
    return (data?.meters ?? []).filter(meter => (showJvm || !JVM_PREFIX.test(meter.name)) && matches(meter, needle))
  }, [data, filter, showJvm])

  return {
    meters: data?.meters ?? null,
    available: data?.available ?? true,
    error,
    reload,
    filter,
    setFilter,
    showJvm,
    setShowJvm,
    shown,
  }
}
