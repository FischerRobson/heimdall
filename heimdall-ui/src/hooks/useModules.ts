import { useEffect, useState } from 'react'
import { HubInfo, InstanceSummary } from '../types/hub'
import { getJson, probe } from '../utils/api'

export interface Modules {
  database: boolean
  checks: boolean
  kubernetes: boolean
  instances: InstanceSummary[]
}

const NONE: Modules = { database: false, checks: false, kubernetes: false, instances: [] }

export function useModules(): Modules {
  const [modules, setModules] = useState<Modules>(NONE)

  useEffect(() => {
    let active = true
    const found = <K extends keyof Modules>(key: K) => (value: Modules[K]) => {
      if (active) setModules(prev => ({ ...prev, [key]: value }))
    }
    probe('api/database').then(found('database'))
    probe('api/checks').then(found('checks'))
    probe('api/kubernetes/pods').then(found('kubernetes'))
    getJson<HubInfo>('api/hub')
      .then(hub => (hub.enabled ? hub.instances : []), () => [])
      .then(found('instances'))
    return () => {
      active = false
    }
  }, [])

  return modules
}
