const STATUS_STYLES: Record<string, { pill: string, dot: string }> = {
  UP: { pill: 'bg-green-950 text-green-400 border-green-900', dot: 'bg-green-400' },
  DEGRADED: { pill: 'bg-amber-950 text-amber-400 border-amber-900', dot: 'bg-amber-400' },
  DOWN: { pill: 'bg-red-950 text-red-400 border-red-900', dot: 'bg-red-400' },
  UNKNOWN: { pill: 'bg-gray-900 text-gray-500 border-gray-800', dot: 'bg-gray-500' },
}

interface Props {
  status: string
}

export function StatusPill({ status }: Props) {
  const style = STATUS_STYLES[status.toUpperCase()] ?? STATUS_STYLES.UNKNOWN
  return (
    <div className={`flex items-center gap-1.5 font-mono text-xs px-2 py-0.5 rounded-full border ${style.pill}`}>
      <div className={`w-1.5 h-1.5 rounded-full ${style.dot}`} />
      {status}
    </div>
  )
}
