import { useQuery } from '@tanstack/react-query'
import { collectionsApi } from '../../api/collections.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function useCollection(id: string | undefined) {
  const query = useQuery({
    queryKey: QUERY_KEYS.collections.detail(id ?? ''),
    queryFn: () => collectionsApi.getById(id!),
    enabled: !!id,
  })
  return { ...query, collection: query.data }
}
