import { useCallback, useRef, useState } from 'react'

export interface Action<A extends unknown[], R> {
  run: (...args: A) => Promise<R | undefined>
  running: boolean
  error: string | null
  result: R | undefined
  reset: () => void
}

export function useAction<A extends unknown[], R>(fn: (...args: A) => Promise<R>): Action<A, R> {
  const [running, setRunning] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [result, setResult] = useState<R | undefined>(undefined)
  const latest = useRef(fn)
  latest.current = fn

  const run = useCallback(async (...args: A) => {
    setRunning(true)
    setError(null)
    try {
      const value = await latest.current(...args)
      setResult(value)
      return value
    } catch (err) {
      setError(err instanceof Error ? err.message : String(err))
      return undefined
    } finally {
      setRunning(false)
    }
  }, [])

  const reset = useCallback(() => {
    setError(null)
    setResult(undefined)
  }, [])

  return { run, running, error, result, reset }
}
