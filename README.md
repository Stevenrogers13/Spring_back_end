# Dream Shops API

A secure, production-minded REST backend for an online shop: product catalogue, shopping carts, orders and image
uploads, with JWT authentication and role-based access.

**Stack:** Java 17 · Spring Boot 3.5 · Spring Security (stateless JWT) · PostgreSQL 16 · Flyway · Docker

---

## Features

**Shop**
- Product catalogue with categories, brands, stock and prices; search by name, brand, category, or combinations
- Paged product listing (`?page=0&size=50`, max 100)
- Per-user shopping cart: add, change quantity, remove, clear, running total
- Checkout turns the logged-in user's cart into an order; order history per user
- Multiple images per product, stored in the database and served by URL

**Accounts and security**
- Register / login / refresh / logout with short-lived access tokens (15 min) and rotating refresh tokens (7 days)
- Refresh-token reuse detection: replaying a revoked token signs the user out of every session
- Two roles, `USER` and `ADMIN`; admins manage the catalogue and users, users manage only their own data
- Passwords hashed with BCrypt
- Strict CORS allow-list, per-IP rate limiting on `/auth/**`, and security headers (CSP, HSTS, nosniff, no framing,
  no referrer)
- Optional first-admin bootstrap from environment variables

**Reliability**
- No overselling: stock is decremented atomically in SQL and the whole order is a single transaction
- Order lines store the product name and price at purchase time, so later catalogue edits never change history
- Optimistic locking on carts and products
- Database constraints (foreign keys, unique, `CHECK`) back up the application rules
- One consistent response shape and one global error handler

**Operations**
- Schema managed by versioned Flyway migrations; Hibernate only validates it
- Multi-stage Dockerfile running as a non-root user; `docker compose` stack with a PostgreSQL health check
- Graceful shutdown, configurable connection pool, `/actuator/health` (liveness/readiness) only
- `dev` profile for local work; the default profile is production-safe and refuses to start without its secrets

---

## How it differs from a typical Spring Boot shop tutorial

Most tutorial shops work, but are not safe to expose. This one is built to be deployed.

| Typical tutorial project | Dream Shops |
|---|---|
| Open endpoints, or one shared login | JWT auth with roles; ownership checks so a user cannot read another user's cart or order |
| Passwords stored as entered | BCrypt hashing |
| `@CrossOrigin("*")` | Exact-origin allow-list; `*` is rejected at startup |
| Secrets in `application.properties` | Secrets only from environment variables; app fails fast if missing |
| Hibernate `ddl-auto=update` builds the schema | Flyway migrations own the schema; Hibernate validates only |
| Entities returned straight from controllers | DTOs only; request bodies checked with `@Valid` |
| try/catch in every controller | One global exception handler, no stack traces or SQL in responses |
| Stock read, then written (race conditions) | Atomic stock decrement inside one transaction |
| Uploads trusted by Content-Type | Only real JPEG/PNG/GIF/WebP, detected by file signature; size limits; sanitised names |
| Unlimited login attempts | Per-IP rate limit on auth routes |
| Run from the IDE | Dockerfile, compose file, health endpoints, environment-based config |

---

## Quick start

**With Docker (API + PostgreSQL):**
```bash
cp .env.example .env         # set JWT_SECRET, DB_PASSWORD, BOOTSTRAP_ADMIN_* ...
docker compose up --build    # API on http://localhost:9191
```

**Without Docker** (PostgreSQL running, database `dream_shops_db`, user/password `dream_shops`):
```bash
createdb dream_shops_db      # once; Flyway creates the tables on first start
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```
The `dev` profile supplies local defaults: database credentials, a development JWT secret, CORS for
`localhost:3000` and `localhost:5173`, and an admin account `admin@dreamshops.local` / `ChangeMe123`.
Never use it in production.

Check it is up: `curl http://localhost:9191/actuator/health`

### Try it

```bash
BASE=http://localhost:9191/api/v1

# register, then log in
curl -X POST $BASE/auth/register -H 'Content-Type: application/json' \
     -d '{"firstName":"Ada","lastName":"Lovelace","email":"ada@example.com","password":"Str0ngPassw0rd!"}'
curl -X POST $BASE/auth/login -H 'Content-Type: application/json' \
     -d '{"email":"ada@example.com","password":"Str0ngPassw0rd!"}'
# -> { "message": "...", "data": { "accessToken": "...", "refreshToken": "...", ... } }

# browse products (public), add one to your cart, check out
curl "$BASE/products/all?page=0&size=20"
curl -X POST "$BASE/cartItems/item/add?productId=1&quantity=2" -H "Authorization: Bearer $TOKEN"
curl -X POST $BASE/orders/order -H "Authorization: Bearer $TOKEN"
```

---

## Configuration

