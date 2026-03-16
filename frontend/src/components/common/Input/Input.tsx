import { forwardRef, useId, useState } from 'react'
import * as Label from '@radix-ui/react-label'
import { Eye, EyeOff } from 'lucide-react'
import { cn } from '../../../utils/cn'
import type { InputProps } from './Input.types'

const sizeStyles = {
  sm: 'h-9  text-sm',
  md: 'h-11 text-sm',
}

const variantStyles = {
  default: [
    'border-slate-300',
    'focus:border-transparent focus:ring-2 focus:ring-slate-500',
  ].join(' '),

  error: [
    'border-red-400',
    'focus:border-transparent focus:ring-2 focus:ring-red-500',
  ].join(' '),
}

export const Input = forwardRef<HTMLInputElement, InputProps>(
  (
    {
      variant = 'default',
      size = 'md',
      label,
      helperText,
      leftIcon,
      rightIcon,
      type = 'text',
      disabled,
      id: idProp,
      className,
      ...props
    },
    ref
  ) => {
    const generatedId = useId()
    const id = idProp ?? generatedId

    const [showPassword, setShowPassword] = useState(false)
    const isPassword = type === 'password'
    const resolvedType = isPassword ? (showPassword ? 'text' : 'password') : type

    const rightSlot = isPassword ? (
      <button
        type="button"
        onClick={() => setShowPassword((prev) => !prev)}
        className="text-slate-300 hover:text-slate-400 transition-colors focus:outline-none"
        tabIndex={-1}
        aria-label={showPassword ? 'Skrýt heslo' : 'Zobrazit heslo'}
      >
        {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
      </button>
    ) : rightIcon ? (
      <span className="text-slate-300">{rightIcon}</span>
    ) : null

    return (
      <div className="flex flex-col gap-1.5">
        {label && (
          <Label.Root
            htmlFor={id}
            className={cn(
              'text-sm font-medium',
              disabled ? 'text-slate-400' : 'text-slate-700'
            )}
          >
            {label}
          </Label.Root>
        )}

        <div className="relative flex items-center">
          {leftIcon && (
            <span className="absolute left-3.5 text-slate-300 pointer-events-none">
              {leftIcon}
            </span>
          )}

          <input
            ref={ref}
            id={id}
            type={resolvedType}
            disabled={disabled}
            className={cn(
              'w-full rounded-lg border bg-white',
              'text-slate-900 placeholder:text-slate-300',
              sizeStyles[size],
              'transition-all duration-150',
              'outline-none',
              'disabled:bg-slate-50 disabled:text-slate-400 disabled:cursor-not-allowed',
              leftIcon ? 'pl-10' : 'pl-4',
              rightSlot ? 'pr-10' : 'pr-4',
              variantStyles[variant],
              className
            )}
            {...props}
          />

          {rightSlot && (
            <span className="absolute right-3.5">{rightSlot}</span>
          )}
        </div>

        {helperText && (
          <p className={cn('text-xs', variant === 'error' ? 'text-red-500' : 'text-slate-400')}>
            {helperText}
          </p>
        )}
      </div>
    )
  }
)

Input.displayName = 'Input'
