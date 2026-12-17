import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { SectionTitle } from '../../components/ui/SectionTitle'
import { useResource } from '../../hooks/useResource'
import { PodsInfo } from '../../types/kubernetes'
import { PodCard } from './components/PodCard'

export function KubernetesPage() {
  const { data: info, error, reload } = useResource<PodsInfo>('api/kubernetes/pods', { pollMs: 10000 })

  if (error && !info) return <div className="p-6"><ErrorState text="could not load the pods" detail={error} onRetry={reload} /></div>
  if (!info) return <div className="p-6"><LoadingState /></div>
  if (!info.available) return <div className="p-6"><ErrorState text="Kubernetes can't be reached" detail={info.error} onRetry={reload} /></div>

  const pods = info.pods ?? []

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-3 mb-4">
        <SectionTitle as="h2" className="">Kubernetes</SectionTitle>
        <span className="font-mono text-xs text-gray-500">namespace {info.namespace}{info.selector ? ` · ${info.selector}` : ' · this pod'}</span>
      </div>
      {pods.length === 0 && <EmptyState text="no pods" hint="set heimdall.kubernetes.selector to watch more than this application's own pod" />}
      <div className="grid gap-4">
        {pods.map(pod => <PodCard key={pod.name} pod={pod} />)}
      </div>
    </div>
  )
}
