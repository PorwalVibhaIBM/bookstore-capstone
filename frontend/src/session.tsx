import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api } from './api'
import type { Cart, User } from './types'

interface Session {
  user: User | null
  loading: boolean
  cart: Cart | null
  setCart: (cart: Cart) => void
  login: (email: string, password: string) => Promise<void>
  register: (email: string, password: string, fullName: string) => Promise<void>
  logout: () => Promise<void>
  /** Re-reads the user (gift point balance changes after orders). */
  refreshUser: () => Promise<void>
}

const SessionContext = createContext<Session | null>(null)

export function SessionProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(true)
  const [cart, setCart] = useState<Cart | null>(null)

  const loadCart = useCallback(async () => {
    try {
      setCart(await api.cart())
    } catch {
      setCart(null)
    }
  }, [])

  useEffect(() => {
    api
      .me()
      .then((u) => {
        setUser(u)
        return loadCart()
      })
      .catch(() => setUser(null))
      .finally(() => setLoading(false))
  }, [loadCart])

  const value = useMemo<Session>(
    () => ({
      user,
      loading,
      cart,
      setCart,
      login: async (email, password) => {
        setUser(await api.login(email, password))
        await loadCart()
      },
      register: async (email, password, fullName) => {
        setUser(await api.register(email, password, fullName))
        await loadCart()
      },
      logout: async () => {
        await api.logout()
        setUser(null)
        setCart(null)
      },
      refreshUser: async () => setUser(await api.me()),
    }),
    [user, loading, cart, loadCart],
  )

  return <SessionContext.Provider value={value}>{children}</SessionContext.Provider>
}

export function useSession(): Session {
  const ctx = useContext(SessionContext)
  if (!ctx) throw new Error('useSession must be used inside SessionProvider')
  return ctx
}
