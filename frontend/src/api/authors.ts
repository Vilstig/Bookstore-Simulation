import client from './client'
import type { Author, PageResponse } from '@/types'

export function getAuthors(page = 0, size = 10, search?: string) {
  return client.get<PageResponse<Author>>('/authors', { params: { page, size, search } })
}

export function getAuthor(id: string) {
  return client.get<Author>(`/authors/${id}`)
}

export function createAuthor(data: { name: string; surname: string }) {
  return client.post<Author>('/authors', data)
}

export function updateAuthor(id: string, data: { name: string; surname: string }) {
  return client.put<Author>(`/authors/${id}`, data)
}

export function deleteAuthor(id: string) {
  return client.delete<Author>(`/authors/${id}`)
}
