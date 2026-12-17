export interface Tone {
  text: string
  bg: string
  border: string
  soft: string
}

const GREEN: Tone = { text: 'text-green-400', bg: 'bg-green-400', border: 'border-green-400', soft: 'bg-green-400/10' }
const SKY: Tone = { text: 'text-sky-400', bg: 'bg-sky-400', border: 'border-sky-400', soft: 'bg-sky-400/10' }
const BLUE: Tone = { text: 'text-blue-400', bg: 'bg-blue-400', border: 'border-blue-400', soft: 'bg-blue-400/10' }
const AMBER: Tone = { text: 'text-amber-400', bg: 'bg-amber-400', border: 'border-amber-400', soft: 'bg-amber-400/10' }
const ROSE: Tone = { text: 'text-rose-400', bg: 'bg-rose-400', border: 'border-rose-400', soft: 'bg-rose-400/10' }
const VIOLET: Tone = { text: 'text-violet-400', bg: 'bg-violet-400', border: 'border-violet-400', soft: 'bg-violet-400/10' }
const PINK: Tone = { text: 'text-pink-400', bg: 'bg-pink-400', border: 'border-pink-400', soft: 'bg-pink-400/10' }
const PURPLE: Tone = { text: 'text-purple-400', bg: 'bg-purple-400', border: 'border-purple-400', soft: 'bg-purple-400/10' }
const GRAY: Tone = { text: 'text-gray-500', bg: 'bg-gray-500', border: 'border-gray-600', soft: 'bg-gray-500/10' }

const THREAD_STATES: Record<string, Tone> = {
  RUNNABLE: GREEN,
  WAITING: SKY,
  TIMED_WAITING: AMBER,
  BLOCKED: ROSE,
}

const HTTP_METHODS: Record<string, Tone> = {
  GET: GREEN,
  POST: BLUE,
  PUT: AMBER,
  PATCH: VIOLET,
  DELETE: ROSE,
}

const LAYERS: Record<string, Tone> = {
  resource: GREEN,
  service: BLUE,
  repository: AMBER,
  'http-client': PINK,
  sql: PURPLE,
}

const ROLES: Record<string, Tone> = {
  server: GREEN,
  agent: BLUE,
  loadbalancer: AMBER,
}

export function threadStateTone(state: string, deadlocked = false): Tone {
  return deadlocked ? ROSE : THREAD_STATES[state] ?? GRAY
}

export function methodTone(method: string): Tone {
  return HTTP_METHODS[method.toUpperCase()] ?? GRAY
}

export function layerTone(layer: string): Tone {
  return LAYERS[layer] ?? GRAY
}

export function roleTone(role: string): Tone {
  return ROLES[role.toLowerCase()] ?? GRAY
}

export function latencyTone(ms: number): Tone {
  if (ms >= 1000) return ROSE
  if (ms >= 300) return AMBER
  return GREEN
}

export function deltaTone(value: number | null): string {
  if (value == null || value === 0) return 'text-gray-600'
  return value > 0 ? 'text-amber-400' : 'text-green-400'
}
