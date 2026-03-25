import { useQuery } from '@tanstack/react-query'
import { itemsApi } from '../../api/items.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function useItems(
  collectionId: string | undefined,
  options: { recursive?: boolean; page?: number; size?: number } = {},
) {
  const { recursive = false, page = 0, size = 20 } = options
  const query = useQuery({
    queryKey: [...QUERY_KEYS.items.byCollection(collectionId ?? ''), { recursive, page, size }],
    queryFn: () => itemsApi.getByCollection(collectionId!, { recursive, page, size }),
    enabled: !!collectionId,
  })
  return { ...query, data: query.data }
}

export function useAllItems(options: { page?: number; size?: number } = {}) {
  const { page = 0, size = 20 } = options
  const query = useQuery({
    queryKey: QUERY_KEYS.items.all(page, size),
    queryFn: () => itemsApi.getAll({ page, size }),
  })
  return { ...query, data: query.data }
}
