import { useMemo, useState } from 'react'
import { useAction } from '../../hooks/useAction'
import { ClassHistogram } from '../../types/diagnostics'
import { postJson } from '../../utils/api'
import { downloadCsv, timestampedName } from '../../utils/download'
import { compareHistograms, growing } from './histogram'

interface Captures {
  current: ClassHistogram | null
  previous: ClassHistogram | null
}

export function useHistogram() {
  const [captures, setCaptures] = useState<Captures>({ current: null, previous: null })
  const [filter, setFilter] = useState('')
  const [onlyGrowing, setOnlyGrowing] = useState(false)
  const action = useAction((live: boolean) => postJson<ClassHistogram>(`api/diagnostics/histogram?live=${live}&top=500`))
  const { current, previous } = captures

  const capture = (live: boolean) => action.run(live).then(histogram => {
    if (histogram) setCaptures(prev => ({ current: histogram, previous: prev.current }))
  })

  const rows = useMemo(() => {
    if (!current) return []
    const all = compareHistograms(current, previous)
    const base = onlyGrowing ? growing(all) : all
    const needle = filter.trim().toLowerCase()
    return needle ? base.filter(row => row.className.toLowerCase().includes(needle)) : base
  }, [current, previous, filter, onlyGrowing])

  const exportCsv = () => downloadCsv(`${timestampedName('heimdall-histogram')}.csv`,
    ['class', 'module', 'instances', 'bytes', 'delta_instances', 'delta_bytes'],
    rows.map(row => [row.className, row.module, row.instances, row.bytes, row.deltaInstances, row.deltaBytes]))

  return {
    current,
    previous,
    rows,
    capture,
    running: action.running,
    error: action.error,
    filter,
    setFilter,
    onlyGrowing,
    setOnlyGrowing,
    exportCsv,
  }
}
