import { ReactNode } from 'react'
import { FeaturesContext } from '../../hooks/useFeatures'
import { BifrostLoader } from '../BifrostLoader'
import { ApplicationSignIn } from './ApplicationSignIn'
import { LoginScreen } from './LoginScreen'
import { useAuthGate } from './useAuthGate'

interface Props {
  children: ReactNode
}

export function AuthGate({ children }: Props) {
  const { state, features, user, check } = useAuthGate()

  if (state === 'checking') return <BifrostLoader />
  if (state === 'login') return <LoginScreen onSuccess={check} />
  if (state === 'app-sign-in') return <ApplicationSignIn user={user} onRetry={check} />
  return <FeaturesContext.Provider value={features}>{children}</FeaturesContext.Provider>
}
