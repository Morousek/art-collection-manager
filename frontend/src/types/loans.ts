import type { CounterpartyResponse, CounterpartySummaryResponse } from './counterparties'

export type LoanType = 'OUTGOING' | 'INCOMING'
export type LoanStatus = 'ACTIVE' | 'OVERDUE' | 'RETURNED'

export interface LoanItemResponse {
  id: string
  itemId: string
  itemName: string
  collectionName: string
  returnedAt: string | null
  notes: string | null
}

export interface LoanResponse {
  id: string
  loanType: LoanType
  status: LoanStatus
  counterparty: CounterpartyResponse
  loanedAt: string
  expectedReturnAt: string | null
  returnedAt: string | null
  purpose: string | null
  notes: string | null
  items: LoanItemResponse[]
  createdAt: string
  updatedAt: string
}

export interface ItemLoanSummaryResponse {
  id: string
  loanType: LoanType
  status: LoanStatus
  counterparty: CounterpartySummaryResponse
  loanedAt: string
  expectedReturnAt: string | null
  itemReturnedAt: string | null
}

export interface LoanListItemResponse {
  id: string
  loanType: LoanType
  status: LoanStatus
  counterparty: CounterpartySummaryResponse
  loanedAt: string
  expectedReturnAt: string | null
  itemCount: number
}

export interface CreateLoanItemRequest {
  itemId: string
  notes?: string | null
}

export interface CreateLoanRequest {
  counterpartyId: string
  loanType: LoanType
  loanedAt: string
  expectedReturnAt?: string | null
  purpose?: string | null
  notes?: string | null
  items: CreateLoanItemRequest[]
}

export interface UpdateLoanRequest {
  expectedReturnAt?: string | null
  purpose?: string | null
  notes?: string | null
}

export interface ReturnLoanRequest {
  returnedAt?: string | null
}
