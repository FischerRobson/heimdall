import { useEffect, useState } from 'react'
import { hashParam } from './useHashPage'

export function useHashParam(name: string): string | null {
  const [value, setValue] = useState<string | null>(() => hashParam(name))

  useEffect(() => {
    const onChange = () => setValue(hashParam(name))
    window.addEventListener('hashchange', onChange)
    return () => window.removeEventListener('hashchange', onChange)
  }, [name])

  return value
}
