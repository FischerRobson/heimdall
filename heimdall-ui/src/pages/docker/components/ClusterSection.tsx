import { GroupHeader } from '../../../components/ui/GroupHeader'
import { DockerContainer } from '../../../types/docker'
import { plural } from '../../../utils/format'
import { ContainerCard } from './ContainerCard'

interface Props {
  cluster: string
  containers: DockerContainer[]
}

export function ClusterSection({ cluster, containers }: Props) {
  return (
    <div className="mb-6">
      <GroupHeader title={cluster} count={plural(containers.length, 'container')} titleClassName="text-blue-400" />
      <div className="grid grid-cols-2 gap-3">
        {containers.map(container => <ContainerCard key={container.shortId} container={container} />)}
      </div>
    </div>
  )
}
