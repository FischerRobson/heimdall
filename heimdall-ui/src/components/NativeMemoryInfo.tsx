import { Metrics } from '../types/metrics'

interface Props {
  data: Metrics
}

function Stat({ label, value, sub, warn }: { label: string, value: string, sub?: string, warn?: boolean }) {
  return (
    <div className="bg-gray-800 rounded-lg p-3">
      <p className={`text-xs font-mono mb-1 ${warn ? 'text-amber-400' : 'text-gray-400'}`}>{label}</p>
      <p className={`text-xl font-mono ${warn ? 'text-amber-400' : 'text-white'}`}>{value}</p>
      {sub && <p className="text-gray-600 text-xs font-mono mt-0.5">{sub}</p>}
    </div>
  )
}

/** Memory outside the heap, file descriptors and container limits: the usual suspects when the process is killed with heap to spare. */
export function NativeMemoryInfo({ data }: Props) {
  const pools = data.memoryPools
  const process = data.processInfo
  const container = data.containerLimits
  if (!pools || !process) return null

  const fdRatio = process.openFileDescriptors != null && process.maxFileDescriptors
    ? process.openFileDescriptors / process.maxFileDescriptors
    : 0
  const containerRatio = container?.memoryLimitMb && container.memoryUsedMb != null
    ? container.memoryUsedMb / container.memoryLimitMb
    : 0

  return (
    <div className="bg-gray-900 border border-gray-700 rounded-xl p-5">
      <h2 className="text-teal-400 font-mono text-xs tracking-widest uppercase mb-4">Off-heap &amp; process</h2>
      <div className="grid grid-cols-3 gap-3">
        <Stat label="Non-heap" value={`${pools.nonHeapUsedMb} MB`} sub={`${pools.nonHeapCommittedMb} MB committed`} />
        <Stat
          label="Metaspace"
          value={`${pools.metaspaceUsedMb} MB`}
          sub={pools.metaspaceMaxMb != null ? `max ${pools.metaspaceMaxMb} MB` : 'no max'}
        />
        <Stat label="Direct buffers" value={`${pools.directUsedMb} MB`} sub={`${pools.directCapacityMb} MB capacity`} />
        <Stat label="Classes" value={`${process.classesLoaded}`} sub={`${process.classesUnloaded} unloaded`} />
        {process.openFileDescriptors != null && (
          <Stat
            label="File descriptors"
            value={`${process.openFileDescriptors}`}
            sub={`of ${process.maxFileDescriptors}`}
            warn={fdRatio > 0.8}
          />
        )}
        {container?.source
          ? (
            <Stat
              label="Container"
              value={container.memoryLimitMb != null ? `${container.memoryLimitMb} MB` : 'no mem limit'}
              sub={[
                container.memoryUsedMb != null ? `${container.memoryUsedMb} MB used` : null,
                container.cpuLimit != null ? `${container.cpuLimit} cpu` : null,
              ].filter(Boolean).join(' · ')}
              warn={containerRatio > 0.9}
            />
          )
          : <Stat label="Container" value="–" sub="no cgroup limits" />}
      </div>
    </div>
  )
}
