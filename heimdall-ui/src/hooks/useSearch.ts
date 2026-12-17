import { useMemo, useState } from 'react'

export function useSearch<T>(items: readonly T[], text: (item: T) => string) {
  const [query, setQuery] = useState('')

  const results = useMemo(() => {
    const needle = query.trim().toLowerCase()
    if (!needle) return items
    return items.filter(item => text(item).toLowerCase().includes(needle))
  }, [items, text, query])

  return { query, setQuery, results }
}
