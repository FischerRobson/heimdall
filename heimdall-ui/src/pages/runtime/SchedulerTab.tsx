import { useCallback, useEffect, useState } from 'react'
import { ScheduledJob } from '../../types/runtime'
import { apiUrl } from '../../utils/api'
import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'

const REFRESH_MS = 5000

function when(iso: string | null) {
  if (!iso) return '–'
  const date = new Date(iso)
  const seconds = Math.round((date.getTime() - Date.now()) / 1000)
  const rel = Math.abs(seconds) < 60 ? `${Math.abs(seconds)}s` : `${Math.round(Math.abs(seconds) / 60)}m`
  return `${date.toLocaleTimeString()} (${seconds >= 0 ? 'in ' : ''}${rel}${seconds < 0 ? ' ago' : ''})`
}

export function SchedulerTab() {
  const [jobs, setJobs] = useState<ScheduledJob[] | null>(null)
  const [canControl, setCanControl] = useState(false)
  const [running, setRunning] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(() => {
    fetch(apiUrl('api/scheduler/jobs'))
      .then(res => (res.ok ? res.json() : Promise.reject(new Error(`HTTP ${res.status}`))))
      .then((data: { running: boolean, canControl: boolean, jobs: ScheduledJob[] }) => {
        setJobs(data.jobs)
        setCanControl(data.canControl)
        setRunning(data.running)
        setError(null)
      })
      .catch(err => setError(err.message))
  }, [])

  useEffect(() => {
    load()
    const interval = setInterval(load, REFRESH_MS)
    return () => clearInterval(interval)
  }, [load])

  const toggle = (job: ScheduledJob) => {
    fetch(apiUrl(`api/scheduler/jobs/${encodeURIComponent(job.id)}/${job.paused ? 'resume' : 'pause'}`), { method: 'POST' })
      .then(load)
      .catch(err => setError(err.message))
  }

  if (error && !jobs) return <ErrorState text="could not load the scheduled jobs" detail={error} onRetry={load} />
  if (!jobs) return <LoadingState />
  if (jobs.length === 0) return <EmptyState text="no scheduled jobs" hint="@Scheduled methods of the application show up here" />

  return (
    <div>
      {!running && <p className="mb-3 font-mono text-xs text-amber-400">the scheduler itself is paused</p>}
      <table className="w-full font-mono text-xs">
        <thead>
          <tr className="text-gray-600 text-left">
            <th className="font-normal pb-1">job</th>
            <th className="font-normal pb-1">last run</th>
            <th className="font-normal pb-1">next run</th>
            <th className="font-normal pb-1" />
          </tr>
        </thead>
        <tbody>
          {jobs.map(job => (
            <tr key={job.id} className="border-t border-gray-800/70">
              <td className="py-1.5 pr-3">
                <div className={job.paused ? 'text-gray-500' : 'text-gray-200'}>{job.method ?? job.id}</div>
                <div className="text-gray-600">{job.id}{job.overdue && <span className="text-amber-400"> · overdue</span>}</div>
              </td>
              <td className="py-1.5 pr-3 text-gray-400">{when(job.previousFireTime)}</td>
              <td className="py-1.5 pr-3 text-gray-400">{job.paused ? 'paused' : when(job.nextFireTime)}</td>
              <td className="py-1.5 text-right">
                {canControl && (
                  <button
                    onClick={() => toggle(job)}
                    className={`px-2.5 py-1 rounded border ${job.paused ? 'border-green-500 text-green-400' : 'border-gray-700 text-gray-400 hover:border-amber-400 hover:text-amber-400'}`}
                  >
                    {job.paused ? 'resume' : 'pause'}
                  </button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      <p className="mt-3 font-mono text-gray-600" style={{ fontSize: '10px' }}>
        pausing lasts until restart · Quarkus can&apos;t run a @Scheduled job on demand
        {!canControl && ' · read-only (heimdall.features.scheduler-control)'}
      </p>
    </div>
  )
}
