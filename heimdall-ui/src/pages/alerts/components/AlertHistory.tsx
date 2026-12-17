import { SectionTitle } from '../../../components/ui/SectionTitle'
import { Hint } from '../../../components/ui/Text'
import { Alert } from '../../../types/alerts'

interface Props {
  history: Alert[]
  onClear?: () => void
}

function lastedSeconds(alert: Alert) {
  return Math.max(1, Math.round((alert.resolvedAt - alert.firedAt) / 1000))
}

export function AlertHistory({ history, onClear }: Props) {
  const clear = history.length > 0 && onClear && (
    <button type="button" onClick={onClear} className="font-mono text-xs text-gray-600 hover:text-gray-300">clear</button>
  )

  return (
    <section>
      <SectionTitle actions={clear}>History</SectionTitle>
      {history.length === 0
        ? <Hint>no alert has fired yet</Hint>
        : (
          <ul className="font-mono text-xs space-y-1">
            {history.map(alert => (
              <li key={`${alert.id}-${alert.resolvedAt}`} className="border-t border-gray-800/70 pt-1">
                <div className="text-gray-300">{alert.message}</div>
                <div className="text-gray-600">fired {new Date(alert.firedAt).toLocaleString()} · lasted {lastedSeconds(alert)}s</div>
              </li>
            ))}
          </ul>
        )}
    </section>
  )
}
