import { apiUrl } from '../../utils/api'
import { ButtonLink } from '../ui/Button'
import { HeaderChip } from './HeaderChip'

interface Props {
  admin: boolean
}

export function AccessChip({ admin }: Props) {
  if (!admin) return <HeaderChip tone="gray" title="logged in with heimdall.auth.read-token: no actions">read-only</HeaderChip>
  return (
    <ButtonLink
      variant="warning"
      size="xs"
      href={apiUrl('api/incident')}
      title="download everything Heimdall knows right now (metrics, threads, traces, errors, alerts, events, logs and config when on) as one zip"
    >
      incident bundle
    </ButtonLink>
  )
}
