import type { HTMLAttributes } from 'react'
import { cn } from '../../../utils/cn'

interface SkeletonProps extends HTMLAttributes<HTMLDivElement> {
  /** Tailwind width class (default: "w-full") */
  width?: string
  /** Tailwind height class. Omit when using aspect-ratio classes. */
  height?: string
  /** Tailwind border-radius class (default: "rounded") */
  rounded?: string
  /** Number of identical skeleton blocks to render (default: 1) */
  count?: number
}

export function Skeleton({
  width = 'w-full',
  height,
  rounded = 'rounded',
  count = 1,
  className,
  ...props
}: SkeletonProps) {
  const skeletonClass = cn(width, height, rounded, 'bg-slate-100 animate-pulse', className)

  if (count === 1) {
    return <div className={skeletonClass} aria-hidden="true" {...props} />
  }

  return (
    <>
      {Array.from({ length: count }).map((_, i) => (
        <div key={i} className={skeletonClass} aria-hidden="true" {...props} />
      ))}
    </>
  )
}
