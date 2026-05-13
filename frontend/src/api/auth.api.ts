import { client } from './client'
import type { LoginRequest, MeResponse, RegisterRequest } from '../types/auth'

export const authApi = {
  login: (data: LoginRequest) => client.post('/auth/login', data),

  register: (data: RegisterRequest) => client.post('/auth/register', data),

  logout: () => client.post('/auth/logout'),

  getMe: (): Promise<MeResponse> =>
    client.get<MeResponse>('/auth/me').then((r) => r.data),

  verifyEmail: (token: string) => client.post('/auth/verify', { token }),

  forgotPassword: (email: string) => client.post('/auth/forgot-password', { email }),

  resetPassword: (token: string, password: string) =>
    client.post('/auth/reset-password', { token, password }),

  resendVerification: (email: string) =>
    client.post('/auth/resend-verification', { email }),

  changePassword: (data: { currentPassword: string; newPassword: string }) =>
    client.post('/auth/change-password', data),
}
