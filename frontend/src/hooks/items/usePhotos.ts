import { useQuery } from '@tanstack/react-query'
import { photosApi } from '../../api/photos.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function usePhotos(itemId?: string) {
  const { data: photos = [], isLoading } = useQuery({
    queryKey: QUERY_KEYS.items.photos(itemId!),
    queryFn: () => photosApi.getAll(itemId!),
    enabled: !!itemId,
  })

  return { photos, isLoading }
}
