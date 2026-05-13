import { useState, useCallback, useMemo, type ReactNode } from 'react'
import {
  PageHeaderStateContext,
  PageHeaderSettersContext,
  type BreadcrumbItem,
} from './pageHeaderContext'

export function PageHeaderProvider({ children }: { children: ReactNode }) {
  const [breadcrumbs, setBreadcrumbsRaw] = useState<BreadcrumbItem[] | null>(null)

  const setBreadcrumbs = useCallback((v: BreadcrumbItem[] | null) => {
    // Deep equality check: breadcrumbs are set from a useLayoutEffect on every render,
    // so the incoming array is always a new reference. Without this, the state update
    // would trigger a re-render, which would call setBreadcrumbs again → infinite loop.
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
