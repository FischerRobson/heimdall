import { Button } from '../../../components/ui/Button'
import { TableRow } from '../../../components/ui/Table'
import { ScheduledJob } from '../../../types/runtime'
import { relativeClock } from '../../../utils/time'

interface Props {
  job: ScheduledJob
  canControl: boolean
  onToggle: (job: ScheduledJob) => void
}

export function JobRow({ job, canControl, onToggle }: Props) {
  return (
    <TableRow>
      <td className="py-1.5 pr-3">
        <div className={job.paused ? 'text-gray-500' : 'text-gray-200'}>{job.method ?? job.id}</div>
        <div className="text-gray-600">{job.id}{job.overdue && <span className="text-amber-400"> · overdue</span>}</div>
      </td>
      <td className="py-1.5 pr-3 text-gray-400">{relativeClock(job.previousFireTime)}</td>
      <td className="py-1.5 pr-3 text-gray-400">{job.paused ? 'paused' : relativeClock(job.nextFireTime)}</td>
      <td className="py-1.5 text-right">
        {canControl && (
          <Button variant={job.paused ? 'primary' : 'warning'} size="sm" caps={false} onClick={() => onToggle(job)}>
            {job.paused ? 'resume' : 'pause'}
          </Button>
        )}
      </td>
    </TableRow>
  )
}
