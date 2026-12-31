import { Elements, PaymentElement, useElements, useStripe } from '@stripe/react-stripe-js'
import { loadStripe } from '@stripe/stripe-js'
import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { api, ApiError } from '../api'
import { money, parseExpiry, shortDate } from '../format'
import { useSession } from '../session'
import type { Order, PaymentInfo } from '../types'

export function PaymentPage() {
  const id = Number(useParams().id)
  const navigate = useNavigate()
  const { refreshUser } = useSession()
  const payment = useLocation().state as PaymentInfo | null
  const [order, setOrder] = useState<Order | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api.order(id).then(setOrder).catch((e) => setError(e instanceof ApiError ? e.message : 'Could not load the order'))
  }, [id])

  async function paid(updated: Order) {
    await refreshUser()
    navigate(`/orders/${updated.id}/confirmation`, { replace: true })
  }

  if (error) return <p className="error" role="alert">{error}</p>
  if (!order) return <p>Loading…</p>
  if (order.status !== 'PENDING_PAYMENT') {
    return (
      <p>
        This order is no longer awaiting payment. <Link to="/orders">View your orders</Link>
      </p>
    )
  }

  const provider = payment?.provider ?? order.paymentProvider

  return (
    <>
      <h1>Payment</h1>
      <div className="two-col">
        <section className="card">
          <h2>Pay with card</h2>
          {provider === 'STRIPE' ? (
            payment?.clientSecret && payment.publishableKey ? (
              <StripeSection orderId={order.id} info={payment} onPaid={paid} />
            ) : (
              <p className="error">
                The payment session has expired. <Link to="/checkout">Return to checkout</Link>
              </p>
            )
          ) : (
            <SandboxCardForm orderId={order.id} onPaid={paid} />
          )}
          <p className="small muted">Your order is held for 30 minutes while you complete the payment.</p>
        </section>
        <aside className="card summary">
          <h2>Order #{order.id}</h2>
          {order.items.map((i) => (
            <p key={i.bookId} className="row between small">
              <span>{i.quantity} × {i.title}</span>
              <span>{money(i.lineTotal)}</span>
            </p>
          ))}
          <hr />
          <p className="row between"><span>Subtotal</span><span>{money(order.subtotal)}</span></p>
          <p className="row between"><span>Gift points ({order.pointsRedeemed})</span><span>−{money(order.discount)}</span></p>
          <p className="row between big"><strong>To pay</strong><strong>{money(order.total)}</strong></p>
          <p className="small muted">
            Ship to {order.shippingAddress.fullName}, {order.shippingAddress.city} · delivery by{' '}
            {shortDate(order.estimatedDelivery)}
          </p>
        </aside>
      </div>
    </>
  )
}

function SandboxCardForm({ orderId, onPaid }: { orderId: number; onPaid: (o: Order) => Promise<void> }) {
  const [name, setName] = useState('')
  const [number, setNumber] = useState('')
  const [expiry, setExpiry] = useState('')
  const [cvv, setCvv] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit(e: FormEvent) {
    e.preventDefault()
    const exp = parseExpiry(expiry)
    if (!exp) {
      setError('Enter the expiry date as MM/YY')
      return
    }
    setBusy(true)
    setError(null)
    try {
      const order = await api.payWithCard(orderId, {
        cardNumber: number.replace(/\D/g, ''),
        expMonth: exp.month,
        expYear: exp.year,
        cvv,
        nameOnCard: name,
      })
      await onPaid(order)
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Payment failed')
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit} autoComplete="off">
      <p className="notice small">
        Test mode: use <code>4242 4242 4242 4242</code> with any future expiry and CVV. <code>4000 0000 0000 0002</code>{' '}
        is declined.
      </p>
      <label htmlFor="cc-name">Name on card</label>
      <input id="cc-name" value={name} onChange={(e) => setName(e.target.value)} required autoComplete="cc-name" />
      <label htmlFor="cc-number">Card number</label>
      <input
        id="cc-number"
        inputMode="numeric"
        value={number}
        onChange={(e) =>
          setNumber(
            e.target.value
              .replace(/\D/g, '')
              .slice(0, 19)
              .replace(/(.{4})/g, '$1 ')
              .trim(),
          )
        }
        required
        autoComplete="cc-number"
        placeholder="1234 5678 9012 3456"
      />
      <div className="row">
        <div className="grow">
          <label htmlFor="cc-exp">Expiry (MM/YY)</label>
          <input id="cc-exp" value={expiry} onChange={(e) => setExpiry(e.target.value)} required autoComplete="cc-exp" placeholder="12/30" />
        </div>
        <div className="grow">
          <label htmlFor="cc-cvv">CVV</label>
          <input
            id="cc-cvv"
            inputMode="numeric"
            value={cvv}
            onChange={(e) => setCvv(e.target.value.replace(/\D/g, '').slice(0, 4))}
            required
            autoComplete="cc-csc"
          />
        </div>
      </div>
      {error && <p className="error" role="alert">{error}</p>}
      <button className="btn btn-primary" disabled={busy}>
        {busy ? 'Processing…' : 'Pay now'}
      </button>
    </form>
  )
}

function StripeSection({ orderId, info, onPaid }: { orderId: number; info: PaymentInfo; onPaid: (o: Order) => Promise<void> }) {
  const stripePromise = useMemo(() => loadStripe(info.publishableKey as string), [info.publishableKey])
  return (
    <Elements stripe={stripePromise} options={{ clientSecret: info.clientSecret as string }}>
      <StripeForm orderId={orderId} onPaid={onPaid} />
    </Elements>
  )
}

function StripeForm({ orderId, onPaid }: { orderId: number; onPaid: (o: Order) => Promise<void> }) {
  const stripe = useStripe()
  const elements = useElements()
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit(e: FormEvent) {
    e.preventDefault()
    if (!stripe || !elements) return
    setBusy(true)
    setError(null)
    const result = await stripe.confirmPayment({ elements, redirect: 'if_required' })
    if (result.error) {
      setError(result.error.message ?? 'Payment failed')
      setBusy(false)
      return
    }
    try {
      await onPaid(await api.payWithStripe(orderId, result.paymentIntent.id))
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Payment could not be confirmed')
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit}>
      <PaymentElement />
      {error && <p className="error" role="alert">{error}</p>}
      <button className="btn btn-primary" disabled={!stripe || busy}>
        {busy ? 'Processing…' : 'Pay now'}
      </button>
    </form>
  )
}
