import { ErrorState, LoadingState } from '../../components/PageState'
import { Checkbox } from '../../components/ui/Checkbox'
import { SearchInput } from '../../components/ui/SearchInput'
import { Footnote } from '../../components/ui/Text'
import { ConfigTable } from './components/ConfigTable'
import { ExtensionList } from './components/ExtensionList'
import { useConfig } from './useConfig'

export function ConfigTab() {
  const config = useConfig()
  const { properties, error, reload, shown } = config

  if (error && !properties) return <ErrorState text="could not load the configuration" detail={error} onRetry={reload} />
  if (!properties) return <LoadingState />

  return (
    <div className="grid grid-cols-3 gap-4">
      <div className="col-span-2">
        <div className="flex flex-wrap items-center gap-2 mb-3">
          <SearchInput value={config.filter} onChange={config.setFilter} placeholder="filter name or value..." label="filter properties" className="w-64" />
          <Checkbox checked={config.showAll} onChange={config.setShowAll}>include environment, system properties and defaults</Checkbox>
          <span className="ml-auto font-mono text-xs text-gray-600">{shown.length} of {properties.length}</span>
        </div>
        <ConfigTable properties={shown} />
        <Footnote>values whose name looks secret, and credentials inside URLs, are masked (***)</Footnote>
      </div>
      <ExtensionList extensions={config.extensions} />
    </div>
  )
}
