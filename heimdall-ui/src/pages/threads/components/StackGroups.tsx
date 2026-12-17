import { useSelection } from '../../../hooks/useSelection'
import { VirtualThreadsDump } from '../../../types/diagnostics'
import { applicationFrame, formatCount } from '../../../utils/format'

interface Props {
  groups: VirtualThreadsDump['stacks']
}

export function StackGroups({ groups }: Props) {
  const open = useSelection<number>()

  return (
    <ul className="font-mono text-xs max-h-[28rem] overflow-y-auto">
      {groups.map((group, index) => (
        <li key={index} className="border-t border-gray-800/70 py-1">
          <button
            type="button"
            onClick={() => open.toggle(index)}
            aria-expanded={open.isSelected(index)}
            className="w-full text-left flex gap-2 hover:bg-white/5 rounded px-1"
          >
            <span className="text-gray-200 w-14 text-right shrink-0">×{formatCount(group.count)}</span>
            <span className={`shrink-0 ${group.virtual ? 'text-sky-400' : 'text-gray-500'}`}>{group.virtual ? 'virtual' : 'platform'}</span>
            <span className="text-gray-300 truncate">{applicationFrame(group.stack)}</span>
          </button>
          {open.isSelected(index) && (
            <div className="ml-16 mt-1 mb-2">
              <div className="text-gray-600 mb-1">{group.sampleNames.join(', ')}{group.count > group.sampleNames.length ? ', …' : ''}</div>
              <pre className="text-gray-500 whitespace-pre-wrap">{group.stack.join('\n') || '(no stack)'}</pre>
            </div>
          )}
        </li>
      ))}
    </ul>
  )
}
