import { useMemo, useState } from 'react'
import { useResource } from '../../hooks/useResource'
import { LoggerList, LoggerView } from '../../types/runtime'
import { deleteJson, putJson } from '../../utils/api'

function upsert(list: LoggerList, view: LoggerView): LoggerList {
  const known = list.loggers.some(logger => logger.name === view.name)
  const loggers = known ? list.loggers.map(logger => (logger.name === view.name ? view : logger)) : [view, ...list.loggers]
  return { ...list, loggers }
}

export function useLoggers() {
  const { data, error, reload, setData } = useResource<LoggerList>('api/logs/loggers')
  const [actionError, setActionError] = useState<string | null>(null)
  const [filter, setFilter] = useState('')
  const [onlyChanged, setOnlyChanged] = useState(false)

  const update = (name: string, level: string | null) => {
    const path = `api/logs/loggers/${encodeURIComponent(name)}`
    const request = level ? putJson<LoggerView>(path, { level }) : deleteJson<LoggerView>(path)
    request
      .then(view => setData(prev => (prev ? upsert(prev, view) : prev)))
      .catch((err: Error) => setActionError(err.message))
  }

  const loggers = data?.loggers ?? null
  const canChange = data?.canChange ?? false

  const shown = useMemo(() => {
    const needle = filter.trim().toLowerCase()
    return (loggers ?? []).filter(logger => (!onlyChanged || logger.changed) && (!needle || logger.name.toLowerCase().includes(needle)))
  }, [loggers, filter, onlyChanged])

  const typed = filter.trim()
  const canAdd = canChange && typed.length > 0 && !(loggers ?? []).some(logger => logger.name === typed)

  return {
    loggers,
    canChange,
    error: error ?? actionError,
    reload,
    update,
    filter,
    setFilter,
    onlyChanged,
    setOnlyChanged,
    shown,
    typed,
    canAdd,
  }
}
