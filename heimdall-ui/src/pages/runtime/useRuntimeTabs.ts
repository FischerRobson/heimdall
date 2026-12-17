import { useEffect, useState } from 'react'
import { useFeature } from '../../hooks/useFeatures'
import { probe } from '../../utils/api'

export type RuntimeTab = 'logs' | 'loggers' | 'config' | 'scheduler' | 'cache' | 'audit'

export function useRuntimeTabs() {
  const logs = useFeature('logs')
  const config = useFeature('config')
  const admin = useFeature('admin')
  const [hasCache, setHasCache] = useState(false)

  useEffect(() => {
    probe('api/cache').then(setHasCache)
  }, [])

  const tabs: RuntimeTab[] = [
    ...(logs ? ['logs', 'loggers'] as const : []),
    ...(config ? ['config'] as const : []),
    'scheduler',
    ...(hasCache ? ['cache'] as const : []),
    ...(admin ? ['audit'] as const : []),
  ]

  return { tabs, logsAndConfigOff: !logs && !config }
}
