import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, ApiError } from '../api'
import { maxRedeemablePoints, money } from '../format'
import { useSession } from '../session'
import type { Address } from '../types'

const emptyAddress: Omit<Address, 'id'> = {
  fullName: '',
  line1: '',
  line2: '',
  city: '',
  state: '',
  postalCode: '',
  country: '',
}

export function CheckoutPage() {
  const { user, cart, setCart, refreshUser } = useSession()
  const navigate = useNavigate()
  const [addresses, setAddresses] = useState<Address[]>([])
  const [selected, setSelected] = useState<number | null>(null)
  const [adding, setAdding] = useState(false)
  const [form, setForm] = useState(emptyAddress)
  const [points, setPoints] = useState(0)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    api.addresses().then((list) => {
      setAddresses(list)
      setSelected(list[0]?.id ?? null)
      setAdding(list.length === 0)
    })
  }, [])

  if (!cart || cart.items.length === 0) {
    return (
      <p className="muted">
        Your basket is empty. <Link to="/catalogue">Browse the catalogue</Link>
      </p>
    )
  }

  const subtotal = cart.subtotal
  const maxPoints = maxRedeemablePoints(subtotal, user?.giftPoints ?? 0)
  const discount = points * 0.1
  const total = subtotal - discount

  async function saveAddress(e: FormEvent) {
    e.preventDefault()
    setError(null)
    try {
      const created = await api.createAddress({ ...form, line2: form.line2 || null })
      setAddresses([created, ...addresses])
      setSelected(created.id)
      setAdding(false)
      setForm(emptyAddress)
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not save the address')
    }
  }

  async function continueToPayment() {
    if (selected === null) {
      setError('Select a delivery address')
      return
    }
    setBusy(true)
    setError(null)
    try {
      const result = await api.checkout(selected, points)
      navigate(`/orders/${result.order.id}/pay`, { state: result.payment })
      // The server emptied the basket and reserved the gift points.
      setCart({ items: [], subtotal: 0, itemCount: 0 })
      void refreshUser()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not place the order')
    } finally {
      setBusy(false)
    }
  }

  const field = (key: keyof typeof emptyAddress, label: string, required = true) => (
    <>
      <label htmlFor={`addr-${key}`}>{label}</label>
      <input
        id={`addr-${key}`}
        value={form[key] ?? ''}
        required={required}
        onChange={(e) => setForm({ ...form, [key]: e.target.value })}
      />
    </>
  )

  return (
    <>
      <h1>Checkout</h1>
      <div className="two-col">
        <section>
          <div className="card">
            <h2>1. Delivery address</h2>
            {addresses.map((a) => (
              <label key={a.id} className="radio">
                <input type="radio" name="address" checked={selected === a.id} onChange={() => setSelected(a.id)} />
                <span>
                  <strong>{a.fullName}</strong>, {a.line1}
                  {a.line2 ? `, ${a.line2}` : ''}, {a.city}, {a.state} {a.postalCode}, {a.country}
                </span>
              </label>
            ))}
            {!adding && (
              <button className="btn btn-link" onClick={() => setAdding(true)}>
                + Add a new address
              </button>
            )}
            {adding && (
              <form onSubmit={saveAddress}>
                {field('fullName', 'Full name')}
                {field('line1', 'Address line 1')}
                {field('line2', 'Address line 2 (optional)', false)}
                {field('city', 'City')}
                {field('state', 'State / region')}
                {field('postalCode', 'Postal code')}
                {field('country', 'Country')}
                <button className="btn">Save address</button>
              </form>
            )}
          </div>

          <div className="card">
            <h2>2. Gift points</h2>
            <p className="muted small">
              You have <strong>{user?.giftPoints ?? 0}</strong> points (1 point = $0.10). Points can cover up to half of
              the order.
            </p>
            <div className="row">
              <input
                type="range"
                min={0}
                max={maxPoints}
                value={points}
                onChange={(e) => setPoints(Number(e.target.value))}
                aria-label="Gift points to redeem"
                disabled={maxPoints === 0}
              />
              <strong>
                {points} pts (−{money(discount)})
              </strong>
            </div>
          </div>
        </section>

        <aside className="card summary">
          <h2>Order summary</h2>
          {cart.items.map((i) => (
            <p key={i.bookId} className="row between small">
              <span>
                {i.quantity} × {i.book.title}
              </span>
              <span>{money(i.lineTotal)}</span>
            </p>
          ))}
          <hr />
          <p className="row between"><span>Subtotal</span><span>{money(subtotal)}</span></p>
          <p className="row between"><span>Gift points</span><span>−{money(discount)}</span></p>
          <p className="row between big"><strong>Total</strong><strong>{money(total)}</strong></p>
          {error && <p className="error" role="alert">{error}</p>}
          <button className="btn btn-primary" disabled={busy} onClick={continueToPayment}>
            Continue to payment
          </button>
        </aside>
      </div>
    </>
  )
}
