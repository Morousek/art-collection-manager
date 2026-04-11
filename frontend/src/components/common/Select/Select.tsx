import { Select as RadixSelect } from 'radix-ui'
import { Check, ChevronDown } from 'lucide-react'
import { cn } from '../../../utils/cn'
import type { SelectProps } from './Select.types'

export function Select({ options, value, onValueChange, label, placeholder, error, helperText, disabled }: SelectProps) {
  return (
    <div className="flex flex-col gap-1.5">
      {label && (
        <label className="text-sm font-medium text-slate-700">{label}</label>
      )}
      <RadixSelect.Root value={value ?? ''} onValueChange={onValueChange} disabled={disabled}>
        <RadixSelect.Trigger
          className={cn(
            'flex items-center justify-between h-10 px-3 rounded-lg border text-sm outline-none focus:ring-2 focus:ring-slate-500',
            error ? 'border-red-400' : 'border-slate-300',
            value ? 'text-slate-900' : 'text-slate-400',
            disabled && 'opacity-50 cursor-not-allowed'
          )}
        >
          <RadixSelect.Value placeholder={placeholder} />
          <RadixSelect.Icon>
            <ChevronDown size={14} className="text-slate-400" />
          </RadixSelect.Icon>
        </RadixSelect.Trigger>
        <RadixSelect.Portal>
          <RadixSelect.Content
            position="popper"
            sideOffset={4}
            className="bg-white border border-slate-200 rounded-lg shadow-lg z-50 w-[var(--radix-select-trigger-width)] overflow-hidden"
          >
            <RadixSelect.Viewport className="p-1">
              {options.map((opt) => (
                <RadixSelect.Item
                  key={opt.value}
                  value={opt.value}
                  className="flex items-center justify-between h-9 px-3 text-sm rounded-md cursor-pointer outline-none data-[highlighted]:bg-slate-100 text-slate-700"
                >
                  <RadixSelect.ItemText>{opt.label}</RadixSelect.ItemText>
                  <RadixSelect.ItemIndicator>
                    <Check size={14} className="text-slate-900" />
                  </RadixSelect.ItemIndicator>
                </RadixSelect.Item>
              ))}
            </RadixSelect.Viewport>
          </RadixSelect.Content>
        </RadixSelect.Portal>
      </RadixSelect.Root>
      {helperText && (
        <p className={cn('text-xs', error ? 'text-red-500' : 'text-slate-400')}>{helperText}</p>
      )}
    </div>
  )
}
