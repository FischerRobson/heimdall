export interface AuthStatus {
  required: boolean
  authenticated: boolean
  mode?: 'token' | 'quarkus-security'
  role?: string | null
  user?: string | null
}
