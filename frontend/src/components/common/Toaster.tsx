import * as Toast from '@radix-ui/react-toast'
import { CheckCircle, Info, X, XCircle } from 'lucide-react'
import { cn } from '../../utils/cn'
import { useToastStore } from '../../hooks/useToast'
import type { ToastVariant } from '../../hooks/useToast'

const variantConfig: Record<ToastVariant, {
  root: string
  icon: React.ReactNode
}> = {
  default: {
    root: 'bg-white border-slate-200 border-l-slate-400',
    icon: <Info size={16} className="text-slate-400 shrink-0 mt-0.5" />,
  },
  success: {
    root: 'bg-green-50 border-green-200 border-l-green-500',
    icon: <CheckCircle size={16} className="text-green-500 shrink-0 mt-0.5" />,
  },
  error: {
    root: 'bg-red-50 border-red-200 border-l-red-500',
    icon: <XCircle size={16} className="text-red-500 shrink-0 mt-0.5" />,
  },
  info: {
    root: 'bg-blue-50 border-blue-200 border-l-blue-500',
    icon: <Info size={16} className="text-blue-500 shrink-0 mt-0.5" />,
  },
}

export function Toaster() {
  const { toasts, dismiss } = useToastStore()

  return (
    <Toast.Provider swipeDirection="right">
      {toasts.map((t) => {
        const config = variantConfig[t.variant ?? 'default']

        return (
          <Toast.Root
            key={t.id}
            defaultOpen
            duration={t.duration}
            onOpenChange={(open) => { if (!open) dismiss(t.id) }}
            className={cn(
              'flex items-start gap-3 rounded-xl border border-l-4 p-4 shadow-md',
              'transition-all duration-200',
              config.root
            )}
          >
            {config.icon}

            <div className="flex-1 min-w-0">
              {t.title && (
                <Toast.Title className="text-sm font-semibold text-slate-900 mb-0.5">
                  {t.title}
                </Toast.Title>
              )}
              <Toast.Description className="text-sm text-slate-600">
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
        )
      })}

      <Toast.Viewport className="fixed bottom-4 right-4 flex flex-col gap-2 w-80 z-50 outline-none" />
    </Toast.Provider>
  )
}
