import { ReactNode } from 'react'
import { Tabs } from '../../hooks/useTabs'

interface Props<T extends string> {
  tabs: readonly T[]
  state: Tabs<T>
  label: string
  render?: (tab: T) => ReactNode
  variant?: 'pills' | 'underline'
  className?: string
}

const STYLES = {
  pills: {
    list: 'flex flex-wrap gap-2',
    tab: (active: boolean) => `font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border transition-all ${
      active
        ? 'border-green-400 text-green-400 bg-green-400/5'
        : 'border-gray-700 text-gray-500 hover:border-gray-500 hover:text-gray-300 hover:bg-white/5'
    }`,
  },
  underline: {
    list: 'flex border-b border-gray-800',
    tab: (active: boolean) => `px-4 py-2 font-mono text-xs tracking-widest uppercase transition-colors border-b-2 ${
      active
        ? 'text-green-400 border-green-400'
        : 'text-gray-600 border-transparent hover:text-gray-400 hover:bg-white/5'
    }`,
  },
}

export function TabBar<T extends string>({ tabs, state, label, render, variant = 'pills', className = variant === 'pills' ? 'mb-5' : '' }: Props<T>) {
  const style = STYLES[variant]
  return (
    <div className={`${style.list} ${className}`} aria-label={label} {...state.listProps}>
      {tabs.map(tab => (
        <button key={tab} type="button" className={style.tab(tab === state.selected)} {...state.tabProps(tab)}>
          {render ? render(tab) : tab}
        </button>
      ))}
    </div>
  )
}
