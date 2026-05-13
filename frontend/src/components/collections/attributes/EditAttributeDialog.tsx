import { useEffect, useMemo } from 'react'
import { useForm, useFieldArray, Controller } from 'react-hook-form'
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
import { editAttributeSchema, type EditAttributeFormValues } from '../../../schemas/attributes.schemas'
import { ATTRIBUTE_SECTIONS } from '../../../types/attributes'
import type { AttributeSection, CollectionAttribute } from '../../../types/attributes'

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
    if (open) reset({ name: attribute.name, section: attribute.section, required: attribute.required, options: attribute.options })
  }, [open, attribute, reset])

  async function onSubmit(values: EditAttributeFormValues) {
    try {
      await update.mutateAsync({
        attrId: attribute.id,
        data: {
          name: values.name,
          section: values.section,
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
    <DialogShell
      open={open}
      onOpenChange={onOpenChange}
      title={t('attributes.edit.title')}
      subtitle={t(`attributes.dataTypes.${attribute.dataType}`)}
    >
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
    </DialogShell>
  )
}
