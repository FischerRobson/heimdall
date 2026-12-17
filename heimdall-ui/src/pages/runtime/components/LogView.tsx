import { useEffect, useRef } from 'react'
import { useSelection } from '../../../hooks/useSelection'
import { LogEntry } from '../../../types/runtime'
import { LogLine } from './LogLine'

interface Props {
  entries: LogEntry[]
  follow: boolean
}

export function LogView({ entries, follow }: Props) {
  const open = useSelection<number>()
  const bottom = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (follow) bottom.current?.scrollIntoView({ block: 'nearest' })
  }, [entries, follow])

  return (
    <div className="bg-gray-950 border border-gray-800 rounded-lg p-2 h-[28rem] overflow-y-auto font-mono text-xs">
      {entries.map(entry => <LogLine key={entry.seq} entry={entry} open={open.isSelected(entry.seq)} onToggle={open.toggle} />)}
      <div ref={bottom} />
    </div>
  )
}
