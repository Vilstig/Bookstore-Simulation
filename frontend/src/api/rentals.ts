import client from './client'
import type { Rental, PageResponse } from '@/types'

export function getRentals(page = 0, size = 10, search?: string) {
  return client.get<PageResponse<Rental>>('/rentals', { params: { page, size, search } })
}

export function createRental(data: { bookId: string; readerId: string; rentalDate: string }) {
  return client.post<Rental>('/rentals', data)
}

export function returnRental(id: string) {
  return client.delete<Rental>(`/rentals/${id}`)
}
