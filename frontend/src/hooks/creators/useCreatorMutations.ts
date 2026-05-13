import { useMutation, useQueryClient } from '@tanstack/react-query'
import { creatorsApi } from '../../api/creators.api'
import type { CreateCreatorRequest, UpdateCreatorRequest, AddItemCreatorRequest } from '../../types/creators'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function useCreatorMutations() {
  const queryClient = useQueryClient()

  function invalidateCreators() {
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.creators.root })
  }

  function invalidateCreatorsAndItems() {
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.creators.root })
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.items.root })
  }

  const create = useMutation({
    mutationFn: (data: CreateCreatorRequest) => creatorsApi.create(data),
    onSuccess: invalidateCreators,
  })

  const update = useMutation({
    mutationFn: ({ id, data }: { id: string; data: UpdateCreatorRequest }) => creatorsApi.update(id, data),
    onSuccess: invalidateCreatorsAndItems,
  })

  const remove = useMutation({
    mutationFn: (id: string) => creatorsApi.delete(id),
    onSuccess: invalidateCreatorsAndItems,
  })

  return { create, update, remove }
}

export function useItemCreatorMutations(itemId: string) {
  const queryClient = useQueryClient()

  function invalidate() {
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.items.detail(itemId) })
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.items.root })
  }

  const add = useMutation({
    mutationFn: (data: AddItemCreatorRequest) => creatorsApi.addItemCreator(itemId, data),
    onSuccess: invalidate,
  })

  const remove = useMutation({
    mutationFn: (creatorId: string) => creatorsApi.removeItemCreator(itemId, creatorId),
    onSuccess: invalidate,
  })

  return { add, remove }
}
