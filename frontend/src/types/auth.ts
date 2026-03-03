export interface MeResponse {
  firstName: string
  lastName: string
  email: string
  role: string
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
