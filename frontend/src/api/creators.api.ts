import { client } from './client'
import type {
  CreatorResponse,
  CreatorSuggestResponse,
  ItemCreatorResponse,
  CreateCreatorRequest,
  UpdateCreatorRequest,
  AddItemCreatorRequest,
} from '../types/creators'
import type { PageResponse } from '../types/pagination'

export const creatorsApi = {
  getAll: (params: { page?: number; size?: number; query?: string } = {}): Promise<PageResponse<CreatorResponse>> =>
    client
      .get<PageResponse<CreatorResponse>>('/creators', {
        params: { page: params.page ?? 0, size: params.size ?? 20, query: params.query || undefined },
      })
      .then((r) => r.data),

  suggest: (query: string): Promise<CreatorSuggestResponse[]> =>
    client.get<CreatorSuggestResponse[]>('/creators/suggest', { params: { query } }).then((r) => r.data),

  getById: (id: string): Promise<CreatorResponse> =>
    client.get<CreatorResponse>(`/creators/${id}`).then((r) => r.data),

  create: (data: CreateCreatorRequest): Promise<CreatorResponse> =>
    client.post<CreatorResponse>('/creators', data).then((r) => r.data),

  update: (id: string, data: UpdateCreatorRequest): Promise<CreatorResponse> =>
    client.patch<CreatorResponse>(`/creators/${id}`, data).then((r) => r.data),

  delete: (id: string): Promise<void> =>
    client.delete(`/creators/${id}`).then(() => undefined),

  addItemCreator: (itemId: string, data: AddItemCreatorRequest): Promise<ItemCreatorResponse> =>
    client.post<ItemCreatorResponse>(`/items/${itemId}/creators`, data).then((r) => r.data),

  removeItemCreator: (itemId: string, creatorId: string): Promise<void> =>
    client.delete(`/items/${itemId}/creators/${creatorId}`).then(() => undefined),
}
