import { useCallback, useMemo, useState } from 'react'

export type SortDirection = 'asc' | 'desc'
type Comparable = string | number | null | undefined

export interface Sort<T, K extends string> {
  sorted: T[]
  key: K
  direction: SortDirection
  sortBy: (key: K) => void
}

function compare(a: Comparable, b: Comparable): number {
  if (a == null && b == null) return 0
  if (a == null) return 1
  if (b == null) return -1
  if (typeof a === 'number' && typeof b === 'number') return a - b
  return String(a).localeCompare(String(b))
}

export function useSort<T, K extends string>(
  items: readonly T[],
  accessors: Record<K, (item: T) => Comparable>,
  initial: { key: NoInfer<K>, direction: SortDirection },
): Sort<T, K> {
  const [key, setKey] = useState<K>(initial.key)
  const [direction, setDirection] = useState<SortDirection>(initial.direction)

  const sortBy = useCallback((next: K) => {
    if (next === key) {
      setDirection(d => (d === 'asc' ? 'desc' : 'asc'))
      return
    }
    setKey(next)
    setDirection(items.length > 0 && typeof accessors[next](items[0]) === 'string' ? 'asc' : 'desc')
  }, [key, accessors, items])

  const sorted = useMemo(() => {
    const read = accessors[key]
    const sign = direction === 'asc' ? 1 : -1
    return [...items].sort((a, b) => sign * compare(read(a), read(b)))
  }, [items, accessors, key, direction])

  return { sorted, key, direction, sortBy }
}
