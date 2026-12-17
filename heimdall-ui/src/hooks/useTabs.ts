import { KeyboardEvent, useCallback, useId, useState } from 'react'

export interface Tabs<T extends string> {
  selected: T
  select: (tab: T) => void
  listProps: { role: 'tablist', onKeyDown: (event: KeyboardEvent) => void }
  tabProps: (tab: T) => {
    id: string
    role: 'tab'
    'aria-selected': boolean
    'aria-controls': string
    tabIndex: number
    onClick: () => void
  }
  panelProps: (tab: T) => { id: string, role: 'tabpanel', 'aria-labelledby': string }
}

export function useTabs<T extends string>(tabs: readonly T[], initial: T = tabs[0]): Tabs<T> {
  const [chosen, select] = useState<T>(initial)
  const selected = tabs.includes(chosen) ? chosen : tabs[0]
  const base = useId()
  const tabId = (tab: T) => `${base}-tab-${tab}`
  const panelId = (tab: T) => `${base}-panel-${tab}`

  const onKeyDown = useCallback((event: KeyboardEvent) => {
    const step = event.key === 'ArrowRight' ? 1 : event.key === 'ArrowLeft' ? -1 : 0
    if (step === 0) return
    event.preventDefault()
    const next = tabs[(tabs.indexOf(selected) + step + tabs.length) % tabs.length]
    select(next)
    document.getElementById(`${base}-tab-${next}`)?.focus()
  }, [tabs, selected, base])

  return {
    selected,
    select,
    listProps: { role: 'tablist', onKeyDown },
    tabProps: tab => ({
      id: tabId(tab),
      role: 'tab',
      'aria-selected': tab === selected,
      'aria-controls': panelId(tab),
      tabIndex: tab === selected ? 0 : -1,
      onClick: () => select(tab),
    }),
    panelProps: tab => ({ id: panelId(tab), role: 'tabpanel', 'aria-labelledby': tabId(tab) }),
  }
}
