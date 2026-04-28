import { useQuery } from '@tanstack/react-query'
import { groupsApi } from '../../api/groups.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function useGroups(options: { page?: number; size?: number } = {}) {
  const { page = 0, size = 20 } = options
  const query = useQuery({
    queryKey: QUERY_KEYS.groups.list(page, size),
    queryFn: () => groupsApi.getAll({ page, size }),
  })
  return { ...query, data: query.data }
}

export function useGroup(id: string | undefined) {
  const query = useQuery({
    queryKey: QUERY_KEYS.groups.detail(id ?? ''),
    queryFn: () => groupsApi.getById(id!),
    enabled: !!id,
  })
  return { group: query.data, ...query }
}

export function useGroupItems(id: string | undefined, options: { page?: number; size?: number } = {}) {
  const { page = 0, size = 20 } = options
  const query = useQuery({
    queryKey: QUERY_KEYS.groups.items(id ?? '', page, size),
    queryFn: () => groupsApi.getItems(id!, { page, size }),
    enabled: !!id,
  })
  return { ...query, data: query.data }
}
