export const QUERY_KEYS = {
  me: ['me'] as const,
  collections: {
    all: ['collections'] as const,
    detail: (id: string) => ['collections', id] as const,
  },
} as const
