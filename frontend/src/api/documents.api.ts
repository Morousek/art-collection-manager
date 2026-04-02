import { client } from './client'
import type { ItemDocument } from '../types/documents'

export const documentsApi = {
  getAll: (itemId: string): Promise<ItemDocument[]> =>
    client.get<ItemDocument[]>(`/items/${itemId}/documents`).then((r) => r.data),

  upload: (itemId: string, file: File, title: string, note?: string): Promise<ItemDocument> => {
    const form = new FormData()
    form.append('file', file)
    form.append('title', title)
    if (note) form.append('note', note)
    return client
      .post<ItemDocument>(`/items/${itemId}/documents`, form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      .then((r) => r.data)
  },

  delete: (itemId: string, documentId: string): Promise<void> =>
    client.delete(`/items/${itemId}/documents/${documentId}`).then(() => undefined),
}
