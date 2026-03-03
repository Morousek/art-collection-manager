import * as Toast from '@radix-ui/react-toast'
import { X } from 'lucide-react'
import { cn } from '../../utils/cn'
import { useToastStore } from '../../hooks/useToast'

const variantStyles: Record<string, string> = {
  default: 'bg-white border-slate-200 text-slate-900',
  success: 'bg-white border-green-200 text-slate-900',
  error:   'bg-white border-red-200 text-slate-900',
  info:    'bg-white border-blue-200 text-slate-900',
}

const titleVariantStyles: Record<string, string> = {
  default: 'text-slate-900',
  success: 'text-green-700',
  error:   'text-red-700',
  info:    'text-blue-700',
}

export function Toaster() {
  const { toasts, dismiss } = useToastStore()

  return (
    <Toast.Provider swipeDirection="right">
      {toasts.map((t) => (
        <Toast.Root
          key={t.id}
          defaultOpen
          duration={t.duration}
          onOpenChange={(open) => { if (!open) dismiss(t.id) }}
          className={cn(
            'flex items-start gap-3 rounded-xl border p-4 shadow-md',
            'transition-all duration-200',
            variantStyles[t.variant ?? 'default']
          )}
        >
          <div className="flex-1 min-w-0">
            {t.title && (
              <Toast.Title
                className={cn(
                  'text-sm font-semibold mb-0.5',
                  titleVariantStyles[t.variant ?? 'default']
                )}
              >
                {t.title}
              </Toast.Title>
            )}
            <Toast.Description className="text-sm text-slate-500">
              {t.description}
            </Toast.Description>
          </div>

          <Toast.Close
            className="shrink-0 text-slate-400 hover:text-slate-600 transition-colors focus:outline-none"
            aria-label="Zavřít"
          >
            <X size={16} />
          </Toast.Close>
        </Toast.Root>
      ))}

      <Toast.Viewport className="fixed bottom-4 right-4 flex flex-col gap-2 w-80 z-50 outline-none" />
    </Toast.Provider>
  )
}
