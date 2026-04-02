import { z } from 'zod'
import type { TFunction } from 'i18next'

// Použitý v CreateCreatorDialog — jen základní pole
export const createCreatorSchema = (t: TFunction) =>
  z
    .object({
      type: z.enum(['INDIVIDUAL', 'ORGANIZATION']),
      firstName: z.string().optional().nullable(),
      lastName: z.string().optional().nullable(),
      name: z.string().optional().nullable(),
    })
    .superRefine((data, ctx) => {
      if (data.type === 'INDIVIDUAL' && !data.lastName?.trim()) {
        ctx.addIssue({
          code: z.ZodIssueCode.custom,
          message: t('creators.validation.lastName.required'),
          path: ['lastName'],
        })
      }
      if (data.type === 'ORGANIZATION' && !data.name?.trim()) {
        ctx.addIssue({
          code: z.ZodIssueCode.custom,
          message: t('creators.validation.name.required'),
          path: ['name'],
        })
      }
    })

export type CreateCreatorFormValues = z.infer<ReturnType<typeof createCreatorSchema>>

// Použitý na AuthorDetailPage — všechna pole
export const creatorSchema = (t: TFunction) =>
  z
    .object({
      type: z.enum(['INDIVIDUAL', 'ORGANIZATION']),
      firstName: z.string().optional().nullable(),
      lastName: z.string().optional().nullable(),
      name: z.string().optional().nullable(),
      yearFrom: z.number().int().nullable().optional(),
      yearTo: z.number().int().nullable().optional(),
      country: z.string().max(100).optional().nullable(),
      biography: z.string().optional().nullable(),
    })
    .superRefine((data, ctx) => {
      if (data.type === 'INDIVIDUAL' && !data.lastName?.trim()) {
        ctx.addIssue({
          code: z.ZodIssueCode.custom,
          message: t('creators.validation.lastName.required'),
          path: ['lastName'],
        })
      }
      if (data.type === 'ORGANIZATION' && !data.name?.trim()) {
        ctx.addIssue({
          code: z.ZodIssueCode.custom,
          message: t('creators.validation.name.required'),
          path: ['name'],
        })
      }
    })

export type CreatorFormValues = z.infer<ReturnType<typeof creatorSchema>>
