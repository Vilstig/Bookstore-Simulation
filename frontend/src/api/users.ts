import client from './client'
import type { PageResponse, Role, User } from '@/types'

export function listUsers(page = 0, size = 10, search?: string) {
  return client.get<PageResponse<User>>('/users', { params: { page, size, search } })
}

export function updateUserRole(id: string, role: Role) {
  return client.patch<User>(`/users/${id}/role`, { role })
}
