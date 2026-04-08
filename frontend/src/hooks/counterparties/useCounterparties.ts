import { useQuery } from '@tanstack/react-query'
import { counterpartiesApi } from '../../api/counterparties.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function useCounterparty(id: string | undefined) {
  const query = useQuery({
    queryKey: QUERY_KEYS.counterparties.detail(id ?? ''),
    queryFn: () => counterpartiesApi.getById(id!),
    enabled: !!id,
  })
  return { counterparty: query.data, ...query }
}

export function useCounterpartySuggest(query: string) {
  const q = useQuery({
    queryKey: QUERY_KEYS.counterparties.suggest(query),
    queryFn: () => counterpartiesApi.suggest(query),
    enabled: query.length > 0,
  })
  return { suggestions: q.data ?? [], ...q }
}
