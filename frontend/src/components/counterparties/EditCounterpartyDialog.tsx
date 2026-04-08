import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Dialog } from 'radix-ui'
import { X } from 'lucide-react'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import { Textarea } from '../common/Textarea'
import { useCounterpartyMutations } from '../../hooks/counterparties/useCounterpartyMutations'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import type { CounterpartyResponse, CounterpartyType } from '../../types/counterparties'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
  counterparty: CounterpartyResponse
}

function EditCounterpartyForm({
  counterparty,
  onClose,
}: {
  counterparty: CounterpartyResponse
  onClose: () => void
}) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const { update } = useCounterpartyMutations()

  const [name, setName] = useState(counterparty.name)
  const [type, setType] = useState<CounterpartyType>(counterparty.type)
  const [email, setEmail] = useState(counterparty.email ?? '')
  const [phone, setPhone] = useState(counterparty.phone ?? '')
  const [note, setNote] = useState(counterparty.note ?? '')
  const [isSubmitting, setIsSubmitting] = useState(false)

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    if (!name.trim()) return
    setIsSubmitting(true)
    try {
      await update.mutateAsync({
        id: counterparty.id,
        data: {
          name: name.trim(),
          type,
          email: email || null,
          phone: phone || null,
          note: note || null,
        },
      })
      toast({ description: t('counterparties.edit.successToast'), variant: 'success' })
      onClose()
    } catch (err) {
      toast({ description: getErrorMessage(err, 'counterparties.errors'), variant: 'error' })
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4" noValidate>
      <Input
        label={`${t('counterparties.fields.name')} *`}
        placeholder={t('counterparties.fields.namePlaceholder')}
        value={name}
        onChange={(e) => setName(e.target.value)}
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
              onClick={() => setType(t_)}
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
          onChange={(e) => setEmail(e.target.value)}
        />
        <Input
          label={t('counterparties.fields.phone')}
          value={phone}
          onChange={(e) => setPhone(e.target.value)}
        />
      </div>

      <Textarea
        label={t('counterparties.fields.note')}
        rows={2}
        value={note}
        onChange={(e) => setNote(e.target.value)}
      />

      <div className="flex gap-3 pt-1">
        <Button type="button" variant="secondary" size="full" onClick={onClose}>
          {t('common.cancel')}
        </Button>
        <Button type="submit" size="full" isLoading={isSubmitting} disabled={!name.trim()}>
          {isSubmitting ? t('counterparties.edit.submitting') : t('counterparties.edit.submit')}
        </Button>
      </div>
    </form>
  )
}

export default function EditCounterpartyDialog({ open, onOpenChange, counterparty }: Props) {
  const { t } = useTranslation()

  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <Dialog.Content className="fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-50 w-full max-w-md bg-white rounded-2xl shadow-xl p-6 focus:outline-none">
          <div className="flex items-center justify-between mb-5">
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {t('counterparties.edit.title')}
            </Dialog.Title>
            <Dialog.Close className="text-slate-400 hover:text-slate-600 cursor-pointer">
              <X size={18} />
            </Dialog.Close>
          </div>
          {open && (
            <EditCounterpartyForm
              counterparty={counterparty}
              onClose={() => onOpenChange(false)}
            />
          )}
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
