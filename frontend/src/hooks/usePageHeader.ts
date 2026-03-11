import { useLayoutEffect, useRef, type ReactNode } from 'react'
import {
  usePageHeaderSetters,
  type BreadcrumbItem,
} from '../contexts/pageHeaderContext'

interface PageHeaderOptions {
  breadcrumbs?: BreadcrumbItem[]
  actions?: ReactNode
}

export function usePageHeader({ breadcrumbs, actions }: PageHeaderOptions) {
  const { setBreadcrumbs, setActions } = usePageHeaderSetters()

  // Breadcrumbs are serializable — update whenever data changes
  const breadcrumbsStr = JSON.stringify(breadcrumbs ?? null)
  useLayoutEffect(() => {
    setBreadcrumbs(breadcrumbs ?? null)
    return () => setBreadcrumbs(null)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [breadcrumbsStr, setBreadcrumbs])

  // Actions are JSX — store in ref so the effect always has the latest value.
  // Re-run when actions presence changes (e.g. canAddSubcollection toggles between navigations).
  const actionsRef = useRef(actions)
  actionsRef.current = actions
  const hasActions = actions != null
  useLayoutEffect(() => {
    setActions(hasActions ? actionsRef.current ?? null : null)
    return () => setActions(null)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [hasActions, setActions])
}
