import { client } from './client'
import type { GroupResponse, CreateGroupRequest, UpdateGroupRequest } from '../types/groups'
import type { ItemListResponse } from '../types/items'
import type { PageResponse } from '../types/pagination'

export const groupsApi = {
  getAll: (params: { page?: number; size?: number } = {}): Promise<PageResponse<GroupResponse>> =>
    client
      .get<PageResponse<GroupResponse>>('/groups', { params: { page: params.page ?? 0, size: params.size ?? 20 } })
      .then((r) => r.data),

  getById: (id: string): Promise<GroupResponse> =>
    client.get<GroupResponse>(`/groups/${id}`).then((r) => r.data),

  create: (data: CreateGroupRequest): Promise<GroupResponse> =>
    client.post<GroupResponse>('/groups', data).then((r) => r.data),

  update: (id: string, data: UpdateGroupRequest): Promise<GroupResponse> =>
    client.put<GroupResponse>(`/groups/${id}`, data).then((r) => r.data),

  delete: (id: string): Promise<void> =>
    client.delete(`/groups/${id}`).then(() => undefined),

  getItems: (id: string, params: { page?: number; size?: number } = {}): Promise<PageResponse<ItemListResponse>> =>
    client
      .get<PageResponse<ItemListResponse>>(`/groups/${id}/items`, {
        params: { page: params.page ?? 0, size: params.size ?? 20 },
      })
      .then((r) => r.data),

  addItem: (id: string, itemId: string): Promise<void> =>
    client.post(`/groups/${id}/items`, { itemId }).then(() => undefined),

  removeItem: (id: string, itemId: string): Promise<void> =>
    client.delete(`/groups/${id}/items/${itemId}`).then(() => undefined),
}
