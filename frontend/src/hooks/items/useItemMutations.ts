import { useMutation, useQueryClient } from '@tanstack/react-query'
import { itemsApi } from '../../api/items.api'
import { QUERY_KEYS } from '../../constants/queryKeys'
import type { CreateItemRequest, UpdateItemRequest } from '../../types/items'

export function useItemMutations(collectionId?: string) {
  const queryClient = useQueryClient()

  function invalidateList(cId: string) {
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.items.byCollection(cId) })
    queryClient.invalidateQueries({ queryKey: ['items'] })
  }

  const create = useMutation({
    mutationFn: ({ cId, data }: { cId: string; data: CreateItemRequest }) =>
      itemsApi.create(cId, data),
    onSuccess: (_, { cId }) => invalidateList(cId),
  })

  const update = useMutation({
    mutationFn: ({ id, data }: { id: string; data: UpdateItemRequest }) =>
      itemsApi.update(id, data),
    onSuccess: (item) => {
      invalidateList(item.collectionId)
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.items.detail(item.id) })
    },
  })

  const remove = useMutation({
    mutationFn: ({ id }: { id: string; collectionId: string }) => itemsApi.delete(id),
    onSuccess: (_, { collectionId: cId }) => invalidateList(cId),
  })

  return { create, update, remove }
}
