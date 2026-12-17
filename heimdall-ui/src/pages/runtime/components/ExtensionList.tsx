import { SectionTitle } from '../../../components/ui/SectionTitle'
import { Extension } from '../../../types/runtime'

interface Props {
  extensions: Extension[]
}

export function ExtensionList({ extensions }: Props) {
  return (
    <div>
      <SectionTitle>extensions ({extensions.length})</SectionTitle>
      <ul className="font-mono text-xs max-h-[30rem] overflow-y-auto">
        {extensions.map(extension => (
          <li key={extension.artifact} className="py-1 border-t border-gray-800/70">
            <div className="text-gray-200">{extension.name ?? extension.artifact.split(':')[1]}</div>
            <div className="text-gray-600 break-all">{extension.artifact}</div>
          </li>
        ))}
      </ul>
    </div>
  )
}
