import { useLiveResource } from '../../hooks/useLiveResource'
import { useSearch } from '../../hooks/useSearch'
import { ErrorGroup } from '../../types/errors'
import { deleteJson } from '../../utils/api'

const PATH = 'api/errors'
const NO_GROUPS: ErrorGroup[] = []

function searchText(group: ErrorGroup) {
  return `${group.type} ${group.location} ${group.message ?? ''}`
}

export function useErrors() {
  const resource = useLiveResource<ErrorGroup[]>(PATH, 'errors')
  const search = useSearch(resource.data ?? NO_GROUPS, searchText)

  const clear = () => deleteJson(PATH).then(resource.reload).catch(() => undefined)

  return {
    groups: resource.data,
    shown: search.results,
    query: search.query,
    setQuery: search.setQuery,
    error: resource.error,
    reload: resource.reload,
    now: resource.receivedAt,
    clear,
  }
}
