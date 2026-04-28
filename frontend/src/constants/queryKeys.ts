export const QUERY_KEYS = {
  me: ['me'] as const,
  collections: {
    list: ['collections'] as const,
    detail: (id: string) => ['collections', id] as const,
    attributes: (id: string) => ['collections', id, 'attributes'] as const,
  },
  items: {
    root: ['items'] as const,
    list: (page: number, size: number, query?: string) => ['items', 'list', { page, size, query }] as const,
    byCollection: (collectionId: string) => ['items', 'collection', collectionId] as const,
    detail: (id: string) => ['items', 'detail', id] as const,
    photos: (id: string) => ['items', 'detail', id, 'photos'] as const,
    documents: (id: string) => ['items', 'detail', id, 'documents'] as const,
    suggest: (query: string) => ['items', 'suggest', query] as const,
  },
  groups: {
    root: ['groups'] as const,
    list: (page: number, size: number) => ['groups', 'list', { page, size }] as const,
    detail: (id: string) => ['groups', 'detail', id] as const,
    items: (id: string, page: number, size: number) => ['groups', 'detail', id, 'items', { page, size }] as const,
  },
  creators: {
    root: ['creators'] as const,
    list: (page: number, size: number, query?: string) => ['creators', 'list', { page, size, query }] as const,
    detail: (id: string) => ['creators', 'detail', id] as const,
    suggest: (query: string) => ['creators', 'suggest', query] as const,
  },
  counterparties: {
    root: ['counterparties'] as const,
    detail: (id: string) => ['counterparties', 'detail', id] as const,
    suggest: (query: string) => ['counterparties', 'suggest', query] as const,
  },
  members: {
    all: ['members'] as const,
    invitations: ['members', 'invitations'] as const,
  },
  loans: {
    root: ['loans'] as const,
    list: (params: object) => ['loans', 'list', params] as const,
    detail: (id: string) => ['loans', 'detail', id] as const,
    byItem: (itemId: string) => ['loans', 'item', itemId] as const,
    byCounterparty: (counterpartyId: string) => ['loans', 'counterparty', counterpartyId] as const,
  },
} as const
