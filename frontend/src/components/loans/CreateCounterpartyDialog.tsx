import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Button } from '../common/Button'
import { DialogShell } from '../common/DialogShell'
import CounterpartyFormFields from '../counterparties/CounterpartyFormFields'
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

// Inner form — unmounts on close, so state resets naturally without useEffect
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
    <DialogShell
      open={open}
      onOpenChange={onOpenChange}
      title={t('counterparties.create.title')}
      nested
    >
      {open && (
        <CreateCounterpartyForm
          initialName={initialName}
          onClose={() => onOpenChange(false)}
          onCreated={handleCreated}
        />
      )}
    </DialogShell>
  )
}
