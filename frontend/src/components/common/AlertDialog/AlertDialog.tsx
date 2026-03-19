import { AlertDialog as RadixAlertDialog } from 'radix-ui'
import { useTranslation } from 'react-i18next'
import { Button } from '../Button'
import type { AlertDialogProps } from './AlertDialog.types'

export function AlertDialog({
  open,
  onOpenChange,
  title,
  description,
  confirmLabel,
  cancelLabel,
  onConfirm,
  isConfirming = false,
  variant = 'default',
}: AlertDialogProps) {
  const { t } = useTranslation()

  return (
    <RadixAlertDialog.Root open={open} onOpenChange={onOpenChange}>
      <RadixAlertDialog.Portal>
        <RadixAlertDialog.Overlay className="fixed inset-0 bg-black/40 z-40" />
        <RadixAlertDialog.Content className="fixed top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-full max-w-sm bg-white rounded-xl shadow-xl z-50 p-6 space-y-4">
          <div className="space-y-1">
            <RadixAlertDialog.Title className="text-base font-semibold text-slate-900">
              {title}
            </RadixAlertDialog.Title>
            {description && (
              <RadixAlertDialog.Description className="text-sm text-slate-500">
                {description}
              </RadixAlertDialog.Description>
            )}
          </div>

          <div className="flex gap-3">
            <RadixAlertDialog.Cancel asChild>
              <Button variant="secondary" size="full">
                {cancelLabel ?? t('common.cancel')}
              </Button>
            </RadixAlertDialog.Cancel>

            <RadixAlertDialog.Action asChild>
              <Button
                size="full"
                isLoading={isConfirming}
                onClick={onConfirm}
                className={
                  variant === 'destructive'
                    ? 'bg-red-500 text-white hover:bg-red-600 active:bg-red-700'
                    : undefined
                }
              >
                {confirmLabel ?? t('common.confirm')}
              </Button>
            </RadixAlertDialog.Action>
          </div>
        </RadixAlertDialog.Content>
      </RadixAlertDialog.Portal>
    </RadixAlertDialog.Root>
  )
}
