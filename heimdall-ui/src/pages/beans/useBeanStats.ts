import { useMemo } from 'react'
import { useLiveResource } from '../../hooks/useLiveResource'
import { BeanStatsResponse } from '../../types/beans'
import { deleteJson } from '../../utils/api'

const PATH = 'api/beans/stats'

export function useBeanStats() {
  const resource = useLiveResource<BeanStatsResponse>(PATH, 'beans')
  const statsById = useMemo(() => new Map((resource.data?.beans ?? []).map(bean => [bean.id, bean])), [resource.data])

  const clear = () => deleteJson(PATH).then(resource.reload).catch(() => undefined)

  return { statsById, slowThresholdMs: resource.data?.slowThresholdMs ?? null, clear }
}
