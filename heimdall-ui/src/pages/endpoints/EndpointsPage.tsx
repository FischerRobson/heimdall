import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { Button } from '../../components/ui/Button'
import { Page } from '../../components/ui/Page'
import { useFeature } from '../../hooks/useFeatures'
import { EndpointsTable } from './components/EndpointsTable'
import { useEndpoints } from './useEndpoints'

export function EndpointsPage() {
  const admin = useFeature('admin')
  const { endpoints, error, reload, reset } = useEndpoints()

  if (error && !endpoints) return <ErrorState text="could not load endpoint stats" detail={error} onRetry={reload} />
  if (!endpoints) return <LoadingState />

  const actions = admin && <Button onClick={reset} disabled={endpoints.length === 0}>clear stats</Button>

  return (
    <Page title="Endpoints" actions={actions}>
      {endpoints.length === 0
        ? <EmptyState text="no requests yet" hint="every endpoint of the application shows up here once it is called" />
        : <EndpointsTable endpoints={endpoints} />}
    </Page>
  )
}
