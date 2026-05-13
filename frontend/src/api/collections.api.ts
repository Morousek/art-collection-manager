import { client } from './client'
import type {
  CollectionResponse,
  CreateCollectionRequest,
  UpdateCollectionRequest,
} from '../types/collections'

export const collectionsApi = {
  getAll: (): Promise<CollectionResponse[]> =>
    client.get<CollectionResponse[]>('/collections').then((r) => r.data),

  getById: (id: string): Promise<CollectionResponse> =>
    client.get<CollectionResponse>(`/collections/${id}`).then((r) => r.data),

  create: (data: CreateCollectionRequest): Promise<CollectionResponse> =>
    client.post<CollectionResponse>('/collections', data).then((r) => r.data),

  update: (id: string, data: UpdateCollectionRequest): Promise<CollectionResponse> =>
    client.put<CollectionResponse>(`/collections/${id}`, data).then((r) => r.data),

  delete: (id: string): Promise<void> =>
    client.delete(`/collections/${id}`).then(() => undefined),
}
