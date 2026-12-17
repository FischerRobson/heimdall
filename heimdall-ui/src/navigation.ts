export type Page = 'dashboard' | 'alerts' | 'runtime' | 'profiling' | 'metrics' | 'diagnostics' | 'errors' | 'database' | 'checks' | 'instances' | 'kubernetes' | 'jvms' | 'memory' | 'docker' | 'beans' | 'trace' | 'endpoints' | 'conns' | 'threads'

export interface NavGroup {
  group: string
  pages: readonly Page[]
}

export const NAV: readonly NavGroup[] = [
  { group: 'overview', pages: ['jvms', 'dashboard', 'alerts'] },
  { group: 'jvm', pages: ['memory', 'threads', 'diagnostics', 'profiling'] },
  { group: 'app', pages: ['endpoints', 'trace', 'errors', 'database', 'checks', 'beans', 'conns', 'metrics', 'runtime'] },
  { group: 'infra', pages: ['instances', 'kubernetes', 'docker'] },
]

export const PAGES: readonly Page[] = NAV.flatMap(group => group.pages)

const AGENT_PAGES: readonly Page[] = ['endpoints', 'trace', 'errors', 'database', 'checks', 'beans', 'conns', 'metrics', 'runtime', 'profiling', 'docker']

export interface Availability {
  agent: boolean
  jfr: boolean
  database: boolean
  checks: boolean
  kubernetes: boolean
  instances: boolean
  flags: Record<string, boolean>
}

const REQUIREMENTS: Partial<Record<Page, (available: Availability) => boolean>> = {
  profiling: available => available.jfr,
  database: available => available.database,
  checks: available => available.checks,
  instances: available => available.instances,
  kubernetes: available => available.kubernetes,
  jvms: available => !available.agent,
}

export function isVisible(page: Page, available: Availability): boolean {
  if (available.flags[`page.${page}`] === false) return false
  if (!available.agent && AGENT_PAGES.includes(page)) return false
  return REQUIREMENTS[page]?.(available) ?? true
}
