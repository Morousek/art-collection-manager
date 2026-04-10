import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Button } from '../common/Button'
import { DialogShell } from '../common/DialogShell'
import CounterpartyFormFields from './CounterpartyFormFields'
import { useCounterpartyMutations } from '../../hooks/counterparties/useCounterpartyMutations'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import type { CounterpartyResponse, CounterpartyType } from '../../types/counterparties'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
  counterparty: CounterpartyResponse
}

// Inner form — unmounts on close, so state resets naturally without useEffect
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
      <CounterpartyFormFields
        name={name} onNameChange={setName}
        type={type} onTypeChange={setType}
        email={email} onEmailChange={setEmail}
        phone={phone} onPhoneChange={setPhone}
        note={note} onNoteChange={setNote}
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
    <DialogShell open={open} onOpenChange={onOpenChange} title={t('counterparties.edit.title')}>
      {open && (
        <EditCounterpartyForm
          counterparty={counterparty}
          onClose={() => onOpenChange(false)}
        />
      )}
    </DialogShell>
  )
}
