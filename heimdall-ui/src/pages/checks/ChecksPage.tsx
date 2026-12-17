import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { UpDownBadge } from '../../components/ui/Badge'
import { Button } from '../../components/ui/Button'
import { ago } from '../../utils/time'
import { HealthChanges } from './components/HealthChanges'
import { HealthCheckCard } from './components/HealthCheckCard'
import { useChecks } from './useChecks'

export function ChecksPage() {
  const { info, error, reload, checkNow } = useChecks()

  if (error && !info) return <div className="p-6"><ErrorState text="could not load the health checks" detail={error} onRetry={reload} /></div>
  if (!info) return <div className="p-6"><LoadingState /></div>

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-3 mb-5">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500">Health checks</h2>
        <UpDownBadge status={info.status} />
        <span className="font-mono text-xs text-gray-600">read {ago(info.readAt)}</span>
        <Button onClick={checkNow} className="ml-auto">check now</Button>
      </div>
      {info.checks.length === 0
        ? <EmptyState text="no health checks" hint="checks the application registers with SmallRye Health (@Liveness, @Readiness, @Startup) show up here" />
        : (
          <div className="grid gap-3 mb-8 grid-cols-[repeat(auto-fill,minmax(280px,1fr))]">
            {info.checks.map(check => <HealthCheckCard key={check.name} check={check} />)}
          </div>
        )}
      <HealthChanges history={info.history} />
    </div>
  )
}
