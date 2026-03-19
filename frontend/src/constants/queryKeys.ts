export const QUERY_KEYS = {
  me: ['me'] as const,
  collections: {
    all: ['collections'] as const,
    detail: (id: string) => ['collections', id] as const,
    attributes: (id: string) => ['collections', id, 'attributes'] as const,
    items: (id: string) => ['collections', id, 'items'] as const,
  },
  items: {
    detail: (id: string) => ['items', id] as const,
    photos: (id: string) => ['items', id, 'photos'] as const,
  },
} as const
