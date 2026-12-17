import { useState } from 'react'
import { useResource } from '../../hooks/useResource'
import { CacheList } from '../../types/runtime'
import { deleteJson } from '../../utils/api'

export function useCaches() {
  const { data, error, reload } = useResource<CacheList>('api/cache', { pollMs: 5000 })
  const [actionError, setActionError] = useState<string | null>(null)

  const invalidate = (name?: string) => {
    if (!window.confirm(name ? `Empty the cache "${name}"?` : 'Empty every cache?')) return
    deleteJson(name ? `api/cache/${encodeURIComponent(name)}` : 'api/cache')
      .then(reload)
      .catch((err: Error) => setActionError(err.message))
  }

  return { caches: data?.caches ?? null, canInvalidate: data?.canInvalidate ?? false, error: error ?? actionError, reload, invalidate }
}
