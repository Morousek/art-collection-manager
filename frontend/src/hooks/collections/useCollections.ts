import { useQuery } from '@tanstack/react-query'
import { collectionsApi } from '../../api/collections.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function useCollections() {
  const query = useQuery({
    queryKey: QUERY_KEYS.collections.list,
    queryFn: collectionsApi.getAll,
  })
  return { ...query, collections: query.data ?? [] }
}
