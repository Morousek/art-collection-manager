import type { InputHTMLAttributes, ReactNode } from 'react'

export type InputVariant = 'default' | 'error'
export type InputSize = 'sm' | 'md'

export interface InputProps extends Omit<InputHTMLAttributes<HTMLInputElement>, 'size'> {
  variant?: InputVariant
  size?: InputSize
  label?: string
  helperText?: string
  leftIcon?: ReactNode
  rightIcon?: ReactNode
}