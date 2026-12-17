import { ComposedChart, Area, Line, XAxis, YAxis, Tooltip, ResponsiveContainer, ReferenceLine } from 'recharts'
import { ChartMarker, MARKER_COLORS } from '../utils/markers'

export interface SeriesPoint {
  time: string
  value: number | null
  max?: number | null
}

interface Props {
  data: SeriesPoint[]
  color: string
  /** unique per chart on the page: names the gradient */
  id: string
  name: string
  /** a dashed line for {@code max} over the area */
  showMax?: boolean
  height?: number
  format?: (value: number) => string
  /** events drawn as vertical lines */
  markers?: ChartMarker[]
}

/** One series as an area, optionally with its max as a dashed line. No axes: values show on hover. */
export function SeriesChart({ data, color, id, name, showMax = false, height = 120, format, markers = [] }: Props) {
  const gradient = `grad-${id.replace(/[^a-zA-Z0-9_-]/g, '_')}`
  return (
    <ResponsiveContainer width="100%" height={height}>
      <ComposedChart accessibilityLayer role="img" aria-label={`${name} over time; arrow keys move through the values`} data={data} margin={{ top: 5, right: 0, left: 0, bottom: 0 }}>
        <defs>
          <linearGradient id={gradient} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor={color} stopOpacity={0.2} />
            <stop offset="100%" stopColor={color} stopOpacity={0} />
          </linearGradient>
        </defs>
        <XAxis dataKey="time" hide />
        <YAxis hide domain={['auto', 'auto']} />
        <Tooltip
          contentStyle={{
            background: 'var(--hm-surface)',
            border: '1px solid var(--hm-line)',
            borderRadius: '8px',
            fontFamily: 'monospace',
            fontSize: '11px',
            color: 'var(--hm-text)'
          }}
          itemStyle={{ color }}
          formatter={format ? (v: unknown) => (typeof v === 'number' ? format(v) : String(v)) : undefined}
        />
        <Area
          type="monotone"
          dataKey="value"
          stroke={color}
          strokeWidth={1.5}
          fill={`url(#${gradient})`}
          dot={false}
          activeDot={{ r: 4, fill: color }}
          isAnimationActive={false}
          connectNulls
          name={name}
        />
        {markers.map(m => (
          <ReferenceLine
            key={`${m.type}-${m.timestamp}`}
            x={m.x}
            stroke={MARKER_COLORS[m.type] ?? '#94a3b8'}
            strokeDasharray="2 3"
            strokeOpacity={0.8}
            ifOverflow="hidden"
          />
        ))}
        {showMax && (
          <Line
            type="monotone"
            dataKey="max"
            stroke={color}
            strokeWidth={1}
            strokeDasharray="4 3"
            dot={false}
            isAnimationActive={false}
            name="max"
          />
        )}
      </ComposedChart>
    </ResponsiveContainer>
  )
}
