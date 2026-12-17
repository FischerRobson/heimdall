import { MonitoredSource } from '../../../types/standalone'

interface Props {
  source: MonitoredSource
}

export function SourceBanner({ source }: Props) {
  return (
    <div className="font-mono text-xs mb-4 text-gray-400">
      watching <span className="text-gray-200">{source.name}</span>
      {source.connected
        ? <span className="text-green-400"> · connected</span>
        : <span className="text-amber-400"> · {source.error ?? 'not connected'}</span>}
      {source.dashboardUrl && (
        <div className="mt-2 p-2 rounded border border-sky-800 bg-sky-950/30 text-sky-200">
          This JVM runs Heimdall: its own dashboard has everything (requests, beans, logs…).{' '}
          <a href={source.dashboardUrl} target="_blank" rel="noopener noreferrer" className="underline">open it ↗</a>
        </div>
      )}
    </div>
  )
}
