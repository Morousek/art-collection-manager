import type { TextareaHTMLAttributes } from 'react'

export type TextareaVariant = 'default' | 'error'

export interface TextareaProps extends TextareaHTMLAttributes<HTMLTextAreaElement> {
  variant?: TextareaVariant
  label?: string
  helperText?: string
}
