import { z } from 'zod'
import type { TFunction } from 'i18next'

export const ATTRIBUTE_DATA_TYPES = ['TEXT', 'NUMBER', 'DATE', 'SELECT', 'BOOLEAN'] as const

const optionSchema = z.object({
  label: z.string().min(1),
  value: z.string().min(1),
})

export const createAttributeSchema = (t: TFunction) =>
  z.object({
    name: z.string().min(1, t('attributes.validation.name.required')),
    dataType: z.enum(ATTRIBUTE_DATA_TYPES, {
      error: t('attributes.validation.dataType.required'),
    }),
    required: z.boolean(),
    options: z.array(optionSchema),
  })

export const editAttributeSchema = (t: TFunction) =>
  z.object({
    name: z.string().min(1, t('attributes.validation.name.required')),
    required: z.boolean(),
    options: z.array(optionSchema),
  })

export type CreateAttributeFormValues = z.infer<ReturnType<typeof createAttributeSchema>>
export type EditAttributeFormValues = z.infer<ReturnType<typeof editAttributeSchema>>
