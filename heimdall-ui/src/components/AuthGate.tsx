import { FormEvent, ReactNode, useCallback, useEffect, useState } from 'react'
import { apiUrl } from '../utils/api'
import { Features, FeaturesContext } from '../hooks/useFeatures'
import { BifrostLoader } from './BifrostLoader'

type State = 'checking' | 'login' | 'ready'

/** Fired (on window) by anything that finds out the session is gone, e.g. the live socket. */
export const UNAUTHORIZED_EVENT = 'heimdall:unauthorized'

/**
 * Shows the login when the backend has heimdall.auth.token set and this browser has no
 * session yet; otherwise renders the dashboard, with the feature switches in context.
 * A backend that can't be reached at all goes straight to the dashboard, which shows
 * itself as offline and keeps retrying.
 */
export function AuthGate({ children }: { children: ReactNode }) {
  const [state, setState] = useState<State>('checking')
  const [features, setFeatures] = useState<Features>({})

  const check = useCallback(() => {
    fetch(apiUrl('api/auth/status'))
      .then(res => (res.ok ? res.json() : null))
      .then((status: { required: boolean, authenticated: boolean } | null) => {
        if (status && status.required && !status.authenticated) {
          setState('login')
          return
        }
        setState('ready')
        return fetch(apiUrl('api/features'))
          .then(res => (res.ok ? res.json() : {}))
          .then(setFeatures)
      })
      .catch(() => setState('ready'))
  }, [])

  useEffect(check, [check])

  useEffect(() => {
    const onUnauthorized = () => setState('login')
    window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
  }, [])

  if (state === 'checking') return <BifrostLoader />
  if (state === 'login') return <LoginScreen onSuccess={check} />
  return <FeaturesContext.Provider value={features}>{children}</FeaturesContext.Provider>
}

function LoginScreen({ onSuccess }: { onSuccess: () => void }) {
  const [token, setToken] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [sending, setSending] = useState(false)

  const submit = (e: FormEvent) => {
    e.preventDefault()
    setSending(true)
    setError(null)
    fetch(apiUrl('api/auth/login'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ token }),
    })
      .then(res => {
        if (res.ok) return onSuccess()
        setError(res.status === 429 ? 'too many attempts — wait a minute' : 'wrong token')
      })
      .catch(() => setError('backend not reachable'))
      .finally(() => setSending(false))
  }

  return (
    <div className="min-h-screen bg-gray-950 flex items-center justify-center p-6">
      <form onSubmit={submit} className="w-full max-w-sm bg-gray-900 border border-gray-700 rounded-xl p-6 flex flex-col gap-4">
        <h1 className="text-white font-mono text-xl tracking-widest">HEIMDALL</h1>
        <label className="flex flex-col gap-2">
          <span className="font-mono text-xs text-gray-500 tracking-widest uppercase">access token</span>
          <input
            type="password"
            autoFocus
            autoComplete="current-password"
            value={token}
            onChange={e => setToken(e.target.value)}
            className="bg-gray-950 border border-gray-700 rounded px-3 py-2 font-mono text-sm text-gray-200 focus:border-green-400 outline-none"
          />
        </label>
        <p className="font-mono text-xs text-gray-600">the value of heimdall.auth.token in the application&apos;s configuration</p>
        {error && <p className="font-mono text-xs text-rose-400" role="alert">{error}</p>}
        <button
          type="submit"
          disabled={sending || token.length === 0}
          className="font-mono text-xs tracking-widest uppercase px-3 py-2 rounded border border-green-400 text-green-400 hover:bg-green-400/5 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
        >
          {sending ? 'checking…' : 'enter'}
        </button>
      </form>
    </div>
  )
}
