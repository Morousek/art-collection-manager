import type { ReactNode } from 'react'
import { Skeleton } from '../Skeleton'

interface DetailHeaderProps {
  /** String renders as <h1>; ReactNode for custom title (e.g. link + badge) */
  title: ReactNode
  /** Metadata row(s) below the title */
  children?: ReactNode
}

export function DetailHeader({ title, children }: DetailHeaderProps) {
  return (
    <div className="mb-6">
      {typeof title === 'string' ? (
        <h1 className="text-xl font-bold text-slate-900 mb-2">{title}</h1>
      ) : (
        <div className="mb-2">{title}</div>
      )}
      {children}
    </div>
  )
}

/** Matches the mb-6 wrapper of DetailHeader to prevent layout shift (CLS) */
DetailHeader.Skeleton = function DetailHeaderSkeleton() {
  return (
    <div className="mb-6 space-y-2">
      <Skeleton width="w-56" height="h-8" rounded="rounded-lg" />
      <Skeleton width="w-32" height="h-4" />
    </div>
  )
}
