export interface ConnectionInfo {
  name: string
  type: string
  technology: string
  status: string
  host: string | null
  stats: Record<string, unknown>
  checkedAt: string
}
