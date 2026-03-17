import { useMemo } from 'react'
import { Dialog } from 'radix-ui'
import { useForm, Controller } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { X } from 'lucide-react'
import { useCreateCollection } from '../../hooks/collections/useCreateCollection'
import { useApiError } from '../../hooks/useApiError'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import { Select } from '../common/Select'
import { Textarea } from '../common/Textarea'
import {
  createCollectionSchema,
  COLLECTION_TYPES,
  type CreateCollectionFormValues,
} from '../../schemas/collections.schemas'
import { toast } from '../../hooks/useToast'
import type { CollectionType } from '../../types/collections'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
  parentId?: string
  parentType?: CollectionType
}

export default function CreateCollectionDialog({ open, onOpenChange, parentId, parentType }: Props) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const schema = useMemo(() => createCollectionSchema(t), [t])

  const {
    register,
    handleSubmit,
    control,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<CreateCollectionFormValues>({
    resolver: zodResolver(schema),
    defaultValues: parentType ? { type: parentType } : undefined,
  })

  const { mutateAsync } = useCreateCollection()

  const onSubmit = async (data: CreateCollectionFormValues) => {
    try {
      await mutateAsync({
        name: data.name,
        description: data.description || undefined,
        type: parentType ?? data.type,
        parentId,
      })
      toast({ variant: 'success', description: t('collections.create.successToast') })
      reset()
      onOpenChange(false)
    } catch (err) {
      toast({ variant: 'error', description: getErrorMessage(err, 'collections.errors') })
    }
  }

  const handleClose = () => {
    reset()
    onOpenChange(false)
  }

  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <Dialog.Content className="fixed top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-full max-w-md bg-white rounded-xl shadow-xl z-50 p-6 focus:outline-none">
          <div className="flex items-center justify-between mb-6">
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {parentId ? t('collections.create.titleSub') : t('collections.create.title')}
            </Dialog.Title>
            <Dialog.Close
              onClick={handleClose}
              className="text-slate-400 hover:text-slate-600 transition-colors"
            >
              <X size={18} />
            </Dialog.Close>
          </div>

          <form onSubmit={handleSubmit(onSubmit)} className="flex flex-col gap-4" noValidate>
            <Input
              label={t('collections.fields.name')}
              placeholder={t('collections.fields.namePlaceholder')}
              variant={errors.name ? 'error' : 'default'}
              helperText={errors.name?.message}
              {...register('name')}
            />

            {/* Type: show inherited badge when parentType is set, select otherwise */}
            {parentType ? (
              <div className="flex flex-col gap-1.5">
                <label className="text-sm font-medium text-slate-700">
                  {t('collections.fields.type')}
                </label>
                <div className="flex items-center h-10 px-3 rounded-lg border border-slate-200 bg-slate-50">
                  <span className="text-sm text-slate-500">
                    {t(`collections.types.${parentType}`)}
                  </span>
                  <span className="ml-auto text-[10px] font-medium text-slate-400 uppercase tracking-wide">
                    {t('collections.fields.typeInherited')}
                  </span>
                </div>
              </div>
            ) : (
              <Controller
                control={control}
                name="type"
                render={({ field }) => (
                  <Select
                    label={t('collections.fields.type')}
                    options={COLLECTION_TYPES.map((type) => ({
                      value: type,
                      label: t(`collections.types.${type}`),
                    }))}
                    value={field.value}
                    onValueChange={field.onChange}
                    placeholder={t('collections.fields.typePlaceholder')}
                    error={!!errors.type}
                    helperText={errors.type?.message}
                  />
                )}
              />
            )}

            <Textarea
              label={`${t('collections.fields.description')} ${t('common.optional')}`}
              placeholder={t('collections.fields.descriptionPlaceholder')}
              rows={3}
              {...register('description')}
            />

            <div className="flex gap-3 mt-2">
              <Button type="button" variant="secondary" size="full" onClick={handleClose}>
                {t('common.cancel')}
              </Button>
              <Button type="submit" size="full" isLoading={isSubmitting}>
                {isSubmitting ? t('collections.create.submitting') : t('collections.create.submit')}
              </Button>
            </div>
          </form>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
