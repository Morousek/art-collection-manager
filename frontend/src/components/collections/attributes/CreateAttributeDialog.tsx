import { useEffect, useMemo } from 'react'
import { useForm, useFieldArray, Controller } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { Dialog } from 'radix-ui'
import { X } from 'lucide-react'
import { Button } from '../../common/Button'
import { Input } from '../../common/Input'
import { Select } from '../../common/Select'
import { Checkbox } from '../../common/Checkbox'
import AttributeOptionsEditor from './AttributeOptionsEditor'
import { useAttributeMutations } from '../../../hooks/collections/useAttributeMutations'
import { useApiError } from '../../../hooks/useApiError'
import { toast } from '../../../hooks/useToast'
import {
  createAttributeSchema,
  type CreateAttributeFormValues,
} from '../../../schemas/attributes.schemas'
import { ATTRIBUTE_DATA_TYPES, ATTRIBUTE_SECTIONS } from '../../../types/attributes'
import type { AttributeDataType, AttributeSection } from '../../../types/attributes'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
  collectionId: string
}

export default function CreateAttributeDialog({ open, onOpenChange, collectionId }: Props) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const schema = useMemo(() => createAttributeSchema(t), [t])
  const { create } = useAttributeMutations(collectionId)

  const {
    register,
    handleSubmit,
    watch,
    control,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<CreateAttributeFormValues>({
    resolver: zodResolver(schema),
    defaultValues: { name: '', section: 'OTHER', required: false, options: [] },
  })

  const { fields, append, remove } = useFieldArray({ control, name: 'options' })
  const dataType = watch('dataType')

  useEffect(() => {
    if (!open) reset({ name: '', required: false, options: [] })
  }, [open, reset])

  async function onSubmit(values: CreateAttributeFormValues) {
    try {
      await create.mutateAsync({
        name: values.name,
        dataType: values.dataType,
        section: values.section,
        required: values.required,
        options: values.dataType === 'SELECT' ? values.options : [],
      })
      toast({ description: t('attributes.create.successToast'), variant: 'success' })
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
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {t('attributes.create.title')}
            </Dialog.Title>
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

            <Controller
              control={control}
              name="dataType"
              render={({ field }) => (
                <Select
                  label={t('attributes.fields.dataType')}
                  options={ATTRIBUTE_DATA_TYPES.map((type) => ({
                    value: type,
                    label: t(`attributes.dataTypes.${type}`),
                  }))}
                  value={field.value}
                  onValueChange={(v) => field.onChange(v as AttributeDataType)}
                  placeholder={t('attributes.fields.dataTypePlaceholder')}
                  error={!!errors.dataType}
                  helperText={errors.dataType?.message}
                />
              )}
            />

            <Controller
              control={control}
              name="section"
              render={({ field }) => (
                <Select
                  label={t('attributes.fields.section')}
                  options={ATTRIBUTE_SECTIONS.map((s) => ({
                    value: s,
                    label: t(`attributes.sections.${s}`),
                  }))}
                  value={field.value}
                  onValueChange={(v) => field.onChange(v as AttributeSection)}
                  placeholder={t('attributes.fields.sectionPlaceholder')}
                />
              )}
            />

            <Controller
              control={control}
              name="required"
              render={({ field }) => (
                <Checkbox
                  label={t('attributes.fields.required')}
                  checked={field.value}
                  onCheckedChange={field.onChange}
                />
              )}
            />

            {dataType === 'SELECT' && (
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
                {isSubmitting ? t('attributes.create.submitting') : t('attributes.create.submit')}
              </Button>
            </div>
          </form>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
