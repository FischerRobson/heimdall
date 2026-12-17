import { lazy, Suspense } from 'react'
import { Metrics, SnapshotEntry } from '../../types/metrics'
import { ErrorState, LoadingState } from '../PageState'
import { DashboardPage } from '../../pages/dashboard/DashboardPage'
import { BeanGraph } from '../../hooks/useBeanGraph'
import { Page } from '../../navigation'
import { AlertsResponse } from '../../types/alerts'

const BeansPage = lazy(() => import('../../pages/beans/BeansPage').then(m => ({ default: m.BeansPage })))
const DockerPage = lazy(() => import('../../pages/docker/DockerPage').then(m => ({ default: m.DockerPage })))
const TracePage = lazy(() => import('../../pages/trace/TracePage').then(m => ({ default: m.TracePage })))
const ConnectionsPage = lazy(() => import('../../pages/connections/ConnectionsPage').then(m => ({ default: m.ConnectionsPage })))
const EndpointsPage = lazy(() => import('../../pages/endpoints/EndpointsPage').then(m => ({ default: m.EndpointsPage })))
const MemoryPage = lazy(() => import('../../pages/memory/MemoryPage').then(m => ({ default: m.MemoryPage })))
const RuntimePage = lazy(() => import('../../pages/runtime/RuntimePage').then(m => ({ default: m.RuntimePage })))
const DiagnosticsPage = lazy(() => import('../../pages/diagnostics/DiagnosticsPage').then(m => ({ default: m.DiagnosticsPage })))
const JvmsPage = lazy(() => import('../../pages/jvms/JvmsPage').then(m => ({ default: m.JvmsPage })))
const InstancesPage = lazy(() => import('../../pages/instances/InstancesPage').then(m => ({ default: m.InstancesPage })))
const KubernetesPage = lazy(() => import('../../pages/kubernetes/KubernetesPage').then(m => ({ default: m.KubernetesPage })))
const ChecksPage = lazy(() => import('../../pages/checks/ChecksPage').then(m => ({ default: m.ChecksPage })))
const DatabasePage = lazy(() => import('../../pages/database/DatabasePage').then(m => ({ default: m.DatabasePage })))
const ErrorsPage = lazy(() => import('../../pages/errors/ErrorsPage').then(m => ({ default: m.ErrorsPage })))
const AlertsPage = lazy(() => import('../../pages/alerts/AlertsPage').then(m => ({ default: m.AlertsPage })))
const AppMetricsPage = lazy(() => import('../../pages/appmetrics/AppMetricsPage').then(m => ({ default: m.AppMetricsPage })))
const ProfilingPage = lazy(() => import('../../pages/profiling/ProfilingPage').then(m => ({ default: m.ProfilingPage })))
const ThreadDumpPage = lazy(() => import('../../pages/threads/ThreadDumpPage').then(m => ({ default: m.ThreadDumpPage })))

interface Props {
  page: Page
  metrics: Metrics | null
  history: SnapshotEntry[]
  connected: boolean
  alerts: AlertsResponse | null
  jfr: boolean
  beans: BeanGraph
  onSourceChanged: () => void
}

function BeansContent({ graph, failed }: BeanGraph) {
  if (graph) return <BeansPage data={graph} />
  return failed ? <ErrorState text="could not load the bean graph — retrying" /> : <LoadingState />
}

export function PageContent({ page, metrics, history, connected, alerts, jfr, beans, onSourceChanged }: Props) {
  if (page === 'dashboard') {
    if (metrics) return <DashboardPage metrics={metrics} history={history} />
    return connected ? <LoadingState text="waiting for the first metrics…" /> : <ErrorState text="backend not reachable — retrying" />
  }

  return (
    <Suspense fallback={<LoadingState />}>
      {page === 'docker' && <DockerPage />}
      {page === 'beans' && <BeansContent {...beans} />}
      {page === 'trace' && <TracePage />}
      {page === 'endpoints' && <EndpointsPage />}
      {page === 'errors' && <ErrorsPage />}
      {page === 'database' && <DatabasePage />}
      {page === 'checks' && <ChecksPage />}
      {page === 'instances' && <InstancesPage />}
      {page === 'jvms' && <JvmsPage onConnected={onSourceChanged} />}
      {page === 'kubernetes' && <KubernetesPage />}
      {page === 'alerts' && <AlertsPage data={alerts} />}
      {page === 'conns' && <ConnectionsPage />}
      {page === 'threads' && <ThreadDumpPage topThreads={metrics?.topThreads} />}
      {page === 'memory' && <MemoryPage metrics={metrics} />}
      {page === 'runtime' && <RuntimePage />}
      {page === 'metrics' && <AppMetricsPage />}
      {page === 'diagnostics' && <DiagnosticsPage />}
      {page === 'profiling' && jfr && <ProfilingPage />}
    </Suspense>
  )
}
