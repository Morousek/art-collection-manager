import { useMutation, useQueryClient } from '@tanstack/react-query'
import { attributesApi } from '../../api/attributes.api'
import { QUERY_KEYS } from '../../constants/queryKeys'
import type {
  CreateAttributeRequest,
  UpdateAttributeRequest,
  ReorderAttributesRequest,
} from '../../types/attributes'

export function useAttributeMutations(collectionId: string) {
  const queryClient = useQueryClient()

  const invalidate = () =>
    queryClient.invalidateQueries({
      queryKey: QUERY_KEYS.collections.attributes(collectionId),
    })

  const create = useMutation({
    mutationFn: (data: CreateAttributeRequest) => attributesApi.create(collectionId, data),
    onSuccess: invalidate,
  })

  const update = useMutation({
    mutationFn: ({ attrId, data }: { attrId: string; data: UpdateAttributeRequest }) =>
      attributesApi.update(collectionId, attrId, data),
    onSuccess: invalidate,
  })

  const remove = useMutation({
    mutationFn: (attrId: string) => attributesApi.delete(collectionId, attrId),
    onSuccess: invalidate,
  })

  const reorder = useMutation({
    mutationFn: (data: ReorderAttributesRequest) => attributesApi.reorder(collectionId, data),
    onSuccess: invalidate,
  })

  return { create, update, remove, reorder }
}
