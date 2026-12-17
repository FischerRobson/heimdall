import { Button } from '../ui/Button'
import { AuthCard } from './AuthCard'
import { useLogin } from './useLogin'

interface Props {
  onSuccess: () => void
}

export function LoginScreen({ onSuccess }: Props) {
  const { token, setToken, error, sending, submit } = useLogin(onSuccess)

  return (
    <AuthCard onSubmit={submit}>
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
      <Button type="submit" variant="primary" size="lg" disabled={sending || token.length === 0}>
        {sending ? 'checking…' : 'enter'}
      </Button>
    </AuthCard>
  )
}
