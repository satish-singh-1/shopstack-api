# ShopStack — Full-Stack E-Commerce Platform

[![Java CI with Maven](https://github.com/satish-singh-1/shopstack-api/actions/workflows/ci.yml/badge.svg)](https://github.com/satish-singh-1/shopstack-api/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

Production-oriented full-stack e-commerce platform built with **Java 21 / Spring Boot 3.5.16** (`e-commers/`) and **React 18 / Vite / Tailwind CSS** (`frontend/`).

Designed with real-world e-commerce & security flows: open storefront browsing with guest cart and guest wishlist until checkout (`Place Order`), automatic guest-to-user merge on login/signup, JWT access + hashed multi-device refresh token rotation, `tokenVersion` immediate session revocation, account lockout & OTP attempt limits, Google/GitHub OAuth2 social login, Flyway schema migrations, rate limiting, COD/UPI/Card payment lifecycle, verified-buyer reviews, and an Admin dashboard.

---

## Architecture

```mermaid
flowchart LR
    Browser["Browser Client (React 18 + Tailwind)"] --> Nginx["Nginx / Vite Proxy (:80 / :5173)"]
    Nginx -->|"/api, /oauth2, /login/oauth2"| API["Spring Boot 3.5.16 REST API (:8080)"]
    API -->|"Auth & Rate Limit"| Security["JwtFilter + AuthRateLimitFilter + OAuth2"]
    Security --> Services["Domain Services & RBAC (@PreAuthorize)"]
    Services -->|"JPA + Hibernate validate"| DB[("MySQL 8.4")]
    Flyway["Flyway Migrations (V1..V5)"] -->|"Schema Versioning"| DB
    OAuthProviders["Google / GitHub OAuth2"] <-->|"Authorization Code Flow"| Security
```

---

## Tech Stack

- **Frontend**: React 18, Vite 5, Tailwind CSS 3 (dark/light mode), React Router 7, Axios (401 token refresh queue + multi-tab sync), Lucide Icons, Vitest + React Testing Library
- **Backend**: Java 21, Spring Boot 3.5.16 (Web, Security, OAuth2 Client, Data JPA, Validation, Actuator)
- **Auth & Security**: `jjwt 0.12.7`, BCrypt password hashing, SHA-256 hashed multi-device refresh tokens, stateless cookie-backed OAuth2 + single-use exchange codes, per-account login lockout (5 attempts / 15 min), OTP attempt cap (5 tries), per-IP rate limiting (`AuthRateLimitFilter`)
- **Database & Migrations**: MySQL 8.4 (`dev` / `prod`), Flyway (`V1`–`V5`), H2 (`test` scope only — never bundled in production artifacts)
- **Docs & Mapping**: Springdoc OpenAPI / Swagger UI `2.8.9`, ModelMapper `3.2.4`, Lombok

---

## Screenshots / Live Demo

> Replace these placeholders with live deployment URLs or screenshots stored under `docs/screenshots/`.

- **Live Demo:** _Pending deployment (e.g., Render / Railway / Fly.io + Vercel)_
- **Screenshots:**
  - `Storefront & Filters`: `<!-- ![Storefront](docs/screenshots/storefront.png) -->`
  - `Cart & Checkout Flow`: `<!-- ![Cart Checkout](docs/screenshots/cart-checkout.png) -->`
  - `Orders & Payments`: `<!-- ![Orders](docs/screenshots/orders.png) -->`
  - `Account Security & Sessions`: `<!-- ![Security](docs/screenshots/security.png) -->`
  - `Admin Dashboard & RBAC`: `<!-- ![Admin](docs/screenshots/admin.png) -->`

---

## Project Layout

```text
shopstack-api/
├── .github/
│   ├── dependabot.yml          # Weekly Maven & GitHub Actions checks (Springdoc 3.x ignored for Boot 3)
│   └── workflows/ci.yml        # Backend Maven tests + Frontend npm ci / lint / vitest / vite build
├── frontend/                   # React 18 + Vite + Tailwind CSS storefront & admin UI
│   ├── Dockerfile              # Multi-stage Node build -> Nginx static serve + /api proxy
│   ├── nginx.conf
│   ├── package.json
│   └── src/
│       ├── api/                # Axios client (refresh interceptor) & endpoint wrappers
│       ├── components/         # Navbar, ProductCard, ProtectedRoute, GuestRoute, SocialAuthButtons
│       ├── context/            # AuthContext (guest cart/wishlist sync), ThemeContext, ToastContext
│       ├── pages/              # Storefront, ProductDetail, Cart, Orders, Wishlist, Profile, OAuthCallback, Admin
│       └── utils/              # guestCart.js, guestWishlist.js
└── e-commers/                  # Spring Boot 3.5.16 REST API
    ├── pom.xml                 # H2 scoped strictly to 'test'
    ├── Dockerfile
    ├── docker-compose.yml      # Enforces required JWT_SECRET; MySQL 8.4 + API + Frontend
    ├── .env.example
    └── src/
        ├── main/java/e_commerce/com/
        │   ├── admin/          # Revenue & order dashboard metrics
        │   ├── auth/           # Login, register, OTP flows, sessions, OAuth2 code exchange
        │   ├── cart/           # Server cart & stock validation
        │   ├── category/       # Department CRUD
        │   ├── coupon/         # Percentage & fixed promo coupons + cancellation restore
        │   ├── notification/   # In-app order & payment notifications
        │   ├── order/          # Order placement, saved address, strict status state machine
        │   ├── payment/        # CARD / UPI instant confirmation & COD settlement on delivery
        │   ├── product/        # Catalog CRUD, search across name/description/category & sorting
        │   ├── review/         # Product reviews with Verified Purchase flag
        │   ├── security/       # JWT filter (tokenVersion check), OAuth2 handlers, rate limiter
        │   ├── user/           # Profile, default address, admin role & status controls
        │   └── wishlist/       # Saved items
        └── main/resources/
            ├── application.properties
            ├── application-dev.properties
            ├── application-local.properties
            ├── application-prod.properties
            └── db/migration/
                ├── V1__init_schema.sql
                ├── V2__auth_enhancements.sql
                ├── V3__security_hardening.sql
                ├── V4__oauth2_support.sql
                └── V5__ecommerce_flipkart_flows.sql
```

---

## Flyway Database Migrations

Hibernate runs with `spring.jpa.hibernate.ddl-auto=validate`; all schema changes are versioned by Flyway:

| Migration | Purpose |
|-----------|---------|
| `V1__init_schema.sql` | Initial tables: `users`, `categories`, `products`, `carts`, `cart_items`, `coupons`, `orders`, `order_items`, `payments`, `wishlists`, `reviews`, `notifications`, `refresh_tokens` |
| `V2__auth_enhancements.sql` | Adds `email_verified`, `failed_login_attempts`, `locked_until` on `users`; multi-device metadata (`device_info`, `ip_address`, `created_at`) on `refresh_tokens`; `auth_tokens` OTP table |
| `V3__security_hardening.sql` | Adds `token_version` and `active` on `users` for immediate JWT revocation & account suspension, plus `failed_attempts` on `auth_tokens` |
| `V4__oauth2_support.sql` | Makes `users.password` nullable for social users and adds `auth_provider` (`LOCAL`/`GOOGLE`/`GITHUB`), `provider_id`, and `avatar_url` |
| `V5__ecommerce_flipkart_flows.sql` | Adds `default_address` on `users` to remember checkout shipping addresses |

---

## Key Features & Production Behavior

- **Flipkart-Style Open Browsing & Checkout Login Gate**: Visitors browse products, search across product names/descriptions/categories, sort filtered results, toggle Wishlist items, add to Cart, and preview discount coupons (`GET /api/coupons/validate`) without signing in. Clicking **Place Order** prompts sign-in; after email/password login, registration, or OAuth2 sign-in, guest Cart and Wishlist items automatically merge into the authenticated account and return to `/cart`.
- **Checkout, Saved Address & Real COD Flow**: Shipping address is saved to `users.default_address` on checkout and pre-filled on future orders. Paying via `CARD` or `UPI` marks payment `PAID` and confirms the order (`CONFIRMED`); choosing `COD` confirms the order while keeping payment `PENDING` until an admin marks the order `DELIVERED` (which settles payment as `PAID`). Cancelling an order restores inventory stock and decrements coupon usage.
- **Google & GitHub OAuth2 Social Login**: Configure `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GITHUB_CLIENT_ID`, and `GITHUB_CLIENT_SECRET`. Uses a stateless `HttpOnly` cookie authorization request repository and exchanges a single-use SHA-256 hashed 2-minute code (`POST /api/auth/oauth2/exchange`) instead of exposing JWTs in redirect URLs.
- **Security & Rate Limiting**: `AuthRateLimitFilter` enforces `AUTH_RATE_LIMIT_RPM` (default `30` req/min per IP) on `POST` auth endpoints (`/login`, `/register`, `/refresh`, `/forgot-password`, `/reset-password`, `/verify-email`, `/resend-verification`, `/oauth2/exchange`). `X-Forwarded-For` is ignored unless `TRUST_FORWARD_HEADERS=true`.
- **Production Profile (`application-prod.properties`)**: Requires `JWT_SECRET` (fail-fast if omitted), sets `spring.jpa.ddl-auto=validate`, `spring.flyway.baseline-on-migrate=false`, `spring.jpa.show-sql=false`, `app.seed.enabled=false`, `app.auth.return-dev-otp=false`, and `management.endpoint.health.show-details=when_authorized`. Because `h2` is scoped to `test` in `pom.xml`, production JARs/images do not bundle H2.

---

## Running Locally

### Prerequisites
- Java 21+ & Node.js 20+
- MySQL 8.x (or Docker Desktop for Compose; H2 in-memory runs automatically for tests)

### 1. Configure Environment Variables

```bash
git clone https://github.com/satish-singh-1/shopstack-api.git
cd shopstack-api/e-commers
cp .env.example .env
```

Set `DB_PASSWORD`, a strong random `JWT_SECRET` (`openssl rand -hex 32`), and optional OAuth2 keys in `e-commers/.env`:

```properties
SPRING_PROFILES_ACTIVE=prod
DB_URL=jdbc:mysql://localhost:3306/ecommerce_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true
DB_USERNAME=root
DB_PASSWORD=your_strong_mysql_password_here

JWT_SECRET=replace-with-a-strong-256-bit-random-secret-before-starting
JWT_EXPIRATION=1800000
JWT_REFRESH_EXPIRATION=604800000

# Optional OAuth2 Social Login
GOOGLE_CLIENT_ID=
GOOGLE_CLIENT_SECRET=
GITHUB_CLIENT_ID=
GITHUB_CLIENT_SECRET=
OAUTH2_REDIRECT_URI=http://localhost:5173/oauth2/callback
```

### 2. Start Backend & Frontend

**Backend (MySQL `dev` profile by default):**
```bash
# Linux / macOS
cd e-commers && ./mvnw spring-boot:run

# Windows PowerShell
cd e-commers; .\mvnw.cmd spring-boot:run
```

**Frontend (React + Vite):**
```bash
cd frontend
npm ci
npm run dev
```

### 3. Run Full Stack with Docker Compose

`docker-compose.yml` requires `JWT_SECRET` to be provided (via `e-commers/.env` or exported in your shell):

```bash
cd e-commers
docker compose up --build
```

- **Frontend UI:** `http://localhost:5173`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html` · **Health:** `http://localhost:8080/actuator/health`
- **Seeded Demo Accounts (`dev` profile only):** `user@shopstack.com` / `User@123` · `admin@shopstack.com` / `Admin@123`
- **Seeded Promo Codes:** `WELCOME10` (10% off $50+), `FLAT20` ($20 off $100+), `FESTIVE15` (15% off $150+)

---

## API Reference (`/api/auth` & Core Modules)

### Authentication & Sessions (`/api/auth` — 14 Endpoints)

| Method | Endpoint | Purpose | Access |
|--------|----------|---------|--------|
| `POST` | `/api/auth/login` | Sign in with email/password, brute-force lockout protection, returns JWT + device refresh token | Public |
| `POST` | `/api/auth/register` | Register `ROLE_USER` with strong password validation & verification OTP | Public |
| `POST` | `/api/auth/refresh` | Rotate refresh token and issue fresh JWT (rejects locked/suspended users) | Public |
| `POST` | `/api/auth/logout` | Idempotent logout for current device refresh token | Public |
| `POST` | `/api/auth/forgot-password` | Request 6-digit password reset OTP (15-min TTL) | Public |
| `POST` | `/api/auth/reset-password` | Reset password with OTP, increments `tokenVersion`, revokes all sessions | Public |
| `GET` | `/api/auth/oauth2/providers` | Check whether Google / GitHub OAuth2 logins are enabled | Public |
| `POST` | `/api/auth/oauth2/exchange` | Exchange single-use OAuth2 callback code for JWT + refresh token | Public |
| `GET` | `/api/auth/sessions` | List active refresh sessions (`deviceInfo`, `ipAddress`, timestamps) | Authenticated |
| `DELETE` | `/api/auth/sessions/{sessionId}` | Revoke a specific device session | Authenticated |
| `POST` | `/api/auth/logout-all` | Increments `tokenVersion` and revokes all refresh sessions across devices | Authenticated |
| `POST` | `/api/auth/verify-email` | Verify email with 6-digit OTP (invalidates after 5 failed guesses) | Authenticated |
| `POST` | `/api/auth/resend-verification` | Dispatch a fresh email verification OTP | Authenticated |
| `POST` | `/api/auth/change-password` | Update password, increment `tokenVersion`, and revoke active sessions | Authenticated |

### Commerce & Admin Endpoints

| Module | Base Path | Key Endpoints | Access |
|--------|-----------|---------------|--------|
| Users | `/api/users` | `GET /profile`, `PUT /profile` · `POST /`, `GET /`, `PATCH /{userId}/role`, `PATCH /{userId}/status` | Auth / Admin |
| Categories | `/api/categories` | `GET /`, `GET /{id}` (Public) · `POST`, `PUT /{id}`, `DELETE /{id}` (Admin) | Public / Admin |
| Products | `/api/products` | `GET /`, `GET /{id}`, `POST /search` (Public) · `POST`, `PUT /{id}`, `DELETE /{id}` (Admin) | Public / Admin |
| Cart | `/api/cart` | `POST /`, `GET /`, `PUT /{productId}?quantity=N`, `DELETE /{productId}`, `DELETE /` | Authenticated |
| Coupons | `/api/coupons` | `GET /validate?code=&orderAmount=` (Public) · `POST`, `GET /`, `DELETE /{id}` (Admin) | Public / Admin |
| Orders | `/api/orders` | `POST /create`, `GET /{orderId}`, `GET /my`, `PUT /{orderId}/cancel` · `GET /all`, `PUT /{orderId}/status` (Admin) | Auth / Admin |
| Payments | `/api/payments` | `POST /`, `GET /order/{orderId}` (Owner/Admin) · `GET /` (Admin) | Auth / Admin |
| Wishlist | `/api/wishlist` | `POST /`, `GET /`, `DELETE /{productId}` | Authenticated |
| Reviews | `/api/reviews` | `GET /product/{productId}` (Public) · `POST /`, `GET /my-reviews`, `PUT /{reviewId}`, `DELETE /{reviewId}` | Public / Auth |
| Notifications | `/api/notifications` | `GET /`, `GET /unread`, `PATCH /{id}/read`, `PATCH /read-all` | Authenticated |
| Admin | `/api/admin` | `GET /dashboard` | Admin |

---

## Testing & Verification

### Backend (JUnit 5 + Mockito + MockMvc — 60 tests across 14 suites)

Runs against Flyway-migrated H2 in-memory (`e-commers/src/test/resources/application.properties`):

```bash
cd e-commers
./mvnw clean test
```

Includes unit suites (`AdminServiceImplTest`, `AuthServiceImplTest`, `CartServiceImplTest`, `CategoryServiceImplTest`, `CouponServiceImplTest`, `NotificationServiceImplTest`, `OrderServiceImplTest`, `PaymentServiceImplTest`, `ProductServiceImplTest`, `ReviewServiceImplTest`, `UserServiceImplTest`, `WishlistServiceImplTest`), context load (`ECommersApplicationTests`), and end-to-end integration (`EcommerceIntegrationTest`).

### Frontend (ESLint + Vitest + Vite Build — 12 tests across 2 files)

```bash
cd frontend
npm run lint
npm test
npm run build
```

Covers core UI flows (`App.test.jsx`) and real `AuthContext` guest-cart sync + Axios 401 refresh-token interceptor behavior (`AuthAndClient.test.jsx`).

---

## Contributing & License

- See [CONTRIBUTING.md](CONTRIBUTING.md) for dev setup and PR guidelines, and [SECURITY.md](SECURITY.md) for security reporting.
- Licensed under the [MIT License](LICENSE).
