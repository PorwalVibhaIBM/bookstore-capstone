import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { api, ApiError } from '../api'
import { BookGrid } from '../components/Books'
import { useSession } from '../session'
import type { Book, Category } from '../types'

export function HomePage() {
  const { user } = useSession()
  const navigate = useNavigate()
  const [categories, setCategories] = useState<Category[]>([])
  const [featured, setFeatured] = useState<Book[]>([])
  const [recommended, setRecommended] = useState<Book[]>([])
  const [query, setQuery] = useState('')

  useEffect(() => {
    api.categories().then(setCategories).catch(() => undefined)
    api.books({ size: 8 }).then((p) => setFeatured(p.content)).catch(() => undefined)
  }, [])

  useEffect(() => {
    if (user) api.recommendations().then(setRecommended).catch(() => setRecommended([]))
    else setRecommended([])
  }, [user])

  return (
    <>
      <section className="hero">
        <h1>Find your next favourite book</h1>
        <p>Browse thousands of titles, get them delivered fast, and earn gift points on every order.</p>
        <form
          className="search"
          onSubmit={(e) => {
            e.preventDefault()
            navigate(`/catalogue?q=${encodeURIComponent(query)}`)
          }}
        >
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search by title or author"
            aria-label="Search books"
          />
          <button className="btn">Search</button>
        </form>
      </section>

      <section>
        <h2>Shop by category</h2>
        <div className="chips">
          {categories.map((c) => (
            <Link key={c.id} className="chip" to={`/catalogue?categoryId=${c.id}`}>
              {c.name}
            </Link>
          ))}
        </div>
      </section>

      {user && recommended.length > 0 && (
        <section>
          <h2>Recommended for you</h2>
          <BookGrid books={recommended} />
        </section>
      )}

      <section>
        <h2>New arrivals</h2>
        <BookGrid books={featured} />
      </section>
    </>
  )
}

export function CataloguePage() {
  const [params, setParams] = useSearchParams()
  const [categories, setCategories] = useState<Category[]>([])
  const [brands, setBrands] = useState<{ id: number; name: string }[]>([])
  const [books, setBooks] = useState<Book[]>([])
  const [totalPages, setTotalPages] = useState(0)
  const [error, setError] = useState<string | null>(null)
  const [search, setSearch] = useState(params.get('q') ?? '')

  const categoryId = params.get('categoryId')
  const brandId = params.get('brandId')
  const q = params.get('q') ?? ''
  const sort = params.get('sort') ?? ''
  const page = Number(params.get('page') ?? 0)

  useEffect(() => {
    api.categories().then(setCategories).catch(() => undefined)
    api.brands().then(setBrands).catch(() => undefined)
  }, [])

  useEffect(() => {
    api
      .books({
        categoryId: categoryId ? Number(categoryId) : undefined,
        brandId: brandId ? Number(brandId) : undefined,
        q,
        sort,
        page,
        size: 12,
      })
      .then((p) => {
        setBooks(p.content)
        setTotalPages(p.totalPages)
        setError(null)
      })
      .catch((e) => setError(e instanceof ApiError ? e.message : 'Could not load books'))
  }, [categoryId, brandId, q, sort, page])

  function update(changes: Record<string, string | null>) {
    const next = new URLSearchParams(params)
    for (const [k, v] of Object.entries(changes)) {
      if (v) next.set(k, v)
      else next.delete(k)
    }
    if (!('page' in changes)) next.delete('page')
    setParams(next)
  }

  return (
    <div className="catalogue">
      <aside className="filters" aria-label="Filters">
        <form
          onSubmit={(e) => {
            e.preventDefault()
            update({ q: search })
          }}
        >
          <label htmlFor="search">Search</label>
          <input id="search" value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Title or author" />
        </form>
        <label htmlFor="category">Category</label>
        <select id="category" value={categoryId ?? ''} onChange={(e) => update({ categoryId: e.target.value })}>
          <option value="">All categories</option>
          {categories.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>
        <label htmlFor="brand">Brand / publisher</label>
        <select id="brand" value={brandId ?? ''} onChange={(e) => update({ brandId: e.target.value })}>
          <option value="">All brands</option>
          {brands.map((b) => (
            <option key={b.id} value={b.id}>
              {b.name}
            </option>
          ))}
        </select>
        <label htmlFor="sort">Sort by</label>
        <select id="sort" value={sort} onChange={(e) => update({ sort: e.target.value })}>
          <option value="">Newest</option>
          <option value="price_asc">Price: low to high</option>
          <option value="price_desc">Price: high to low</option>
          <option value="title">Title A–Z</option>
        </select>
        <button className="btn btn-link" onClick={() => { setSearch(''); setParams({}) }}>
          Clear filters
        </button>
      </aside>

      <section>
        <h1>Catalogue</h1>
        {error && <p className="error" role="alert">{error}</p>}
        {!error && books.length === 0 && <p className="muted">No books match your filters.</p>}
        <BookGrid books={books} />
        {totalPages > 1 && (
          <div className="pager">
            <button className="btn" disabled={page <= 0} onClick={() => update({ page: String(page - 1) })}>
              Previous
            </button>
            <span>
              Page {page + 1} of {totalPages}
            </span>
            <button className="btn" disabled={page + 1 >= totalPages} onClick={() => update({ page: String(page + 1) })}>
              Next
            </button>
          </div>
        )}
      </section>
    </div>
  )
}
