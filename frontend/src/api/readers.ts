import client from './client'
import type { Reader, PageResponse } from '@/types'

export function getReaders(page = 0, size = 10, search?: string) {
  return client.get<PageResponse<Reader>>('/readers', { params: { page, size, search } })
}

export function getReader(id: string) {
  return client.get<Reader>(`/readers/${id}`)
}

export function createReader(data: { name: string; surname: string }) {
  return client.post<Reader>('/readers', data)
}

export function updateReader(id: string, data: { name: string; surname: string }) {
  return client.put<Reader>(`/readers/${id}`, data)
}

export function deleteReader(id: string) {
  return client.delete<Reader>(`/readers/${id}`)
}
