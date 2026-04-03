# Mini E-commerce Backend — Setup and API Reference

This project is a multi-module Maven workspace: **Eureka**, **Spring Cloud Gateway**, and four domain services (**auth**, **product**, **order**, **payment**) plus **ecommerce-common** (shared JWT utilities).

## Prerequisites

- **JDK 17**
- **Maven 3.9+** (or use your IDE’s Maven integration)
- **MySQL 8** (local install or Docker)
- Optional: **Docker** and **Docker Compose** for containerized runs

## 1. Database preparation

1. Start MySQL with `root` access (default properties use user `root`, password `root` — change in each `application.properties` for production).
2. Execute `sql/01_create_databases.sql` to create:

   - `auth_db`, `product_db`, `order_db`, `payment_db`

   Hibernate `ddl-auto=update` creates tables on first startup.

## 2. Build the project

From the repository root:

```bash
mvn clean package -DskipTests
```

This builds `ecommerce-common` first, then all runnable services.

## 3. Run order (local, without Docker)

Start processes in this order so Eureka and MySQL are ready before business services.

| Order | Service           | Port | Description                |
|------:|-------------------|------|----------------------------|
| 1     | MySQL             | 3306 | Databases                  |
| 2     | `eureka-server`   | 8761 | Service registry           |
| 3     | `auth-service`    | 8081 | JWT, users                 |
| 4     | `product-service` | 8082 | Catalog, stock             |
| 5     | `payment-service` | 8084 | Simulated payments         |
| 6     | `order-service`   | 8083 | Orders, Feign to 2 & 4     |
| 7     | `api-gateway`     | 8080 | Single entry (optional)    |

Example (separate terminals), from the project root after `mvn package`:

```bash
java -jar eureka-server/target/eureka-server-1.0.0-SNAPSHOT.jar
java -jar auth-service/target/auth-service-1.0.0-SNAPSHOT.jar
java -jar product-service/target/product-service-1.0.0-SNAPSHOT.jar
java -jar payment-service/target/payment-service-1.0.0-SNAPSHOT.jar
java -jar order-service/target/order-service-1.0.0-SNAPSHOT.jar
java -jar api-gateway/target/api-gateway-1.0.0-SNAPSHOT.jar
```

- **Eureka dashboard:** `http://localhost:8761`
- **Gateway:** `http://localhost:8080`
- **Swagger UI (per service):** `http://localhost:8081/swagger-ui.html` (auth), `8082` (product), `8083` (order), `8084` (payment)

### Default admin user

On first startup, **auth-service** seeds an admin if none exists:

- Username: `admin`
- Password: `Admin123!`

Override with `app.admin.username`, `app.admin.password`, `app.admin.email` in `auth-service` properties.

**Product-service** seeds two demo products if the catalog is empty.

### JWT secret

All services that validate JWT use the same `app.jwt.secret` (must match **auth-service**). For production, externalize via environment variables or a config server.

### Internal API key

**order-service**, **product-service**, and **payment-service** share `app.internal.api-key` (default `dev-internal-api-key-2024`). **Order** calls **product** and **payment** via OpenFeign with header `X-Internal-Key`.

## 4. Docker Compose

1. Build JARs: `mvn clean package -DskipTests`
2. From the project root: `docker compose up --build`

Compose starts MySQL, Eureka, all four services, and the gateway. Wait until Eureka shows all instances as **UP** before calling the gateway.

## 5. API overview (version `v1`)

Base URL via gateway: `http://localhost:8080`  
Direct service ports are listed in the run order table.

### Auth (`/api/v1/auth`, `/api/v1/users`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/v1/auth/register` | No | Register as `USER` |
| POST | `/api/v1/auth/login` | No | Returns JWT + user summary |
| GET | `/api/v1/users/me` | Bearer | Current user profile |

**Register — sample request**

```http
POST /api/v1/auth/register
Content-Type: application/json

{
  "username": "john",
  "email": "john@example.com",
  "password": "secret12"
}
```

