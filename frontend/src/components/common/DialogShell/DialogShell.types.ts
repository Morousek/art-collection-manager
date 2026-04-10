import type { ReactNode } from 'react'

export interface DialogShellProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  title: string
  /** Secondary line shown under the title */
  subtitle?: string
  children: ReactNode
  /** Dialog max-width (default: 'md') */
  maxWidth?: 'sm' | 'md' | 'lg'
  /** Adds max-h-[90vh] overflow-y-auto for tall content */
  scrollable?: boolean
  /** Raises overlay to z-50 for dialogs nested inside another dialog */
  nested?: boolean
}
