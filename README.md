# Page Turner – E-Bookstore (Capstone)

A full-stack e-commerce site for buying books, built from the capstone requirements: **React UI → Spring Boot REST API → PostgreSQL**, with a payment gateway (built-in sandbox, or Stripe test mode).

```mermaid
flowchart LR
    B[Browser<br/>React + Vite + TS] -->|/api, HttpOnly cookie| N[nginx / Vite proxy]
    N --> A[Spring Boot 4 API<br/>Java 25]
    A --> D[(PostgreSQL<br/>Flyway migrations)]
    A -->|PaymentGateway| P{{Sandbox or Stripe}}
```

## Customer journeys (slide 3) → where they live

| Journey | UI | API |
|---|---|---|
| Login / authentication | `/login` (sign in + register) | `POST /api/auth/register`, `/login`, `/logout`, `GET /api/auth/me` |
| Browse category / brand / search, product catalogue | `/`, `/catalogue` | `GET /api/categories`, `/brands`, `/books?categoryId&brandId&q&sort&page` |
| Product with tentative delivery date + related products | `/books/:id` | `GET /api/books/{id}` (`estimatedDelivery`), `/books/{id}/related` |
| Basket + recommendations from order history | `/cart` | `GET/POST /api/cart…`, `GET /api/recommendations` |
| Select delivery address | `/checkout` | `GET/POST /api/addresses` |
| Redeem gift points | `/checkout` | `POST /api/orders` (`giftPoints`) |
| Pay by credit/debit card | `/orders/:id/pay` | `POST /api/orders/{id}/pay` |
| Purchase confirmation | `/orders/:id/confirmation` | `GET /api/orders/{id}` |
| Order history + **Buy it again** | `/orders` | `GET /api/orders`, `POST /api/orders/{id}/buy-again` |
| **Cancel within 48 hours** | `/orders` | `POST /api/orders/{id}/cancel` |

Interactive API docs: `http://127.0.0.1:8080/swagger-ui.html` · OpenAPI file: [`docs/openapi.json`](docs/openapi.json)

### Business rules
- **Gift points**: new accounts get 100 points. 1 point = $0.10 off; points can cover at most **50 %** of the subtotal. You earn **1 point per $10 actually paid**.
- **Order flow**: checkout creates the order and *reserves* stock + points → payment completes it. Unpaid orders are released automatically after 30 minutes.
- **Cancellation**: a paid order can be cancelled within 48 h of being placed; the payment is refunded, stock is restocked, redeemed points are returned and earned points are taken back.
- **Delivery estimate**: today + the longest supplier lead time among the items.

## Prerequisites
JDK 25, Maven 3.9+, Node 24+ (LTS), and PostgreSQL 16+ (or skip PostgreSQL by using the in-memory `h2` profile).

## Run locally

### Option A – zero setup (in-memory H2, data resets on restart)
```powershell
# terminal 1 – API on http://127.0.0.1:8080
cd backend
$env:SPRING_PROFILES_ACTIVE = "h2"
mvn spring-boot:run

# terminal 2 – UI on http://127.0.0.1:5173
cd frontend
npm install
npm run dev
```
Open <http://127.0.0.1:5173>, create an account and shop. (With the `h2` profile a random session key is generated if `JWT_SECRET` is unset.)

### Option B – PostgreSQL (slide 11/12, step 6)
1. Install PostgreSQL and create the database/user:
   ```sql
   CREATE USER bookstore WITH PASSWORD '<choose-a-password>';
   CREATE DATABASE bookstore OWNER bookstore;
   ```
2. Set the environment (secrets are never stored in the repo) and start the API:
   ```powershell
   cd backend
   $env:SPRING_DATASOURCE_PASSWORD = "<the password above>"
   $env:JWT_SECRET  = [Convert]::ToBase64String((1..48 | % { Get-Random -Max 256 }) -as [byte[]])
   mvn clean install
   mvn spring-boot:run
   ```
   Flyway creates the schema and seeds 24 books on first start. Config keys are in [`application.properties`](backend/src/main/resources/application.properties).
3. Start the UI as above.

> `COOKIE_SECURE` defaults to `true`; browsers still accept it on `http://localhost` / `127.0.0.1`. Use `false` only for other plain-http hosts.

## Payments
- **Sandbox (default)** – no keys needed. Any Luhn-valid card works, e.g. `4242 4242 4242 4242`, any future expiry, any CVV. `4000 0000 0000 0002` is declined; `4000 0000 0000 9995` = insufficient funds. Only the brand + last four digits are stored; card numbers are never logged.
- **Stripe (test mode)** – set `STRIPE_SECRET_KEY` (`sk_test_…`) and `STRIPE_PUBLISHABLE_KEY` (`pk_test_…`) and restart the API. The UI then shows Stripe Elements, so card data goes straight to Stripe and never touches this server; the API creates the PaymentIntent, verifies status and amount before marking the order paid, and issues refunds on cancellation. Use Stripe's test card `4242 4242 4242 4242`.

  *The Stripe path compiles and follows Stripe's documented PaymentIntents flow, but it was not exercised against Stripe's servers (no account keys were available) – please run one test payment with your test keys.*

## Containers (`docker-compose.yml`)
```powershell
copy .env.example .env      # then fill in DB_PASSWORD and JWT_SECRET
docker compose up --build   # UI + API on http://127.0.0.1:8081
```
Images come from `registry.redhat.io` (log in first: `docker login registry.redhat.io`), run as non-root with a read-only filesystem and all capabilities dropped. Only nginx is published, and only on `127.0.0.1`; the API shares nginx's network namespace and binds to loopback.
*The compose setup was not run in the build environment (no container runtime available), so treat first start as untested.* The compose Postgres link is on a private network without TLS – enable TLS (`sslmode=require`) for any shared/production database.

## Tests and checks
```powershell
cd backend  ; mvn verify        # 13 tests: full purchase/cancel flow, declined card, 48 h rule, gift points, stock, security
cd frontend ; npm test ; npm run build
```

## Security notes
- Passwords: BCrypt (cost 12). Session: HS256 JWT in an `HttpOnly; SameSite=Strict` cookie (not readable by scripts); no CSRF token is used because the cookie is never sent cross-site and the API is JSON-only.
- All inputs validated server-side; JPA parameterised queries; `LIKE` wildcards escaped; generic error messages (details only in server logs).
- Orders/addresses are scoped to the signed-in user; stock and points are updated under row locks.
- Secrets come from environment variables only (`DB_PASSWORD`, `JWT_SECRET`, `STRIPE_*`); the API refuses to start without a JWT secret (except the `h2`/test profiles). The API binds to `127.0.0.1` by default.
- Dependencies are pinned to current stable releases (Spring Boot 4.2.1, springdoc 3.3.1, Stripe 35.0.0, React 19.3, Vite 8.4). Run your org's dependency scan (Mend) in CI.

## Capstone workflow checklist (slide 12)
1. Analyse wireframes → entities: User, Address, Category, Brand, Book, CartItem, Order, OrderItem (see [`V1__schema.sql`](backend/src/main/resources/db/migration/V1__schema.sql)).
2. Generate the OpenAPI spec → [`docs/openapi.json`](docs/openapi.json) (served live at `/v3/api-docs`).
3. Backend: Spring Boot services/controllers/repositories under [`backend/src/main/java/com/bookstore`](backend/src/main/java/com/bookstore).
4. Test APIs with Insomnia/Swagger UI; DB state is visible in PostgreSQL.
5. Git: `git init`, `git checkout -b feature/api-implementation`, `git add .`, `git commit`, `git push origin feature/api-implementation`, then open a PR.

_Capstone submission._
