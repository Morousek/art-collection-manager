import { useMemo } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import { Textarea } from '../common/Textarea'
import { DialogShell } from '../common/DialogShell'
import { useCollectionMutations } from '../../hooks/collections/useCollectionMutations'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import { updateCollectionSchema, type UpdateCollectionFormValues } from '../../schemas/collections.schemas'
import type { CollectionResponse } from '../../types/collections'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
  collection: CollectionResponse
}

function EditCollectionForm({
  collection,
  onClose,
}: {
  collection: CollectionResponse
  onClose: () => void
}) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const { update } = useCollectionMutations()
  const schema = useMemo(() => updateCollectionSchema(t), [t])

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<UpdateCollectionFormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      name: collection.name,
      description: collection.description ?? '',
    },
  })

  async function onSubmit(data: UpdateCollectionFormValues) {
    try {
      await update.mutateAsync({
        id: collection.id,
        data: {
          name: data.name,
          description: data.description || undefined,
        },
      })
      toast({ variant: 'success', description: t('collections.edit.successToast') })
      onClose()
    } catch (err) {
      toast({ variant: 'error', description: getErrorMessage(err, 'collections.errors') })
    }
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="flex flex-col gap-4" noValidate>
      <Input
        label={t('collections.fields.name')}
        placeholder={t('collections.fields.namePlaceholder')}
        variant={errors.name ? 'error' : 'default'}
        helperText={errors.name?.message}
        autoFocus
        {...register('name')}
      />

      <Textarea
        label={`${t('collections.fields.description')} ${t('common.optional')}`}
        placeholder={t('collections.fields.descriptionPlaceholder')}
        rows={3}
        {...register('description')}
      />

      <div className="flex gap-3 mt-2">
        <Button type="button" variant="secondary" size="full" onClick={onClose}>
          {t('common.cancel')}
        </Button>
        <Button type="submit" size="full" isLoading={isSubmitting} disabled={!isDirty}>
          {t('collections.edit.submit')}
        </Button>
      </div>
    </form>
  )
}

export default function EditCollectionDialog({ open, onOpenChange, collection }: Props) {
  const { t } = useTranslation()

  return (
    <DialogShell
      open={open}
      onOpenChange={onOpenChange}
      title={t('collections.edit.title')}
    >
      {open && (
        <EditCollectionForm
          collection={collection}
          onClose={() => onOpenChange(false)}
        />
      )}
    </DialogShell>
  )
}
