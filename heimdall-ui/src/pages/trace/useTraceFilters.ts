import { useCallback, useMemo, useState } from 'react'
import { useHashParam } from '../../hooks/useHashParam'
import { openPage } from '../../hooks/useHashPage'
import { HeimdallTrace } from '../../types/traces'
import { QuickFilter, STATUS_CLASSES, StatusClass, matchesTrace } from './traceFilters'

export function useTraceFilters(traces: HeimdallTrace[]) {
  const [quick, setQuick] = useState<QuickFilter>('all')
  const [search, setSearch] = useState('')
  const [minDuration, setMinDuration] = useState('')
  const [statusClasses, setStatusClasses] = useState<Set<StatusClass>>(() => new Set(STATUS_CLASSES))
  const endpoint = useHashParam('endpoint')
  const idsParam = useHashParam('ids')
  const ids = useMemo(() => (idsParam ? new Set(idsParam.split(',')) : null), [idsParam])

  const toggleStatusClass = useCallback((statusClass: StatusClass) => setStatusClasses(previous => {
    const next = new Set(previous)
    if (next.has(statusClass)) next.delete(statusClass)
    else next.add(statusClass)
    return next.size === 0 ? new Set(STATUS_CLASSES) : next
  }), [])

  const clearScope = useCallback(() => openPage('trace'), [])

  const filtered = useMemo(
    () => traces.filter(trace => matchesTrace(trace, { endpoint, ids, minDuration, statusClasses, quick, search })),
    [traces, endpoint, ids, minDuration, statusClasses, quick, search],
  )

  return {
    filtered,
    quick,
    setQuick,
    search,
    setSearch,
    minDuration,
    setMinDuration,
    statusClasses,
    toggleStatusClass,
    endpoint,
    ids,
    clearScope,
  }
}

export type TraceFilters = ReturnType<typeof useTraceFilters>
