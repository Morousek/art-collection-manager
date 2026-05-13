import { Dialog } from 'radix-ui'
import { X } from 'lucide-react'
import { cn } from '../../../utils/cn'
import type { DialogShellProps } from './DialogShell.types'

const MAX_WIDTH = {
  sm: 'max-w-sm',
  md: 'max-w-md',
  lg: 'max-w-lg',
}

export function DialogShell({
  open,
  onOpenChange,
  title,
  subtitle,
  children,
  maxWidth = 'md',
  scrollable = false,
  nested = false,
}: DialogShellProps) {
  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className={cn('fixed inset-0 bg-black/40', nested ? 'z-50' : 'z-40')} />
        <Dialog.Content
          aria-describedby={undefined}
          className={cn(
            'fixed left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-50',
            'w-full bg-white rounded-2xl shadow-xl p-6 focus:outline-none',
            MAX_WIDTH[maxWidth],
            scrollable && 'flex flex-col max-h-[90vh]',
          )}
        >
          <div className="flex items-center justify-between mb-5 shrink-0">
            <div>
              <Dialog.Title className="text-base font-semibold text-slate-900">
                {title}
              </Dialog.Title>
              {subtitle && (
                <Dialog.Description className="text-xs text-slate-400 mt-0.5">
                  {subtitle}
                </Dialog.Description>
              )}
            </div>
            <Dialog.Close className="text-slate-400 hover:text-slate-600 cursor-pointer">
              <X size={18} />
            </Dialog.Close>
          </div>

          {scrollable ? (
            <div className="overflow-y-auto">{children}</div>
          ) : children}
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
