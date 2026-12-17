import { AuthStatus } from '../types/auth'
import { getJson } from './api'

export const UNAUTHORIZED_EVENT = 'heimdall:unauthorized'

export function fetchAuthStatus(): Promise<AuthStatus | null> {
  return getJson<AuthStatus>('api/auth/status').catch(() => null)
}

export function needsSignIn(status: AuthStatus | null): boolean {
  return !!status?.required && !status.authenticated
}
