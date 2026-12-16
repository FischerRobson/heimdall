import { useRef, useState } from 'react'
import { Alert, AlertsResponse } from '../types/alerts'
import { useLiveChannel } from './useLive'

const NOTIFY_KEY = 'heimdall.notify'

export function notificationsWanted(): boolean {
  return typeof localStorage !== 'undefined' && localStorage.getItem(NOTIFY_KEY) === 'on'
}

/** Asks for permission; true when notifications will be shown. */
export async function enableNotifications(): Promise<boolean> {
  if (typeof Notification === 'undefined') return false
  const permission = Notification.permission === 'granted' ? 'granted' : await Notification.requestPermission()
  const on = permission === 'granted'
  localStorage.setItem(NOTIFY_KEY, on ? 'on' : 'off')
  return on
}

export function disableNotifications() {
  localStorage.setItem(NOTIFY_KEY, 'off')
}

/** Alerts that fired since the previous poll (none on the first one: nothing is "new" on load). */
export function newlyFiring(previous: Set<string> | null, active: Alert[]): Alert[] {
  if (previous === null) return []
  return active.filter(a => a.status === 'firing' && !previous.has(a.id))
}

/**
 * The alerts, pushed by the live socket for the header badge; a browser notification for each
 * alert that starts firing, when the user turned them on.
 */
export function useAlerts(): AlertsResponse | null {
  const [data, setData] = useState<AlertsResponse | null>(null)
  const seen = useRef<Set<string> | null>(null)

  // the current alerts when subscribing, then whenever they change
  useLiveChannel<AlertsResponse>('alerts', ({ data: next }) => {
    const fresh = newlyFiring(seen.current, next.active)
    seen.current = new Set(next.active.filter(a => a.status === 'firing').map(a => a.id))
    if (fresh.length > 0 && notificationsWanted() && typeof Notification !== 'undefined'
      && Notification.permission === 'granted') {
      fresh.forEach(a => new Notification('Heimdall alert', { body: a.message, tag: a.id }))
    }
    setData(next)
  })

  return data
}
