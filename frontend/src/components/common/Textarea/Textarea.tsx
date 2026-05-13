import { forwardRef, useId } from 'react'
import { Label } from 'radix-ui'
import { cn } from '../../../utils/cn'
import type { TextareaProps } from './Textarea.types'

export const Textarea = forwardRef<HTMLTextAreaElement, TextareaProps>(
  ({ variant = 'default', label, helperText, id: idProp, className, ...props }, ref) => {
    const generatedId = useId()
    const id = idProp ?? generatedId

    return (
      <div className="flex flex-col gap-1.5">
        {label && (
          <Label.Root htmlFor={id} className="text-sm font-medium text-slate-700">
            {label}
          </Label.Root>
        )}
        <textarea
          ref={ref}
          id={id}
          className={cn(
            'w-full rounded-lg border bg-white px-3 py-2 text-sm',
            'text-slate-900 placeholder:text-slate-300',
            'outline-none transition-all duration-150 resize-none',
            'disabled:bg-slate-50 disabled:text-slate-400 disabled:cursor-not-allowed',
            variant === 'error'
              ? 'border-red-400 focus:border-transparent focus:ring-2 focus:ring-red-500'
              : 'border-slate-300 focus:border-transparent focus:ring-2 focus:ring-slate-500',
            className
          )}
          {...props}
        />
        {helperText && (
          <p className={cn('text-xs', variant === 'error' ? 'text-red-500' : 'text-slate-400')}>
            {helperText}
          </p>
        )}
      </div>
    )
  }
)

Textarea.displayName = 'Textarea'
