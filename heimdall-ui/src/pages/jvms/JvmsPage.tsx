import { EmptyState, ErrorState, LoadingState } from '../../components/PageState'
import { SectionTitle } from '../../components/ui/SectionTitle'
import { useFeature } from '../../hooks/useFeatures'
import { JvmRow } from './components/JvmRow'
import { SourceBanner } from './components/SourceBanner'
import { useLocalJvms } from './useLocalJvms'

interface Props {
  onConnected: () => void
}

export function JvmsPage({ onConnected }: Props) {
  const { jvms, source, error, reload, attaching, choose } = useLocalJvms(onConnected)
  const admin = useFeature('admin')

  if (error && !jvms) return <div className="p-6"><ErrorState text="could not list the JVMs" detail={error} onRetry={reload} /></div>
  if (!jvms) return <div className="p-6"><LoadingState /></div>

  return (
    <div className="p-6 max-w-3xl">
      <SectionTitle as="h2" className="mb-3">JVMs on this machine</SectionTitle>
      {source && <SourceBanner source={source} />}
      {error && <p className="font-mono text-xs text-rose-400 mb-2" role="alert">{error}</p>}
      {jvms.length === 0
        ? <EmptyState text="no other JVMs" hint="Java processes of this user show up here" />
        : (
          <table className="w-full font-mono text-xs">
            <tbody>
              {jvms.map(jvm => (
                <JvmRow
                  key={jvm.pid}
                  jvm={jvm}
                  canWatch={admin}
                  attaching={attaching === jvm.pid}
                  disabled={attaching !== null}
                  onWatch={choose}
                />
              ))}
            </tbody>
          </table>
        )}
    </div>
  )
}
