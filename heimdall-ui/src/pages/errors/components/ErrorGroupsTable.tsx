import { useSelection } from '../../../hooks/useSelection'
import { ErrorGroup } from '../../../types/errors'
import { ErrorGroupRow } from './ErrorGroupRow'

interface Props {
  groups: readonly ErrorGroup[]
  now: number
}

export function ErrorGroupsTable({ groups, now }: Props) {
  const open = useSelection<string>()

  return (
    <table className="w-full font-mono text-xs">
      <thead>
        <tr className="text-gray-600 text-left">
          <th className="font-normal py-1">error</th>
          <th className="font-normal py-1 text-right">count</th>
          <th className="font-normal py-1 text-right" title="occurrences in the last 60 seconds">last min</th>
          <th className="font-normal py-1 text-right">last seen</th>
          <th className="font-normal py-1 text-right">first seen</th>
        </tr>
      </thead>
      <tbody>
        {groups.map(group => (
          <ErrorGroupRow key={group.id} group={group} open={open.isSelected(group.id)} onToggle={() => open.toggle(group.id)} now={now} />
        ))}
      </tbody>
    </table>
  )
}
