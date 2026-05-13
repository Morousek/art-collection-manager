import { client } from './client'
import type { ItemPhoto } from '../types/photos'

export const photosApi = {
  getAll: (itemId: string): Promise<ItemPhoto[]> =>
    client.get<ItemPhoto[]>(`/items/${itemId}/photos`).then((r) => r.data),

  upload: (itemId: string, file: File): Promise<ItemPhoto> => {
    const form = new FormData()
    form.append('file', file)
    return client
      .post<ItemPhoto>(`/items/${itemId}/photos`, form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      .then((r) => r.data)
  },

  delete: (itemId: string, photoId: string): Promise<void> =>
    client.delete(`/items/${itemId}/photos/${photoId}`).then(() => undefined),

  reorder: (itemId: string, photoIds: string[]): Promise<ItemPhoto[]> =>
    client
      .patch<ItemPhoto[]>(`/items/${itemId}/photos/reorder`, { photoIds })
      .then((r) => r.data),

  getDownloadUrl: (itemId: string, photoId: string): Promise<string> =>
    client.get<string>(`/items/${itemId}/photos/${photoId}/download`).then((r) => r.data),
}
