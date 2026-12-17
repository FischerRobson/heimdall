interface Props {
  used: number
  committed: number
  max: number | null
}

export function PoolUsageBar({ used, committed, max }: Props) {
  const scale = Math.max(max ?? 0, committed, used, 1)
  const title = `${used} MB used · ${committed} MB committed${max != null ? ` · max ${max} MB` : ''}`
  return (
    <div className="relative h-2 rounded bg-gray-800" title={title}>
      <div className="absolute h-2 rounded bg-gray-600/60" style={{ width: `${(committed / scale) * 100}%` }} />
      <div className="absolute h-2 rounded bg-green-400" style={{ width: `${(used / scale) * 100}%` }} />
    </div>
  )
}
