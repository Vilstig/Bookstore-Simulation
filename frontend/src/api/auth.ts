import client from './client'
import type { User } from '@/types'

export interface LoginResponse {
  accessToken: string
  refreshToken: string
  user: User
}

export function googleLogin(idToken: string) {
  return client.post<LoginResponse>('/auth/google', { idToken })
}

export function getMe() {
  return client.get<User>('/auth/me')
}
