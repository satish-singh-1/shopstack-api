# ShopStack API

[![Java CI with Maven](https://github.com/satish-singh-1/shopstack-api/actions/workflows/ci.yml/badge.svg)](https://github.com/satish-singh-1/shopstack-api/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

Full-stack e-commerce platform with a **Java 21 / Spring Boot 3.5.16** REST API (`e-commers/`) and a **React + Vite + Tailwind CSS** storefront & admin frontend (`frontend/`).

It handles JWT authentication with refresh token rotation, role-based access (`ROLE_USER` / `ROLE_ADMIN`), product catalog search, shopping cart and stock tracking, discount coupons, order placement/cancellation, payment recording, reviews, wishlists, in-app notifications, and an admin dashboard.

More detailed schema notes and module flows are in [`e-commers/implementation.md`](e-commers/implementation.md).

---

## Stack

- **Frontend**: React 18, Vite, Tailwind CSS (dark/light theme), React Router, Axios (auto refresh-token interceptor), Lucide Icons
- **Backend**: Java 21, Spring Boot 3.5.16 (Web, Security, Data JPA, Validation, Actuator)
- **JWT**: `jjwt 0.12.7` + database-backed refresh tokens
- **Database**: MySQL 8.x (runtime), H2 in-memory (tests)
- **Docs & Mapping**: Springdoc OpenAPI / Swagger UI `2.8.9`, ModelMapper `3.2.4`, Lombok
- **Tests**: JUnit 5, Mockito, Spring MockMvc

---

## Project Layout

```text
shopstack-api/
├── frontend/                   # React + Vite + Tailwind CSS storefront & admin UI
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── package.json
│   └── src/
│       ├── api/                # Axios client (refresh rotation) & service wrappers
│       ├── components/         # Navbar, ProductCard, ProtectedRoute
│       ├── context/            # AuthContext, ThemeContext, ToastContext
│       └── pages/              # Storefront, ProductDetail, Cart, Orders, Wishlist, Profile, Admin
└── e-commers/                  # Spring Boot REST API
    ├── pom.xml
    ├── Dockerfile
    ├── docker-compose.yml
    ├── .env.example
    ├── implementation.md
    └── src/
        ├── main/java/e_commerce/com/
        │   ├── admin/          # Dashboard metrics
        │   ├── auth/           # Register, login, refresh token rotation, logout
        │   ├── cart/           # User cart & stock checks
        │   ├── category/       # Categories
        │   ├── common/         # BaseEntity, enums, exceptions, ApiResponse, utils
        │   ├── config/         # Security, Swagger, ModelMapper config
        │   ├── coupon/         # Percentage & fixed-amount coupons
        │   ├── notification/   # User notifications
        │   ├── order/          # Checkout, stock updates, status & cancellation
        │   ├── payment/        # Order payment processing
        │   ├── product/        # Product CRUD & JPA Specification filtering
        │   ├── review/         # Product ratings & reviews
        │   ├── security/       # JWT filter, JWT service, UserDetailsService
        │   ├── user/           # User profile & admin management
        │   └── wishlist/       # Saved items
        ├── main/resources/
        │   ├── application.properties
        │   ├── application-dev.properties
        │   └── application-prod.properties
        └── test/               # Unit tests & MockMvc integration test
```

---

## Running Locally

### Prerequisites
- Java 21+
- MySQL 8.x (not needed just to run tests)
- Maven (or the bundled `mvnw` / `mvnw.cmd`)

### 1. Clone & Configure

```bash
git clone https://github.com/satish-singh-1/shopstack-api.git
cd shopstack-api/e-commers
```

Copy `.env.example` to `.env` or set these environment variables:

```properties
DB_URL=jdbc:mysql://localhost:3306/ecommerce_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true
DB_USERNAME=root
DB_PASSWORD=your_password_here

JWT_SECRET=your-very-long-and-secure-jwt-secret-key-here-256-bits
JWT_EXPIRATION=86400000
```

`dev` profile is active by default (`show-sql=true`, `ddl-auto=update`). For production, run with `--spring.profiles.active=prod` (`show-sql=false`, `ddl-auto=validate`).

### 2. Start Backend & Frontend

**Backend (Spring Boot API):**
```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows
.\mvnw.cmd spring-boot:run
```

**Frontend (React + Vite):**
```bash
cd ../frontend
npm install
npm run dev
```

Or run the entire stack (MySQL + Spring Boot API + React Nginx Frontend) with Docker Compose:

```bash
cd e-commers
docker compose up --build
```

- **Frontend UI:** `http://localhost:5173`
- **Demo Customer:** `user@shopstack.com` / `User@123`
- **Demo Admin:** `admin@shopstack.com` / `Admin@123`
- **Promo Codes:** `WELCOME10` (10% off $50+), `FLAT20` ($20 off $100+)

### 3. Endpoints & Docs

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/api-docs`
- **Health check:** `http://localhost:8080/actuator/health`

All routes except `/api/auth/**`, Swagger UI, and `/actuator/health` & `/actuator/info` expect `Authorization: Bearer <token>`.

| Module | Base Path | Endpoints | Access |
|--------|-----------|-----------|--------|
| Auth | `/api/auth` | `POST /register`, `POST /login`, `POST /refresh`, `POST /logout` | Public |
| Users | `/api/users` | `GET /profile` (Auth) · `POST /`, `GET /` (Admin) | Auth / Admin |
| Categories | `/api/categories` | `GET /`, `GET /{id}` (Auth) · `POST`, `PUT`, `DELETE` (Admin) | Auth / Admin |
| Products | `/api/products` | `GET /`, `GET /{id}`, `POST /search` · `POST`, `PUT`, `DELETE` (Admin) | Auth / Admin |
| Cart | `/api/cart` | `POST /`, `GET /`, `PUT /{productId}?quantity=N`, `DELETE /{productId}`, `DELETE /` | Authenticated |
| Coupons | `/api/coupons` | `GET /validate?code=&orderAmount=` (Auth) · `POST`, `GET`, `DELETE /{id}` (Admin) | Auth / Admin |
| Orders | `/api/orders` | `POST /create`, `GET /{orderId}`, `GET /my`, `PUT /{orderId}/cancel` · `GET /all`, `PUT /{orderId}/status` (Admin) | Auth / Admin |
| Payments | `/api/payments` | `POST /`, `GET /order/{orderId}` (Owner/Admin) · `GET /` (Admin) | Auth / Admin |
| Wishlist | `/api/wishlist` | `POST /`, `GET /`, `DELETE /{productId}` | Authenticated |
| Reviews | `/api/reviews` | `POST /`, `GET /product/{productId}`, `GET /my-reviews`, `PUT /{reviewId}`, `DELETE /{reviewId}` | Authenticated |
| Notifications | `/api/notifications` | `GET /`, `GET /unread`, `PATCH /{id}/read`, `PATCH /read-all` | Authenticated |
| Admin | `/api/admin` | `GET /dashboard` | Admin |

---

## Tests

Tests run against an in-memory H2 database (`src/test/resources/application.properties`), so no local MySQL instance is required:

```bash
./mvnw clean test
```

Covers 32 tests across service unit suites, Spring context startup, and an end-to-end `MockMvc` checkout flow.

---

## Contributing & License

- See [CONTRIBUTING.md](CONTRIBUTING.md) for dev setup and PR guidelines, and [SECURITY.md](SECURITY.md) for reporting security issues.
- Licensed under the [MIT License](LICENSE).
