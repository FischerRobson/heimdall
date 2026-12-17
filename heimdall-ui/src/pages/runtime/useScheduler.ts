import { useState } from 'react'
import { useResource } from '../../hooks/useResource'
import { ScheduledJob, SchedulerState } from '../../types/runtime'
import { postJson } from '../../utils/api'

export function useScheduler() {
  const { data, error, reload } = useResource<SchedulerState>('api/scheduler/jobs', { pollMs: 5000 })
  const [actionError, setActionError] = useState<string | null>(null)

  const toggle = (job: ScheduledJob) => {
    postJson(`api/scheduler/jobs/${encodeURIComponent(job.id)}/${job.paused ? 'resume' : 'pause'}`)
      .then(reload)
      .catch((err: Error) => setActionError(err.message))
  }

  return {
    jobs: data?.jobs ?? null,
    running: data?.running ?? true,
    canControl: data?.canControl ?? false,
    error: error ?? actionError,
    reload,
    toggle,
  }
}
