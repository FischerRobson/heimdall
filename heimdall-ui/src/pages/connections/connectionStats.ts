import { ConnectionInfo } from '../../types/connections'

export interface QuickStat {
  label: string
  value: string
  warn?: boolean
}

export interface Usage {
  label: string
  detail: string
  percent: number
  color: string
}

export const TYPE_ORDER = ['database', 'messaging', 'cache', 'unknown']

export const TYPE_LABELS: Record<string, string> = {
  database: 'Database',
  messaging: 'Messaging',
  cache: 'Cache',
  unknown: 'Other',
}

const DATABASE = { icon: '🗄️', bg: 'bg-blue-400/10' }
const REDIS = { icon: '🔴', bg: 'bg-violet-400/10' }

const TECH_ICONS: Record<string, { icon: string, bg: string }> = {
  Agroal: DATABASE,
  HikariCP: DATABASE,
  'Kafka Consumer': { icon: '⚡', bg: 'bg-amber-400/10' },
  'Kafka Producer': { icon: '📤', bg: 'bg-amber-400/10' },
  RabbitMQ: { icon: '📨', bg: 'bg-red-400/10' },
  Redis: REDIS,
  Redisson: REDIS,
  Lettuce: REDIS,
  MongoDB: { icon: '🍃', bg: 'bg-green-400/10' },
}

const DEFAULT_TECH = { icon: '🔌', bg: 'bg-gray-500/10' }

export function techIcon(technology: string) {
  return TECH_ICONS[technology] ?? DEFAULT_TECH
}

export function formatStatValue(value: unknown): string {
  if (value === null || value === undefined) return '—'
  if (typeof value === 'number') {
    if (value > 1_000_000) return `${(value / 1_000_000).toFixed(1)}M`
    if (value > 1_000) return `${(value / 1_000).toFixed(1)}k`
    return String(Math.round(value * 100) / 100)
  }
  return String(value)
}

export function quickStats(connection: ConnectionInfo): QuickStat[] {
  const stats = connection.stats
  switch (connection.technology) {
    case 'Agroal':
    case 'HikariCP':
      return [
        { label: 'Active', value: formatStatValue(stats.activeConnections) },
        { label: 'Idle', value: formatStatValue(stats.idleConnections) },
        { label: 'Pending', value: formatStatValue(stats.pendingThreads), warn: Number(stats.pendingThreads) > 0 },
        { label: 'Max', value: formatStatValue(stats.maxConnections) },
      ]
    case 'Kafka Consumer':
      return [
        { label: 'Lag', value: formatStatValue(stats.recordsLagMax), warn: Number(stats.recordsLagMax) > 1000 },
        { label: 'Partitions', value: formatStatValue(stats.assignedPartitions) },
        { label: 'Fetch/s', value: formatStatValue(stats.fetchRate) },
        { label: 'Commit/s', value: formatStatValue(stats.commitRate) },
      ]
    case 'Kafka Producer':
      return [
        { label: 'Send/s', value: formatStatValue(stats.recordSendRate) },
        { label: 'Errors/s', value: formatStatValue(stats.recordErrorRate), warn: Number(stats.recordErrorRate) > 0 },
        { label: 'Lat avg', value: `${formatStatValue(stats.latencyAvgMs)}ms` },
        { label: 'Lat max', value: `${formatStatValue(stats.latencyMaxMs)}ms` },
      ]
    case 'RabbitMQ':
      return [
        { label: 'Connections', value: formatStatValue(stats.connections) },
        { label: 'Channels', value: formatStatValue(stats.channels) },
        { label: 'Published', value: formatStatValue(stats.publishedMessages) },
        { label: 'Failed', value: formatStatValue(stats.failedToPublish), warn: Number(stats.failedToPublish) > 0 },
      ]
    case 'Redis':
    case 'Redisson':
    case 'Lettuce':
      return [
        { label: 'Used', value: formatStatValue(stats.usedConnections ?? stats.activeCount) },
        { label: 'Free', value: formatStatValue(stats.freeConnections ?? stats.idleCount) },
        { label: 'Max', value: formatStatValue(stats.maxConnections) },
        { label: 'Host', value: String(stats.host ?? connection.host ?? '—') },
      ]
    default:
      return Object.entries(stats).slice(0, 4).map(([label, value]) => ({ label, value: formatStatValue(value) }))
  }
}

export function usage(connection: ConnectionInfo): Usage | null {
  const stats = connection.stats
  if (connection.technology === 'HikariCP' || connection.technology === 'Agroal') {
    return {
      label: 'Pool usage',
      detail: `${formatStatValue(stats.activeConnections)} / ${formatStatValue(stats.maxConnections)} active`,
      percent: Number(stats.usagePercent ?? 0),
      color: 'bg-blue-400',
    }
  }
  if (connection.technology === 'Kafka Consumer') {
    const percent = Math.min(Number(stats.recordsLagMax ?? 0) / 2000 * 100, 100)
    return {
      label: 'Consumer lag',
      detail: `${formatStatValue(stats.recordsLagMax)} messages`,
      percent,
      color: percent > 50 ? 'bg-red-500' : percent > 25 ? 'bg-amber-500' : 'bg-green-400',
    }
  }
  return null
}

export function groupByType(connections: ConnectionInfo[]): [string, ConnectionInfo[]][] {
  return TYPE_ORDER
    .map(type => [type, connections.filter(connection => (connection.type ?? 'unknown') === type)] as [string, ConnectionInfo[]])
    .filter(([, members]) => members.length > 0)
}

export function countByStatus(connections: ConnectionInfo[], status: string): number {
  return connections.filter(connection => connection.status === status).length
}
