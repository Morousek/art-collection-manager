import { z } from 'zod'
import type { TFunction } from 'i18next'

export const uploadDocumentSchema = (t: TFunction) =>
  z.object({
    title: z.string().min(1, t('items.documents.validation.title.required')).max(80, t('items.documents.validation.title.maxLength')),
    note: z.string().max(200, t('items.documents.validation.note.maxLength')).optional(),
  })

export type UploadDocumentFormValues = z.infer<ReturnType<typeof uploadDocumentSchema>>
