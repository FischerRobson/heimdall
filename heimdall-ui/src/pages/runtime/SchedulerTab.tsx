import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { Table } from '../../components/ui/Table'
import { Footnote } from '../../components/ui/Text'
import { JobRow } from './components/JobRow'
import { useScheduler } from './useScheduler'

const COLUMNS = [{ label: 'job' }, { label: 'last run' }, { label: 'next run' }, {}]

export function SchedulerTab() {
  const { jobs, running, canControl, error, reload, toggle } = useScheduler()

  if (error && !jobs) return <ErrorState text="could not load the scheduled jobs" detail={error} onRetry={reload} />
  if (!jobs) return <LoadingState />
  if (jobs.length === 0) return <EmptyState text="no scheduled jobs" hint="@Scheduled methods of the application show up here" />

  return (
    <div>
      {!running && <p className="mb-3 font-mono text-xs text-amber-400">the scheduler itself is paused</p>}
      <Table columns={COLUMNS}>
        {jobs.map(job => <JobRow key={job.id} job={job} canControl={canControl} onToggle={toggle} />)}
      </Table>
      <Footnote>
        pausing lasts until restart · Quarkus can&apos;t run a @Scheduled job on demand
        {!canControl && ' · read-only (heimdall.features.scheduler-control)'}
      </Footnote>
    </div>
  )
}
