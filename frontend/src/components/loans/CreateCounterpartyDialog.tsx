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
import type { CounterpartySummaryResponse, CounterpartyType } from '../../types/counterparties'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
  initialName?: string
  onCreated: (counterparty: CounterpartySummaryResponse) => void
}

function CreateCounterpartyForm({
  initialName,
  onClose,
  onCreated,
}: {
  initialName?: string
  onClose: () => void
  onCreated: (counterparty: CounterpartySummaryResponse) => void
}) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const { create } = useCounterpartyMutations()

  const [name, setName] = useState(initialName ?? '')
  const [type, setType] = useState<CounterpartyType>('ORGANIZATION')
  const [email, setEmail] = useState('')
  const [phone, setPhone] = useState('')
  const [note, setNote] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    if (!name.trim()) return
    setIsSubmitting(true)
    try {
      const cp = await create.mutateAsync({
        name: name.trim(),
        type,
        email: email || null,
        phone: phone || null,
        note: note || null,
      })
      toast({ description: t('counterparties.create.successToast'), variant: 'success' })
      onCreated({ id: cp.id, name: cp.name, type: cp.type })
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

      {/* Type toggle */}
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
          {isSubmitting ? t('counterparties.create.submitting') : t('counterparties.create.submit')}
        </Button>
      </div>
    </form>
  )
}

export default function CreateCounterpartyDialog({ open, onOpenChange, initialName, onCreated }: Props) {
  const { t } = useTranslation()

  function handleCreated(cp: CounterpartySummaryResponse) {
    onCreated(cp)
    onOpenChange(false)
  }

  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-50" />
        <Dialog.Content className="fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-50 w-full max-w-md bg-white rounded-2xl shadow-xl p-6 focus:outline-none">
          <div className="flex items-center justify-between mb-5">
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {t('counterparties.create.title')}
            </Dialog.Title>
            <Dialog.Close className="text-slate-400 hover:text-slate-600 cursor-pointer">
              <X size={18} />
            </Dialog.Close>
          </div>
          {open && (
            <CreateCounterpartyForm
              initialName={initialName}
              onClose={() => onOpenChange(false)}
              onCreated={handleCreated}
            />
          )}
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
