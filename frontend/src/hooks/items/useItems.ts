import { useQuery } from '@tanstack/react-query'
import { itemsApi } from '../../api/items.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function useItems(collectionId: string | undefined, recursive = false) {
  const query = useQuery({
    queryKey: [...QUERY_KEYS.collections.items(collectionId ?? ''), { recursive }],
    queryFn: () => itemsApi.getAll(collectionId!, recursive),
    enabled: !!collectionId,
  })
  return { ...query, items: query.data ?? [] }
}
