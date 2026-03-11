import { createContext, useContext } from 'react'
import type { ReactNode } from 'react'

export interface BreadcrumbItem {
  label: string
  to?: string
}

export interface HeaderState {
  breadcrumbs: BreadcrumbItem[] | null
  actions: ReactNode | null
}

export interface HeaderSetters {
  setBreadcrumbs: (v: BreadcrumbItem[] | null) => void
  setActions: (v: ReactNode | null) => void
}

export const PageHeaderStateContext = createContext<HeaderState>({
  breadcrumbs: null,
  actions: null,
})

export const PageHeaderSettersContext = createContext<HeaderSetters>({
  setBreadcrumbs: () => {},
  setActions: () => {},
})

export function usePageHeaderState() {
  return useContext(PageHeaderStateContext)
}

export function usePageHeaderSetters() {
  return useContext(PageHeaderSettersContext)
}
