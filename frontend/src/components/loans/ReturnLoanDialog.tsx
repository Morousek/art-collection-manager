import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Dialog } from 'radix-ui'
import { X } from 'lucide-react'
import { Button } from '../common/Button'
import { Input } from '../common/Input'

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
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <Dialog.Content className="fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-50 w-full max-w-sm bg-white rounded-2xl shadow-xl p-6 focus:outline-none">
          <div className="flex items-center justify-between mb-4">
            <Dialog.Title className="text-base font-semibold text-slate-900">
              {t('loans.return.title')}
            </Dialog.Title>
            <Dialog.Close className="text-slate-400 hover:text-slate-600 cursor-pointer">
              <X size={18} />
            </Dialog.Close>
          </div>
          <p className="text-sm text-slate-500 mb-4">{t('loans.return.description')}</p>
          {open && (
            <ReturnLoanForm
              onClose={() => onOpenChange(false)}
              onConfirm={onConfirm}
              isConfirming={isConfirming}
            />
          )}
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
