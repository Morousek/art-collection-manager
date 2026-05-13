import { useMutation, useQueryClient } from '@tanstack/react-query'
import { groupsApi } from '../../api/groups.api'
import { QUERY_KEYS } from '../../constants/queryKeys'
import type { CreateGroupRequest, UpdateGroupRequest } from '../../types/groups'

export function useGroupMutations() {
  const queryClient = useQueryClient()

  function invalidateGroups() {
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.groups.root })
  }

  const create = useMutation({
    mutationFn: (data: CreateGroupRequest) => groupsApi.create(data),
    onSuccess: invalidateGroups,
  })

  const update = useMutation({
    mutationFn: ({ id, data }: { id: string; data: UpdateGroupRequest }) => groupsApi.update(id, data),
    onSuccess: invalidateGroups,
  })

  const remove = useMutation({
    mutationFn: (id: string) => groupsApi.delete(id),
    onSuccess: invalidateGroups,
  })

  const addItem = useMutation({
    mutationFn: ({ groupId, itemId }: { groupId: string; itemId: string }) => groupsApi.addItem(groupId, itemId),
    onSuccess: invalidateGroups,
  })

  const removeItem = useMutation({
    mutationFn: ({ groupId, itemId }: { groupId: string; itemId: string }) => groupsApi.removeItem(groupId, itemId),
    onSuccess: invalidateGroups,
  })

  return { create, update, remove, addItem, removeItem }
}
