import { client } from './client'
import type {
  CounterpartyResponse,
  CounterpartySummaryResponse,
  CreateCounterpartyRequest,
  UpdateCounterpartyRequest,
} from '../types/counterparties'

export const counterpartiesApi = {
  getById: (id: string): Promise<CounterpartyResponse> =>
    client.get<CounterpartyResponse>(`/counterparties/${id}`).then((r) => r.data),

  suggest: (query: string): Promise<CounterpartySummaryResponse[]> =>
    client
      .get<CounterpartySummaryResponse[]>('/counterparties/suggest', { params: { query } })
      .then((r) => r.data),

  create: (data: CreateCounterpartyRequest): Promise<CounterpartyResponse> =>
    client.post<CounterpartyResponse>('/counterparties', data).then((r) => r.data),

  update: (id: string, data: UpdateCounterpartyRequest): Promise<CounterpartyResponse> =>
    client.patch<CounterpartyResponse>(`/counterparties/${id}`, data).then((r) => r.data),

  delete: (id: string): Promise<void> =>
    client.delete(`/counterparties/${id}`).then(() => undefined),
}
