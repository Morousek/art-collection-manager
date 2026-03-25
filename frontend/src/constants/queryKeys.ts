export const QUERY_KEYS = {
  me: ['me'] as const,
  collections: {
    all: ['collections'] as const,
    detail: (id: string) => ['collections', id] as const,
    attributes: (id: string) => ['collections', id, 'attributes'] as const,
  },
  items: {
    all: (page: number, size: number) => ['items', { page, size }] as const,
    byCollection: (collectionId: string) => ['items', 'collection', collectionId] as const,
    detail: (id: string) => ['items', id] as const,
    photos: (id: string) => ['items', id, 'photos'] as const,
  },
} as const
