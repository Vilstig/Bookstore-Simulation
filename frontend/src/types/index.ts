export interface Author {
  id: string
  name: string
  surname: string
  deletedAt?: string | null
}

export interface Reader {
  id: string
  name: string
  surname: string
  deletedAt?: string | null
}

export interface Book {
  id: string
  title: string
  pages: number
  author: Author
  deletedAt?: string | null
}

export interface Rental {
  id: string
  book: Book
  reader: Reader
  rentalDate: string
  returnDate: string | null
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export type Role = 'BASIC' | 'EMPLOYEE' | 'ADMIN'

export type Period = 'TODAY' | 'LAST_WEEK' | 'LAST_MONTH' | 'LAST_YEAR' | 'TOTAL'

export interface User {
  id: string
  email: string
  name: string
  pictureUrl: string
  role: Role
  createdAt?: string
}

export interface StatsSummary {
  totalAuthors: number
  totalBooks: number
  totalReaders: number
  totalRentals: number
  activeRentals: number
  returnedRentals: number
  avgRentalDays: number
}

export interface TopBook {
  bookId: string
  title: string
  authorName: string
  rentalCount: number
}

export interface TopAuthor {
  authorId: string
  name: string
  surname: string
  bookCount: number
  rentalCount: number
}

export interface TopReader {
  readerId: string
  name: string
  surname: string
  totalRentals: number
  activeRentals: number
}

export interface MonthlyBucket {
  month: string
  count: number
}

export interface RentalsStatus {
  active: number
  returned: number
}

export interface UserEvent {
  id: string
  timestamp: string
  userId: string
  userEmail: string
  type: string
  route: string | null
  target: string | null
  meta: Record<string, unknown> | null
}
