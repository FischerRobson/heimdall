import { GarbageCollectorInfo as GarbageCollectorInfoType } from '../types/metrics'
import { Card } from './ui/Card'

interface Props {
  data: GarbageCollectorInfoType
}

export function GarbageCollectorInfo({ data }: Props) {
  return (
    <Card title="Garbage Collection" accent="amber">
      <div className="flex flex-col gap-3">
        {data.garbageCollectorList.map(gc => (
          <div key={gc.name} className="bg-gray-800 rounded-lg p-3 flex items-center justify-between">
            <div>
              <p className="text-white text-sm font-mono">{gc.name}</p>
              <p className="text-gray-400 text-xs font-mono mt-1">{gc.collectionCount} collections</p>
            </div>
            <div className="text-right">
              <p className="text-amber-400 text-lg font-mono">{gc.collectionTime}<span className="text-gray-500 text-xs ml-1">ms</span></p>
              <p className="text-gray-500 text-xs font-mono">total time</p>
            </div>
          </div>
        ))}
      </div>
    </Card>
  )
}
