# Discount Coupon Service

## Overview

A REST service for managing discount coupons. The service supports two operations:
creating a coupon and redeeming a coupon for a given user. Eligibility for redemption
is checked against the caller's country, resolved from the request IP via a free
geolocation service. The service is designed for multi-instance deployment with a
stateless request handling model and an authoritative database counter under
contention.

The implementation prioritises correctness under concurrency and a hexagonal architecture that keeps the domain free
of framework concerns.

## Architecture

The project follows the `clean_hex` variant of hexagonal architecture, organised as a
Maven multi-module build. The dependency direction is enforced at compile time by
`maven-enforcer-plugin` (`banned-dependencies`) and at test time by ArchUnit rules in
the `app` module.

```
+----------+      +-------------+      +-------------+      +------+
|   app    | ---> |  adapters   | ---> |  usecases   | ---> | core |
+----------+      +-------------+      +-------------+      +------+
   Spring Boot      Spring web/JPA       framework-free        framework-free
   entry point      Redis, Security      (ports + services)    (domain model)
```

### Key design decisions

- **Concurrency**: capacity is enforced by an atomic conditional `UPDATE` on the
  coupon row. Per-user uniqueness is enforced by a database unique constraint on
  `(coupon_code, user_id)`. The two are wrapped in a single transaction so that a
  unique-constraint violation rolls back the counter increment automatically — no
  manual compensation.
- **Caching**: read-through Redis cache for `findByCode` lookups (TTL 60 s) and
  IP-to-country lookups (TTL 1 h). All counter mutations evict the coupon cache.
- **Error model**: every error response is an RFC 7807 `ProblemDetail` JSON document
  with a stable `errorCode` property and a `correlationId` derived from MDC.
- **Observability**: Micrometer + Prometheus, custom counters for redemption
  outcomes, MDC-based correlation id propagated to logs and responses.
- **Rate limiting**: Bucket4j filter applied per resolved client IP at 100 requests
  per minute.

## Prerequisites

- Java 17 (Temurin or any other JDK 17 distribution)
- Maven 3.9 or newer
- Docker 24 and Docker Compose v2 (only required for containerised runs)
- Internet access for the geolocation service (`http://ip-api.com`) in non-test
  profiles

### Docker Compose

The compose stack builds the image with the bundled multi-stage `Dockerfile`, starts
Redis, and waits for its health check before booting the application.

```bash
docker compose up --build
```

The app exposes port `8080`. The container persists H2 to `/app/data` mounted on the
`coupon-data` named volume (the `docker` profile uses a file-backed H2 with
`AUTO_SERVER=TRUE`). Stop with `docker compose down`; add `-v` to wipe the named
volumes as well.

## Test

| Layer | Goal | Notes |
|-------|------|-------|
| Unit | `mvn test` | Runs in every module. `core` and `usecases` have no Spring context; assertions use AssertJ; mocks use Mockito BDD style. |
| Integration | `mvn -pl app verify` | `CouponEndToEndIT` exercises REST flows end-to-end. `CouponRedemptionConcurrencyIT` proves the atomic counter under parallel calls. `OpenApiAvailabilityIT` asserts Swagger UI and OpenAPI document availability. `ActuatorEndpointsIT` validates probes and Prometheus output. `RateLimitFilterIntegrationIT` validates Bucket4j throttling. |
| Architecture | `mvn -pl app verify` | `HexagonalArchitectureTest` (ArchUnit) enforces module direction, controller/entity placement, and port naming. |

Test naming follows `given_when_then` in `full_camel` (e.g.
`givenExhaustedCoupon_whenRedeem_thenReturnsConflictExhausted`).

## API Documentation

When the application is running:

| Resource | URL |
|----------|-----|
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |
| Liveness probe | `http://localhost:8080/actuator/health/liveness` |
| Readiness probe | `http://localhost:8080/actuator/health/readiness` |
| Prometheus metrics | `http://localhost:8080/actuator/prometheus` |

### Endpoints

| Method | Path | Purpose |
|--------|------|---------|
| `POST` | `/api/v1/coupons` | Create a new coupon. |
| `POST` | `/api/v1/coupons/{code}/redemptions` | Redeem a coupon for the given user. |


### Discovery and operational endpoints

```bash
curl -s http://localhost:8080/actuator/health
# 200 {"status":"UP","groups":["liveness","readiness"]}

curl -s http://localhost:8080/actuator/health/liveness
# 200 {"status":"UP"}

curl -s http://localhost:8080/actuator/health/readiness
# 200 {"status":"UP"}

curl -s http://localhost:8080/v3/api-docs | jq '.paths | keys[]'
# "/api/v1/coupons"
# "/api/v1/coupons/{code}/redemptions"

curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080/swagger-ui/index.html
# 200

curl -s http://localhost:8080/actuator/prometheus | head -3
# # HELP application_ready_time_seconds ...
```

### Create coupon — `POST /api/v1/coupons`

Success (HTTP 201):

```bash
curl -s -X POST http://localhost:8080/api/v1/coupons \
  -H "Content-Type: application/json" \
  -d '{"code":"WIOSNA2026","maxUses":2,"country":"PL"}'
```

```json
{
  "code": "WIOSNA2026",
  "createdAt": "2026-05-11T11:26:10.871566384Z",
  "maxUses": 2,
  "currentUses": 0,
  "country": "PL"
}
```

