import { client } from './client'
import type {
  LoanResponse,
  LoanListItemResponse,
  ItemLoanSummaryResponse,
  LoanType,
  LoanStatus,
  CreateLoanRequest,
  UpdateLoanRequest,
  ReturnLoanRequest,
} from '../types/loans'
import type { PageResponse } from '../types/pagination'

export const loansApi = {
  getAll: (params: {
    page?: number
    size?: number
    loanType?: LoanType
    status?: LoanStatus
  } = {}): Promise<PageResponse<LoanListItemResponse>> =>
    client
      .get<PageResponse<LoanListItemResponse>>('/loans', {
        params: {
          page: params.page ?? 0,
          size: params.size ?? 20,
          loanType: params.loanType,
          status: params.status,
        },
      })
      .then((r) => r.data),

  getById: (id: string): Promise<LoanResponse> =>
    client.get<LoanResponse>(`/loans/${id}`).then((r) => r.data),

  getByItem: (itemId: string): Promise<ItemLoanSummaryResponse[]> =>
    client.get<ItemLoanSummaryResponse[]>(`/items/${itemId}/loans`).then((r) => r.data),

  getByCounterparty: (counterpartyId: string): Promise<LoanListItemResponse[]> =>
    client.get<LoanListItemResponse[]>(`/counterparties/${counterpartyId}/loans`).then((r) => r.data),

  create: (data: CreateLoanRequest): Promise<LoanResponse> =>
    client.post<LoanResponse>('/loans', data).then((r) => r.data),

  update: (id: string, data: UpdateLoanRequest): Promise<LoanResponse> =>
    client.patch<LoanResponse>(`/loans/${id}`, data).then((r) => r.data),

  returnLoan: (id: string, data?: ReturnLoanRequest): Promise<LoanResponse> =>
    client.post<LoanResponse>(`/loans/${id}/return`, data ?? {}).then((r) => r.data),

  returnLoanItem: (loanId: string, loanItemId: string, data?: ReturnLoanRequest): Promise<LoanResponse> =>
    client
      .post<LoanResponse>(`/loans/${loanId}/items/${loanItemId}/return`, data ?? {})
      .then((r) => r.data),
}
