# Dream Shops API

Spring Boot 3.5 · Java 17 · PostgreSQL 16 · Flyway · Spring Security (JWT)

## Run it

**Docker (API + database):**
```bash
cp .env.example .env        # set JWT_SECRET, DB_PASSWORD, BOOTSTRAP_ADMIN_* ...
docker compose up --build   # API on http://localhost:9191
```

**Without Docker** (PostgreSQL already running, database `dream_shops_db`, user/password `dream_shops`):
```bash
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```
The `dev` profile has local defaults (DB credentials, a dev JWT secret, CORS for `localhost:3000/5173` and an admin
`admin@dreamshops.local` / `ChangeMe123`). The default profile has **no** defaults for secrets: the app will not start
unless the variables below are set.

Create the database once: `createdb dream_shops_db` (Flyway then builds all tables on first start).

## Configuration (environment variables)

| Variable | Required | Purpose |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | yes | PostgreSQL connection (`jdbc:postgresql://host:5432/dbname`) |
| `JWT_SECRET` | yes | HS256 signing key, min 32 chars (`openssl rand -base64 48`) |
| `CORS_ALLOWED_ORIGINS` | yes | Comma-separated exact origins, e.g. `https://shop.example.com` (`*` is refused) |
| `BOOTSTRAP_ADMIN_EMAIL` / `_PASSWORD` | no | Creates the first ADMIN at startup if absent |
| `PORT` | no | Default 9191 |
| `DB_POOL_SIZE` | no | Default 10 |
| `AUTH_RATE_LIMIT_PER_MINUTE` | no | Per-IP limit on `/auth/**`, default 10 |
| `FORWARD_HEADERS_STRATEGY` | no | Set to `native` behind a reverse proxy/load balancer so client IPs are correct |

## Authentication

1. `POST /api/v1/auth/register` → creates a `USER` account.
2. `POST /api/v1/auth/login` → `{ accessToken, refreshToken, expiresInSeconds, user }`.
3. Send `Authorization: Bearer <accessToken>` on protected calls. Access tokens live 15 minutes.
4. `POST /api/v1/auth/refresh` with `{ "refreshToken": "..." }` → new pair. Refresh tokens last 7 days and **rotate**:
   each use revokes the old token, and re-using a revoked one revokes all sessions of that user.
5. `POST /api/v1/auth/logout` with the refresh token revokes it.

## Endpoints and access

| Area | Public | Logged-in user | ADMIN |
|---|---|---|---|
| `/auth/register, login, refresh, logout` | ✅ | | |
| `GET /products/**`, `GET /categories/**`, `GET /images/image/download/{id}` | ✅ | | |
| Product / category / image create, update, delete | | | ✅ |
| `GET /carts/my-cart`, `/carts/{cartId}/...`, `/cartItems/...` | | own cart only | any |
| `POST /orders/order` (from own cart), `GET /orders/{orderId}/order`, `GET /orders/user/{userId}/order` | | own only | any |
| `GET/PUT/DELETE /users/{userId}/...` | | self only | any |
| `POST /users/add` | | | ✅ |

Every response uses `{ "message": "...", "data": ... }`. Errors use the same shape with the right status
(400 validation with per-field messages, 401, 403, 404, 409, 429).

## What changed from the first commit

**Database:** MySQL → PostgreSQL. Schema is owned by Flyway (`db/migration/V1__init_schema.sql`); Hibernate only
*validates* it (`ddl-auto=validate`, was `update`). Money is `NUMERIC(12,2)`, images are `bytea`, timestamps are
`timestamptz`, and foreign keys, unique constraints and `CHECK` constraints are enforced by the database.

**Security:** Spring Security with stateless JWT · BCrypt password hashing (passwords were stored in plain text) ·
role-based access (USER/ADMIN) plus ownership checks so users cannot read each other's carts/orders (IDOR) ·
strict CORS allow-list · rate limiting on login/register · security headers (CSP, HSTS, nosniff, no-framing,
no-referrer) · uploads accept only real JPEG/PNG/GIF/WebP (checked by file signature, not by the client's
Content-Type) with sanitized names and size limits · no stack traces or SQL in error responses · secrets only from
environment variables with fail-fast validation · Actuator exposes `/actuator/health` only.

**Correctness:** entities are no longer returned from controllers (DTOs only) · request validation with `@Valid` ·
one global exception handler instead of try/catch in every controller · stock is decremented atomically in SQL, so
concurrent checkouts can't oversell, and the whole order is one transaction · order lines keep the price and product
name at purchase time · optimistic locking on carts and products · no N+1 queries when listing products ·
product listing is paged (`?page=0&size=50`, max 100) · case-insensitive product/category lookups · fixed:
`AtomicLong` used as a cart id, `CascadeType.ALL` that deleted a category when its product was deleted (and a cart when
an item was removed), the `user` table name (reserved word in PostgreSQL), the cart being deleted after every order,
and routes that mapped to the same URL (`/orders/{id}/order` twice, `/category/{x}/category` twice), which stop
Spring from starting.

**Operations:** graceful shutdown, Hikari pool settings, multi-stage Dockerfile running as non-root, docker-compose
with PostgreSQL healthcheck, profiles (`dev` vs. production-safe default).

## URL changes you need to know about

- `POST /orders/order` no longer takes `userId`; it uses the logged-in user.
- `GET /orders/{userId}/order` → `GET /orders/user/{userId}/order`.
- `GET /categories/category/{name}/category` → `GET /categories/category/{name}/by-name`.
- Cart item routes use the **product id** in `{productId}` (it was named `itemId` before but already behaved this way).
- Carts belong to users now: `cartId` is optional on `POST /cartItems/item/add` and defaults to your own cart;
  `GET /carts/my-cart` returns it.
- `UserDto` no longer embeds orders/cart; use the cart and order endpoints.
- Write endpoints return `201 Created` where a resource is created.

## Tests

```bash
./mvnw test
```
Unit tests cover JWT handling, the rate limiter, image-type detection and the order/stock logic. The end-to-end test
(`DreamShopsApplicationTests`) starts a real PostgreSQL with Testcontainers, so it needs Docker and is skipped without it.

## Before going to production

- Run behind HTTPS (reverse proxy / load balancer) and set `FORWARD_HEADERS_STRATEGY=native`.
- With more than one instance, enforce rate limits at the gateway (the built-in limiter is per instance).
- Store `JWT_SECRET` and DB credentials in a secret manager, not in files.
- Consider moving images to object storage (S3) once volume grows; the DB is fine for a demo-sized catalog.
- Spring Boot 3.5 reached end of open-source support on 30 June 2026; plan the upgrade to Spring Boot 4.x.
