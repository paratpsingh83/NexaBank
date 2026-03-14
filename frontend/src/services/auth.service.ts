import { api, unwrap } from './api'
import type { AuthResponse, LoginRequest, RegisterRequest, User } from '@/types'

export const authService = {
  login: (body: LoginRequest) =>
    api.post<{ data: AuthResponse }>('/auth/login', body).then(unwrap),

  register: (body: RegisterRequest) =>
    api.post<{ data: AuthResponse }>('/auth/register', body).then(unwrap),

  logout: () => api.post('/auth/logout'),

  refresh: (refreshToken: string) =>
    api.post<{ data: AuthResponse }>('/auth/refresh', { refreshToken }).then(unwrap),

  getMe: () =>
    api.get<{ data: User }>('/users/me').then(unwrap),

  changePassword: (currentPassword: string, newPassword: string) =>
    api.post('/auth/change-password', { currentPassword, newPassword }),
}
