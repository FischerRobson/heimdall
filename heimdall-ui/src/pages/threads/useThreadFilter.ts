import { useMemo, useState } from 'react'
import { ThreadDumpEntry } from '../../types/threads'

export const THREAD_STATES = ['all', 'RUNNABLE', 'WAITING', 'TIMED_WAITING', 'BLOCKED'] as const
export type ThreadStateFilter = typeof THREAD_STATES[number]

export function useThreadFilter(threads: ThreadDumpEntry[]) {
  const [search, setSearch] = useState('')
  const [state, setState] = useState<ThreadStateFilter>('all')

  const filtered = useMemo(() => {
    const needle = search.toLowerCase()
    return threads.filter(thread => (state === 'all' || thread.state === state) && thread.name.toLowerCase().includes(needle))
  }, [threads, search, state])

  return { search, setSearch, state, setState, filtered }
}
