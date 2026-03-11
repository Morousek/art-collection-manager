import { useState, useCallback, useMemo, type ReactNode } from 'react'
import {
  PageHeaderStateContext,
  PageHeaderSettersContext,
  type BreadcrumbItem,
} from './pageHeaderContext'

export function PageHeaderProvider({ children }: { children: ReactNode }) {
  const [breadcrumbs, setBreadcrumbsRaw] = useState<BreadcrumbItem[] | null>(null)
  const [actions, setActionsRaw] = useState<ReactNode | null>(null)

  const setBreadcrumbs = useCallback((v: BreadcrumbItem[] | null) => {
    setBreadcrumbsRaw((prev) =>
      JSON.stringify(prev) === JSON.stringify(v) ? prev : v,
    )
  }, [])

  const setActions = useCallback((v: ReactNode | null) => {
    setActionsRaw(v)
  }, [])

  const setters = useMemo(
    () => ({ setBreadcrumbs, setActions }),
    [setBreadcrumbs, setActions],
  )

  const state = useMemo(() => ({ breadcrumbs, actions }), [breadcrumbs, actions])

  return (
    <PageHeaderSettersContext.Provider value={setters}>
      <PageHeaderStateContext.Provider value={state}>
        {children}
      </PageHeaderStateContext.Provider>
    </PageHeaderSettersContext.Provider>
  )
}
