import { useState } from 'react'
import { disableNotifications, enableNotifications, notificationsWanted } from '../../hooks/useAlerts'

export function useNotificationToggle() {
  const [enabled, setEnabled] = useState(notificationsWanted)
  const [denied, setDenied] = useState(false)

  const toggle = async () => {
    if (enabled) {
      disableNotifications()
      setEnabled(false)
      return
    }
    const granted = await enableNotifications()
    setEnabled(granted)
    setDenied(!granted)
  }

  return { enabled, denied, toggle }
}
