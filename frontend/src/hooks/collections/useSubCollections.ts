import { useCollections } from './useCollections'

export function useSubCollections(parentId: string | undefined) {
  const { collections, isLoading } = useCollections()
  return {
    subCollections: collections.filter((c) => c.parentId === parentId),
    isLoading,
  }
}
