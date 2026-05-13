export type CounterpartyType = 'PERSON' | 'ORGANIZATION'

export interface CounterpartyResponse {
  id: string
  name: string
  type: CounterpartyType
  email: string | null
  phone: string | null
  note: string | null
  createdAt: string
  updatedAt: string
}

export interface CounterpartySummaryResponse {
  id: string
  name: string
  type: CounterpartyType
}

export interface CreateCounterpartyRequest {
  name: string
  type: CounterpartyType
  email?: string | null
  phone?: string | null
  note?: string | null
}

export interface UpdateCounterpartyRequest {
  name: string
  type: CounterpartyType
  email?: string | null
  phone?: string | null
  note?: string | null
}
