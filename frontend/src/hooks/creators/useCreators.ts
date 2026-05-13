import { useQuery } from '@tanstack/react-query'
import { creatorsApi } from '../../api/creators.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function useCreators(options: { page?: number; size?: number; query?: string } = {}) {
  const { page = 0, size = 20, query } = options
  return useQuery({
    queryKey: QUERY_KEYS.creators.list(page, size, query),
    queryFn: () => creatorsApi.getAll({ page, size, query }),
  })
}

export function useCreator(id: string | undefined) {
  return useQuery({
    queryKey: QUERY_KEYS.creators.detail(id ?? ''),
    queryFn: () => creatorsApi.getById(id!),
    enabled: !!id,
  })
}

export function useCreatorSuggest(query: string) {
  return useQuery({
    queryKey: QUERY_KEYS.creators.suggest(query),
    queryFn: () => creatorsApi.suggest(query),
    enabled: query.length >= 2,
  })
}

