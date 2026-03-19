import { client } from './client'
import type { CreateItemRequest, ItemListResponse, ItemResponse, UpdateItemRequest } from '../types/items'

export const itemsApi = {
  getAll: (collectionId: string, recursive = false): Promise<ItemListResponse[]> =>
    client
      .get<ItemListResponse[]>(`/collections/${collectionId}/items`, { params: { recursive } })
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
}
