import { SectionTitle } from '../../../components/ui/SectionTitle'
import { Hint } from '../../../components/ui/Text'
import { HealthChange } from '../../../types/checks'
import { clockTime } from '../../../utils/time'

interface Props {
  history: HealthChange[]
}

export function HealthChanges({ history }: Props) {
  return (
    <>
      <SectionTitle>Changes</SectionTitle>
      {history.length === 0
        ? <Hint>no status changes since start</Hint>
        : (
          <table className="font-mono text-xs">
            <tbody>
              {history.map(change => (
                <tr key={`${change.timestamp}-${change.check}-${change.to}`}>
                  <td className="pr-4 py-0.5 text-gray-600">{clockTime(change.timestamp)}</td>
                  <td className="pr-4 py-0.5 text-gray-300">{change.check}</td>
                  <td className="py-0.5">
                    {change.from && <span className="text-gray-500">{change.from} → </span>}
                    <span className={change.to === 'UP' ? 'text-green-400' : 'text-red-400'}>{change.to}</span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
    </>
  )
}
