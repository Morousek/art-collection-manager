import { useQuery } from '@tanstack/react-query'
import { documentsApi } from '../../api/documents.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function useDocuments(itemId?: string) {
  const { data: documents = [], isLoading } = useQuery({
    queryKey: QUERY_KEYS.items.documents(itemId!),
    queryFn: () => documentsApi.getAll(itemId!),
    enabled: !!itemId,
  })

  return { documents, isLoading }
}
