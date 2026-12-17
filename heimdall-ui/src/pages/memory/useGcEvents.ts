import { useResource } from '../../hooks/useResource'
import { GcEvent } from '../../types/metrics'

export function useGcEvents(): GcEvent[] | null {
  const { data, error } = useResource<GcEvent[]>('api/metrics/gc/events', { pollMs: 3000 })
  return data ?? (error ? [] : null)
}