**Sample response (201)**

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresInMs": 86400000,
  "user": {
    "id": 2,
    "username": "john",
    "email": "john@example.com",
    "role": "USER"
  }
}
```

**Login — sample response (200)** — same shape as register; use `accessToken` as `Authorization: Bearer <token>`.

### Products (`/api/v1/products`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/v1/products` | No | List all |
| GET | `/api/v1/products/search?q=` | No | Search |
| GET | `/api/v1/products/{id}` | No | By id |
| POST | `/api/v1/products` | Bearer `ADMIN` | Create |
| PUT | `/api/v1/products/{id}` | Bearer `ADMIN` | Update |
| DELETE | `/api/v1/products/{id}` | Bearer `ADMIN` | Delete |

**Create — sample**

```json
{
  "name": "Mechanical Keyboard",
  "description": "RGB",
  "price": 89.99,
  "stock": 25
}
```

**Internal (order → product)** — not for public clients; used by **order-service**:

- `POST /api/v1/internal/products/{id}/reserve` — body `{"quantity": 1}` + `X-Internal-Key`
- `POST /api/v1/internal/products/{id}/release` — same body/header

### Orders (`/api/v1/orders`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/v1/orders` | Bearer | Place order (reserve → pay → confirm or fail) |
| GET | `/api/v1/orders` | Bearer | Current user’s orders |
| GET | `/api/v1/orders/{id}` | Bearer | Order detail if owned |

**Place order — sample**

```http
POST /api/v1/orders
Authorization: Bearer <JWT>
Content-Type: application/json

{
  "productId": 1,
  "quantity": 1,
  "paymentMethod": "CARD"
}
```

**Sample response (201)**

```json
{
  "id": 1,
  "userId": 2,
  "productId": 1,
  "quantity": 1,
  "totalPrice": 29.99,
  "status": "CONFIRMED"
}
```

Possible `status` values: `PENDING`, `CONFIRMED`, `PAYMENT_FAILED`. Payment is simulated (~85% success rate, configurable on **payment-service** via `app.payment.simulated-success-rate`).

On payment failure, stock is released and the order is stored as `PAYMENT_FAILED`.

### Payment (`/api/v1/internal/payments`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/v1/internal/payments/process` | `X-Internal-Key` | Simulate payment |
| GET | `/api/v1/internal/payments/by-order/{orderId}` | `X-Internal-Key` | Payment row by order |

**Process — sample response**

```json
{
  "id": 1,
  "orderId": 1,
  "amount": 29.99,
  "status": "SUCCESS",
  "paymentMethod": "CARD"
}
```

## 6. Postman

Import `postman/Mini-Ecommerce.postman_collection.json`. Run **Login** to capture `accessToken` into the collection variable `token`, then call protected routes through `{{gatewayUrl}}`.

## 7. Architecture notes

- **Inter-service calls:** **order-service** uses **OpenFeign** + **Spring Cloud LoadBalancer** + **Eureka** (`PRODUCT-SERVICE`, `PAYMENT-SERVICE`).
- **Resilience:** `order-service` applies **Resilience4j** `@CircuitBreaker` on `placeOrder` (`orderPipeline` instance).
- **Caching:** **product-service** caches product-by-id with **Caffeine** (`@Cacheable` / `@CacheEvict` on stock changes).
- **Rollback:** Failed or errored payment flows release reserved stock; transport errors after order creation mark the order `PAYMENT_FAILED` and release stock when possible.

## 8. Troubleshooting

- **503 / empty routes via gateway:** Ensure Eureka lists all services as **UP** and wait a few seconds after startup.
- **401 on ADMIN routes:** Log in as `admin` / `Admin123!` or promote a user’s `role` to `ADMIN` in `auth_db.users`.
- **Feign connection errors:** Confirm **product** and **payment** are registered and that `app.internal.api-key` matches everywhere.
