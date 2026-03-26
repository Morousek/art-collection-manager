import { createPortal } from 'react-dom'
import type { ReactNode } from 'react'

/**
 * Renders children into the page header actions slot via a portal.
 * Always up-to-date — re-renders with the component that owns the state.
 */
export function HeaderActions({ children }: { children: ReactNode }) {
  const target = document.getElementById('page-header-actions')
  if (!target) return null
  return createPortal(
    <div className="flex items-center gap-2">{children}</div>,
    target
  )
}
