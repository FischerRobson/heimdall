import { BeanHealth } from '../../types/beans'

export interface NodeColor {
  border: string
  rgb: string
  text: string
}

function color(hex: string, rgb: string, text = hex): NodeColor {
  return { border: hex, rgb, text }
}

const SCOPES: Record<string, NodeColor> = {
  ApplicationScoped: color('#00e5a0', '0,229,160'),
  Singleton: color('#3b82f6', '59,130,246'),
  RequestScoped: color('#f59e0b', '245,158,11'),
  Dependent: color('#a78bfa', '167,139,250'),
  SessionScoped: color('#f43f5e', '244,63,94'),
}

const HEALTH: Record<BeanHealth, NodeColor> = {
  ok: color('#00e5a0', '0,229,160'),
  slow: color('#f59e0b', '245,158,11'),
  error: color('#f43f5e', '244,63,94'),
}

const UNKNOWN_SCOPE = color('#475569', '71,85,105')

export const NO_STATS = color('#334155', '51,65,85', '#475569')

export const EDGE_COLORS = {
  idle: '#1e2433',
  dependency: '#00e5a0',
  dependent: '#3b82f6',
  indirect: '#334155',
  match: '#f59e0b',
}

export function scopeColor(scope: string): NodeColor {
  return SCOPES[scope] ?? UNKNOWN_SCOPE
}

export function healthColor(health: BeanHealth): NodeColor {
  return HEALTH[health]
}

export function tint(nodeColor: NodeColor, alpha: number): string {
  return `rgba(${nodeColor.rgb},${alpha})`
}
