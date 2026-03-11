import { useQuery } from '@tanstack/react-query'
import { collectionsApi } from '../../api/collections.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function useCollection(id: string | undefined) {
  return useQuery({
    queryKey: QUERY_KEYS.collections.detail(id!),
    queryFn: () => collectionsApi.getById(id!),
    enabled: !!id,
  })
}
