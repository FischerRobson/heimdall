import { Dispatch, SetStateAction, useEffect, useState } from 'react'

function write(key: string, value: unknown) {
  try {
    localStorage.setItem(key, JSON.stringify(value))
  } catch {
    return false
  }
  return true
}

function read<T>(key: string, initial: T): T {
  try {
    const saved = localStorage.getItem(key)
    return saved === null ? initial : (JSON.parse(saved) as T)
  } catch {
    return initial
  }
}

export function usePersistentState<T>(key: string, initial: T): [T, Dispatch<SetStateAction<T>>] {
  const [value, setValue] = useState<T>(() => read(key, initial))

  useEffect(() => {
    write(key, value)
  }, [key, value])

  return [value, setValue]
}
