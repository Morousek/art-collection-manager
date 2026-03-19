export interface SelectOption {
  value: string
  label: string
}

export interface SelectProps {
  options: SelectOption[]
  value?: string
  onValueChange: (value: string) => void
  label?: string
  placeholder?: string
  error?: boolean
  helperText?: string
  disabled?: boolean
}
