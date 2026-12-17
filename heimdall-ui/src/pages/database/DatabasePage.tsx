import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { Button } from '../../components/ui/Button'
import { SectionTitle } from '../../components/ui/SectionTitle'
import { TabBar } from '../../components/ui/TabBar'
import { Footnote } from '../../components/ui/Text'
import { useFeature } from '../../hooks/useFeatures'
import { useTabs } from '../../hooks/useTabs'
import { formatCount } from '../../utils/format'
import { HibernateStats } from './components/HibernateStats'
import { SqlTable } from './components/SqlTable'
import { useDatabase } from './useDatabase'

const VIEWS = ['mostTime', 'slowest', 'mostFrequent'] as const

const VIEW_LABELS: Record<typeof VIEWS[number], string> = {
  mostTime: 'most time',
  slowest: 'slowest',
  mostFrequent: 'most frequent',
}

export function DatabasePage() {
  const { info, error, reload, clear } = useDatabase()
  const tabs = useTabs(VIEWS)
  const admin = useFeature('admin')

  if (error && !info) return <div className="p-6"><ErrorState text="could not load database statistics" detail={error} onRetry={reload} /></div>
  if (!info) return <div className="p-6"><LoadingState /></div>

  const rows = info[tabs.selected]

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-3 mb-5 flex-wrap">
        <SectionTitle as="h2" className="">Database</SectionTitle>
        <span className="font-mono text-xs text-gray-400">
          {info.statementsPerSecond} statements/s · {formatCount(info.statementsLastMinute)} last minute
        </span>
        {admin && <Button variant="secondary" onClick={clear} className="ml-auto">clear stats</Button>}
      </div>

      {info.hibernate
        ? <HibernateStats stats={info.hibernate} />
        : <p className="font-mono text-xs text-amber-400 mb-4">Hibernate statistics are off (quarkus.hibernate-orm.statistics=false)</p>}

      <TabBar tabs={VIEWS} state={tabs} label="statement views" render={view => VIEW_LABELS[view]} className="mb-3" />

      <div {...tabs.panelProps(tabs.selected)}>
        {rows.length === 0
          ? <EmptyState text="no statements yet" hint="SQL that Hibernate runs shows up here, normalized: values never appear" />
          : <SqlTable rows={rows} />}
      </div>
      <Footnote>
        {info.timed ? 'times measured per JDBC execution' : 'no timing yet (hibernate.session.events.auto is not SqlTimingListener)'}
        {' '}· N+1 queries show as warnings on the errors page
      </Footnote>
    </div>
  )
}
