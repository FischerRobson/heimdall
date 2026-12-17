import { dashboardUrl } from '../../pages/instances/hub'
import { InstanceSummary } from '../../types/hub'

interface Props {
  instances: InstanceSummary[]
}

export function InstancePicker({ instances }: Props) {
  if (instances.length === 0) return null

  const open = (name: string) => {
    const target = instances.find(instance => instance.name === name)
    if (target) window.open(dashboardUrl(target), '_blank', 'noopener,noreferrer')
  }

  return (
    <select
      aria-label="open another instance"
      value=""
      onChange={e => open(e.target.value)}
      className="font-mono text-xs bg-gray-900 border border-gray-700 text-gray-400 rounded px-1 py-0.5"
    >
      <option value="">instances ({instances.length})…</option>
      {instances.map(instance => <option key={instance.name} value={instance.name}>{instance.name} · {instance.status}</option>)}
    </select>
  )
}
