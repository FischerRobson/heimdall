export interface Alert {
  id: string
  rule: string
  subject: string
  status: 'pending' | 'firing' | 'resolved'
  value: number
  threshold: number
  unit: string
  message: string
  startedAt: number
  firedAt: number
  resolvedAt: number
}

export interface AlertRuleView {
  key: string
  description: string
  unit: string
  enabled: boolean
  threshold: number
  forMs: number
}

export interface AlertsResponse {
  enabled: boolean
  webhook: boolean
  active: Alert[]
  history: Alert[]
  rules: AlertRuleView[]
}
