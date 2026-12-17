import { useLiveChannel } from '../../hooks/useLive'
import { useResource } from '../../hooks/useResource'
import { HeimdallTrace, TraceSettings } from '../../types/traces'
import { mergeLive } from './traceFilters'

const MAX_TRACES = 100

export function useTraces() {
  const traces = useResource<HeimdallTrace[]>('api/traces')
  const settings = useResource<TraceSettings>('api/traces/settings')

  useLiveChannel<HeimdallTrace[]>('traces', ({ initial, data }) => {
    if (!Array.isArray(data)) return
    traces.setData(previous => (initial || !previous ? data : mergeLive(previous, data, MAX_TRACES)))
  })

  return {
    traces: traces.data ?? [],
    loaded: traces.data !== null,
    error: traces.error,
    reload: traces.reload,
    settings: settings.data,
  }
}
