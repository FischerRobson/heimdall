import { useMemo, useState, KeyboardEvent } from 'react'
import { FlameNode } from '../../types/profiling'
import { findByPath, frameColor, layout, neighbour, shortName } from './flame'

const ROW = 18
const CHAR_PX = 6.6   // monospace 11px

interface Props {
  root: FlameNode
  search: string
}

/** Icicle chart (calls grow downward). Click a frame to zoom into it; click the top bar to zoom out. */
export function FlameGraph({ root, search }: Props) {
  const [zoomPath, setZoomPath] = useState<string>(root.name)
  const [hover, setHover] = useState<string | null>(null)
  const [focusPath, setFocusPath] = useState<string | null>(null)
  const [width, setWidth] = useState(1000)

  const zoomed = findByPath(root, zoomPath) ?? root
  const prefix = zoomed === root ? root.name : zoomPath
  const rects = useMemo(() => layout(zoomed, 1 / 2000, prefix), [zoomed, prefix])
  const needle = search.trim().toLowerCase()
  const matched = needle ? rects.filter(r => r.node.name.toLowerCase().includes(needle)) : []
  const depth = rects.reduce((max, r) => Math.max(max, r.depth), 0) + 1
  const active = hover ?? focusPath
  const hovered = rects.find(r => r.path === active)

  const zoomTo = (r: { depth: number; path: string }) =>
    setZoomPath(r.depth === 0 && zoomed !== root ? parentPath(zoomPath) : r.path)

  // one tab stop for the whole graph; arrows move between frames, Enter zooms, Escape resets
  const onKeyDown = (e: KeyboardEvent<SVGSVGElement>) => {
    const index = Math.max(0, rects.findIndex(r => r.path === focusPath))
    if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault()
      if (rects[index]) zoomTo(rects[index])
    } else if (e.key === 'Escape') {
      setZoomPath(root.name)
      setFocusPath(null)
    } else if (e.key === 'ArrowUp' || e.key === 'ArrowDown' || e.key === 'ArrowLeft' || e.key === 'ArrowRight') {
      e.preventDefault()
      const next = focusPath === null ? 0 : neighbour(rects, index, e.key)
      if (next !== null) setFocusPath(rects[next].path)
    }
  }

  return (
    <div>
      <div className="flex items-center gap-3 mb-2 font-mono text-xs text-gray-500 min-h-5">
        {zoomed !== root && (
          <button onClick={() => setZoomPath(root.name)} className="text-sky-400 hover:text-sky-300">reset zoom</button>
        )}
        {needle && <span>{matched.length} frame{matched.length === 1 ? '' : 's'} match</span>}
        {hovered && (
          <span className="text-gray-300 truncate">
            {hovered.node.name} — {hovered.node.value} samples ({((hovered.node.value / root.value) * 100).toFixed(1)}%)
          </span>
        )}
      </div>
      <div
        className="overflow-y-auto max-h-[36rem] border border-gray-800 rounded"
        ref={el => {
          if (el && Math.abs(el.clientWidth - width) > 1) setWidth(el.clientWidth)
        }}
      >
        <svg
          width={width}
          height={depth * ROW}
          role="application"
          tabIndex={0}
          aria-label="flame graph: arrow keys move between frames, enter zooms, escape resets"
          aria-description={hovered ? `${hovered.node.name}, ${hovered.node.value} samples` : undefined}
          onKeyDown={onKeyDown}
          onBlur={() => setFocusPath(null)}
          className="block"
        >
          {rects.map(r => {
            const x = r.x * width
            const w = r.width * width
            const dim = needle && !r.node.name.toLowerCase().includes(needle)
            const label = w > 30 ? shortName(r.node.name) : ''
            const maxChars = Math.floor((w - 6) / CHAR_PX)
            return (
              <g
                key={r.path}
                transform={`translate(${x},${r.depth * ROW})`}
                onClick={() => zoomTo(r)}
                onMouseEnter={() => setHover(r.path)}
                onMouseLeave={() => setHover(null)}
                className="cursor-pointer"
              >
                <rect
                  width={Math.max(w - 0.5, 0.5)}
                  height={ROW - 1}
                  fill={r.depth === 0 ? '#374151' : frameColor(r.node.name)}
                  opacity={dim ? 0.25 : 1}
                  rx={1.5}
                  stroke={r.path === focusPath ? 'var(--hm-accent)' : undefined}
                  strokeWidth={r.path === focusPath ? 2 : 0}
                />
                {label && maxChars > 2 && (
                  <text x={3} y={12.5} fontSize={11} fontFamily="ui-monospace, monospace" fill="#f9fafb" opacity={dim ? 0.4 : 1}>
                    {label.length > maxChars ? `${label.slice(0, maxChars - 1)}…` : label}
                  </text>
                )}
                <title>{`${r.node.name}\n${r.node.value} samples`}</title>
              </g>
            )
          })}
        </svg>
      </div>
    </div>
  )
}

function parentPath(path: string) {
  const i = path.lastIndexOf(';')
  return i < 0 ? path : path.slice(0, i)
}
