import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, ApiError } from '../api'
import { BookGrid, Cover } from '../components/Books'
import { money } from '../format'
import { useSession } from '../session'
import type { Book } from '../types'

export function CartPage() {
  const { user, cart, setCart } = useSession()
  const navigate = useNavigate()
  const [recommended, setRecommended] = useState<Book[]>([])
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (user) api.recommendations().then(setRecommended).catch(() => setRecommended([]))
  }, [user])

  if (!user) {
    return (
      <div className="card form-card">
        <h1>Your basket</h1>
        <p>
          Please <Link to="/login?next=/cart">sign in</Link> to view your basket.
        </p>
      </div>
    )
  }

  async function run(action: () => Promise<typeof cart>) {
    try {
      const updated = await action()
      if (updated) setCart(updated)
      setError(null)
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not update the basket')
    }
  }

  const items = cart?.items ?? []
  return (
    <>
      <h1>Your basket</h1>
      {error && <p className="error" role="alert">{error}</p>}
      {items.length === 0 ? (
        <p className="muted">
          Your basket is empty. <Link to="/catalogue">Browse the catalogue</Link>
        </p>
      ) : (
        <div className="two-col">
          <section>
            {items.map((item) => (
              <div key={item.bookId} className="card line">
                <Cover book={item.book} />
                <div className="grow">
                  <Link to={`/books/${item.bookId}`}>
                    <strong>{item.book.title}</strong>
                  </Link>
                  <p className="muted small">{item.book.author}</p>
                  <p className="small">Delivery by {new Date(item.book.estimatedDelivery).toLocaleDateString()}</p>
                </div>
                <label className="sr-only" htmlFor={`qty-${item.bookId}`}>Quantity</label>
                <input
                  id={`qty-${item.bookId}`}
                  type="number"
                  className="qty"
                  min={1}
                  max={Math.min(20, item.book.stock)}
                  value={item.quantity}
                  onChange={(e) => {
                    const q = Number(e.target.value)
                    if (q >= 1) run(() => api.updateCartItem(item.bookId, q))
                  }}
                />
                <strong className="line-total">{money(item.lineTotal)}</strong>
                <button className="btn btn-link" onClick={() => run(() => api.removeCartItem(item.bookId))}>
                  Remove
                </button>
              </div>
            ))}
          </section>
          <aside className="card summary">
            <h2>Summary</h2>
            <p className="row between">
              <span>Items ({cart?.itemCount})</span>
              <strong>{money(cart?.subtotal ?? 0)}</strong>
            </p>
            <p className="small muted">Free delivery. Gift points can be redeemed at checkout.</p>
            <button className="btn btn-primary" onClick={() => navigate('/checkout')}>
              Proceed to checkout
            </button>
          </aside>
        </div>
      )}

      {recommended.length > 0 && (
        <section>
          <h2>Recommended based on your order history</h2>
          <BookGrid books={recommended} />
        </section>
      )}
    </>
  )
}
