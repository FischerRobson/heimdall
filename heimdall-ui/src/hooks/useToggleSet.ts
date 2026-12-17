import { useCallback, useMemo, useState } from 'react'

export interface ToggleSet<K> {
  has: (key: K) => boolean
  toggle: (key: K) => void
  clear: () => void
  size: number
}

export function useToggleSet<K>(initial: Iterable<K> = []): ToggleSet<K> {
  const [keys, setKeys] = useState<Set<K>>(() => new Set(initial))

  const toggle = useCallback((key: K) => setKeys(prev => {
    const next = new Set(prev)
    if (next.has(key)) next.delete(key)
    else next.add(key)
    return next
  }), [])

  const clear = useCallback(() => setKeys(new Set()), [])

  return useMemo(() => ({ has: (key: K) => keys.has(key), toggle, clear, size: keys.size }), [keys, toggle, clear])
}
