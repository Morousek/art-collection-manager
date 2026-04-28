import { useMutation, useQueryClient } from '@tanstack/react-query'
import { counterpartiesApi } from '../../api/counterparties.api'
import { QUERY_KEYS } from '../../constants/queryKeys'
import type { CreateCounterpartyRequest, UpdateCounterpartyRequest } from '../../types/counterparties'

export function useCounterpartyMutations() {
  const queryClient = useQueryClient()

  function invalidateCounterparties() {
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.counterparties.root })
  }

  const create = useMutation({
    mutationFn: (data: CreateCounterpartyRequest) => counterpartiesApi.create(data),
    onSuccess: invalidateCounterparties,
  })

  const update = useMutation({
    mutationFn: ({ id, data }: { id: string; data: UpdateCounterpartyRequest }) =>
      counterpartiesApi.update(id, data),
    onSuccess: invalidateCounterparties,
  })

  const remove = useMutation({
    mutationFn: (id: string) => counterpartiesApi.delete(id),
    onSuccess: invalidateCounterparties,
  })

  return { create, update, remove }
}
