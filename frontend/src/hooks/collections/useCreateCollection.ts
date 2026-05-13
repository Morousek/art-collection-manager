import { useMutation, useQueryClient } from '@tanstack/react-query'
import { collectionsApi } from '../../api/collections.api'
import { QUERY_KEYS } from '../../constants/queryKeys'
import type { CreateCollectionRequest } from '../../types/collections'

export function useCreateCollection() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: CreateCollectionRequest) => collectionsApi.create(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.collections.list })
    },
  })
}
