import { useMutation, useQueryClient } from '@tanstack/react-query'
import { loansApi } from '../../api/loans.api'
import { QUERY_KEYS } from '../../constants/queryKeys'
import type { CreateLoanRequest, UpdateLoanRequest, ReturnLoanRequest } from '../../types/loans'

export function useLoanMutations() {
  const queryClient = useQueryClient()

  function invalidateAll() {
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.loans.root })
  }

  function invalidateDetail(id: string) {
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.loans.detail(id) })
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.loans.root })
  }

  const create = useMutation({
    mutationFn: (data: CreateLoanRequest) => loansApi.create(data),
    onSuccess: invalidateAll,
  })

  const update = useMutation({
    mutationFn: ({ id, data }: { id: string; data: UpdateLoanRequest }) => loansApi.update(id, data),
    onSuccess: (_, { id }) => invalidateDetail(id),
  })

  const returnLoan = useMutation({
    mutationFn: ({ id, data }: { id: string; data?: ReturnLoanRequest }) => loansApi.returnLoan(id, data),
    // Returning a loan affects status, all items and counterparty view — invalidate everything
    onSuccess: invalidateAll,
  })

  const returnLoanItem = useMutation({
    mutationFn: ({ loanId, loanItemId, data }: { loanId: string; loanItemId: string; data?: ReturnLoanRequest }) =>
      loansApi.returnLoanItem(loanId, loanItemId, data),
    // Returning an item affects the item's loan tab, loan detail and possibly the list status
    onSuccess: invalidateAll,
  })

  return { create, update, returnLoan, returnLoanItem }
}
