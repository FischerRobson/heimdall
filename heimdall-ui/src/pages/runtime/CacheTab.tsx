import { useCallback, useEffect, useState } from 'react'
import { CacheView } from '../../types/runtime'
import { apiUrl } from '../../utils/api'
import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'

const REFRESH_MS = 5000

export function CacheTab() {
  const [caches, setCaches] = useState<CacheView[] | null>(null)
  const [canInvalidate, setCanInvalidate] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(() => {
    fetch(apiUrl('api/cache'))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then((data: { canInvalidate: boolean, caches: CacheView[] }) => {
        setCaches(data.caches)
        setCanInvalidate(data.canInvalidate)
        setError(null)
      })
      .catch(err => setError(err.message))
  }, [])

  useEffect(() => {
    load()
    const interval = setInterval(load, REFRESH_MS)
    return () => clearInterval(interval)
  }, [load])

  const invalidate = (name?: string) => {
    if (!window.confirm(name ? `Empty the cache "${name}"?` : 'Empty every cache?')) return
    fetch(apiUrl(name ? `api/cache/${encodeURIComponent(name)}` : 'api/cache'), { method: 'DELETE' })
      .then(load)
      .catch(err => setError(err.message))
  }

  if (error && !caches) return <ErrorState text="could not load the caches" detail={error} onRetry={load} />
  if (!caches) return <LoadingState />
  if (caches.length === 0) return <EmptyState text="no caches" hint="caches declared with @CacheResult show up here" />

  return (
    <div>
      <table className="w-full font-mono text-xs">
        <thead>
          <tr className="text-gray-600 text-left">
            <th className="font-normal pb-1">cache</th>
            <th className="font-normal pb-1 text-right">entries</th>
            <th className="font-normal pb-1" />
          </tr>
        </thead>
        <tbody>
          {caches.map(c => (
            <tr key={c.name} className="border-t border-gray-800/70">
              <td className="py-1.5 text-gray-200">{c.name}</td>
              <td className="py-1.5 text-right text-gray-300">{c.size ?? '–'}</td>
              <td className="py-1.5 text-right">
                {canInvalidate && (
                  <button onClick={() => invalidate(c.name)} className="px-2.5 py-1 rounded border border-gray-700 text-gray-400 hover:border-rose-400 hover:text-rose-400">
                    invalidate
                  </button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {canInvalidate && (
        <button onClick={() => invalidate()} className="mt-3 font-mono text-xs px-3 py-1.5 rounded border border-gray-700 text-gray-400 hover:border-rose-400 hover:text-rose-400">
          invalidate all
        </button>
      )}
      {!canInvalidate && <p className="mt-3 font-mono text-xs text-gray-600">read-only (heimdall.features.cache-control)</p>}
    </div>
  )
}
