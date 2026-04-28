export type Role = 'ADMIN' | 'EMPLOYEE'

export interface MeResponse {
  userId: string
  firstName: string
  lastName: string
  email: string
  role: Role
  organizationName: string
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterRequest {
  email: string
  password: string
  firstName: string
  lastName: string
  organizationName: string
  organizationType: 'INDIVIDUAL' | 'ORGANIZATION'
}

export interface ErrorResponse {
  code: string
  status: number
}

export interface ValidationErrorResponse extends ErrorResponse {
  errors: Array<{ field: string; code: string }>
}
