import { ThreadInfo as ThreadInfoType } from '../types/metrics'
import { Card } from './ui/Card'
import { StatGrid, StatTile } from './ui/StatTile'

interface Props {
  data: ThreadInfoType
}

export function ThreadInfo({ data }: Props) {
  return (
    <Card title="Threads" accent="purple">
      <StatGrid columns={3}>
        <StatTile label="Active" value={data.threadCount} />
        <StatTile label="Peak" value={data.threadPeak} />
        <StatTile label="Blocked" value={data.threadBlocked} tone={data.threadBlocked > 0 ? 'danger' : 'default'} />
        <StatTile label="Waiting" value={data.threadWaiting} />
        <StatTile label="Timed Waiting" value={data.threadTimedWaiting} />
      </StatGrid>
    </Card>
  )
}
