import { client } from './client'
import type { CreateItemRequest, ItemListResponse, ItemResponse, ItemSuggestResponse, UpdateItemRequest } from '../types/items'
import type { PageResponse } from '../types/pagination'

export const itemsApi = {
  getAll: (params: { query?: string; page?: number; size?: number } = {}): Promise<PageResponse<ItemListResponse>> =>
    client
      .get<PageResponse<ItemListResponse>>('/items', {
        params: { query: params.query || undefined, page: params.page ?? 0, size: params.size ?? 20 },
      })
      .then((r) => r.data),

  suggest: (query: string): Promise<ItemSuggestResponse[]> =>
    client.get<ItemSuggestResponse[]>('/items/suggest', { params: { query } }).then((r) => r.data),

  getByCollection: (
    collectionId: string,
    params: { recursive?: boolean; page?: number; size?: number } = {},
  ): Promise<PageResponse<ItemListResponse>> =>
    client
      .get<PageResponse<ItemListResponse>>(`/collections/${collectionId}/items`, {
        params: { recursive: params.recursive ?? false, page: params.page ?? 0, size: params.size ?? 20 },
      })
      .then((r) => r.data),

  getById: (id: string): Promise<ItemResponse> =>
    client.get<ItemResponse>(`/items/${id}`).then((r) => r.data),

  create: (collectionId: string, data: CreateItemRequest): Promise<ItemResponse> =>
    client.post<ItemResponse>(`/collections/${collectionId}/items`, data).then((r) => r.data),

  update: (id: string, data: UpdateItemRequest): Promise<ItemResponse> =>
    client.patch<ItemResponse>(`/items/${id}`, data).then((r) => r.data),

  delete: (id: string): Promise<void> =>
    client.delete(`/items/${id}`).then(() => undefined),

  suggestInventoryNumber: (): Promise<string> =>
    client.get<string>('/items/inventory-number/suggest').then((r) => r.data),

  transfer: (id: string, targetCollectionId: string): Promise<void> =>
    client.post(`/items/${id}/transfer`, { targetCollectionId }).then(() => undefined),
}
