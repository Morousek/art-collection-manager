import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Button } from '../common/Button'
import { DialogShell } from '../common/DialogShell'
import { Input } from '../common/Input'
import { Textarea } from '../common/Textarea'
import { useLoanMutations } from '../../hooks/loans/useLoanMutations'
import { useApiError } from '../../hooks/useApiError'
import { toast } from '../../hooks/useToast'
import type { LoanResponse } from '../../types/loans'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
  loan: LoanResponse
}

function EditLoanForm({ loan, onClose }: { loan: LoanResponse; onClose: () => void }) {
  const { t } = useTranslation()
  const { getErrorMessage } = useApiError()
  const { update } = useLoanMutations()

  const [expectedReturnAt, setExpectedReturnAt] = useState(loan.expectedReturnAt ?? '')
  const [purpose, setPurpose] = useState(loan.purpose ?? '')
  const [notes, setNotes] = useState(loan.notes ?? '')

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    try {
      await update.mutateAsync({
        id: loan.id,
        data: {
          expectedReturnAt: expectedReturnAt || null,
          purpose: purpose || null,
          notes: notes || null,
        },
      })
      toast({ description: t('loans.edit.successToast'), variant: 'success' })
      onClose()
    } catch (err) {
      toast({ description: getErrorMessage(err, 'loans.errors'), variant: 'error' })
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4" noValidate>
      <Input
        label={t('loans.fields.expectedReturnAt')}
        type="date"
        value={expectedReturnAt}
        onChange={(e) => setExpectedReturnAt(e.target.value)}
      />

      <Input
        label={t('loans.fields.purpose')}
        placeholder={t('loans.fields.purposePlaceholder')}
        value={purpose}
        onChange={(e) => setPurpose(e.target.value)}
      />

      <Textarea
        label={t('loans.fields.notes')}
        rows={4}
        value={notes}
        onChange={(e) => setNotes(e.target.value)}
      />

      <div className="flex gap-3 pt-1">
        <Button type="button" variant="secondary" size="full" onClick={onClose}>
          {t('common.cancel')}
        </Button>
        <Button type="submit" size="full" isLoading={update.isPending}>
          {update.isPending ? t('loans.edit.submitting') : t('loans.edit.submit')}
        </Button>
      </div>
    </form>
  )
}

export default function EditLoanDialog({ open, onOpenChange, loan }: Props) {
  const { t } = useTranslation()

  return (
    <DialogShell open={open} onOpenChange={onOpenChange} title={t('loans.edit.title')}>
      {open && <EditLoanForm loan={loan} onClose={() => onOpenChange(false)} />}
    </DialogShell>
  )
}
