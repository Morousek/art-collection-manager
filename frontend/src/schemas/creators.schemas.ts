import { z } from 'zod'
import type { TFunction } from 'i18next'

/** Shared name validation: lastName required for INDIVIDUAL, name required for ORGANIZATION */
function addNameRefinements(t: TFunction) {
  return (data: { type: string; lastName?: string | null; name?: string | null }, ctx: z.RefinementCtx) => {
    if (data.type === 'INDIVIDUAL' && !data.lastName?.trim()) {
      ctx.addIssue({
        code: 'custom',
        message: t('creators.validation.lastName.required'),
        path: ['lastName'],
      })
    }
    if (data.type === 'ORGANIZATION' && !data.name?.trim()) {
      ctx.addIssue({
        code: 'custom',
        message: t('creators.validation.name.required'),
        path: ['name'],
      })
    }
  }
}

// Used in CreateCreatorDialog — basic fields only
export const createCreatorSchema = (t: TFunction) =>
  z
    .object({
      type: z.enum(['INDIVIDUAL', 'ORGANIZATION']),
      firstName: z.string().optional().nullable(),
      lastName: z.string().optional().nullable(),
      name: z.string().optional().nullable(),
    })
    .superRefine(addNameRefinements(t))

export type CreateCreatorFormValues = z.infer<ReturnType<typeof createCreatorSchema>>

// Used in AuthorDetailPage — all fields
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
    .superRefine(addNameRefinements(t))

export type CreatorFormValues = z.infer<ReturnType<typeof creatorSchema>>
