import { useMemo, useState } from 'react'
import { useResource } from '../../hooks/useResource'
import { ConfigProperty, RuntimeConfig } from '../../types/runtime'

const NOISY_SOURCES = /EnvConfigSource|SysPropConfigSource|DefaultValues|BuildTime|RunTime Defaults/i

function matches(property: ConfigProperty, needle: string) {
  return !needle || property.name.toLowerCase().includes(needle) || property.value.toLowerCase().includes(needle)
}

export function useConfig() {
  const { data, error, reload } = useResource<RuntimeConfig>('api/config')
  const [filter, setFilter] = useState('')
  const [showAll, setShowAll] = useState(false)

  const shown = useMemo(() => {
    const needle = filter.trim().toLowerCase()
    return (data?.properties ?? []).filter(property => (showAll || !NOISY_SOURCES.test(property.source)) && matches(property, needle))
  }, [data, filter, showAll])

  return {
    properties: data?.properties ?? null,
    extensions: data?.extensions ?? [],
    error,
    reload,
    filter,
    setFilter,
    showAll,
    setShowAll,
    shown,
  }
}
