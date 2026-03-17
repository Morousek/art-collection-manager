import { useEffect, useMemo, useState } from 'react'
import { useForm, Controller } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { Dialog } from 'radix-ui'
import { X } from 'lucide-react'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import { Select } from '../common/Select'
import { useItemMutations } from '../../hooks/items/useItemMutations'
import { useCollections } from '../../hooks/collections/useCollections'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import { itemsApi } from '../../api/items.api'
import { createItemSchema, type CreateItemFormValues } from '../../schemas/items.schemas'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
  collectionId?: string
  collectionName?: string
}

export default function CreateItemDialog({ open, onOpenChange, collectionId, collectionName }: Props) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const { collections } = useCollections()
  const { create } = useItemMutations()
  const schema = useMemo(() => createItemSchema(t), [t])
  const [isSuggesting, setIsSuggesting] = useState(false)

  const {
    register,
    handleSubmit,
    control,
    reset,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<CreateItemFormValues>({
    resolver: zodResolver(schema),
    defaultValues: { collectionId: collectionId ?? '', name: '', inventoryNumber: '' },
  })

  useEffect(() => {
    if (open) reset({ collectionId: collectionId ?? '', name: '', inventoryNumber: '' })
  }, [open, collectionId, reset])

  async function handleSuggest() {
    setIsSuggesting(true)
    try {
      const suggested = await itemsApi.suggestInventoryNumber()
      setValue('inventoryNumber', suggested)
    } finally {
      setIsSuggesting(false)
    }
  }

  async function onSubmit(values: CreateItemFormValues) {
    try {
      await create.mutateAsync({
        cId: values.collectionId,
        data: {
          name: values.name,
          inventoryNumber: values.inventoryNumber || null,
        },
      })
      toast({ description: t('items.create.successToast'), variant: 'success' })
      onOpenChange(false)
    } catch (err) {
      toast({ description: getErrorMessage(err, 'items.errors'), variant: 'error' })
    }
  }

  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <Dialog.Content className="fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-50 w-full max-w-md bg-white rounded-2xl shadow-xl p-6 focus:outline-none">
          <div className="flex items-center justify-between mb-5">
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {t('items.create.title')}
            </Dialog.Title>
            <Dialog.Close className="text-slate-400 hover:text-slate-600 cursor-pointer">
              <X size={18} />
            </Dialog.Close>
          </div>

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            {/* Collection — readonly if provided, select if not */}
            {collectionId ? (
              <div className="flex flex-col gap-1.5">
                <label className="text-sm font-medium text-slate-700">
                  {t('items.fields.collection')}
                </label>
                <div className="flex items-center h-10 px-3 rounded-lg border border-slate-200 bg-slate-50 text-sm text-slate-500">
                  {collectionName}
                </div>
              </div>
            ) : (
              <Controller
                control={control}
                name="collectionId"
                render={({ field }) => (
                  <Select
                    label={t('items.fields.collection')}
                    options={collections.map((c) => ({ value: c.id, label: c.name }))}
                    value={field.value}
                    onValueChange={field.onChange}
                    placeholder={t('items.fields.collectionPlaceholder')}
                    error={!!errors.collectionId}
                    helperText={errors.collectionId?.message}
                  />
                )}
              />
            )}

            <Input
              label={t('items.fields.name')}
              placeholder={t('items.fields.namePlaceholder')}
              variant={errors.name ? 'error' : 'default'}
              helperText={errors.name?.message}
              {...register('name')}
            />

            {/* Inventory number with suggest button */}
            <div className="flex flex-col gap-1.5">
              <label className="text-sm font-medium text-slate-700">
                {t('items.fields.inventoryNumber')}
              </label>
              <div className="flex gap-2">
                <div className="flex-1">
                  <Input
                    placeholder={t('items.fields.inventoryNumberPlaceholder')}
                    {...register('inventoryNumber')}
                  />
                </div>
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  isLoading={isSuggesting}
                  onClick={handleSuggest}
                >
                  {t('items.fields.suggest')}
                </Button>
              </div>
            </div>

            <div className="flex gap-3 pt-2">
              <Button type="button" variant="secondary" size="full" onClick={() => onOpenChange(false)}>
                {t('common.cancel')}
              </Button>
              <Button type="submit" size="full" isLoading={isSubmitting}>
                {isSubmitting ? t('items.create.submitting') : t('items.create.submit')}
              </Button>
            </div>
          </form>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
