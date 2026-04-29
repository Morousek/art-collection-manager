import { z } from 'zod'
import type { TFunction } from 'i18next'

export const COLLECTION_TYPES = [
  'ARTWORK',
  'NUMISMATICS',
  'PHILATELY',
  'MINERALS',
  'OTHER',
] as const

export const createCollectionSchema = (t: TFunction) =>
  z.object({
    name: z.string().min(1, t('collections.validation.name.required')),
    description: z.string().optional(),
    type: z.enum(COLLECTION_TYPES, {
      error: t('collections.validation.type.required'),
    }),
  })

export type CreateCollectionFormValues = z.infer<ReturnType<typeof createCollectionSchema>>

export const updateCollectionSchema = (t: TFunction) =>
  z.object({
    name: z.string().min(1, t('collections.validation.name.required')),
    description: z.string().optional(),
  })

export type UpdateCollectionFormValues = z.infer<ReturnType<typeof updateCollectionSchema>>
