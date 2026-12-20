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

## API (Sprint 1)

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
docker compose up -d          # Postgres 18 on :5434
./mvnw verify                 # unit tests, module check, Testcontainers flow (Docker needed)
./mvnw spring-boot:run        # :8085; needs identity-provider's issuer reachable
```

Guide: [docs/sprint-1.adoc](docs/sprint-1.adoc).
