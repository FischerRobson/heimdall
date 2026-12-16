import { useEffect, useState } from 'react'
import { useFeature } from '../../hooks/useFeatures'
import { apiUrl } from '../../utils/api'
import { EmptyState } from '../../components/PageState'
import { LogsTab } from './LogsTab'
import { LoggersTab } from './LoggersTab'
import { ConfigTab } from './ConfigTab'
import { SchedulerTab } from './SchedulerTab'
import { CacheTab } from './CacheTab'
import { AuditTab } from './AuditTab'

type Tab = 'logs' | 'loggers' | 'config' | 'scheduler' | 'cache' | 'audit'

/** Operating the running application: live log, logger levels, config, jobs, caches. */
export function RuntimePage() {
  const logs = useFeature('logs')
  const config = useFeature('config')
  const admin = useFeature('admin')
  // the cache tab needs the optional heimdall-cache module
  const [hasCache, setHasCache] = useState(false)

  useEffect(() => {
    fetch(apiUrl('api/cache'), { method: 'GET' })
      .then(res => setHasCache(res.ok))
      .catch(() => setHasCache(false))
  }, [])

  const tabs: Tab[] = [
    ...(logs ? (['logs', 'loggers'] as Tab[]) : []),
    ...(config ? (['config'] as Tab[]) : []),
    'scheduler',
    ...(hasCache ? (['cache'] as Tab[]) : []),
    ...(admin ? (['audit'] as Tab[]) : []),
  ]
  const [selected, setSelected] = useState<Tab>(tabs[0])
  const tab = tabs.includes(selected) ? selected : tabs[0]

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-2 mb-5" role="tablist">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500 mr-3">Runtime</h2>
        {tabs.map(t => (
          <button
            key={t}
            role="tab"
            aria-selected={tab === t}
            onClick={() => setSelected(t)}
            className={`font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border transition-all ${
              tab === t ? 'border-green-400 text-green-400 bg-green-400/5' : 'border-gray-700 text-gray-500 hover:text-gray-300'
            }`}
          >
            {t}
          </button>
        ))}
      </div>
      {tab === 'logs' && <LogsTab />}
      {tab === 'loggers' && <LoggersTab />}
      {tab === 'config' && <ConfigTab />}
      {tab === 'scheduler' && <SchedulerTab />}
      {tab === 'cache' && <CacheTab />}
      {tab === 'audit' && <AuditTab />}
      {!logs && !config && tab === 'scheduler' && (
        <div className="mt-6">
          <EmptyState text="logs and config are turned off" hint="heimdall.features.logs / heimdall.features.config (off in prod unless set)" />
        </div>
      )}
    </div>
  )
}
