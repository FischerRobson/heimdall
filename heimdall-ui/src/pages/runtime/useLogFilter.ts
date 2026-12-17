import { useMemo, useState } from 'react'
import { LogEntry } from '../../types/runtime'
import { LOG_LEVELS, LogLevel, normalizeLevel } from './logLevels'

function matches(entry: LogEntry, needle: string) {
  return !needle || entry.message?.toLowerCase().includes(needle) || entry.logger.toLowerCase().includes(needle)
}

export function useLogFilter(entries: LogEntry[]) {
  const [text, setText] = useState('')
  const [levels, setLevels] = useState<Set<LogLevel>>(() => new Set(LOG_LEVELS))

  const toggleLevel = (level: LogLevel) => setLevels(prev => {
    const next = new Set(prev)
    if (next.has(level)) next.delete(level)
    else next.add(level)
    return next.size === 0 ? new Set(LOG_LEVELS) : next
  })

  const shown = useMemo(() => {
    const needle = text.trim().toLowerCase()
    return entries.filter(entry => levels.has(normalizeLevel(entry.level)) && matches(entry, needle))
  }, [entries, levels, text])

  return { text, setText, isOn: (level: LogLevel) => levels.has(level), toggleLevel, shown }
}
