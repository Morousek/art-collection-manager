import { Controller } from 'react-hook-form'
import { useTranslation } from 'react-i18next'
import { Input } from '../../common/Input'
import { Select } from '../../common/Select'
import { Checkbox } from '../../common/Checkbox'
import type { CollectionAttribute } from '../../../types/attributes'
import type { Control } from 'react-hook-form'

interface Props {
  attributes: CollectionAttribute[]
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  control: Control<any>
}

export default function DynamicAttributeForm({ attributes, control }: Props) {
  const { t } = useTranslation()

  if (attributes.length === 0) return null

  return (
    <div className="space-y-4">
      {attributes.map((attr) => {
        const fieldName = `customValues.${attr.key}`
        const label = attr.system
          ? t(`attributes.system.${attr.key}`, { defaultValue: attr.name })
          : attr.name

        if (attr.dataType === 'BOOLEAN') {
          return (
            <Controller
              key={attr.id}
              control={control}
              name={fieldName}
              render={({ field }) => (
                <Checkbox
                  label={label + (attr.required ? ' *' : '')}
                  checked={!!field.value}
                  onCheckedChange={field.onChange}
                />
              )}
            />
          )
        }

        if (attr.dataType === 'SELECT') {
          const options = attr.system
            ? attr.options.map((opt) => ({
                ...opt,
                label: t(`attributes.systemOptions.${attr.key}.${opt.value}`, { defaultValue: opt.label }),
              }))
            : attr.options
          return (
            <Controller
              key={attr.id}
              control={control}
              name={fieldName}
              render={({ field }) => (
                <Select
                  label={label + (attr.required ? ' *' : '')}
                  options={options}
                  value={(field.value as string) ?? ''}
                  onValueChange={field.onChange}
                  placeholder={t('common.selectPlaceholder')}
                />
              )}
            />
          )
        }

        // TEXT, NUMBER, DATE
        return (
          <Controller
            key={attr.id}
            control={control}
            name={fieldName}
            render={({ field }) => (
              <Input
                label={label + (attr.required ? ' *' : '')}
                type={
                  attr.dataType === 'NUMBER'
                    ? 'number'
                    : attr.dataType === 'DATE'
                      ? 'date'
                      : 'text'
                }
                value={(field.value as string) ?? ''}
                onChange={field.onChange}
                onBlur={field.onBlur}
              />
            )}
          />
        )
      })}
    </div>
  )
}
