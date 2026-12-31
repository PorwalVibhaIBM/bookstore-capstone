import { Link, Navigate, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useSession } from '../session'

export function Layout() {
  const { user, cart, logout } = useSession()
  const navigate = useNavigate()

  return (
    <>
      <header className="header">
        <div className="container header-inner">
          <Link to="/" className="brand">
            Page Turner
          </Link>
          <nav className="nav" aria-label="Main">
            <Link to="/catalogue">Catalogue</Link>
            {user && <Link to="/orders">My orders</Link>}
            <Link to="/cart">Basket{cart && cart.itemCount > 0 ? ` (${cart.itemCount})` : ''}</Link>
            {user ? (
              <>
                <span className="points" title="Gift points">
                  ★ {user.giftPoints} pts
                </span>
                <span className="muted small">{user.fullName}</span>
                <button
                  className="btn btn-link"
                  onClick={async () => {
                    await logout()
                    navigate('/')
                  }}
                >
                  Sign out
                </button>
              </>
            ) : (
              <Link to="/login" className="btn">
                Sign in
              </Link>
            )}
          </nav>
        </div>
      </header>
      <main className="container">
        <Outlet />
      </main>
      <footer className="footer container small muted">
        Page Turner e-bookstore · demo project · payments run in test mode
      </footer>
    </>
  )
}

export function RequireAuth() {
  const { user, loading } = useSession()
  const location = useLocation()
  if (loading) return <p>Loading…</p>
  if (!user) return <Navigate to={`/login?next=${encodeURIComponent(location.pathname)}`} replace />
  return <Outlet />
}
