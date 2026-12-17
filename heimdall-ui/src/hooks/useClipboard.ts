import { useCallback, useEffect, useState } from 'react'
import { copyToClipboard } from '../utils/clipboard'

export type CopyState = 'idle' | 'copied' | 'failed'

const RESET_MS = 1500

export function useClipboard() {
  const [state, setState] = useState<CopyState>('idle')

  useEffect(() => {
    if (state === 'idle') return
    const timer = setTimeout(() => setState('idle'), RESET_MS)
    return () => clearTimeout(timer)
  }, [state])

  const copy = useCallback((text: string) => {
    copyToClipboard(text).then(() => setState('copied'), () => setState('failed'))
  }, [])

  return { state, copy }
}
