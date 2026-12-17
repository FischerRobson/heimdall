import { useCallback, useContext } from 'react'
import { BifrostLoader } from './components/BifrostLoader'
import { JvmInfo } from './components/JvmInfo'
import { AccessChip } from './components/layout/AccessChip'
import { AlertBadge } from './components/layout/AlertBadge'
import { DisconnectBanner } from './components/layout/DisconnectBanner'
import { Header } from './components/layout/Header'
import { HeaderChip } from './components/layout/HeaderChip'
import { InstancePicker } from './components/layout/InstancePicker'
import { NavBar } from './components/layout/NavBar'
import { PageContent } from './components/layout/PageContent'
import { ThemeToggle } from './components/layout/ThemeToggle'
import { useAlerts } from './hooks/useAlerts'
import { useBeanGraph } from './hooks/useBeanGraph'
import { FeaturesContext, useFeature } from './hooks/useFeatures'
import { useHashPage } from './hooks/useHashPage'
import { useLiveMetrics } from './hooks/useLiveMetrics'
import { useModules } from './hooks/useModules'
import { useRemoteSource } from './hooks/useRemoteSource'
import { useTheme } from './hooks/useTheme'
import { isVisible, Page, PAGES } from './navigation'

export function App() {
  const { metrics, history, connected, settled } = useLiveMetrics()
  const [page, setPage] = useHashPage(PAGES, 'dashboard')
  const [theme, toggleTheme] = useTheme()
  const alerts = useAlerts()
  const beans = useBeanGraph()
  const modules = useModules()
  const flags = useContext(FeaturesContext)
  const agent = useFeature('agent')
  const admin = useFeature('admin')
  const jfr = useFeature('jfr')

  const showJvmsWhenIdle = useCallback(() => {
    if (page === 'dashboard') setPage('jvms')
  }, [page, setPage])
  const remote = useRemoteSource(agent, showJvmsWhenIdle)

  const visible = (candidate: Page) => isVisible(candidate, {
    agent,
    jfr,
    database: modules.database,
    checks: modules.checks,
    kubernetes: modules.kubernetes,
    instances: modules.instances.length > 0,
    flags,
  })

  if (!metrics && !settled) return <BifrostLoader />

  return (
    <div className="min-h-screen bg-gray-950 p-6">
      {settled && !connected && <DisconnectBanner />}
      <div className="max-w-5xl mx-auto">
        <Header connected={connected}>
          <AlertBadge alerts={alerts} onOpen={() => setPage('alerts')} />
          <InstancePicker instances={modules.instances} />
          {remote.name && <HeaderChip tone="sky" title="heimdall-standalone: this JVM is read over JMX">remote · {remote.name}</HeaderChip>}
          <AccessChip admin={admin} />
          <ThemeToggle theme={theme} onToggle={toggleTheme} />
          {metrics && <JvmInfo data={metrics.jvmInfo} />}
        </Header>
        <NavBar current={page} visible={visible} onSelect={setPage} />
        <PageContent
          page={page}
          metrics={metrics}
          history={history}
          connected={connected}
          alerts={alerts}
          jfr={jfr}
          beans={beans}
          onSourceChanged={remote.reload}
        />
      </div>
    </div>
  )
}
