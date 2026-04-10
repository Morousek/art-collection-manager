import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Button } from '../common/Button'
import { Input } from '../common/Input'
import { DialogShell } from '../common/DialogShell'

interface Props {
  open: boolean
  onOpenChange: (open: boolean) => void
  onConfirm: (returnedAt: string | null) => Promise<void>
  isConfirming?: boolean
}

function ReturnLoanForm({ onClose, onConfirm, isConfirming }: {
  onClose: () => void
  onConfirm: (returnedAt: string | null) => Promise<void>
  isConfirming?: boolean
}) {
  const { t } = useTranslation()
  const today = new Date().toISOString().split('T')[0]
  const [returnedAt, setReturnedAt] = useState(today)

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    await onConfirm(returnedAt || null)
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4" noValidate>
      <Input
        label={t('loans.return.returnedAt')}
        type="date"
        value={returnedAt}
        onChange={(e) => setReturnedAt(e.target.value)}
      />
      <div className="flex gap-3 pt-1">
        <Button type="button" variant="secondary" size="full" onClick={onClose}>
          {t('common.cancel')}
        </Button>
        <Button type="submit" size="full" isLoading={isConfirming}>
          {isConfirming ? t('loans.return.submitting') : t('loans.return.submit')}
        </Button>
      </div>
    </form>
  )
}

export default function ReturnLoanDialog({ open, onOpenChange, onConfirm, isConfirming }: Props) {
  const { t } = useTranslation()

  return (
    <DialogShell open={open} onOpenChange={onOpenChange} title={t('loans.return.title')} maxWidth="sm">
      <p className="text-sm text-slate-500 mb-4">{t('loans.return.description')}</p>
      {open && (
        <ReturnLoanForm
          onClose={() => onOpenChange(false)}
          onConfirm={onConfirm}
          isConfirming={isConfirming}
        />
      )}
    </DialogShell>
  )
}
