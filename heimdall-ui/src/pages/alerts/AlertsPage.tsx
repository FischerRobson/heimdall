import { LoadingState } from '../../components/PageState'
import { Button } from '../../components/ui/Button'
import { useFeature } from '../../hooks/useFeatures'
import { AlertsResponse } from '../../types/alerts'
import { deleteJson } from '../../utils/api'
import { ActiveAlerts } from './components/ActiveAlerts'
import { AlertHistory } from './components/AlertHistory'
import { AlertRules } from './components/AlertRules'
import { useNotificationToggle } from './useNotificationToggle'

interface Props {
  data: AlertsResponse | null
}

function clearHistory() {
  deleteJson('api/alerts/history').catch(() => undefined)
}

export function AlertsPage({ data }: Props) {
  const admin = useFeature('admin')
  const notifications = useNotificationToggle()

  if (!data) return <div className="p-6"><LoadingState /></div>

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-3 mb-5 flex-wrap">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500">Alerts</h2>
        {!data.enabled && <span className="font-mono text-xs text-amber-400">turned off (heimdall.alert.enabled=false)</span>}
        <span className="font-mono text-xs text-gray-600">
          webhook {data.webhook ? 'configured' : 'not configured (heimdall.alert.webhook.url)'}
        </span>
        <Button
          onClick={notifications.toggle}
          aria-pressed={notifications.enabled}
          className="ml-auto"
          title="a browser notification when an alert fires, while this tab is open"
        >
          {notifications.enabled ? 'notifications on' : 'notify me'}
        </Button>
      </div>
      {notifications.denied && <p className="font-mono text-xs text-amber-400 mb-3">the browser didn&apos;t allow notifications</p>}
      <section className="mb-8">
        <ActiveAlerts alerts={data.active} now={Date.now()} />
      </section>
      <div className="grid grid-cols-2 gap-6">
        <AlertHistory history={data.history} onClear={admin ? clearHistory : undefined} />
        <AlertRules rules={data.rules} />
      </div>
    </div>
  )
}
