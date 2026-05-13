import { cn } from '../../../utils/cn'
import type { ReactNode } from 'react'

interface BadgeProps {
  children: ReactNode
  /** Color classes (background + text), e.g. "bg-emerald-50 text-emerald-700" */
  className?: string
  /** 'default' = px-2 text-[11px], 'sm' = px-1.5 text-[10px] */
  size?: 'default' | 'sm'
}

export function Badge({ children, className, size = 'default' }: BadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex items-center rounded-full font-medium',
        size === 'default' ? 'px-2 py-0.5 text-[11px]' : 'px-1.5 py-0.5 text-[10px]',
        className,
      )}
    >
      {children}
    </span>
  )
}
