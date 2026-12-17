import { ErrorGroup } from '../../../types/errors'
import { formatCount, simpleName } from '../../../utils/format'
import { ago } from '../../../utils/time'
import { ErrorGroupDetail } from './ErrorGroupDetail'

interface Props {
  group: ErrorGroup
  open: boolean
  onToggle: () => void
  now: number
}

export function ErrorGroupRow({ group, open, onToggle, now }: Props) {
  const warning = group.kind === 'warning'

  return (
    <tr className="border-t border-gray-800/70 align-top">
      <td className="py-1.5 pr-3">
        <button type="button" onClick={onToggle} aria-expanded={open} className="text-left w-full hover:bg-white/5 rounded px-1">
          {warning && <span className="text-amber-400 mr-2">warning</span>}
          <span className={warning ? 'text-amber-300' : 'text-rose-400'} title={group.type}>{simpleName(group.type)}</span>
          <span className="text-gray-500"> at </span>
          <span className="text-gray-200 break-all">{group.location}</span>
          {group.message && <div className="text-gray-500 truncate max-w-3xl">{group.message}</div>}
        </button>
        {open && <ErrorGroupDetail group={group} />}
      </td>
      <td className="py-1.5 pr-3 text-right text-gray-200">{formatCount(group.count)}</td>
      <td className={`py-1.5 pr-3 text-right ${group.lastMinute > 0 ? 'text-amber-400' : 'text-gray-600'}`}>{formatCount(group.lastMinute)}</td>
      <td className="py-1.5 pr-3 text-right text-gray-400" title={new Date(group.lastSeen).toLocaleString()}>{ago(group.lastSeen, now)}</td>
      <td className="py-1.5 text-right text-gray-600" title={new Date(group.firstSeen).toLocaleString()}>{ago(group.firstSeen, now)}</td>
    </tr>
  )
}
