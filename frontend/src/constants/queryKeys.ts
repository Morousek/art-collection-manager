export const QUERY_KEYS = {
  me: ['me'] as const,
  collections: {
    all: ['collections'] as const,
    detail: (id: string) => ['collections', id] as const,
    attributes: (id: string) => ['collections', id, 'attributes'] as const,
  },
  items: {
    all: (page: number, size: number, query?: string) => ['items', { page, size, query }] as const,
    suggest: (query: string) => ['items', 'suggest', query] as const,
    byCollection: (collectionId: string) => ['items', 'collection', collectionId] as const,
    detail: (id: string) => ['items', id] as const,
    photos: (id: string) => ['items', id, 'photos'] as const,
    documents: (id: string) => ['items', id, 'documents'] as const,
  },
  groups: {
    all: (page: number, size: number) => ['groups', { page, size }] as const,
    detail: (id: string) => ['groups', id] as const,
    items: (id: string, page: number, size: number) => ['groups', id, 'items', { page, size }] as const,
  },
  creators: {
    all: (page: number, size: number, query?: string) => ['creators', { page, size, query }] as const,
    detail: (id: string) => ['creators', id] as const,
    suggest: (query: string) => ['creators', 'suggest', query] as const,
  },
  members: {
    all: ['members'] as const,
    invitations: ['members', 'invitations'] as const,
  },
  counterparties: {
    detail: (id: string) => ['counterparties', id] as const,
    suggest: (query: string) => ['counterparties', 'suggest', query] as const,
  },
  loans: {
    all: (params: object) => ['loans', params] as const,
    detail: (id: string) => ['loans', id] as const,
    byItem: (itemId: string) => ['loans', 'item', itemId] as const,
    byCounterparty: (counterpartyId: string) => ['loans', 'counterparty', counterpartyId] as const,
  },
} as const
