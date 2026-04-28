import { useMutation, useQueryClient } from '@tanstack/react-query'
import { collectionsApi } from '../../api/collections.api'
import { QUERY_KEYS } from '../../constants/queryKeys'
import type { UpdateCollectionRequest } from '../../types/collections'

export function useCollectionMutations() {
  const queryClient = useQueryClient()

  const update = useMutation({
    mutationFn: ({ id, data }: { id: string; data: UpdateCollectionRequest }) =>
      collectionsApi.update(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.collections.list })
    },
  })

  const remove = useMutation({
    mutationFn: (id: string) => collectionsApi.delete(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.collections.list })
    },
  })

  return { update, remove }
}
