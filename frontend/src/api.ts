import type {
  Address,
  Book,
  Brand,
  Cart,
  Category,
  CheckoutResponse,
  Order,
  Page,
  User,
} from './types'

export class ApiError extends Error {
  status: number
  fieldErrors: Record<string, string>

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

async function request<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
  const res = await fetch(`/api${path}`, {
    method,
    credentials: 'same-origin',
    headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  if (res.status === 204) {
    return undefined as T
  }
  const data = await res.json().catch(() => null)
  if (!res.ok) {
    throw new ApiError(res.status, data?.detail ?? 'Something went wrong', data?.errors ?? {})
  }
  return data as T
}

export interface BookQuery {
  categoryId?: number
  brandId?: number
  q?: string
  sort?: string
  page?: number
  size?: number
}

export const api = {
  // auth
  me: () => request<User>('/auth/me'),
  login: (email: string, password: string) => request<User>('/auth/login', 'POST', { email, password }),
  register: (email: string, password: string, fullName: string) =>
    request<User>('/auth/register', 'POST', { email, password, fullName }),
  logout: () => request<void>('/auth/logout', 'POST'),

  // catalogue
  categories: () => request<Category[]>('/categories'),
  brands: () => request<Brand[]>('/brands'),
  books: (query: BookQuery) => {
    const params = new URLSearchParams()
    for (const [key, value] of Object.entries(query)) {
      if (value !== undefined && value !== '') params.set(key, String(value))
    }
    return request<Page<Book>>(`/books?${params}`)
  },
  book: (id: number) => request<Book>(`/books/${id}`),
  related: (id: number) => request<Book[]>(`/books/${id}/related`),
  recommendations: () => request<Book[]>('/recommendations'),

  // cart
  cart: () => request<Cart>('/cart'),
  addToCart: (bookId: number, quantity = 1) => request<Cart>('/cart/items', 'POST', { bookId, quantity }),
  updateCartItem: (bookId: number, quantity: number) =>
    request<Cart>(`/cart/items/${bookId}`, 'PUT', { quantity }),
  removeCartItem: (bookId: number) => request<Cart>(`/cart/items/${bookId}`, 'DELETE'),

  // addresses
  addresses: () => request<Address[]>('/addresses'),
  createAddress: (address: Omit<Address, 'id'>) => request<Address>('/addresses', 'POST', address),

  // orders & payment
  checkout: (addressId: number, giftPoints: number) =>
    request<CheckoutResponse>('/orders', 'POST', { addressId, giftPoints }),
  payWithCard: (orderId: number, card: CardForm) => request<Order>(`/orders/${orderId}/pay`, 'POST', { card }),
  payWithStripe: (orderId: number, paymentIntentId: string) =>
    request<Order>(`/orders/${orderId}/pay`, 'POST', { paymentIntentId }),
  orders: () => request<Order[]>('/orders'),
  order: (id: number) => request<Order>(`/orders/${id}`),
  cancelOrder: (id: number) => request<Order>(`/orders/${id}/cancel`, 'POST'),
  buyAgain: (id: number) => request<Cart>(`/orders/${id}/buy-again`, 'POST'),
}

export interface CardForm {
  cardNumber: string
  expMonth: number
  expYear: number
  cvv: string
  nameOnCard: string
}
