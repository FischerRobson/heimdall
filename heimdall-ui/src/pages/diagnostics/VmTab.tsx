import { ErrorState, LoadingState } from '../../components/PageState'
import { SearchInput } from '../../components/ui/SearchInput'
import { TableRow } from '../../components/ui/Table'
import { Footnote } from '../../components/ui/Text'
import { VmSummary } from './components/VmSummary'
import { useVmInfo } from './useVmInfo'
import { flagValue, isKeyFlag } from './vmFlags'

export function VmTab() {
  const { vm, error, reload, filter, setFilter, flags } = useVmInfo()

  if (error && !vm) return <ErrorState text="could not read the JVM setup" detail={error} onRetry={reload} />
  if (!vm) return <LoadingState />

  return (
    <div className="grid grid-cols-3 gap-5">
      <div className="col-span-2">
        <SearchInput value={filter} onChange={setFilter} placeholder="filter flags..." label="filter flags" className="w-56 mb-2" />
        <table className="w-full font-mono text-xs">
          <tbody>
            {flags.map(flag => (
              <TableRow key={flag.name}>
                <td className={`py-1 pr-3 ${isKeyFlag(flag.name) ? 'text-green-400' : 'text-gray-300'}`}>{flag.name}</td>
                <td className="py-1 text-gray-200 break-all">{flagValue(flag.name, flag.value)}</td>
              </TableRow>
            ))}
          </tbody>
        </table>
        <Footnote className="mt-2">flags set on the command line or chosen by the JVM (VM.flags) · sizing flags first</Footnote>
      </div>
      <VmSummary vm={vm} />
    </div>
  )
}
