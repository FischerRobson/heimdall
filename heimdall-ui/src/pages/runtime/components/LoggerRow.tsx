import { TableRow } from '../../../components/ui/Table'
import { LoggerView } from '../../../types/runtime'

const LEVELS = ['TRACE', 'DEBUG', 'INFO', 'WARN', 'ERROR', 'OFF']

interface Props {
  logger: LoggerView
  canChange: boolean
  onUpdate: (name: string, level: string | null) => void
}

export function LoggerRow({ logger, canChange, onUpdate }: Props) {
  return (
    <TableRow>
      <td className={`py-1 pr-3 break-all ${logger.changed ? 'text-sky-300' : 'text-gray-300'}`}>{logger.name}</td>
      <td className="py-1 pr-3">
        <select
          disabled={!canChange}
          value={logger.level ?? ''}
          aria-label={`level of ${logger.name}`}
          onChange={e => onUpdate(logger.name, e.target.value || null)}
          className="bg-gray-900 border border-gray-700 rounded px-1 py-0.5 text-gray-200 disabled:opacity-50"
        >
          <option value="">(as configured)</option>
          {LEVELS.map(level => <option key={level} value={level}>{level}</option>)}
        </select>
      </td>
      <td className="py-1 pr-3 text-gray-500">{logger.effectiveLevel}</td>
      <td className="py-1 text-right">
        {logger.changed && canChange && (
          <button type="button" onClick={() => onUpdate(logger.name, null)} className="text-gray-500 hover:text-gray-200" title="back to the level it had before">
            reset
          </button>
        )}
      </td>
    </TableRow>
  )
}
