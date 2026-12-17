import { Button } from '../ui/Button'
import { AuthCard } from './AuthCard'

interface Props {
  user: string | null
  onRetry: () => void
}

export function ApplicationSignIn({ user, onRetry }: Props) {
  return (
    <AuthCard>
      {user
        ? <p className="font-mono text-sm text-gray-300">Signed in as <span className="text-white">{user}</span>, without a Heimdall role.</p>
        : <p className="font-mono text-sm text-gray-300">Sign in to the application first.</p>}
      <p className="font-mono text-xs text-gray-600">
        This dashboard uses the application&apos;s own sign-in; access goes by the roles in
        heimdall.auth.roles.admin and heimdall.auth.roles.read.
      </p>
      <Button variant="primary" size="lg" onClick={onRetry}>try again</Button>
    </AuthCard>
  )
}
