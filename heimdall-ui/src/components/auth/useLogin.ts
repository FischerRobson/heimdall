import { FormEvent, useState } from 'react'
import { HttpError, postJson } from '../../utils/api'

function loginError(err: unknown) {
  if (!(err instanceof HttpError)) return 'backend not reachable'
  return err.status === 429 ? 'too many attempts — wait a minute' : 'wrong token'
}

export function useLogin(onSuccess: () => void) {
  const [token, setToken] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [sending, setSending] = useState(false)

  const submit = (event: FormEvent) => {
    event.preventDefault()
    setSending(true)
    setError(null)
    postJson('api/auth/login', { token })
      .then(onSuccess)
      .catch(err => setError(loginError(err)))
      .finally(() => setSending(false))
  }

  return { token, setToken, error, sending, submit }
}
