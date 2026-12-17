import { useResource } from '../../hooks/useResource'
import { ConnectionInfo } from '../../types/connections'

export function useConnections() {
  const { data, error, loading } = useResource<ConnectionInfo[]>('api/connections', { pollMs: 5000 })
  return { connections: Array.isArray(data) ? data : [], error, loading }
}
