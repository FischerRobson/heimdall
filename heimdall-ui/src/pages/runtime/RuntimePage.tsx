import { ReactNode } from 'react'
import { EmptyState } from '../../components/PageState'
import { SectionTitle } from '../../components/ui/SectionTitle'
import { TabBar } from '../../components/ui/TabBar'
import { useTabs } from '../../hooks/useTabs'
import { AuditTab } from './AuditTab'
import { CacheTab } from './CacheTab'
import { ConfigTab } from './ConfigTab'
import { LoggersTab } from './LoggersTab'
import { LogsTab } from './LogsTab'
import { SchedulerTab } from './SchedulerTab'
import { RuntimeTab, useRuntimeTabs } from './useRuntimeTabs'

const PANELS: Record<RuntimeTab, () => ReactNode> = {
  logs: () => <LogsTab />,
  loggers: () => <LoggersTab />,
  config: () => <ConfigTab />,
  scheduler: () => <SchedulerTab />,
  cache: () => <CacheTab />,
  audit: () => <AuditTab />,
}

export function RuntimePage() {
  const { tabs, logsAndConfigOff } = useRuntimeTabs()
  const state = useTabs(tabs)

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-2 mb-5">
        <SectionTitle as="h2" className="mr-3">Runtime</SectionTitle>
        <TabBar tabs={tabs} state={state} label="runtime sections" className="" />
      </div>
      <div {...state.panelProps(state.selected)}>{PANELS[state.selected]()}</div>
      {logsAndConfigOff && state.selected === 'scheduler' && (
        <div className="mt-6">
          <EmptyState text="logs and config are turned off" hint="heimdall.features.logs / heimdall.features.config (off in prod unless set)" />
        </div>
      )}
    </div>
  )
}
