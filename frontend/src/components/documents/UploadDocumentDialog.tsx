import { useMemo, useState } from 'react'
import { Dialog } from 'radix-ui'
import { X } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import { Textarea } from '../common/Textarea'
import { z } from 'zod'
import { uploadDocumentSchema } from '../../schemas/documents.schemas'

interface Props {
  open: boolean
  file: File | null
  onConfirm: (title: string, note: string) => void
  onCancel: () => void
  isPending: boolean
}

export default function UploadDocumentDialog({ open, file, onConfirm, onCancel, isPending }: Props) {
  const { t } = useTranslation()
  const schema = useMemo(() => uploadDocumentSchema(t), [t])

  const defaultTitle = file ? file.name.replace(/\.[^/.]+$/, '').slice(0, 80) : ''
  const [title, setTitle] = useState(defaultTitle)
  const [note, setNote] = useState('')
  const [errors, setErrors] = useState<{ title?: string; note?: string }>({})

  function handleConfirm() {
    const result = schema.safeParse({ title, note: note || undefined })
    if (!result.success) {
      const tree = z.treeifyError(result.error)
      setErrors({
        title: tree.properties?.title?.errors?.[0],
        note: tree.properties?.note?.errors?.[0],
      })
      return
    }
    setErrors({})
    onConfirm(result.data.title, result.data.note ?? '')
  }

  return (
    <Dialog.Root open={open} onOpenChange={(o) => !o && onCancel()}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <Dialog.Content className="fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-50 w-full max-w-md bg-white rounded-2xl shadow-xl p-6 focus:outline-none">
          <div className="flex items-center justify-between mb-5">
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {t('items.documents.uploadDialog.title')}
            </Dialog.Title>
            <Dialog.Close className="text-slate-400 hover:text-slate-600 cursor-pointer" onClick={onCancel}>
              <X size={18} />
            </Dialog.Close>
          </div>

          <div className="space-y-4">
            <Input
              label={t('items.documents.uploadDialog.titleLabel')}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              variant={errors.title ? 'error' : 'default'}
              helperText={errors.title}
            />

            <Textarea
              label={t('items.documents.uploadDialog.noteLabel')}
              placeholder={t('items.documents.uploadDialog.notePlaceholder')}
              rows={3}
              value={note}
              onChange={(e) => setNote(e.target.value)}
              variant={errors.note ? 'error' : 'default'}
              helperText={errors.note}
            />

            <div className="flex gap-3 pt-2">
              <Button type="button" variant="secondary" size="full" onClick={onCancel}>
                {t('common.cancel')}
              </Button>
              <Button type="button" size="full" isLoading={isPending} onClick={handleConfirm}>
                {t('items.documents.uploadDialog.confirm')}
              </Button>
            </div>
          </div>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
