import { useMutation, useQueryClient } from '@tanstack/react-query'
import { itemsApi } from '../../api/items.api'
import { QUERY_KEYS } from '../../constants/queryKeys'
import type { CreateItemRequest, UpdateItemRequest } from '../../types/items'

export function useItemMutations() {
  const queryClient = useQueryClient()

  function invalidateItems() {
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.items.root })
  }

  const create = useMutation({
    mutationFn: ({ cId, data }: { cId: string; data: CreateItemRequest }) =>
      itemsApi.create(cId, data),
    onSuccess: invalidateItems,
  })

  const update = useMutation({
    mutationFn: ({ id, data }: { id: string; data: UpdateItemRequest }) =>
      itemsApi.update(id, data),
    onSuccess: invalidateItems,
  })

  const remove = useMutation({
    mutationFn: (id: string) => itemsApi.delete(id),
    onSuccess: () => {
      invalidateItems()
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.groups.root })
    },
  })

  const transfer = useMutation({
    mutationFn: ({ id, targetCollectionId }: { id: string; targetCollectionId: string }) =>
      itemsApi.transfer(id, targetCollectionId),
    onSuccess: () => {
      invalidateItems()
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.collections.list })
    },
  })

  return { create, update, remove, transfer }
}
