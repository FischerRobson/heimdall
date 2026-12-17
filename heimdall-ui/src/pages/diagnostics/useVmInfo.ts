import { useMemo, useState } from 'react'
import { useResource } from '../../hooks/useResource'
import { VmInfo } from '../../types/diagnostics'
import { isKeyFlag } from './vmFlags'

export function useVmInfo() {
  const { data: vm, error, reload } = useResource<VmInfo>('api/diagnostics/vm')
  const [filter, setFilter] = useState('')

  const flags = useMemo(() => {
    const needle = filter.trim().toLowerCase()
    const all = vm?.flags ?? []
    const filtered = needle ? all.filter(flag => flag.name.toLowerCase().includes(needle)) : all
    return [...filtered].sort((a, b) => Number(isKeyFlag(b.name)) - Number(isKeyFlag(a.name)))
  }, [vm, filter])

  return { vm, error, reload, filter, setFilter, flags }
}
