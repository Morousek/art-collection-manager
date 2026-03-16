import { client } from './client'
import type {
  CollectionAttribute,
  CreateAttributeRequest,
  UpdateAttributeRequest,
  ReorderAttributesRequest,
} from '../types/attributes'

const BASE = (collectionId: string) => `/collections/${collectionId}/attributes`

export const attributesApi = {
  getAll: (collectionId: string): Promise<CollectionAttribute[]> =>
    client.get<CollectionAttribute[]>(BASE(collectionId)).then((r) => r.data),

  create: (collectionId: string, data: CreateAttributeRequest): Promise<CollectionAttribute> =>
    client.post<CollectionAttribute>(BASE(collectionId), data).then((r) => r.data),

  update: (collectionId: string, attrId: string, data: UpdateAttributeRequest): Promise<CollectionAttribute> =>
    client.put<CollectionAttribute>(`${BASE(collectionId)}/${attrId}`, data).then((r) => r.data),

  delete: (collectionId: string, attrId: string): Promise<void> =>
    client.delete(`${BASE(collectionId)}/${attrId}`).then(() => undefined),

  reorder: (collectionId: string, data: ReorderAttributesRequest): Promise<void> =>
    client.patch(`${BASE(collectionId)}/reorder`, data).then(() => undefined),
}
