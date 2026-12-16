import { useState } from 'react'
import { useFeature } from '../../hooks/useFeatures'
import { HistogramOff, HistogramTab } from './HistogramTab'
import { VmTab } from './VmTab'
import { NativeMemoryTab } from './NativeMemoryTab'

type Tab = 'histogram' | 'vm flags' | 'native memory'
const TABS: Tab[] = ['histogram', 'vm flags', 'native memory']

/** What the MXBeans don't show: objects per class, JVM flags, native memory by category. */
export function DiagnosticsPage() {
  const histogram = useFeature('heap-histogram')
  const [tab, setTab] = useState<Tab>('histogram')

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-2 mb-5" role="tablist">
        <h2 className="font-mono text-xs tracking-widest uppercase text-gray-500 mr-3">Diagnostics</h2>
        {TABS.map(t => (
          <button
            key={t}
            role="tab"
            aria-selected={tab === t}
            onClick={() => setTab(t)}
            className={`font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border transition-all ${
              tab === t ? 'border-green-400 text-green-400 bg-green-400/5' : 'border-gray-700 text-gray-500 hover:text-gray-300'
            }`}
          >
            {t}
          </button>
        ))}
      </div>
      {tab === 'histogram' && (histogram ? <HistogramTab /> : <HistogramOff />)}
      {tab === 'vm flags' && <VmTab />}
      {tab === 'native memory' && <NativeMemoryTab />}
    </div>
  )
}