Duplicate code, case-insensitive (HTTP 409):

```bash
curl -s -X POST http://localhost:8080/api/v1/coupons \
  -H "Content-Type: application/json" \
  -d '{"code":"wiosna2026","maxUses":5,"country":"PL"}'
```

```json
{
  "type": "https://discount-coupon.app/problems/duplicate-coupon-code",
  "title": "Duplicate coupon code",
  "status": 409,
  "detail": "Coupon WIOSNA2026 already exists.",
  "errorCode": "DUPLICATE_COUPON_CODE",
  "couponCode": "WIOSNA2026"
}
```

Validation error (HTTP 400):

```bash
curl -s -X POST http://localhost:8080/api/v1/coupons \
  -H "Content-Type: application/json" \
  -d '{"code":"BAD!","maxUses":0,"country":"PLX"}'
```

```json
{
  "type": "https://discount-coupon.app/problems/validation-error",
  "title": "Validation error",
  "status": 400,
  "errorCode": "VALIDATION_ERROR",
  "violations": [
    "maxUses: must be greater than or equal to 1",
    "country: Country must be ISO 3166-1 alpha-2",
    "code: Coupon code may only contain ASCII letters, digits, dashes and underscores"
  ]
}
```

### Redeem coupon — `POST /api/v1/coupons/{code}/redemptions`

Success (HTTP 201), case-insensitive code lookup:

```bash
curl -s -X POST http://localhost:8080/api/v1/coupons/wiosna2026/redemptions \
  -H "Content-Type: application/json" \
  -d '{"userId":"user-alice"}'
```

```json
{
  "couponCode": "WIOSNA2026",
  "userId": "user-alice",
  "redeemedAt": "2026-05-11T11:26:20.738597107Z"
}
```

Coupon exhausted (HTTP 409) — after `maxUses` redemptions:

```bash
curl -s -X POST http://localhost:8080/api/v1/coupons/WIOSNA2026/redemptions \
  -H "Content-Type: application/json" \
  -d '{"userId":"user-carol"}'
```

```json
{
  "type": "https://discount-coupon.app/problems/coupon-exhausted",
  "title": "Coupon exhausted",
  "status": 409,
  "errorCode": "COUPON_EXHAUSTED",
  "couponCode": "WIOSNA2026"
}
```

Already redeemed by user (HTTP 409):

```bash
curl -s -X POST http://localhost:8080/api/v1/coupons/WIOSNA2026/redemptions \
  -H "Content-Type: application/json" \
  -d '{"userId":"user-alice"}'
```

```json
{
  "type": "https://discount-coupon.app/problems/already-redeemed-by-user",
  "title": "Already redeemed",
  "status": 409,
  "errorCode": "ALREADY_REDEEMED_BY_USER",
  "couponCode": "WIOSNA2026",
  "userId": "user-alice"
}
```

Coupon not found (HTTP 404):

```bash
curl -s -X POST http://localhost:8080/api/v1/coupons/DOESNOTEXIST/redemptions \
  -H "Content-Type: application/json" \
  -d '{"userId":"user-x"}'
```

```json
{
  "type": "https://discount-coupon.app/problems/coupon-not-found",
  "title": "Coupon not found",
  "status": 404,
  "errorCode": "COUPON_NOT_FOUND",
  "couponCode": "DOESNOTEXIST"
}
```

Country not allowed (HTTP 403) — coupon issued for DE, caller geolocated to PL
via the private-network fallback:

```bash
curl -s -X POST http://localhost:8080/api/v1/coupons \
  -H "Content-Type: application/json" \
  -d '{"code":"DEONLY","maxUses":3,"country":"DE"}'

curl -s -X POST http://localhost:8080/api/v1/coupons/DEONLY/redemptions \
  -H "Content-Type: application/json" \
  -d '{"userId":"user-pl"}'
```

```json
{
  "type": "https://discount-coupon.app/problems/country-not-allowed",
  "title": "Country not allowed",
  "status": 403,
  "errorCode": "COUNTRY_NOT_ALLOWED",
  "couponCode": "DEONLY",
  "requiredCountry": "DE",
  "callerCountry": "PL"
}
```

To force a public-IP geolocation lookup, supply `X-Forwarded-For`:

```bash
curl -s -X POST http://localhost:8080/api/v1/coupons/DEONLY/redemptions \
  -H "Content-Type: application/json" \
  -H "X-Forwarded-For: 91.198.174.192" \
  -d '{"userId":"user-de"}'
```

Validation error on redeem (HTTP 400):

```bash
curl -s -X POST http://localhost:8080/api/v1/coupons/WIOSNA2026/redemptions \
  -H "Content-Type: application/json" \
  -d '{"userId":""}'
```

```json
{
  "type": "https://discount-coupon.app/problems/validation-error",
  "title": "Validation error",
  "status": 400,
  "errorCode": "VALIDATION_ERROR",
  "violations": [
    "userId: size must be between 1 and 128",
    "userId: must not be blank"
  ]
}
```

### Response headers (every API call)

- `X-Correlation-Id` — propagated through logs and Problem Details
  `correlationId` field.
- `X-Rate-Limit-Remaining` — Bucket4j per-IP counter (default budget 100
  req/min).
- `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`,
  `Content-Security-Policy: default-src 'self'`, `Strict-Transport-Security`,
  `Referrer-Policy: no-referrer`.
