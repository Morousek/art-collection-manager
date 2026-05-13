import { createContext, useContext } from 'react'

export interface BreadcrumbItem {
  label: string
  to?: string
}

export interface HeaderState {
  breadcrumbs: BreadcrumbItem[] | null
}

export interface HeaderSetters {
  setBreadcrumbs: (v: BreadcrumbItem[] | null) => void
}

export const PageHeaderStateContext = createContext<HeaderState>({
  breadcrumbs: null,
})

export const PageHeaderSettersContext = createContext<HeaderSetters>({
  setBreadcrumbs: () => {},
})

export function usePageHeaderState() {
  return useContext(PageHeaderStateContext)
}

export function usePageHeaderSetters() {
  return useContext(PageHeaderSettersContext)
}
