import { AlertsResponse } from '../../types/alerts'
import { plural } from '../../utils/format'
import { Button } from '../ui/Button'

interface Props {
  alerts: AlertsResponse | null
  onOpen: () => void
}

export function AlertBadge({ alerts, onOpen }: Props) {
  const firing = alerts?.active.filter(alert => alert.status === 'firing') ?? []
  if (firing.length === 0) return null
  return (
    <Button variant="danger" size="xs" onClick={onOpen} title={firing.map(alert => alert.message).join('\n')}>
      {plural(firing.length, 'alert')} firing
    </Button>
  )
}
