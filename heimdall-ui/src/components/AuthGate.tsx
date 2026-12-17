import { FormEvent, ReactNode, useCallback, useEffect, useState } from 'react'
import { apiUrl } from '../utils/api'
import { Features, FeaturesContext } from '../hooks/useFeatures'
import { BifrostLoader } from './BifrostLoader'

type State = 'checking' | 'login' | 'app-sign-in' | 'ready'

interface AuthStatus {
  required: boolean
  authenticated: boolean
  /** token (heimdall.auth.token) or quarkus-security (the application's own sign-in) */
  mode?: 'token' | 'quarkus-security'
  role?: string | null
  user?: string | null
}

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
  const [user, setUser] = useState<string | null>(null)

  const check = useCallback(() => {
    fetch(apiUrl('api/auth/status'))
      .then(res => (res.ok ? res.json() : null))
      .then((status: AuthStatus | null) => {
        if (status && status.required && !status.authenticated) {
          setUser(status.user ?? null)
          setState(status.mode === 'quarkus-security' ? 'app-sign-in' : 'login')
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
    // the session or the sign-in is gone: ask the backend which screen to show
    const onUnauthorized = () => check()
    window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
  }, [check])

  if (state === 'checking') return <BifrostLoader />
  if (state === 'login') return <LoginScreen onSuccess={check} />
  if (state === 'app-sign-in') return <ApplicationSignIn user={user} onRetry={check} />
  return <FeaturesContext.Provider value={features}>{children}</FeaturesContext.Provider>
}

/**
 * heimdall.auth.mode=quarkus-security: the application signs people in, not Heimdall.
 * Either nobody is signed in, or the user has none of the Heimdall roles.
 */
function ApplicationSignIn({ user, onRetry }: { user: string | null, onRetry: () => void }) {
  return (
    <div className="min-h-screen bg-gray-950 flex items-center justify-center p-6">
      <div className="w-full max-w-sm bg-gray-900 border border-gray-700 rounded-xl p-6 flex flex-col gap-4">
        <h1 className="text-white font-mono text-xl tracking-widest">HEIMDALL</h1>
        {user
          ? <p className="font-mono text-sm text-gray-300">Signed in as <span className="text-white">{user}</span>, without a Heimdall role.</p>
          : <p className="font-mono text-sm text-gray-300">Sign in to the application first.</p>}
        <p className="font-mono text-xs text-gray-600">
          This dashboard uses the application&apos;s own sign-in; access goes by the roles in
          heimdall.auth.roles.admin and heimdall.auth.roles.read.
        </p>
        <button
          type="button"
          onClick={onRetry}
          className="font-mono text-xs tracking-widest uppercase px-3 py-2 rounded border border-green-400 text-green-400 hover:bg-green-400/5 transition-colors"
        >
          try again
        </button>
      </div>
    </div>
  )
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
