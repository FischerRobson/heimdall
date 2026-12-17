import { useLiveResource } from '../../hooks/useLiveResource'
import { EndpointStats } from '../../types/endpoints'
import { deleteJson } from '../../utils/api'

interface EndpointsResponse {
  endpoints: EndpointStats[]
}

const PATH = 'api/endpoints/stats'

export function useEndpoints() {
  const resource = useLiveResource<EndpointsResponse>(PATH, 'endpoints')

  const reset = () => deleteJson(PATH).then(resource.reload).catch(() => undefined)

  return {
    endpoints: resource.data?.endpoints ?? null,
    error: resource.error,
    reload: resource.reload,
    reset,
  }
}
