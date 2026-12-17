import { ProgressBar } from '../../../components/ui/ProgressBar'
import { DockerContainer } from '../../../types/docker'
import { roleTone } from '../../../utils/colors'
import { formatBytes, formatMemory } from '../../../utils/format'

interface Props {
  container: DockerContainer
}

function Stat({ label, value, className = 'text-gray-200' }: { label: string, value: string, className?: string }) {
  return (
    <div className="bg-gray-950 rounded-md p-2">
      <div className="font-mono text-gray-500 uppercase tracking-wide mb-1 text-[8px]">{label}</div>
      <div className={`font-mono text-xs ${className}`}>{value}</div>
    </div>
  )
}

function Meter({ label, detail, percent, color }: { label: string, detail: string, percent: number, color: string }) {
  return (
    <div>
      <div className="flex justify-between font-mono mb-1 text-[9px] text-gray-500">
        <span>{label}</span>
        <span>{detail}</span>
      </div>
      <ProgressBar percent={percent} color={color} label={label} size="xs" />
    </div>
  )
}

export function ContainerCard({ container }: Props) {
  const role = container.role?.toLowerCase() ?? 'unknown'
  const tone = roleTone(role)
  const { stats } = container

  return (
    <div className={`bg-gray-900 border border-gray-700 border-t-2 ${tone.border} rounded-xl p-4 relative overflow-hidden`}>
      <div className="flex items-start justify-between mb-3">
        <div>
          <div className="font-mono text-sm font-medium text-gray-100">{container.name}</div>
          <div className="font-mono text-xs text-gray-600 mt-0.5 truncate max-w-48">{container.image}</div>
          <div className="font-mono text-xs text-gray-700 mt-0.5">{container.shortId}</div>
        </div>
        <span className={`font-mono text-xs px-2 py-1 rounded tracking-widest uppercase border ${tone.text} ${tone.soft} ${tone.border}`}>{role}</span>
      </div>
      <div className="grid grid-cols-4 gap-2 mb-3">
        <Stat label="CPU" value={`${stats.cpuPercent}%`} className="text-blue-400" />
        <Stat label="Memory" value={`${stats.memoryPercent}%`} className="text-green-400" />
        <Stat label="Net In" value={formatBytes(stats.networkIn)} />
        <Stat label="Net Out" value={formatBytes(stats.networkOut)} />
      </div>
      <div className="flex flex-col gap-2 mb-3">
        <Meter label="CPU" detail={`${stats.cpuPercent}%`} percent={stats.cpuPercent} color="bg-blue-400" />
        <Meter label="Memory" detail={`${formatMemory(stats.memoryUsed)} / ${formatMemory(stats.memoryLimit)}`} percent={stats.memoryPercent} color="bg-green-400" />
      </div>
      <div className="flex items-center justify-between pt-2 border-t border-gray-800">
        <div className="flex gap-3">
          <span className="font-mono text-[9px] text-gray-500">disk read <span className="text-gray-400">{formatBytes(stats.blockRead)}</span></span>
          <span className="font-mono text-[9px] text-gray-500">disk write <span className="text-gray-400">{formatBytes(stats.blockWrite)}</span></span>
        </div>
        <div className="flex items-center gap-1.5">
          <div className="w-1.5 h-1.5 rounded-full bg-green-400" />
          <span className="font-mono text-green-400 text-[9px]">{container.status}</span>
        </div>
      </div>
    </div>
  )
}
