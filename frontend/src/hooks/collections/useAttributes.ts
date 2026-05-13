import { useQuery } from '@tanstack/react-query'
import { attributesApi } from '../../api/attributes.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function useAttributes(collectionId: string | undefined) {
  const query = useQuery({
    queryKey: QUERY_KEYS.collections.attributes(collectionId ?? ''),
    queryFn: () => attributesApi.getAll(collectionId!),
    enabled: !!collectionId,
  })
  return { ...query, attributes: query.data ?? [] }
}
