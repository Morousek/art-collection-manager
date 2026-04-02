import type { ReactNode } from 'react'

export type SkeletonColType = 'square' | 'text' | 'badge' | 'action'

export interface SkeletonCol {
  type?: SkeletonColType
}

export interface TableProps {
  children: ReactNode
}

export interface TableHeaderCellProps {
  children?: ReactNode
  className?: string
}

export interface TableRowProps {
  children: ReactNode
  onClick?: () => void
}

export interface TableCellProps {
  children?: ReactNode
  className?: string
}

export interface TableEmptyProps {
  icon: ReactNode
  text: string
  colSpan: number
}

export interface TableSkeletonProps {
  rows: number
  cols: SkeletonCol[]
}
