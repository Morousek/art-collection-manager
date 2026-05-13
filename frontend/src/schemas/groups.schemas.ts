 import { z } from 'zod'
import type { TFunction } from 'i18next'

export const groupSchema = (t: TFunction) =>
  z.object({
    name: z.string().min(1, t('groups.validation.name.required')).max(255, t('groups.validation.name.maxLength')),
    description: z.string().optional(),
  })

export type GroupFormValues = z.infer<ReturnType<typeof groupSchema>>
