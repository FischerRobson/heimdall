import { EmptyState } from '../../components/PageState'
import { TopThreads } from '../../components/TopThreads'
import { PageHeader } from '../../components/ui/Page'
import { useFeature } from '../../hooks/useFeatures'
import { ThreadCpu } from '../../types/metrics'
import { ComparePanel } from './components/ComparePanel'
import { DumpActions } from './components/DumpActions'
import { DumpHistory } from './components/DumpHistory'
import { DumpSummary } from './components/DumpSummary'
import { ThreadList } from './components/ThreadList'
import { useThreadDumps } from './useThreadDumps'
import { VirtualThreads } from './VirtualThreads'

interface Props {
  topThreads?: ThreadCpu[] | null
}

export function ThreadDumpPage({ topThreads }: Props) {
  const admin = useFeature('admin')
  const agent = useFeature('agent')
  const dumps = useThreadDumps()
  const { dump, comparison } = dumps

  return (
    <div className="p-6 max-w-full">
      <TopThreads threads={topThreads} />
      <PageHeader
        title="Thread Dump"
        actions={<DumpActions dump={dump} capturing={dumps.capturing} onCapture={admin ? dumps.capture : undefined} />}
      />
      {dumps.error && (
        <div className="mb-4 font-mono text-xs text-red-400 border border-red-900 bg-red-950/40 rounded-lg px-3 py-2">{dumps.error}</div>
      )}
      <DumpHistory
        history={dumps.history}
        openId={dump?.id ?? null}
        baseId={dumps.compareBase?.id ?? null}
        onOpen={dumps.open}
        onCompare={dumps.toggleCompare}
      />
      {!dump && !dumps.capturing && (
        <EmptyState
          text="no dump captured yet"
          hint={admin ? 'capture a dump to see every thread, its state and stack; capture two to compare them' : 'an admin session can capture dumps'}
        />
      )}
      {dump && (
        <>
          {comparison && <ComparePanel base={comparison[0]} current={comparison[1]} />}
          <DumpSummary dump={dump} />
          <ThreadList key={dump.id} threads={dump.threads} />
        </>
      )}
      {agent && <VirtualThreads />}
    </div>
  )
}
