import { useMutation, useQueryClient } from '@tanstack/react-query'
import { documentsApi } from '../../api/documents.api'
import { QUERY_KEYS } from '../../constants/queryKeys'

export function useDocumentMutations(itemId: string) {
  const queryClient = useQueryClient()

  function invalidateDocuments() {
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.items.documents(itemId) })
  }

  const upload = useMutation({
    mutationFn: ({ file, title, note }: { file: File; title: string; note?: string }) =>
      documentsApi.upload(itemId, file, title, note),
    onSuccess: invalidateDocuments,
  })

  const remove = useMutation({
    mutationFn: (documentId: string) => documentsApi.delete(itemId, documentId),
    onSuccess: invalidateDocuments,
  })

  return { upload, remove }
}
