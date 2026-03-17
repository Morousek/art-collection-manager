import { useState, useCallback, useMemo, type ReactNode } from 'react'
import {
  PageHeaderStateContext,
  PageHeaderSettersContext,
  type BreadcrumbItem,
} from './pageHeaderContext'

export function PageHeaderProvider({ children }: { children: ReactNode }) {
  const [breadcrumbs, setBreadcrumbsRaw] = useState<BreadcrumbItem[] | null>(null)

  const setBreadcrumbs = useCallback((v: BreadcrumbItem[] | null) => {
    setBreadcrumbsRaw((prev) =>
      JSON.stringify(prev) === JSON.stringify(v) ? prev : v,
    )
  }, [])

  const setters = useMemo(() => ({ setBreadcrumbs }), [setBreadcrumbs])
  const state = useMemo(() => ({ breadcrumbs }), [breadcrumbs])

  return (
    <PageHeaderSettersContext.Provider value={setters}>
      <PageHeaderStateContext.Provider value={state}>
        {children}
      </PageHeaderStateContext.Provider>
    </PageHeaderSettersContext.Provider>
  )
}
