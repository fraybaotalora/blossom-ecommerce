# Blossom E-commerce

[![CI](https://github.com/fraybaotalora/blossom-ecommerce/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/fraybaotalora/blossom-ecommerce/actions/workflows/ci.yml)
[![Quality gate](https://sonarcloud.io/api/project_badges/measure?project=fraybaotalora_blossom-ecommerce&metric=alert_status)](https://sonarcloud.io/summary/overall?id=fraybaotalora_blossom-ecommerce)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=fraybaotalora_blossom-ecommerce&metric=coverage)](https://sonarcloud.io/summary/overall?id=fraybaotalora_blossom-ecommerce)

Full-stack e-commerce application for managing products, users and orders.

## Status

This README grows with the project and only describes what already works.

- [x] Project foundation: Spring Boot, PostgreSQL and test setup
- [x] CI pipeline with coverage and Sonar analysis
- [x] Data model and shared error handling
- [ ] Users and JWT security
- [ ] Product management and search
- [ ] Orders and order history
- [ ] React frontend
- [ ] Docker packaging for the whole application

There are no business endpoints yet; they will be documented here as they are added.

## Tech stack

| Area | Technology |
|---|---|
| Backend | Java 25, Spring Boot 4.2, Spring Data JPA (Hibernate), MapStruct, Lombok |
| Database | PostgreSQL 18, Flyway migrations |
| Testing | JUnit, AssertJ, MockMvc, Testcontainers, JaCoCo |
| CI | GitHub Actions, SonarQube Cloud |
| Frontend (planned) | React, TypeScript, Vite, Material UI, Context API, axios |

## Running the backend locally

Requirements: JDK 25, Maven and Docker with Compose.

1. Start PostgreSQL from the repository root:

   ```bash
   docker compose up -d --wait
   ```

   With the standalone Compose binary, use `docker-compose` instead.

2. Start the backend:

   ```bash
   cd backend
   mvn spring-boot:run
   ```

The API listens on `http://localhost:8080`. Flyway creates the schema on the first start.

If Maven does not run on Java 25 (check with `mvn -v`), point `JAVA_HOME` to a JDK 25 first.

### Configuration

The defaults work without any setup. They are for local development only.

| Variable | Default | Purpose |
|---|---|---|
| `DB_HOST` | `localhost` | Database host |
| `DB_PORT` | `5432` | Port published on `127.0.0.1` |
| `DB_NAME` | `ecommerce` | Database name |
| `DB_USER` | `ecommerce` | Database user |
| `DB_PASSWORD` | `ecommerce` | Database password |

To change them, copy `.env.example` to `.env`. Compose reads that file automatically, but the backend does not, so export the values before starting it (from the repository root):

```bash
set -a; source .env; set +a
```

## Tests

Run these from `backend/`:

| Command | What it runs | Needs Docker |
|---|---|---|
| `mvn clean install` | Unit tests (`*Test`) | No |
| `mvn clean verify -Pintegration` | Unit and integration tests (`*IT`), and fails below 80% line coverage | Yes |

Integration tests start their own PostgreSQL with Testcontainers, so they do not use the local database. The coverage report is written to `backend/target/site/jacoco/index.html`.

## Continuous integration

GitHub Actions runs on every pull request to `main` and after every merge:

1. Builds the backend and runs the unit and integration tests. The build fails below 80% line coverage.
2. Sends the results to SonarQube Cloud, which reports coverage, bugs and duplicated code on the pull request.

The analysis needs a `SONAR_TOKEN` repository secret. Without it, that step is skipped.

## Data model

```mermaid
erDiagram
    USERS ||--o{ ORDERS : places
    ORDERS ||--o{ ORDER_ITEMS : contains
    PRODUCTS ||--o{ ORDER_ITEMS : "is sold as"

    USERS {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar name
        varchar role "CUSTOMER or ADMIN"
    }
    PRODUCTS {
        bigint id PK
        varchar type "PHYSICAL or DIGITAL"
        varchar name
        varchar description
        varchar category
        numeric price
        boolean active
        bigint version
        integer stock "physical only"
        numeric weight "physical only"
        varchar download_url "digital only"
    }
    ORDERS {
        bigint id PK
        bigint user_id FK
        timestamptz created_at
    }
    ORDER_ITEMS {
        bigint id PK
        bigint order_id FK
        bigint product_id FK
        varchar product_name
        numeric unit_price
        integer quantity
    }
```

## Error format

Errors use the standard `ProblemDetail` format (RFC 9457). Validation errors also include an `errors` list with each rejected field.

| Status | Meaning |
|---|---|
| `400` | Invalid input or broken business rule |
| `404` | Resource or route not found |
| `409` | Conflict with the current state, including concurrent updates |
| `500` | Unexpected error; details are logged, never returned |

## Design decisions

- **Modules by feature.** `identity`, `product` and `order` are separate packages. Inside each one, `domain` holds the business types and `repository` the persistence (`entity` for the JPA classes). `shared` holds what every module uses: `configuration`, `exceptions` and `web`. Domain code does not depend on Spring or JPA.
- **Product inheritance in a single table.** Searches read every product without joins. The cost is nullable columns, so `CHECK` constraints require `stock` for physical products and `download_url` for digital ones.
- **Order items are an entity, not a plain many-to-many.** Each one stores its quantity and a copy of the product name and price, so editing a product never changes past orders.
- **Products have an `active` flag.** Products that were already sold must stay in the database to keep the order history valid, so they will be deactivated rather than deleted.
- **Optimistic locking on products.** The `version` column stops two simultaneous updates from overwriting each other.
- **Flyway owns the schema.** Hibernate only validates it, so every change is versioned and reviewable.
- **No index for name search.** Matching text inside a name would need the `pg_trgm` extension, which is not worth it at this catalog size.

## Challenges

- **Testcontainers on Colima.** Its helper container could not mount the Docker socket from the macOS path. The `integration` Maven profile sets the path used inside the virtual machine.
- **Fast builds and real coverage.** Integration tests need Docker, but a normal build should not. They run in a separate Maven profile, which also enforces the coverage threshold because it is the only run that measures all the tests.
