import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api, ApiError } from '../api'
import { dateTime, money, shortDate } from '../format'
import { useSession } from '../session'
import type { Order, OrderStatus } from '../types'

const statusLabel: Record<OrderStatus, string> = {
  PENDING_PAYMENT: 'Awaiting payment',
  PAID: 'Confirmed',
  CANCELLED: 'Cancelled',
  EXPIRED: 'Expired',
}

export function ConfirmationPage() {
  const id = Number(useParams().id)
  const [order, setOrder] = useState<Order | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api.order(id).then(setOrder).catch((e) => setError(e instanceof ApiError ? e.message : 'Could not load the order'))
  }, [id])

  if (error) return <p className="error" role="alert">{error}</p>
  if (!order) return <p>Loading…</p>
  if (order.status !== 'PAID') {
    return (
      <p>
        This order has not been paid. <Link to="/orders">View your orders</Link>
      </p>
    )
  }

  return (
    <div className="card form-card confirmation">
      <div className="tick" aria-hidden="true">✓</div>
      <h1>Thank you! Your purchase is complete.</h1>
      <p>
        Order <strong>#{order.id}</strong> has been confirmed and paid
        {order.paymentMethodDetail ? ` with ${order.paymentMethodDetail}` : ''}.
      </p>
      <p>
        Total paid: <strong>{money(order.total)}</strong> · Estimated delivery:{' '}
        <strong>{shortDate(order.estimatedDelivery)}</strong>
      </p>
      <p>
        You earned <strong>{order.pointsEarned}</strong> gift points.
      </p>
      {order.cancellableUntil && (
        <p className="small muted">You can cancel this order until {dateTime(order.cancellableUntil)}.</p>
      )}
      <div className="row">
        <Link to="/orders" className="btn">View my orders</Link>
        <Link to="/catalogue" className="btn btn-primary">Continue shopping</Link>
      </div>
    </div>
  )
}

export function OrdersPage() {
  const { setCart, refreshUser } = useSession()
  const navigate = useNavigate()
  const [orders, setOrders] = useState<Order[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api.orders().then(setOrders).catch((e) => setError(e instanceof ApiError ? e.message : 'Could not load orders'))
  }, [])

  async function cancel(order: Order) {
    if (!window.confirm(`Cancel order #${order.id}? Your payment will be refunded.`)) return
    try {
      const updated = await api.cancelOrder(order.id)
      setOrders((list) => list?.map((o) => (o.id === updated.id ? updated : o)) ?? null)
      await refreshUser()
      setError(null)
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not cancel the order')
    }
  }

  async function buyAgain(order: Order) {
    try {
      setCart(await api.buyAgain(order.id))
      navigate('/cart')
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not add the items to your basket')
    }
  }

  if (!orders) return error ? <p className="error" role="alert">{error}</p> : <p>Loading…</p>

  return (
    <>
      <h1>My orders</h1>
      {error && <p className="error" role="alert">{error}</p>}
      {orders.length === 0 && (
        <p className="muted">
          You have no orders yet. <Link to="/catalogue">Start shopping</Link>
        </p>
      )}
      {orders.map((o) => (
        <article key={o.id} className="card order">
          <header className="row between">
            <div>
              <strong>Order #{o.id}</strong> <span className="muted small">placed {dateTime(o.createdAt)}</span>
            </div>
            <span className={`status status-${o.status.toLowerCase()}`}>{statusLabel[o.status]}</span>
          </header>
          <ul>
            {o.items.map((i) => (
              <li key={i.bookId}>
                <Link to={`/books/${i.bookId}`}>{i.title}</Link> × {i.quantity} — {money(i.lineTotal)}
              </li>
            ))}
          </ul>
          <p className="row between">
            <span className="small muted">
              {o.status === 'PAID' && <>Delivery by {shortDate(o.estimatedDelivery)} · </>}
              Total {money(o.total)}
              {o.pointsRedeemed > 0 && <> ({o.pointsRedeemed} points used)</>}
            </span>
            <span className="row">
              {o.status === 'PENDING_PAYMENT' && (
                <Link className="btn" to={`/orders/${o.id}/pay`}>Pay now</Link>
              )}
              {o.status !== 'PENDING_PAYMENT' && (
                <button className="btn" onClick={() => buyAgain(o)}>Buy it again</button>
              )}
              {o.cancellable && (
                <button className="btn btn-danger" onClick={() => cancel(o)}>
                  Cancel order
                </button>
              )}
            </span>
          </p>
          {o.status === 'PAID' && o.cancellableUntil && o.cancellable && (
            <p className="small muted">Free cancellation until {dateTime(o.cancellableUntil)}.</p>
          )}
        </article>
      ))}
    </>
  )
}
