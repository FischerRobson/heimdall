import { useState } from 'react'
import { ProfilingStatus } from '../../../types/profiling'
import { Button, buttonClass } from '../../../components/ui/Button'
import { SectionTitle } from '../../../components/ui/SectionTitle'
import { Footnote } from '../../../components/ui/Text'
import { apiUrl } from '../../../utils/api'
import { clockTime } from '../../../utils/time'

const LENGTHS = [30, 60, 120, 300, 600]

interface Props {
  recording: ProfilingStatus['recording']
  onStart: (seconds: number) => void
  onStop: () => void
  onDownload: () => void
}

function describe({ state, startedAt }: ProfilingStatus['recording']) {
  if (state === 'NONE') return 'no recording'
  return startedAt ? `${state.toLowerCase()} · started ${clockTime(startedAt)}` : state.toLowerCase()
}

export function RecordingSection({ recording, onStart, onStop, onDownload }: Props) {
  const [seconds, setSeconds] = useState(60)

  return (
    <section>
      <SectionTitle as="h2" className="mb-3">JFR recording</SectionTitle>
      <div className="flex flex-wrap items-center gap-2">
        {recording.state === 'RUNNING'
          ? <Button variant="danger" onClick={onStop}>stop</Button>
          : (
            <>
              <select
                value={seconds}
                aria-label="recording length"
                onChange={e => setSeconds(Number(e.target.value))}
                className="bg-gray-900 border border-gray-700 rounded px-2 py-1.5 font-mono text-xs text-gray-200"
              >
                {LENGTHS.map(length => <option key={length} value={length}>{length < 60 ? `${length} s` : `${length / 60} min`}</option>)}
              </select>
              <Button variant="primary" onClick={() => onStart(seconds)}>record</Button>
            </>
          )}
        {recording.state !== 'NONE' && (
          <a href={apiUrl('api/profiling/recording/download')} onClick={onDownload} className={buttonClass({ variant: 'info' })}>
            download .jfr
          </a>
        )}
        <span className="font-mono text-xs text-gray-500">{describe(recording)}</span>
      </div>
      <Footnote className="mt-2">
        JDK &quot;profile&quot; settings · open the file in JDK Mission Control · downloading stops the recording and discards it from the server
      </Footnote>
    </section>
  )
}
