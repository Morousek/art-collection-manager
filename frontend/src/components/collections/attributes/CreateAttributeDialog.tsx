import { useEffect, useMemo } from 'react'
import { useForm, useFieldArray, Controller } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import * as Dialog from '@radix-ui/react-dialog'
import * as Select from '@radix-ui/react-select'
import { ChevronDown, X } from 'lucide-react'
import { Button } from '../../common/Button'
import { Input } from '../../common/Input'
import AttributeOptionsEditor from './AttributeOptionsEditor'
import { useAttributeMutations } from '../../../hooks/collections/useAttributeMutations'
import { useApiError } from '../../../hooks/useApiError'
import { toast } from '../../../hooks/useToast'
import {
  createAttributeSchema,
  ATTRIBUTE_DATA_TYPES,
  type CreateAttributeFormValues,
} from '../../../schemas/attributes.schemas'
import type { AttributeDataType } from '../../../types/attributes'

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
    defaultValues: { name: '', required: false, options: [] },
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

            <div className="flex flex-col gap-1.5">
              <label className="text-sm font-medium text-slate-700">
                {t('attributes.fields.dataType')}
              </label>
              <Controller
                control={control}
                name="dataType"
                render={({ field }) => (
                  <Select.Root
                    value={field.value}
                    onValueChange={(v) => field.onChange(v as AttributeDataType)}
                  >
                    <Select.Trigger
                      className={`flex items-center justify-between h-10 px-3 rounded-lg border text-sm outline-none focus:ring-2 focus:ring-slate-500 ${
                        errors.dataType ? 'border-red-400' : 'border-slate-300'
                      } ${field.value ? 'text-slate-900' : 'text-slate-400'}`}
                    >
                      <Select.Value placeholder={t('attributes.fields.dataTypePlaceholder')} />
                      <Select.Icon>
                        <ChevronDown size={14} className="text-slate-400" />
                      </Select.Icon>
                    </Select.Trigger>
                    <Select.Portal>
                      <Select.Content
                        position="popper"
                        sideOffset={4}
                        className="bg-white border border-slate-200 rounded-lg shadow-lg z-50 w-[var(--radix-select-trigger-width)] overflow-hidden"
                      >
                        <Select.Viewport className="p-1">
                          {ATTRIBUTE_DATA_TYPES.map((type) => (
                            <Select.Item
                              key={type}
                              value={type}
                              className="flex items-center h-9 px-3 text-sm rounded-md cursor-pointer outline-none data-[highlighted]:bg-slate-100 text-slate-700"
                            >
                              <Select.ItemText>
                                {t(`attributes.dataTypes.${type}`)}
                              </Select.ItemText>
                            </Select.Item>
                          ))}
                        </Select.Viewport>
                      </Select.Content>
                    </Select.Portal>
                  </Select.Root>
                )}
              />
              {errors.dataType && (
                <p className="text-xs text-red-500">{errors.dataType.message}</p>
              )}
            </div>

            <label className="flex items-center gap-2 cursor-pointer">
              <input type="checkbox" className="rounded" {...register('required')} />
              <span className="text-sm text-slate-700">{t('attributes.fields.required')}</span>
            </label>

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
