import { ComposedChart, Area, Line, XAxis, YAxis, Tooltip, ResponsiveContainer } from 'recharts'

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
}

/** One series as an area, optionally with its max as a dashed line. No axes: values show on hover. */
export function SeriesChart({ data, color, id, name, showMax = false, height = 120, format }: Props) {
  const gradient = `grad-${id.replace(/[^a-zA-Z0-9_-]/g, '_')}`
  return (
    <ResponsiveContainer width="100%" height={height}>
      <ComposedChart data={data} margin={{ top: 5, right: 0, left: 0, bottom: 0 }}>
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
            background: '#13161e',
            border: '1px solid #1e2433',
            borderRadius: '8px',
            fontFamily: 'monospace',
            fontSize: '11px',
            color: '#e2e8f0'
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
