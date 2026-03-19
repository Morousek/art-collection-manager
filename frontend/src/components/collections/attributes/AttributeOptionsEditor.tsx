import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Plus, Trash2 } from 'lucide-react'
import { Input } from '../../common/Input'

interface AttributeOption {
  label: string
  value: string
}

interface Props {
  fields: (AttributeOption & { id: string })[]
  onAppend: (option: AttributeOption) => void
  onRemove: (index: number) => void
}

export default function AttributeOptionsEditor({ fields, onAppend, onRemove }: Props) {
  const { t } = useTranslation()
  const [input, setInput] = useState('')

  function addOption() {
    const label = input.trim()
    if (!label) return
    onAppend({ label, value: label.toLowerCase().replace(/\s+/g, '_') })
    setInput('')
  }

  return (
    <div className="flex flex-col gap-2">
      <label className="text-sm font-medium text-slate-700">
        {t('attributes.fields.options')}
      </label>

      {fields.length > 0 && (
        <div className="space-y-1.5">
          {fields.map((field, index) => (
            <div key={field.id} className="flex items-center gap-2">
              <span className="flex-1 px-3 py-1.5 text-sm bg-slate-50 border border-slate-200 rounded-lg text-slate-700">
                {field.label}
              </span>
              <button
                type="button"
                onClick={() => onRemove(index)}
                className="p-1 text-slate-400 hover:text-red-500 cursor-pointer"
              >
                <Trash2 size={14} />
              </button>
            </div>
          ))}
        </div>
      )}

      <div className="flex gap-2">
        <Input
          size="sm"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === 'Enter') {
              e.preventDefault()
              addOption()
            }
          }}
          placeholder={t('attributes.fields.optionPlaceholder')}
          className="flex-1"
        />
        <button
          type="button"
          onClick={addOption}
          className="flex items-center gap-1 px-3 h-9 text-sm text-slate-600 border border-slate-200 rounded-lg hover:bg-slate-50 cursor-pointer"
        >
          <Plus size={14} />
          {t('attributes.fields.addOption')}
        </button>
      </div>
    </div>
  )
}
