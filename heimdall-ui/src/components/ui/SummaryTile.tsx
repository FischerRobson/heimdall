import { ReactNode } from 'react'
import { ACCENT_TEXT, Accent } from './Card'
import { Panel } from './Panel'

interface Props {
  label: ReactNode
  value: ReactNode
  sub?: ReactNode
  accent?: Accent
}

export function SummaryTile({ label, value, sub, accent = 'gray' }: Props) {
  return (
    <Panel label={label}>
      <div className={`font-mono text-2xl font-medium ${ACCENT_TEXT[accent]}`}>{value}</div>
      {sub && <div className="font-mono text-gray-600 mt-1 truncate text-[9px]">{sub}</div>}
    </Panel>
  )
}
