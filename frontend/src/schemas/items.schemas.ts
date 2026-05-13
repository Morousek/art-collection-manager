import { z } from 'zod'
import type { TFunction } from 'i18next'

export const createItemSchema = (t: TFunction) =>
  z.object({
    collectionId: z.string().min(1, t('items.validation.collection.required')),
    name: z.string().min(1, t('items.validation.name.required')),
    inventoryNumber: z.string().optional(),
  })

export type CreateItemFormValues = z.infer<ReturnType<typeof createItemSchema>>

export const editItemSchema = (t: TFunction) =>
  z.object({
    name: z.string().min(1, t('items.validation.name.required')),
    inventoryNumber: z.string().optional(),
    customValues: z.record(z.string(), z.unknown()),
  })

export type EditItemFormValues = z.infer<ReturnType<typeof editItemSchema>>
