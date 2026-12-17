import { GroupHeader } from '../../../components/ui/GroupHeader'
import { ConnectionInfo } from '../../../types/connections'
import { plural } from '../../../utils/format'
import { TYPE_LABELS } from '../connectionStats'
import { ConnectionCard } from './ConnectionCard'

interface Props {
  type: string
  connections: ConnectionInfo[]
}

export function TypeSection({ type, connections }: Props) {
  return (
    <div className="mb-6">
      <GroupHeader title={TYPE_LABELS[type] ?? type} count={plural(connections.length, 'connection')} />
      <div className="grid grid-cols-2 gap-3">
        {connections.map((connection, index) => (
          <ConnectionCard key={`${connection.technology}-${connection.name}-${index}`} connection={connection} />
        ))}
      </div>
    </div>
  )
}
