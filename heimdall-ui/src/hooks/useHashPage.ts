import { useCallback, useEffect, useState } from 'react'

function readHash<T extends string>(pages: readonly T[], fallback: T): T {
  const value = window.location.hash.replace(/^#\/?/, '').split(/[/?]/)[0]
  return (pages as readonly string[]).includes(value) ? (value as T) : fallback
}

export function hashParam(name: string): string | null {
  const query = window.location.hash.split('?')[1]
  return query ? new URLSearchParams(query).get(name) : null
}

export function openPage(page: string, params: Record<string, string> = {}) {
  const query = new URLSearchParams(params).toString()
  window.location.hash = `/${page}${query ? `?${query}` : ''}`
}

export function useHashPage<T extends string>(pages: readonly T[], fallback: T): [T, (page: T) => void] {
  const [page, setPageState] = useState<T>(() => readHash(pages, fallback))

  useEffect(() => {
    const onChange = () => setPageState(readHash(pages, fallback))
    window.addEventListener('hashchange', onChange)
    return () => window.removeEventListener('hashchange', onChange)
  }, [pages, fallback])

  const setPage = useCallback((next: T) => {
    if (readHash(pages, fallback) !== next) window.location.hash = `/${next}`
    setPageState(next)
  }, [pages, fallback])

  return [page, setPage]
}
