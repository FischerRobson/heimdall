import { SectionTitle } from '../../components/ui/SectionTitle'
import { TabBar } from '../../components/ui/TabBar'
import { useFeature } from '../../hooks/useFeatures'
import { useTabs } from '../../hooks/useTabs'
import { HistogramOff, HistogramTab } from './HistogramTab'
import { NativeMemoryTab } from './NativeMemoryTab'
import { VmTab } from './VmTab'

const TABS = ['histogram', 'vm flags', 'native memory'] as const

export function DiagnosticsPage() {
  const histogram = useFeature('heap-histogram')
  const tabs = useTabs(TABS)

  return (
    <div className="p-6 max-w-full">
      <div className="flex items-center gap-2 mb-5">
        <SectionTitle as="h2" className="mr-3">Diagnostics</SectionTitle>
        <TabBar tabs={TABS} state={tabs} label="diagnostics sections" className="" />
      </div>
      <div {...tabs.panelProps(tabs.selected)}>
        {tabs.selected === 'histogram' && (histogram ? <HistogramTab /> : <HistogramOff />)}
        {tabs.selected === 'vm flags' && <VmTab />}
        {tabs.selected === 'native memory' && <NativeMemoryTab />}
      </div>
    </div>
  )
}
