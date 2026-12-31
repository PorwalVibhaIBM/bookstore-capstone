import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api, ApiError } from '../api'
import { BookGrid, Cover, useAddToCart } from '../components/Books'
import { money, shortDate } from '../format'
import type { Book } from '../types'

export function BookPage() {
  const id = Number(useParams().id)
  const [book, setBook] = useState<Book | null>(null)
  const [related, setRelated] = useState<Book[]>([])
  const [quantity, setQuantity] = useState(1)
  const [error, setError] = useState<string | null>(null)
  const { add, message } = useAddToCart()

  useEffect(() => {
    setBook(null)
    setError(null)
    api.book(id).then(setBook).catch((e) => setError(e instanceof ApiError ? e.message : 'Could not load book'))
    api.related(id).then(setRelated).catch(() => setRelated([]))
    setQuantity(1)
  }, [id])

  if (error) return <p className="error" role="alert">{error}</p>
  if (!book) return <p>Loading…</p>

  return (
    <>
      <p className="small">
        <Link to="/catalogue">Catalogue</Link> / <Link to={`/catalogue?categoryId=${book.category.id}`}>{book.category.name}</Link>
      </p>
      <section className="detail">
        <Cover book={book} large />
        <div>
          <h1>{book.title}</h1>
          <p className="muted">
            by {book.author} ·{' '}
            <Link to={`/catalogue?brandId=${book.brand.id}`}>{book.brand.name}</Link>
          </p>
          <p>{book.description}</p>
          <p className="price big">{money(book.price)}</p>
          {book.inStock ? (
            <p className="delivery">Order now for delivery by <strong>{shortDate(book.estimatedDelivery)}</strong> · {book.stock} in stock</p>
          ) : (
            <p className="error">Currently out of stock</p>
          )}
          <div className="row">
            <label htmlFor="qty">Quantity</label>
            <input
              id="qty"
              type="number"
              min={1}
              max={Math.min(20, Math.max(book.stock, 1))}
              value={quantity}
              onChange={(e) => setQuantity(Math.max(1, Number(e.target.value) || 1))}
              className="qty"
            />
            <button className="btn btn-primary" disabled={!book.inStock} onClick={() => add(book.id, quantity)}>
              Add to basket
            </button>
          </div>
          {message && <p role="status">{message}</p>}
        </div>
      </section>
      {related.length > 0 && (
        <section>
          <h2>Related books</h2>
          <BookGrid books={related} />
        </section>
      )}
    </>
  )
}
