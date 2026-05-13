import { useTranslation } from 'react-i18next'
import { Input } from '../common/Input'
import { Textarea } from '../common/Textarea'
import type { CounterpartyType } from '../../types/counterparties'

interface CounterpartyFormFieldsProps {
  name: string
  onNameChange: (v: string) => void
  type: CounterpartyType
  onTypeChange: (v: CounterpartyType) => void
  email: string
  onEmailChange: (v: string) => void
  phone: string
  onPhoneChange: (v: string) => void
  note: string
  onNoteChange: (v: string) => void
}

export default function CounterpartyFormFields({
  name, onNameChange,
  type, onTypeChange,
  email, onEmailChange,
  phone, onPhoneChange,
  note, onNoteChange,
}: CounterpartyFormFieldsProps) {
  const { t } = useTranslation()

  return (
    <>
      <Input
        label={`${t('counterparties.fields.name')} *`}
        placeholder={t('counterparties.fields.namePlaceholder')}
        value={name}
        onChange={(e) => onNameChange(e.target.value)}
        autoFocus
      />

      <div>
        <label className="block text-xs font-medium text-slate-700 mb-1.5">
          {t('counterparties.fields.type')}
        </label>
        <div className="flex gap-2">
          {(['ORGANIZATION', 'PERSON'] as CounterpartyType[]).map((t_) => (
            <button
              key={t_}
              type="button"
              onClick={() => onTypeChange(t_)}
              className={`flex-1 py-2 px-3 rounded-lg text-sm font-medium border transition-colors ${
                type === t_
                  ? 'bg-slate-900 text-white border-slate-900'
                  : 'bg-white text-slate-600 border-slate-200 hover:border-slate-300'
              }`}
            >
              {t(`counterparties.types.${t_}`)}
            </button>
          ))}
        </div>
      </div>

      <div className="grid grid-cols-2 gap-3">
        <Input
          label={t('counterparties.fields.email')}
          type="email"
          value={email}
          onChange={(e) => onEmailChange(e.target.value)}
        />
        <Input
          label={t('counterparties.fields.phone')}
          value={phone}
          onChange={(e) => onPhoneChange(e.target.value)}
        />
      </div>

      <Textarea
        label={t('counterparties.fields.note')}
        rows={2}
        value={note}
        onChange={(e) => onNoteChange(e.target.value)}
      />
    </>
  )
}
