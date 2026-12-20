# acme-ecommerce

B2B ordering for **Acme**, a demo tenant of
[identity-provider](https://github.com/ffetih/identity-provider): the dealers of Acme's
customers (DNN Foods, NST Beverages) order from their customer's catalogue.

Built as a **Spring Modulith**: one deployable, strict module boundaries, modules talking
through events. Part of the Acme landscape:

```
                  identity-provider (Keycloak) – one login for every app
                                   │
acme-ecommerce (modulith) ──OrderPlaced──► acme-logistic (microservices, planned)
 catalog · dealer · ordering · invoicing              │
          │                                           │
          └──────────── events ──────────► acme-reporting (Grafana, dealer wall)
```

## Modules

| Module | Owns | Public API | Schema |
|---|---|---|---|
| `dealer` | who the caller is: dealer code and customer, from the access token | `Dealer`, `DealerResolver` | – |
| `catalog` | products and prices per customer | `Catalog`, `CatalogItem` | `catalog` |
| `ordering` | orders and their lines | `OrderPlaced` (event) | `ordering` |
| `invoicing` | one invoice per placed order, issued by listening to `OrderPlaced` | – | `invoicing` |

`ModularityTests` fails the build if a module reaches into another module's `internal`
package, or if modules depend on each other in a cycle.

## Events on Kafka

`OrderPlaced` is also published to Kafka, from the event publication registry (the outbox),
after the order commits:

| Topic | Key | Value |
|---|---|---|
| `ecommerce.orders` (3 partitions) | order id | `OrderPlaced` as a JSON object (bind it to your own type; ignore the `__TypeId__` header) |

Delivery is at least once: consumers must be idempotent. The contract only grows: fields are
added, never renamed or removed.

## API

| | |
|---|---|
| `GET /v1/catalog` | the caller's customer's products |
| `POST /v1/orders` | `{"lines":[{"sku":"DNN-YOG-001","quantity":10}]}` → 201 |
| `GET /v1/orders`, `GET /v1/orders/{id}` | the caller's own orders only |
| `GET /v1/invoices` | the caller's invoices |

The dealer always comes from the access token (`preferred_username` plus the tenant role
`ecommerce.<customer>`). No request carries a dealer or customer field.

## Run

```bash
(cd ../acme-platform && docker compose up -d)   # the shared Kafka, see acme-platform
docker compose up -d          # Postgres 18 on :5434
./mvnw verify                 # Spotless, unit tests, module check, Testcontainers ITs (Docker needed)
./scripts/setup-identity.sh   # once: client, roles and dealers in tenant acme (Tenant API)
./mvnw spring-boot:run        # :8085; needs identity-provider's issuer reachable
# or the app as a container, from the jar verify just tested:
docker compose --profile app up -d --build
```

Then open http://localhost:8085/swagger-ui.html, **Authorize**, and log in as a dealer
(`dnn-34-0012`). Swagger UI is a public client: Authorization Code + PKCE, no secret.

## Guides

1. [Sprint 1 – Modules, ordering and the outbox](docs/sprint-1.adoc)
2. [Sprint 2 – Real dealers, real tokens: Swagger UI with PKCE](docs/sprint-2.adoc)
3. [Sprint 3 – OrderPlaced leaves the modulith: Kafka from the outbox](docs/sprint-3.adoc)
