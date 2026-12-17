import { Dispatch, SetStateAction, useCallback, useEffect, useState } from 'react'
import { getJson } from '../utils/api'

interface Options {
  pollMs?: number
}

export interface Resource<T> {
  data: T | null
  error: string | null
  loading: boolean
  reload: () => void
  setData: Dispatch<SetStateAction<T | null>>
}

export function useResource<T>(path: string | null, { pollMs }: Options = {}): Resource<T> {
  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [version, setVersion] = useState(0)

  useEffect(() => {
    if (!path) return
    const controller = new AbortController()
    const load = () => getJson<T>(path, controller.signal)
      .then(next => {
        setData(next)
        setError(null)
      })
      .catch((err: Error) => {
        if (!controller.signal.aborted) setError(err.message)
      })
    load()
    const timer = pollMs ? setInterval(load, pollMs) : undefined
    return () => {
      controller.abort()
      clearInterval(timer)
    }
  }, [path, pollMs, version])

  const reload = useCallback(() => setVersion(v => v + 1), [])

  return { data, error, loading: data === null && error === null, reload, setData }
}
