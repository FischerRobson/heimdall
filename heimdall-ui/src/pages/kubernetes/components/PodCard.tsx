import { Pod } from '../../../types/kubernetes'
import { ContainerDetail } from './ContainerDetail'
import { PodEvents } from './PodEvents'

interface Props {
  pod: Pod
}

export function PodCard({ pod }: Props) {
  const restarted = pod.restarts > 0

  return (
    <div className={`bg-gray-900 border rounded-lg p-4 ${restarted ? 'border-amber-900' : 'border-gray-800'}`}>
      <div className="flex items-center gap-3 mb-2 flex-wrap font-mono text-xs">
        <span className="text-sm text-gray-200">{pod.name}</span>
        {pod.self && <span className="text-sky-300">this pod</span>}
        <span className={pod.phase === 'Running' ? 'text-green-400' : 'text-amber-400'}>{pod.phase}</span>
        <span className="text-gray-500">node {pod.node ?? '–'} · {pod.podIp ?? 'no ip'}</span>
        <span className={`ml-auto ${restarted ? 'text-amber-400' : 'text-gray-500'}`}>{pod.restarts} restarts</span>
      </div>
      {pod.containers.map(container => <ContainerDetail key={container.name} container={container} />)}
      <PodEvents events={pod.events} />
    </div>
  )
}
