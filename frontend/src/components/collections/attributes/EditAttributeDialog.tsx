import { useEffect, useMemo } from 'react'
import { useForm, useFieldArray } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import * as Dialog from '@radix-ui/react-dialog'
import { X } from 'lucide-react'
import { Button } from '../../common/Button'
import { Input } from '../../common/Input'
import AttributeOptionsEditor from './AttributeOptionsEditor'
import { useAttributeMutations } from '../../../hooks/collections/useAttributeMutations'
import { useApiError } from '../../../hooks/useApiError'
import { toast } from '../../../hooks/useToast'
import { editAttributeSchema, type EditAttributeFormValues } from '../../../schemas/attributes.schemas'
import type { CollectionAttribute } from '../../../types/attributes'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
  collectionId: string
  attribute: CollectionAttribute
}

export default function EditAttributeDialog({ open, onOpenChange, collectionId, attribute }: Props) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const schema = useMemo(() => editAttributeSchema(t), [t])
  const { update } = useAttributeMutations(collectionId)

  const {
    register,
    handleSubmit,
    control,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<EditAttributeFormValues>({
    resolver: zodResolver(schema),
  })

  const { fields, append, remove } = useFieldArray({ control, name: 'options' })

  useEffect(() => {
    if (open) reset({ name: attribute.name, required: attribute.required, options: attribute.options })
  }, [open, attribute, reset])

  async function onSubmit(values: EditAttributeFormValues) {
    try {
      await update.mutateAsync({
        attrId: attribute.id,
        data: {
          name: values.name,
          required: values.required,
          options: attribute.dataType === 'SELECT' ? values.options : [],
        },
      })
      toast({ description: t('attributes.edit.successToast'), variant: 'success' })
      onOpenChange(false)
    } catch (err) {
      toast({ description: getErrorMessage(err, 'attributes.errors'), variant: 'error' })
    }
  }

  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <Dialog.Content className="fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-50 w-full max-w-md bg-white rounded-2xl shadow-xl p-6 focus:outline-none">
          <div className="flex items-center justify-between mb-5">
            <div>
              <Dialog.Title className="text-base font-semibold text-slate-900">
                {t('attributes.edit.title')}
              </Dialog.Title>
              <p className="text-xs text-slate-400 mt-0.5">
                {t(`attributes.dataTypes.${attribute.dataType}`)}
              </p>
            </div>
            <Dialog.Close className="text-slate-400 hover:text-slate-600 cursor-pointer">
              <X size={18} />
            </Dialog.Close>
          </div>

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            <Input
              label={t('attributes.fields.name')}
              placeholder={t('attributes.fields.namePlaceholder')}
              variant={errors.name ? 'error' : 'default'}
              helperText={errors.name?.message}
              {...register('name')}
            />

            <label className="flex items-center gap-2 cursor-pointer">
              <input type="checkbox" className="rounded" {...register('required')} />
              <span className="text-sm text-slate-700">{t('attributes.fields.required')}</span>
            </label>

            {attribute.dataType === 'SELECT' && (
              <AttributeOptionsEditor
                fields={fields}
                onAppend={append}
                onRemove={remove}
              />
            )}

            <div className="flex gap-3 pt-2">
              <Button type="button" variant="secondary" size="full" onClick={() => onOpenChange(false)}>
                {t('common.cancel')}
              </Button>
              <Button type="submit" size="full" isLoading={isSubmitting}>
                {isSubmitting ? t('attributes.edit.submitting') : t('attributes.edit.submit')}
              </Button>
            </div>
          </form>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
