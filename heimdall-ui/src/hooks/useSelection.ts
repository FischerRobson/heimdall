import { useCallback, useState } from 'react'

export interface Selection<K> {
  selected: K | null
  isSelected: (key: K) => boolean
  toggle: (key: K) => void
  select: (key: K | null) => void
}

export function useSelection<K>(initial: K | null = null): Selection<K> {
  const [selected, select] = useState<K | null>(initial)
  const toggle = useCallback((key: K) => select(prev => (prev === key ? null : key)), [])
  return { selected, isSelected: (key: K) => selected === key, toggle, select }
}
