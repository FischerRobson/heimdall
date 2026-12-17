import { PodContainer } from '../../../types/kubernetes'
import { resources } from '../resources'

interface Props {
  container: PodContainer
}

export function ContainerDetail({ container }: Props) {
  return (
    <div className="font-mono text-xs border-t border-gray-800 pt-2 mt-2 grid gap-1">
      <div>
        <span className="text-gray-300">{container.name}</span> <span className="text-gray-600">{container.image}</span>
        <span className={`ml-2 ${container.ready ? 'text-green-400' : 'text-amber-400'}`}>{container.ready ? 'ready' : 'not ready'}</span>
        <span className="ml-2 text-gray-500">{container.state}</span>
      </div>
      {container.lastTermination && <div className="text-rose-300">last ended: {container.lastTermination}</div>}
      <div className="text-gray-500">requests {resources(container.requests)} · limits {resources(container.limits)}</div>
      {Object.entries(container.probes).map(([kind, how]) => <div key={kind} className="text-gray-500">{kind}: {how}</div>)}
    </div>
  )
}
