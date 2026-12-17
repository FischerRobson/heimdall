import { ErrorState, LoadingState } from '../../components/PageState'
import { Button } from '../../components/ui/Button'
import { Checkbox } from '../../components/ui/Checkbox'
import { SearchInput } from '../../components/ui/SearchInput'
import { Table } from '../../components/ui/Table'
import { Footnote, Hint } from '../../components/ui/Text'
import { LoggerRow } from './components/LoggerRow'
import { useLoggers } from './useLoggers'

const MAX_ROWS = 500
const COLUMNS = [{ label: 'logger' }, { label: 'level' }, { label: 'effective' }, {}]

export function LoggersTab() {
  const loggers = useLoggers()
  const { canChange, shown, update } = loggers

  if (loggers.error && !loggers.loggers) return <ErrorState text="could not load loggers" detail={loggers.error} onRetry={loggers.reload} />
  if (!loggers.loggers) return <LoadingState />

  return (
    <div>
      <div className="flex flex-wrap items-center gap-2 mb-3">
        <SearchInput value={loggers.filter} onChange={loggers.setFilter} placeholder="logger name, e.g. com.example" label="filter loggers" className="w-72" />
        {loggers.canAdd && (
          <Button variant="info" caps={false} onClick={() => update(loggers.typed, 'DEBUG')}>set {loggers.typed} to DEBUG</Button>
        )}
        <Checkbox checked={loggers.onlyChanged} onChange={loggers.setOnlyChanged}>changed only</Checkbox>
        {!canChange && <span className="font-mono text-xs text-gray-600">read-only (heimdall.features.log-levels)</span>}
      </div>
      <div className="max-h-[28rem] overflow-y-auto">
        <Table columns={COLUMNS} stickyHead>
          {shown.slice(0, MAX_ROWS).map(logger => <LoggerRow key={logger.name} logger={logger} canChange={canChange} onUpdate={update} />)}
        </Table>
        {shown.length > MAX_ROWS && <Hint className="mt-2">showing {MAX_ROWS} of {shown.length} — narrow the filter</Hint>}
      </div>
      <Footnote>changes last until restart · levels below quarkus.log.min-level (DEBUG by default) are removed at build time</Footnote>
    </div>
  )
}
