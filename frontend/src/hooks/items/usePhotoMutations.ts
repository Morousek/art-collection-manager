import { useMutation, useQueryClient } from '@tanstack/react-query'
import { photosApi } from '../../api/photos.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function usePhotoMutations(itemId: string) {
  const queryClient = useQueryClient()

  function invalidatePhotos() {
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.items.photos(itemId) })
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.items.root })
  }

  const upload = useMutation({
    mutationFn: (file: File) => photosApi.upload(itemId, file),
    onSuccess: invalidatePhotos,
  })

  const remove = useMutation({
    mutationFn: (photoId: string) => photosApi.delete(itemId, photoId),
    onSuccess: invalidatePhotos,
  })

  const reorder = useMutation({
    mutationFn: (photoIds: string[]) => photosApi.reorder(itemId, photoIds),
    onSuccess: invalidatePhotos,
  })

  return { upload, remove, reorder }
}
