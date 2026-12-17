import { NAV, Page } from '../../navigation'

const ACTIVE = 'border-[var(--hm-accent)] text-[var(--hm-accent)] bg-[color-mix(in_srgb,var(--hm-accent)_7%,transparent)]'
const IDLE = 'border-[var(--hm-line)] text-gray-500 hover:border-gray-700 hover:text-gray-400 hover:bg-[color-mix(in_srgb,var(--hm-accent)_4%,transparent)]'

interface Props {
  current: Page
  visible: (page: Page) => boolean
  onSelect: (page: Page) => void
}

export function NavBar({ current, visible, onSelect }: Props) {
  return (
    <nav className="flex flex-wrap items-end gap-x-4 gap-y-2 mb-2">
      {NAV.map(({ group, pages }) => (
        <div key={group} className="flex flex-col gap-1">
          <span className="font-mono text-gray-700 tracking-widest uppercase text-[9px]">{group}</span>
          <div className="flex gap-2">
            {pages.filter(visible).map(page => (
              <button
                key={page}
                type="button"
                onClick={() => onSelect(page)}
                aria-current={page === current ? 'page' : undefined}
                className={`font-mono text-xs tracking-widest uppercase px-3 py-1.5 rounded border transition-all ${page === current ? ACTIVE : IDLE}`}
              >
                {page}
              </button>
            ))}
          </div>
        </div>
      ))}
    </nav>
  )
}