| Variable | Required | Purpose |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | yes | PostgreSQL connection (`jdbc:postgresql://host:5432/dbname`) |
| `JWT_SECRET` | yes | HS256 signing key, at least 32 characters (`openssl rand -base64 48`) |
| `CORS_ALLOWED_ORIGINS` | yes | Comma-separated exact origins, e.g. `https://shop.example.com` |
| `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD` | no | Creates the first ADMIN at startup if absent |
| `PORT` | no | Default 9191 |
| `DB_POOL_SIZE` | no | Default 10 |
| `AUTH_RATE_LIMIT_PER_MINUTE` | no | Per-IP limit on `/auth/**`, default 10 |
| `FORWARD_HEADERS_STRATEGY` | no | Set to `native` behind a reverse proxy or load balancer so client IPs are correct |

---

## Authentication flow

1. `POST /api/v1/auth/register` creates a `USER` account (password 8-72 characters with at least one letter and one digit).
2. `POST /api/v1/auth/login` returns `{ accessToken, refreshToken, expiresInSeconds, user }`.
3. Send `Authorization: Bearer <accessToken>` on protected calls.
4. `POST /api/v1/auth/refresh` with `{ "refreshToken": "..." }` returns a new pair. Each refresh token works once.
5. `POST /api/v1/auth/logout` with the refresh token revokes it.

---

## API reference

Base path: `/api/v1`. Every response has the shape `{ "message": "...", "data": ... }`; errors use the same shape with
status 400 (validation, with per-field messages), 401, 403, 404, 409 or 429.

| Area | Endpoints | Public | User | Admin |
|---|---|:-:|:-:|:-:|
| Auth | `POST /auth/register`, `/login`, `/refresh`, `/logout` | ✅ | | |
| Products (read) | `GET /products/all`, `/products/product/{id}/product`, `/products/products/{name}/products`, `/products/product/by-brand`, `/products/product/{category}/all/products`, `/products/products/by/brand-and-name`, `/products/products/by/category-and-brand`, `/products/product/count/by-brand/and-name` | ✅ | | |
| Products (write) | `POST /products/add`, `PUT /products/product/{id}/update`, `DELETE /products/product/{id}/delete` | | | ✅ |
| Categories (read) | `GET /categories/all`, `/categories/category/{id}/category`, `/categories/category/{name}/by-name` | ✅ | | |
| Categories (write) | `POST /categories/add`, `PUT /categories/category/{id}/update`, `DELETE /categories/category/{id}/delete` | | | ✅ |
| Images | `GET /images/image/download/{id}` | ✅ | | |
| Images (write) | `POST /images/upload`, `PUT /images/image/{id}/update`, `DELETE /images/image/{id}/delete` | | | ✅ |
| Cart | `GET /carts/my-cart`, `GET /carts/{cartId}/my-cart`, `DELETE /carts/{cartId}/clear`, `GET /carts/{cartId}/cart/total-price` | | own cart | any |
| Cart items | `POST /cartItems/item/add`, `PUT /cartItems/cart/{cartId}/item/{productId}/update`, `DELETE /cartItems/cart/{cartId}/item/{productId}/remove` | | own cart | any |
| Orders | `POST /orders/order`, `GET /orders/{orderId}/order`, `GET /orders/user/{userId}/order` | | own orders | any |
| Users | `GET /users/{id}/user`, `PUT /users/{id}/update`, `DELETE /users/{id}/delete` | | self | any |
| Users (create) | `POST /users/add` | | | ✅ |

Notes
- `POST /orders/order` uses the logged-in user's cart; no user id is sent.
- On `POST /cartItems/item/add`, `cartId` is optional and defaults to your own cart; `quantity` must be 1–1000.
- Image upload accepts several files at once (`files` + `productId`), up to 5 MB each.

---

## Project layout

```
src/main/java/com/dailycodework/dreamshops/
  controller/   REST endpoints            service/      business logic (interface + implementation)
  security/     JWT, filters, access      repository/   Spring Data JPA
  model/        JPA entities              dto/ request/ API shapes
  config/       security, properties      exceptions/   typed errors + global handler
src/main/resources/
  application.yml, application-dev.yml    configuration
  db/migration/V1__init_schema.sql        database schema (Flyway)
```

---

## Testing

```bash
./mvnw test
```
Unit tests cover JWT handling, the rate limiter, image-type detection and the order and stock logic. The end-to-end
test (`DreamShopsApplicationTests`) starts a real PostgreSQL through Testcontainers, so it needs Docker and is skipped
without it.

---

## Deploying

- Run behind HTTPS (reverse proxy or load balancer) and set `FORWARD_HEADERS_STRATEGY=native`.
- With more than one instance, enforce rate limits at the gateway; the built-in limiter is per instance.
- Keep `JWT_SECRET` and database credentials in a secret manager, not in files.
- For a large catalogue, move images to object storage such as S3; keeping them in the database suits a small shop.
- Spring Boot 3.5 reached the end of open-source support on 30 June 2026; plan the upgrade to Spring Boot 4.x.
