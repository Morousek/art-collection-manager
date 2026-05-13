import { useQuery } from '@tanstack/react-query'
import { itemsApi } from '../../api/items.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function useItem(id: string | undefined) {
  const query = useQuery({
    queryKey: QUERY_KEYS.items.detail(id ?? ''),
    queryFn: () => itemsApi.getById(id!),
    enabled: !!id,
  })
  return { ...query, item: query.data }
}
