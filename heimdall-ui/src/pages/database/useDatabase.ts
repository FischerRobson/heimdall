import { useCallback } from 'react'
import { useResource } from '../../hooks/useResource'
import { DatabaseInfo } from '../../types/database'
import { deleteJson } from '../../utils/api'

export function useDatabase() {
  const { data, error, reload } = useResource<DatabaseInfo>('api/database', { pollMs: 5000 })
  const clear = useCallback(() => {
    deleteJson('api/database').then(reload).catch(() => {})
  }, [reload])
  return { info: data, error, reload, clear }
}
