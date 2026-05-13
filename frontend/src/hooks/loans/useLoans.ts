import { useQuery } from '@tanstack/react-query'
import { loansApi } from '../../api/loans.api'
import { QUERY_KEYS } from '../../constants/queryKeys'
import type { LoanType, LoanStatus } from '../../types/loans'

export function useLoans(params: { page?: number; size?: number; loanType?: LoanType; status?: LoanStatus } = {}) {
  const { page = 0, size = 20, loanType, status } = params
  const query = useQuery({
    queryKey: QUERY_KEYS.loans.list({ page, size, loanType, status }),
    queryFn: () => loansApi.getAll({ page, size, loanType, status }),
  })
  return { ...query, data: query.data }
}

export function useLoan(id: string | undefined) {
  const query = useQuery({
    queryKey: QUERY_KEYS.loans.detail(id ?? ''),
    queryFn: () => loansApi.getById(id!),
    enabled: !!id,
  })
  return { loan: query.data, ...query }
}

export function useLoansByItem(itemId: string | undefined) {
  const query = useQuery({
    queryKey: QUERY_KEYS.loans.byItem(itemId ?? ''),
    queryFn: () => loansApi.getByItem(itemId!),
    enabled: !!itemId,
  })
  return { loans: query.data ?? [], ...query }
}

export function useLoansByCounterparty(counterpartyId: string | undefined) {
  const query = useQuery({
    queryKey: QUERY_KEYS.loans.byCounterparty(counterpartyId ?? ''),
    queryFn: () => loansApi.getByCounterparty(counterpartyId!),
    enabled: !!counterpartyId,
  })
  return { loans: query.data ?? [], ...query }
}
