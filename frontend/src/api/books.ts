import client from './client'
import type { Book, PageResponse } from '@/types'

export function getBooks(page = 0, size = 10, search?: string) {
  return client.get<PageResponse<Book>>('/books', { params: { page, size, search } })
}

export function getFreeBooks(page = 0, size = 10, search?: string) {
  return client.get<PageResponse<Book>>('/books', { params: { page, size, search, available: true } })
}

export function getBook(id: string) {
  return client.get<Book>(`/books/${id}`)
}

export function createBook(data: { title: string; authorId: string; pages: number }) {
  return client.post<Book>('/books', data)
}

export function updateBook(id: string, data: { title: string; authorId: string; pages: number }) {
  return client.put<Book>(`/books/${id}`, data)
}

export function deleteBook(id: string) {
  return client.delete<Book>(`/books/${id}`)
}
