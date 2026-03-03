import type { InputHTMLAttributes, ReactNode } from 'react'

export type InputVariant = 'default' | 'error'

export interface InputProps extends Omit<InputHTMLAttributes<HTMLInputElement>, 'size'> {
  variant?: InputVariant
  label?: string
  helperText?: string
  leftIcon?: ReactNode
  rightIcon?: ReactNode
}