import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { Layout, RequireAuth } from './components/Layout'
import { BookPage } from './pages/BookPage'
import { CataloguePage, HomePage } from './pages/Browse'
import { CartPage } from './pages/CartPage'
import { CheckoutPage } from './pages/CheckoutPage'
import { LoginPage } from './pages/LoginPage'
import { ConfirmationPage, OrdersPage } from './pages/OrderPages'
import { PaymentPage } from './pages/PaymentPage'
import { SessionProvider } from './session'
import './styles.css'

createRoot(document.getElementById('root') as HTMLElement).render(
  <StrictMode>
    <BrowserRouter>
      <SessionProvider>
        <Routes>
          <Route element={<Layout />}>
            <Route index element={<HomePage />} />
            <Route path="catalogue" element={<CataloguePage />} />
            <Route path="books/:id" element={<BookPage />} />
            <Route path="cart" element={<CartPage />} />
            <Route path="login" element={<LoginPage />} />
            <Route element={<RequireAuth />}>
              <Route path="checkout" element={<CheckoutPage />} />
              <Route path="orders" element={<OrdersPage />} />
              <Route path="orders/:id/pay" element={<PaymentPage />} />
              <Route path="orders/:id/confirmation" element={<ConfirmationPage />} />
            </Route>
            <Route path="*" element={<p>Page not found.</p>} />
          </Route>
        </Routes>
      </SessionProvider>
    </BrowserRouter>
  </StrictMode>,
)
