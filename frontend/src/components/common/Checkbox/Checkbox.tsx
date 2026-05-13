import { Checkbox as RadixCheckbox } from 'radix-ui'
import { Check } from 'lucide-react'
import { useId } from 'react'
import { cn } from '../../../utils/cn'
import type { CheckboxProps } from './Checkbox.types'

export function Checkbox({ label, checked, onCheckedChange, disabled }: CheckboxProps) {
  const id = useId()

  return (
    <label
      htmlFor={id}
      className={cn(
        'flex items-center gap-2.5 cursor-pointer select-none',
        disabled && 'opacity-50 cursor-not-allowed'
      )}
    >
      <RadixCheckbox.Root
        id={id}
        checked={checked}
        onCheckedChange={onCheckedChange}
        disabled={disabled}
        className={cn(
          'flex items-center justify-center w-4 h-4 rounded border shrink-0',
          'outline-none focus-visible:ring-2 focus-visible:ring-slate-500 focus-visible:ring-offset-2',
          'transition-colors duration-150',
          checked
            ? 'bg-slate-900 border-slate-900'
            : 'bg-white border-slate-300 hover:border-slate-400'
        )}
      >
        <RadixCheckbox.Indicator>
          <Check size={11} className="text-white" strokeWidth={3} />
        </RadixCheckbox.Indicator>
      </RadixCheckbox.Root>
      <span className="text-sm text-slate-700">{label}</span>
    </label>
  )
}
