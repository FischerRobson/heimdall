import { useResource } from '../../hooks/useResource'
import { ChecksInfo } from '../../types/checks'
import { getJson } from '../../utils/api'

const REFRESH_MS = 5000

export function useChecks() {
  const resource = useResource<ChecksInfo>('api/checks', { pollMs: REFRESH_MS })

  const checkNow = () => getJson<ChecksInfo>('api/checks?refresh=true').then(resource.setData).catch(() => resource.reload())

  return { info: resource.data, error: resource.error, reload: resource.reload, checkNow }
}
