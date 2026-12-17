import { useCallback, useEffect, useState } from 'react'
import { Features } from '../../hooks/useFeatures'
import { getJson } from '../../utils/api'
import { fetchAuthStatus, needsSignIn, UNAUTHORIZED_EVENT } from '../../utils/auth'

export type GateState = 'checking' | 'login' | 'app-sign-in' | 'ready'

export function useAuthGate() {
  const [state, setState] = useState<GateState>('checking')
  const [features, setFeatures] = useState<Features>({})
  const [user, setUser] = useState<string | null>(null)

  const check = useCallback(() => {
    fetchAuthStatus().then(status => {
      if (status && needsSignIn(status)) {
        setUser(status.user ?? null)
        setState(status.mode === 'quarkus-security' ? 'app-sign-in' : 'login')
        return
      }
      setState('ready')
      getJson<Features>('api/features').then(setFeatures, () => setFeatures({}))
    })
  }, [])

  useEffect(check, [check])

  useEffect(() => {
    window.addEventListener(UNAUTHORIZED_EVENT, check)
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, check)
  }, [check])

  return { state, features, user, check }
}
