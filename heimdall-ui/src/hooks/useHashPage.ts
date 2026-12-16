import { useCallback, useEffect, useState } from 'react'

function readHash<T extends string>(pages: readonly T[], fallback: T): T {
  // "#/trace" or "#trace" → "trace"; anything unknown falls back to the landing page
  const value = window.location.hash.replace(/^#\/?/, '').split(/[/?]/)[0]
  return (pages as readonly string[]).includes(value) ? (value as T) : fallback
}

/** A query parameter of the hash: "#/trace?endpoint=GET%20%2Forders" → "GET /orders". */
export function hashParam(name: string): string | null {
  const query = window.location.hash.split('?')[1]
  return query ? new URLSearchParams(query).get(name) : null
}

/** Opens a page with hash query parameters, e.g. the trace list filtered by endpoint. */
export function openPage(page: string, params: Record<string, string> = {}) {
  const query = new URLSearchParams(params).toString()
  window.location.hash = `/${page}${query ? `?${query}` : ''}`
}

/**
 * The current page, kept in the URL hash: a reload stays on the same page and a page
 * can be linked to directly (…/heimdall/#/trace). The hash leaves the server path
 * alone, so the dashboard keeps working under any base path without server routes.
 */
export function useHashPage<T extends string>(pages: readonly T[], fallback: T): [T, (page: T) => void] {
  const [page, setPageState] = useState<T>(() => readHash(pages, fallback))

  useEffect(() => {
    const onChange = () => setPageState(readHash(pages, fallback))
    window.addEventListener('hashchange', onChange)
    return () => window.removeEventListener('hashchange', onChange)
  }, [pages, fallback])

  const setPage = useCallback((next: T) => {
    // assigning the hash adds a history entry, so the browser's back button works
    if (readHash(pages, fallback) !== next) window.location.hash = `/${next}`
    setPageState(next)
  }, [pages, fallback])

  return [page, setPage]
}
