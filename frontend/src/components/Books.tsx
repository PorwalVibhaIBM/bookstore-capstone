import { Link } from 'react-router-dom'
import { useState } from 'react'
import { api, ApiError } from '../api'
import { money, shortDate } from '../format'
import { useSession } from '../session'
import type { Book } from '../types'

export function Cover({ book, large = false }: { book: Pick<Book, 'title' | 'coverColor'>; large?: boolean }) {
  return (
    <div
      className={large ? 'cover cover-large' : 'cover'}
      style={{ background: `linear-gradient(135deg, ${book.coverColor}, #111827)` }}
      aria-hidden="true"
    >
      <span>{book.title}</span>
    </div>
  )
}

export function useAddToCart() {
  const { user, setCart } = useSession()
  const [message, setMessage] = useState<string | null>(null)

  async function add(bookId: number, quantity = 1) {
    if (!user) {
      setMessage('Please sign in to add books to your basket')
      return false
    }
    try {
      setCart(await api.addToCart(bookId, quantity))
      setMessage('Added to basket')
      return true
    } catch (e) {
      setMessage(e instanceof ApiError ? e.message : 'Could not add to basket')
      return false
    }
  }
  return { add, message }
}

export function BookCard({ book }: { book: Book }) {
  const { add, message } = useAddToCart()
  return (
    <article className="card book-card">
      <Link to={`/books/${book.id}`} className="card-link">
        <Cover book={book} />
        <h3>{book.title}</h3>
        <p className="muted">{book.author}</p>
      </Link>
      <p className="price">{money(book.price)}</p>
      <p className="small muted">
        {book.inStock ? `Delivery by ${shortDate(book.estimatedDelivery)}` : 'Out of stock'}
      </p>
      <button className="btn" disabled={!book.inStock} onClick={() => add(book.id)}>
        Add to basket
      </button>
      {message && (
        <p className="small" role="status">
          {message}
        </p>
      )}
    </article>
  )
}

export function BookGrid({ books }: { books: Book[] }) {
  return (
    <div className="grid">
      {books.map((b) => (
        <BookCard key={b.id} book={b} />
      ))}
    </div>
  )
}
