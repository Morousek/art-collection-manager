import { useEffect, useMemo } from 'react'
import { useForm, useFieldArray, Controller, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useTranslation } from 'react-i18next'
import { Button } from '../../common/Button'
import { Input } from '../../common/Input'
import { Select } from '../../common/Select'
import { Checkbox } from '../../common/Checkbox'
import { DialogShell } from '../../common/DialogShell'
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
    control,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<CreateAttributeFormValues>({
    resolver: zodResolver(schema),
    defaultValues: { name: '', section: 'OTHER', required: false, options: [] },
  })

  const { fields, append, remove } = useFieldArray({ control, name: 'options' })
  const dataType = useWatch({ control, name: 'dataType' })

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
    <DialogShell open={open} onOpenChange={onOpenChange} title={t('attributes.create.title')}>
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <Input
          label={t('attributes.fields.name')}
          placeholder={t('attributes.fields.namePlaceholder')}
          variant={errors.name ? 'error' : 'default'}
          helperText={errors.name?.message}
          autoFocus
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
    </DialogShell>
  )
}
