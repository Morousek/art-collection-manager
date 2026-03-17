import { useLayoutEffect, type ReactNode } from 'react'
import {
  usePageHeaderSetters,
  type BreadcrumbItem,
} from '../contexts/pageHeaderContext'

interface PageHeaderOptions {
  breadcrumbs?: BreadcrumbItem[]
}

export function usePageHeader({ breadcrumbs }: PageHeaderOptions) {
  const { setBreadcrumbs } = usePageHeaderSetters()

  const breadcrumbsStr = JSON.stringify(breadcrumbs ?? null)
  useLayoutEffect(() => {
    setBreadcrumbs(breadcrumbs ?? null)
    return () => setBreadcrumbs(null)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [breadcrumbsStr, setBreadcrumbs])
}

// Re-export for convenience so callers don't need a separate import
export type { ReactNode }
