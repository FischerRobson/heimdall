import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { Button } from '../../components/ui/Button'
import { SearchInput } from '../../components/ui/SearchInput'
import { useFeature } from '../../hooks/useFeatures'
import { formatCount } from '../../utils/format'
import { ErrorGroupsTable } from './components/ErrorGroupsTable'
import { useErrors } from './useErrors'

export function ErrorsPage() {
  const admin = useFeature('admin')
  const { groups, shown, query, setQuery, error, reload, now, clear } = useErrors()

  if (error && !groups) return <div className="p-6"><ErrorState text="could not load errors" detail={error} onRetry={reload} /></div>
  if (!groups) return <div className="p-6"><LoadingState /></div>

  const total = groups.reduce((sum, group) => sum + group.count, 0)

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-3 mb-5 flex-wrap">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500">Errors</h2>
        <span className="font-mono text-xs text-gray-600">{groups.length} kinds · {formatCount(total)} occurrences</span>
        <SearchInput value={query} onChange={setQuery} placeholder="filter..." label="filter errors" className="ml-auto w-56" />
        {admin && <Button onClick={clear} disabled={groups.length === 0}>clear</Button>}
      </div>
      {groups.length === 0
        ? <EmptyState text="no errors" hint="5xx responses, exceptions out of monitored beans and ERROR logs with an exception show up here, grouped" />
        : <ErrorGroupsTable groups={shown} now={now} />}
      <p className="mt-3 font-mono text-gray-600 text-[10px]">
        grouped by exception type and the first application frame · one exception seen by a bean, its trace and a log line counts once · messages masked · up to 200 kinds kept
      </p>
    </div>
  )
}
