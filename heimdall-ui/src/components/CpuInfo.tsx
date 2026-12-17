import { CpuInfo as CpuInfoType } from '../types/metrics'
import { Card } from './ui/Card'
import { UsageBar } from './ui/ProgressBar'
import { StatGrid, StatTile } from './ui/StatTile'

interface Props {
  data: CpuInfoType
}

export function CpuInfo({ data }: Props) {
  return (
    <Card title="CPU" accent="blue">
      <StatGrid className="mb-4">
        <StatTile label="Process Load" value={data.processCpuLoad} unit="%" />
        <StatTile label="System Load" value={data.systemCpuLoad} unit="%" />
        <StatTile label="Processors" value={data.availableProcessors} />
        <StatTile label="Total RAM" value={data.totalMemorySize} unit="MB" />
      </StatGrid>
      <UsageBar label="System CPU" percent={data.systemCpuLoad} color="bg-blue-400" />
    </Card>
  )
}
