import { useState } from 'react'
import { Disclosure } from '../../../components/ui/Disclosure'
import { ProgressBar } from '../../../components/ui/ProgressBar'
import { ConnectionInfo } from '../../../types/connections'
import { quickStats, techIcon, usage } from '../connectionStats'
import { ConnectionDetail } from './ConnectionDetail'
import { QuickStats } from './QuickStats'
import { StatusPill } from './StatusPill'

interface Props {
  connection: ConnectionInfo
}

export function ConnectionCard({ connection }: Props) {
  const [open, setOpen] = useState(false)
  const tech = techIcon(connection.technology)
  const stats = quickStats(connection)
  const bar = usage(connection)

  const header = (
    <>
      <div className={`w-9 h-9 rounded-lg flex items-center justify-center text-lg shrink-0 ${tech.bg}`}>{tech.icon}</div>
      <div className="flex-1 min-w-0">
        <div className="font-mono text-sm font-medium text-gray-100">{connection.name}</div>
        <div className="font-mono text-xs text-gray-500 mt-0.5">{connection.technology}</div>
        {connection.host && <div className="font-mono text-xs text-gray-700 mt-0.5">{connection.host}</div>}
      </div>
      <div className="flex flex-col items-end gap-1.5 shrink-0">
        <StatusPill status={connection.status} />
        <div className="font-mono text-gray-600 uppercase tracking-widest text-[9px]">{connection.type}</div>
      </div>
    </>
  )

  const preview = (
    <>
      {bar && (
        <div className="px-4 pb-2">
          <div className="flex justify-between font-mono mb-1 text-[9px] text-gray-500">
            <span>{bar.label}</span>
            <span>{bar.detail}</span>
          </div>
          <ProgressBar percent={bar.percent} color={bar.color} size="xs" label={bar.label} />
        </div>
      )}
      <QuickStats stats={stats} />
    </>
  )

  return (
    <Disclosure
      open={open}
      onToggle={() => setOpen(!open)}
      header={header}
      preview={preview}
      className={`rounded-xl bg-gray-900 ${open ? 'border-gray-600' : 'border-gray-800'}`}
      headerClassName="px-4 py-3"
    >
      <ConnectionDetail connection={connection} stats={stats} />
    </Disclosure>
  )
}
