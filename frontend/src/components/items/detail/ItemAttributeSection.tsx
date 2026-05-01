import { useTranslation } from 'react-i18next'
import type { TFunction } from 'i18next'
import DynamicAttributeForm from './DynamicAttributeForm'
import type { CollectionAttribute } from '../../../types/attributes'
import type { Control } from 'react-hook-form'
import type { EditItemFormValues } from '../../../schemas/items.schemas'

interface Props {
  title: string
  attributes: CollectionAttribute[]
  customValues: Record<string, unknown>
  isEditMode: boolean
  control: Control<EditItemFormValues>
}

function formatValue(
  attr: CollectionAttribute,
  value: unknown,
  t: TFunction,
): string | null {
  if (value === null || value === undefined || value === '') return null
  if (attr.dataType === 'BOOLEAN') return value ? t('common.yes') : t('common.no')
  if (attr.dataType === 'SELECT') {
    const option = attr.options.find((o) => o.value === value)
    if (!option) return String(value)
    return attr.system
      ? t(`attributes.systemOptions.${attr.key}.${option.value}`, { defaultValue: option.label })
      : option.label
  }
  if (attr.dataType === 'DATE') {
    try {
      return new Date(String(value)).toLocaleDateString('cs-CZ')
    } catch {
      return String(value)
    }
  }
  return String(value)
}

export default function ItemAttributeSection({
  title,
  attributes,
  customValues,
  isEditMode,
  control,
}: Props) {
  const { t } = useTranslation()

  if (attributes.length === 0) return null

  return (
    <section className="space-y-3">
      <h3 className="text-[10px] font-semibold text-slate-400 uppercase tracking-widest">
        {title}
      </h3>
      {isEditMode ? (
        <div className="border border-slate-200 rounded-xl p-4 bg-white">
          <DynamicAttributeForm attributes={attributes} control={control} />
        </div>
      ) : (
        <div className="divide-y divide-slate-100 border border-slate-200 rounded-xl overflow-hidden">
          {attributes.map((attr) => {
            const label = attr.system
              ? t(`attributes.system.${attr.key}`, { defaultValue: attr.name })
              : attr.name
            const display = formatValue(attr, customValues[attr.key], t)

            return (
              <div key={attr.id} className="flex items-center px-4 py-3 bg-white">
                <span className="text-sm text-slate-500 w-1/2 truncate">{label}</span>
                <span className="text-sm font-medium text-slate-900 w-1/2 truncate">
                  {display ?? <span className="text-slate-300 font-normal">—</span>}
                </span>
              </div>
            )
          })}
        </div>
      )}
    </section>
  )
}
