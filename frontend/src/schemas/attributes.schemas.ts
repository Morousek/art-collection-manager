import { z } from 'zod'
import type { TFunction } from 'i18next'
import { ATTRIBUTE_DATA_TYPES, ATTRIBUTE_SECTIONS } from '../types/attributes'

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
    section: z.enum(ATTRIBUTE_SECTIONS),
    required: z.boolean(),
    options: z.array(optionSchema),
  })

export const editAttributeSchema = (t: TFunction) =>
  z.object({
    name: z.string().min(1, t('attributes.validation.name.required')),
    section: z.enum(ATTRIBUTE_SECTIONS),
    required: z.boolean(),
    options: z.array(optionSchema),
  })

export type CreateAttributeFormValues = z.infer<ReturnType<typeof createAttributeSchema>>
export type EditAttributeFormValues = z.infer<ReturnType<typeof editAttributeSchema>>
