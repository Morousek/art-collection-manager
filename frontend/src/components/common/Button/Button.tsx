import { forwardRef } from 'react'
import { Loader2 } from 'lucide-react'
import { cn } from '../../../utils/cn'
import type { ButtonProps } from './Button.types'

const variantStyles = {
  primary: [
    'bg-slate-900 text-white',
    'hover:bg-slate-700',
    'active:bg-slate-800',
    'disabled:bg-slate-300 disabled:text-slate-500',
  ].join(' '),

  secondary: [
    'bg-slate-100 text-slate-900',
    'hover:bg-slate-200',
    'active:bg-slate-300',
    'disabled:bg-slate-300 disabled:text-slate-500',
  ].join(' '),

  outline: [
    'border border-slate-900 text-slate-900',
    'hover:bg-slate-100',
    'active:bg-slate-200',
    'disabled:border-slate-300 disabled:text-slate-500',
  ].join(' '),

  ghost: [
    'text-slate-900',
    'hover:bg-slate-100',
    'active:bg-slate-200',
    'disabled:text-slate-500',
  ].join(' '),

  destructive: [
    'bg-red-500 text-white',
    'hover:bg-red-600',
    'active:bg-red-700',
    'disabled:bg-red-300 disabled:text-white',
  ].join(' '),
}

const sizeStyles: Record<string, string> = {
  sm:   'h-8  px-3 text-sm gap-1.5',
  md:   'h-10 px-4 text-sm gap-2',
  lg:   'h-11 px-5 text-base gap-2',
  xl:   'h-13 px-6 text-lg gap-2.5',
  full: 'h-11 px-5 text-base gap-2 w-full',
}

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(
  (
    {
      variant = 'primary',
      size = 'md',
      isLoading = false,
      leftIcon,
      rightIcon,
      disabled,
      className,
      children,
      ...props
    },
    ref
  ) => {
    const isDisabled = disabled || isLoading

    return (
      <button
        ref={ref}
        disabled={isDisabled}
        className={cn(
          'inline-flex items-center justify-center',
          'rounded-lg font-medium',
          'transition-colors duration-150',
          'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-slate-500 focus-visible:ring-offset-2',
          'disabled:cursor-not-allowed',
          variantStyles[variant],
          sizeStyles[size],
          className
        )}
        {...props}
      >
        {isLoading ? (
          <>
            <Loader2 size={16} className="animate-spin shrink-0" />
            <span>{children}</span>
          </>
        ) : (
          <>
            {leftIcon && <span className="shrink-0">{leftIcon}</span>}
            <span>{children}</span>
            {rightIcon && <span className="shrink-0">{rightIcon}</span>}
          </>
        )}
      </button>
    )
  }
)

Button.displayName = 'Button'
