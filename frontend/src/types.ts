export interface User {
  id: number
  email: string
  fullName: string
  giftPoints: number
}

export interface Category {
  id: number
  name: string
  slug: string
}

export interface Brand {
  id: number
  name: string
}

export interface Book {
  id: number
  title: string
  author: string
  description: string
  price: number
  stock: number
  inStock: boolean
  coverColor: string
  category: Category
  brand: Brand
  estimatedDelivery: string
}

export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface CartItem {
  bookId: number
  book: Book
  quantity: number
  lineTotal: number
}

export interface Cart {
  items: CartItem[]
  subtotal: number
  itemCount: number
}

export interface Address {
  id: number | null
  fullName: string
  line1: string
  line2: string | null
  city: string
  state: string
  postalCode: string
  country: string
}

export type OrderStatus = 'PENDING_PAYMENT' | 'PAID' | 'CANCELLED' | 'EXPIRED'

export interface OrderItem {
  bookId: number
  title: string
  unitPrice: number
  quantity: number
  lineTotal: number
  coverColor: string
}

export interface Order {
  id: number
  status: OrderStatus
  items: OrderItem[]
  subtotal: number
  pointsRedeemed: number
  discount: number
  total: number
  pointsEarned: number
  shippingAddress: Address
  paymentProvider: 'SANDBOX' | 'STRIPE' | null
  paymentMethodDetail: string | null
  createdAt: string
  paidAt: string | null
  cancelledAt: string | null
  estimatedDelivery: string
  cancellable: boolean
  cancellableUntil: string | null
}

export interface PaymentInfo {
  provider: 'SANDBOX' | 'STRIPE'
  publishableKey: string | null
  clientSecret: string | null
}

export interface CheckoutResponse {
  order: Order
  payment: PaymentInfo
}
