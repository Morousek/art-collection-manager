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

export function useAllItems(options: { query?: string; page?: number; size?: number } = {}) {
  const { query: searchQuery, page = 0, size = 20 } = options
  const result = useQuery({
    queryKey: QUERY_KEYS.items.list(page, size, searchQuery),
    queryFn: () => itemsApi.getAll({ query: searchQuery, page, size }),
  })
  return { ...result, data: result.data }
}

export function useItemSuggest(query: string) {
  return useQuery({
    queryKey: QUERY_KEYS.items.suggest(query),
    queryFn: () => itemsApi.suggest(query),
    enabled: query.length >= 2,
  })
}
