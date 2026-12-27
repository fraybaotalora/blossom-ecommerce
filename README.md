# Blossom E-commerce

[![CI](https://github.com/fraybaotalora/blossom-ecommerce/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/fraybaotalora/blossom-ecommerce/actions/workflows/ci.yml)
[![Quality gate](https://sonarcloud.io/api/project_badges/measure?project=fraybaotalora_blossom-ecommerce&metric=alert_status)](https://sonarcloud.io/summary/overall?id=fraybaotalora_blossom-ecommerce)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=fraybaotalora_blossom-ecommerce&metric=coverage)](https://sonarcloud.io/summary/overall?id=fraybaotalora_blossom-ecommerce)

Full-stack e-commerce application for managing products, users and orders.

## Deliverables

| What | Where |
|---|---|
| Demo video: registration, search, purchase and order history | [Watch on Google Drive](https://drive.google.com/file/d/1Ov3Qnm3Pxc11Ca0Q2GHccgx--hJkk2Xg/view?usp=sharing) |
| Answers to the theoretical questions | [THEORY.md](THEORY.md) |
| How to run it | [With Docker](#running-everything-with-docker), or [the backend](#running-the-backend-locally) and [the frontend](#running-the-frontend-locally) separately |
| Endpoint documentation | [API](#api), and Swagger UI once it is running |
| Design decisions and challenges | [Design decisions](#design-decisions) and [Challenges](#challenges) |
| Automated tests | [Tests](#tests) |

## Features

- **Accounts:** registration, login and logout with JWT, and two roles.
- **Products:** full CRUD for administrators in the API, and search by name, category and price range.
- **Orders:** purchases with stock control that are safe to retry, and the order history of each user.
- **Web application:** catalog with filters, product detail, cart, purchase, order history and account page. Administrators can also create products.
- **Extras:** Docker packaging, Swagger, frontend tests, responsive design and a CI pipeline.

## Tech stack

| Area | Technology |
|---|---|
| Backend | Java 25, Spring Boot 4.2, Spring Data JPA (Hibernate), MapStruct, Lombok |
| Security | Spring Security, JWT (OAuth2 resource server), BCrypt |
| API documentation | OpenAPI and Swagger UI (springdoc) |
| Database | PostgreSQL 18, Flyway migrations |
| Testing | JUnit, AssertJ, MockMvc, Testcontainers, JaCoCo |
| Packaging | Docker, Docker Compose, nginx |
| CI | GitHub Actions, SonarQube Cloud |
| Frontend | React 19, TypeScript 7, Vite 8, Material UI 9, React Router 8, React Hook Form, axios, Context API |
| Frontend tooling | oxlint, Vitest, React Testing Library, jsdom |

## Running everything with Docker

Requirements: Docker with Compose. Neither Java nor Node is needed. From the repository root:

```bash
docker compose up --build
```

With the standalone Compose binary, use `docker-compose` here and below.

| Address | What it is |
|---|---|
| `http://localhost:3000` | The web application |
| `http://localhost:8080/swagger-ui.html` | The API documentation |

The first time takes a few minutes, because it downloads the images and the dependencies. Each service waits for the one it needs: first the database, then the backend and last the web application. Log in with one of the [demo accounts](#demo-accounts).

- **Stop it:** `Ctrl+C`, or `docker compose down`. The data is kept.
- **Start from scratch:** `docker compose down -v` also deletes the data.
- **A port is in use:** set `WEB_PORT`, `API_PORT` or `DB_PORT`, for example `WEB_PORT=3100 docker compose up --build`.
- **Keep the sessions after a restart:** set `JWT_SECRET`, as explained in [Configuration](#configuration).

## Running the backend locally

Requirements: JDK 25, Maven and Docker with Compose.

1. Start PostgreSQL from the repository root:

   ```bash
   docker compose up -d --wait postgres
   ```

2. Start the backend:

   ```bash
   cd backend
   mvn spring-boot:run
   ```

The API listens on `http://localhost:8080`. Flyway creates the schema and loads the demo data on the first start.

If Maven does not run on Java 25 (check with `mvn -v`), point `JAVA_HOME` to a JDK 25 first.

### Configuration

The defaults work without any setup. They are for local development only.

| Variable | Default | Purpose |
|---|---|---|
| `WEB_PORT` | `3000` | Port of the web application in Docker, published on `127.0.0.1` |
| `API_PORT` | `8080` | Port of the API in Docker, published on `127.0.0.1` |
| `DB_HOST` | `localhost` | Database host. Compose does not use it |
| `DB_PORT` | `5432` | Port published on `127.0.0.1` |
| `DB_NAME` | `ecommerce` | Database name |
| `DB_USER` | `ecommerce` | Database user |
| `DB_PASSWORD` | `ecommerce` | Database password |
| `JWT_SECRET` | none | Key that signs the access tokens, at least 32 bytes |
| `JWT_EXPIRATION` | `PT1H` | Token lifetime (ISO-8601 duration) |

`JWT_SECRET` has no default on purpose. Without it, the backend generates a random key at startup and logs a warning: the project runs, but tokens stop being valid after a restart. A value shorter than 32 bytes stops the startup. To generate one:

```bash
export JWT_SECRET="$(openssl rand -base64 32)"
```

To change them, copy `.env.example` to `.env`. Compose reads that file automatically, but the backend does not, so export the values before starting it (from the repository root):

```bash
set -a; source .env; set +a
```

## Running the frontend locally

Requirements: Node 26 (the version in `frontend/.nvmrc`; 22.22.2 or later also meets the dependencies) and the backend running.

```bash
cd frontend
npm ci
npm run dev
```

The application is at `http://localhost:5173`. The development server forwards every `/api` request to `http://localhost:8080`. If the backend listens somewhere else, set `API_PROXY_TARGET` in the shell:

```bash
API_PROXY_TARGET=http://localhost:8090 npm run dev
```

| Script | What it does |
|---|---|
| `npm run dev` | Development server with the `/api` proxy |
| `npm run build` | Type check and production build in `dist/` |
| `npm run preview` | Serves the build locally, with the same proxy |
| `npm run lint` | oxlint; warnings fail too |
| `npm run typecheck` | TypeScript in strict mode, without output |
| `npm test` | Runs the tests once; they need neither the backend nor a browser |
| `npm run test:coverage` | Runs the tests and fails below 80% line coverage |
| `npm run test:watch` | Runs the tests on every change |

### What it does

| Page | Access |
|---|---|
| `/` | Public: the catalog, with its filters and pages |
| `/products/:id` | Public: the detail of a product |
| `/cart` | Public: the cart. Buying needs a session |
| `/products/new` | Administrators: the form for a new product |
| `/register`, `/login` | Only without a session; otherwise they redirect to the home page |
| `/account` | Logged in; otherwise it leads to the login page and comes back afterwards |
| `/orders` | Logged in: my orders, newest first |

- Registering also logs in. If the account is created but that login fails, the login page says so.
- The forms check the same rules as the backend and show its errors on the field they belong to.
- The catalog filters by name, category and price range. The filters and the page are in the address, so reloading, going back and sharing the link keep the results.
- Administrators have a "New product" button in the catalog. The form asks for stock and weight or for a download address, depending on the type of product. Editing and deleting are only available in the API.
- While new results load, the previous ones stay on screen. A failed load can be tried again, and a search without results can be cleared.
- A visitor can fill the cart, which survives reloads and logging in, and is shared by all tabs. Logging out empties it.
- The cart shows the current names, prices and stock, and says which products cannot be bought as they are and why.
- If the answer to a purchase is lost, the cart says so and the purchase can be sent again, without buying twice.
- The session survives reloads, is shared by all tabs and ends when the token expires or the backend rejects it.

The code is organized by feature, like the backend: `src/app` (theme, routes and layout), `src/shared` (HTTP client, session, and common components and hooks), and one folder for each feature in `src/features`: `auth`, `products`, `cart` and `orders`.

## API

Swagger UI is at `http://localhost:8080/swagger-ui.html` and the OpenAPI document at `/v3/api-docs`. To call protected endpoints from Swagger UI, log in, copy the `accessToken` and paste it into **Authorize**.

| Method | Path | Access | Success |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | `201` with the new user, always a `CUSTOMER` |
| `POST` | `/api/auth/login` | Public | `200` with the token and the user |
| `GET` | `/api/products` | Public | `200` with a page of products |
| `GET` | `/api/products/{id}` | Public | `200` with the product |
| `POST` | `/api/products` | `ADMIN` | `201` with the product and a `Location` header |
| `PUT` | `/api/products/{id}` | `ADMIN` | `200` with the updated product |
| `DELETE` | `/api/products/{id}` | `ADMIN` | `204` |
| `POST` | `/api/orders` | Authenticated | `201` with the order |
| `GET` | `/api/orders/me` | Authenticated | `200` with a page of your orders |

Apart from registration, login, reading products and the API documentation, every route needs an `Authorization: Bearer <token>` header. Writing to `/api/products/**` requires the `ADMIN` role.

Register an account. The password needs at least 8 characters and at most 72 bytes in UTF-8:

```bash
curl -i http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Jane Doe","email":"jane@example.com","password":"choose-a-password"}'
```

Log in:

```bash
curl http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"jane@example.com","password":"choose-a-password"}'
```

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "user": { "id": 3, "name": "Jane Doe", "email": "jane@example.com", "role": "CUSTOMER" }
}
```

### Products

Log in as the demo administrator (see below) and keep the token:

```bash
TOKEN=<accessToken from the login response>
```

Create a physical product. `stock` is required, `weight` is optional and `downloadUrl` is not allowed:

```bash
curl -i http://localhost:8080/api/products \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"type":"PHYSICAL","name":"Ceramic Mug","description":"350 ml stoneware mug.","category":"HOME","price":12.50,"stock":30,"weight":0.400}'
```

Create a digital product. `downloadUrl` is required, as an `http` or `https` address, and `stock` and `weight` are not allowed:

```bash
curl -i http://localhost:8080/api/products \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"type":"DIGITAL","name":"Cooking Guide","description":"Recipes as a PDF.","category":"BOOKS","price":9.00,"downloadUrl":"https://downloads.blossom.demo/cooking-guide.pdf"}'
```

```json
{
  "id": 14,
  "type": "DIGITAL",
  "name": "Cooking Guide",
  "description": "Recipes as a PDF.",
  "category": "BOOKS",
  "price": 9.00,
  "downloadUrl": "https://downloads.blossom.demo/cooking-guide.pdf"
}
```

`PUT` takes the same body as `POST` and replaces the whole product, so an omitted `weight` is cleared.

| Field | Rule |
|---|---|
| `type` | `PHYSICAL` or `DIGITAL` |
| `name` | Required, up to 200 characters |
| `description` | Required, up to 2000 characters |
| `category` | `ELECTRONICS`, `BOOKS`, `CLOTHING`, `HOME` or `SOFTWARE` |
| `price` | Required, zero or more, up to 10 integer and 2 decimal digits |
| `stock` | Physical only: required whole number, zero or more |
| `weight` | Physical only: optional, zero or more, up to 7 integer and 3 decimal digits |
| `downloadUrl` | Digital only: required `http(s)` URL, up to 2048 characters |

#### Search

`GET /api/products` lists the active products ordered by name. Every parameter is optional, an empty one counts as absent, and the filters combine with AND:

| Parameter | Rule |
|---|---|
| `name` | Text that the name contains, ignoring case, up to 200 characters. `%` and `_` are ordinary characters |
| `category` | Exact value, one of the categories above |
| `minPrice`, `maxPrice` | Inclusive, zero or more, up to 10 integer and 2 decimal digits; `minPrice` cannot exceed `maxPrice` |
| `page` | Zero-based, `0` by default, up to `21474836` |
| `size` | `20` by default, from `1` to `100` |

```bash
curl 'http://localhost:8080/api/products?name=er&category=HOME&maxPrice=50&page=0&size=10'
```

```json
{
  "content": [
    {
      "id": 12,
      "type": "DIGITAL",
      "name": "Home Budget Planner Templates",
      "description": "Spreadsheet templates to plan monthly expenses and savings goals.",
      "category": "HOME",
      "price": 7.50
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1
}
```

No match, or a page past the last one, is a `200` with an empty `content`. `downloadUrl` is never included, not even for administrators.

### Orders

Any logged-in user can buy, administrators included. The order belongs to the user of the token. Send only product ids and quantities; prices and names are read on the server, and any other field is ignored. The `Idempotency-Key` header is required, with a new UUID for each purchase:

```bash
KEY=$(uuidgen)
curl -i http://localhost:8080/api/orders \
  -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: $KEY" \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"productId":1,"quantity":2},{"productId":2,"quantity":1}]}'
```

The response lists what was bought at the price of that moment. The values below are illustrative:

```json
{
  "id": 1,
  "createdAt": "2026-12-26T17:54:28.642544Z",
  "items": [
    { "productId": 1, "productName": "Ceramic Mug", "unitPrice": 12.50, "quantity": 2, "subtotal": 25.00 },
    { "productId": 2, "productName": "Cooking Guide", "unitPrice": 9.00, "quantity": 1, "subtotal": 9.00 }
  ],
  "total": 34.00
}
```

| Field | Rule |
|---|---|
| `items` | Required, from 1 to 50, each product only once |
| `productId` | Required |
| `quantity` | Required whole number, from 1 to 1000 |

An order is placed completely or not at all. It is rejected with a `409` when:

| Case | `detail` |
|---|---|
| A product does not exist or was deleted | `Product 99 is not available` |
| A physical product has fewer units than requested | `Not enough stock of "Desk Lamp" (product 5). Units available: 3` |

Digital products have no stock, so they are never limited by it.

`GET /api/orders/me` returns your own orders, newest first, in the same shape as above inside a page. It takes `page` and `size` with the same limits and defaults as the product search:

```bash
curl "http://localhost:8080/api/orders/me?page=0&size=10" -H "Authorization: Bearer $TOKEN"
```

#### Retrying safely

If the response to a purchase is lost, the client cannot know whether the order was placed. Sending the same request again with the same `Idempotency-Key` is safe, because it places no second order:

| Request with a key you already used | Response |
|---|---|
| Same products and quantities, items in any order | `201` with the original order, and the stock is not touched, even if a product was since edited, deleted or sold out |
| Other products or quantities | `422`, and nothing changes |

- A missing or empty key, or one that is not a UUID, is a `400`.
- The same purchase with a new key is a new order.
- Keys belong to the user, so two users can use the same one without seeing each other's orders.
- A purchase that fails does not use up its key.
- Keys do not expire, and responses never include them.

### Demo accounts

| Email | Password | Role |
|---|---|---|
| `admin@blossom.demo` | `Admin123!` | `ADMIN` |
| `customer@blossom.demo` | `Customer123!` | `CUSTOMER` |

These are public accounts for trying the application locally. **They must not be used in production.** The same migration loads twelve sample products.

## Tests

Run these from `backend/`:

| Command | What it runs | Needs Docker |
|---|---|---|
| `mvn clean install` | Unit tests (`*Test`) | No |
| `mvn clean verify -Pintegration` | Unit and integration tests (`*IT`), and fails below 80% line coverage | Yes |

Integration tests start their own PostgreSQL with Testcontainers, so they do not use the local database. The coverage report is written to `backend/target/site/jacoco/index.html`.

For the frontend, run `npm test` from `frontend/`. The tests render the real routes and use them as a person would, by label and button text. Only the HTTP layer is replaced, so the token and error handling run for real. `npm run test:coverage` also fails below 80% line coverage, like the backend, and writes its report to `frontend/coverage/index.html`.

## Continuous integration

GitHub Actions runs on every pull request to `main` and after every merge, with four jobs.

The backend job builds the backend and runs the unit and integration tests. The build fails below 80% line coverage.

The frontend job runs at the same time. It installs the locked dependencies with `npm ci`, then runs the linter, the type check, the tests with their coverage threshold and the production build.

The Docker job, also in parallel, builds the images from scratch, starts everything with Compose, and checks that the web application answers and reaches the API.

When the backend and frontend jobs have passed, the Sonar job sends the code and its coverage to SonarQube Cloud, which reports coverage, bugs and duplicated code on the pull request. It is configured in `sonar-project.properties` and needs a `SONAR_TOKEN` repository secret; without it, the analysis is skipped.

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
        uuid idempotency_key "unique per user"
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
| `401` | Missing, invalid or expired token, or wrong email or password |
| `403` | The role does not allow the action |
| `404` | Resource or route not found |
| `409` | Conflict with the current state, including concurrent updates |
| `422` | The `Idempotency-Key` was already used for a different purchase |
| `500` | Unexpected error; details are logged, never returned |

## Design decisions

- **Modules by feature.** `identity`, `product` and `order` are separate packages with the same layout: `controller` (with `dto` and `mapper`), `service` (`*Service` use cases, with `command` and `result`), `domain` (models), `database` (`*DatabaseService` interfaces and their implementations), `repository` (Spring Data and `entity`), `mapper` (domain to entity) and `exceptions`. Services depend on interfaces, never on JPA, BCrypt or JWT classes, and domain code does not depend on Spring or JPA.
- **Access rules in one place.** What protects the whole API (filter chain, token validation, `401` and `403` responses) lives in `shared/security`. `identity` only keeps what belongs to accounts, such as password hashing and token issuing.
- **Stateless JWT with Spring's resource server.** Tokens are signed with HS256 and carry the user id and the role, so no session or user lookup is needed per request. The cost is that a token stays valid until it expires. One shared key is enough because the same application issues and validates the tokens; with separate services, a private and public key pair (RS256) would let them validate tokens without being able to issue them.
- **CSRF protection is off.** CSRF relies on credentials the browser sends on its own, such as cookies; this API only reads a bearer token added by the client.
- **Login does not reveal which accounts exist.** A wrong password and an unknown email get the same response, and both compare a BCrypt hash so they take a similar time. Registration does report a taken email, with `409`.
- **The database has the last word on duplicate emails.** Emails are stored in lowercase and trimmed. If two registrations pass the check at the same time, the unique constraint rejects one and it still gets a `409`.
- **Product inheritance in a single table.** Searches read every product without joins. The cost is nullable columns, so `CHECK` constraints require `stock` for physical products and `download_url` for digital ones.
- **Order items are an entity, not a plain many-to-many.** Each one stores its quantity and a copy of the product name and price, so editing a product never changes past orders.
- **Deleting a product is a soft delete.** Products that were already sold must stay in the database to keep the order history valid, so `DELETE` only sets `active` to `false`. From then on searches leave the product out and it is a `404` for everyone and in every operation, including a second `DELETE`.
- **The download link is hidden.** Reading products is public, but `downloadUrl` is only returned to administrators, when they read or write a single product; otherwise anyone could download without buying. Swagger UI sends no token on public operations, so call `GET /api/products/{id}` with `curl` to see it as an administrator.
- **The type of a product cannot change.** A physical and a digital product carry different data, and past orders refer to the product as it was sold. An update with another type is a `409`.
- **One request body for both types.** A single validator requires the fields of the given type and rejects those of the other one, naming each offending field.
- **Optimistic locking on products.** The `version` column stops two simultaneous updates from overwriting each other. A product update that overlaps a purchase gets a `409` instead of restoring the old stock.
- **Row locks to buy.** With the `version` column alone, two simultaneous purchases of the same product would make one fail even with plenty of stock. Placing an order locks its product rows until it commits, so buyers wait for each other and read the current stock. All rows are locked in one query in id order, which prevents deadlocks.
- **The idempotency key is a column of the order.** The order and its key are stored together or not at all, so a failed purchase leaves nothing to clean up, and a unique constraint on the user and the key allows only one order for each. A separate table would pay off for storing whole responses, expiring keys or covering other operations; none of that is needed, since an order never changes and its response can be rebuilt from it.
- **The key is required.** If it were optional, a client that forgot it could buy twice without knowing. The column still allows empty values, because orders placed before the key existed have none.
- **The key is looked up twice.** The first time before anything else, so a repeated purchase does not depend on how the products are now. The second time after locking the products: identical requests sent at once wait for each other on those locks, and the ones that waited find the committed order instead of buying again. This relies on PostgreSQL's default `READ COMMITTED` isolation. Requests that share a key but no product do not wait, so the unique constraint rejects all but one, with a `422`.
- **Prices come from the server.** The client only sends ids and quantities. The name and price are copied into the order item, and totals are calculated from those copies instead of being stored.
- **Flyway owns the schema.** Hibernate only validates it, so every change is versioned and reviewable.
- **No index for name search.** Matching text inside a name would need the `pg_trgm` extension, which is not worth it at this catalog size.
- **Context API, not Redux.** The only global state is the session and the cart, which change little. A context and a hook for each cover that without another library.
- **The token is kept in `localStorage`.** It survives reloads and is simple, but any script running on the page can read it, so a cross-site scripting (XSS) flaw would expose it until it expires. In production an `HttpOnly` cookie, which scripts cannot read, would be safer; it needs the backend to set it and CSRF protection turned on.
- **A proxy instead of CORS.** The browser only talks to the frontend's server, which forwards `/api`, so the backend does not need to allow other origins.
- **nginx in front of the backend.** In Docker, nginx serves the web application and forwards `/api`, as the development server does. The browser sees one origin, so the same code works in both. It also sends a content security policy that only allows scripts from the application itself.
- **Small images that do not run as root.** The build tools stay in a first stage. The final images only hold a Java runtime with the application, and nginx with the built files.
- **The cart only stores ids and quantities.** Names, prices and stock are read again when it is opened, so it never shows old ones. The total is informative: the backend calculates the real one.
- **The purchase key is stored with the cart.** Every change creates a new `Idempotency-Key`, and trying again repeats it, even after a reload. The cart also remembers that a purchase was sent without an answer: that purchase may be the reason why there is no stock left, so it can still be repeated.
- **The session lives outside React.** A small store reads `localStorage`, and both the HTTP client and `AuthProvider` use it. The client can end a session without depending on React, and React follows changes through `useSyncExternalStore`.
- **Only a rejected token ends the session.** A `401` ends it when the request carried the current token. Login and registration never send one, so there a `401` just means wrong credentials.
- **Hiding is not protecting.** The web application only shows the product form to administrators, to spare others a form that would fail. The backend is what enforces the role, on every request.
- **The address holds the search.** The filter form writes to the query string and the list reads from it, so there is no second copy to keep in step. Invalid values in a typed address are ignored.
- **Searching with a button.** One request per search, not one per keystroke.
- **A small hook reads the API.** `useApiQuery` covers loading, errors, retries and cancelling the previous request. A library such as TanStack Query would add a cache, which two screens do not need.
- **Prices are shown in US dollars.** The API stores amounts without a currency.
- **oxlint as the linter.** `typescript-eslint` does not support TypeScript 7 yet; oxlint has its own parser.

## Challenges

- **Errors raised before the controllers.** Security filters run outside the reach of the exception handler, so they have their own `ProblemDetail` responses. In the other direction, the handler for unexpected errors would have turned a security exception thrown by a controller into a `500`; it now lets those reach the filters.
- **JSON values changed on the way in.** By default, a stock of `2.5` was stored as `2` and a category of `0` was read as the first category. Both are now rejected with a `400`.
- **BCrypt stops at 72 bytes.** Characters outside ASCII take more than one byte, so the limit is validated in bytes and reported as a `400`.
- **A stale token breaks public routes.** The backend answers `401` to an invalid token even where no token is needed, so sending an old one with a login would make it fail. The client leaves the token out of `/auth` requests and out of the public reads of products.
- **Answers that arrive out of order.** If a search is slower than the next one, its late answer would replace the right results. Each search cancels the previous request and ignores whatever it still returns.
- **Logging out on a protected page.** Ending the session first made the protected route redirect to the login page. The application now goes to the home page and only then ends the session.
- **Testcontainers on Colima.** Its helper container could not mount the Docker socket from the macOS path. The `integration` Maven profile sets the path used inside the virtual machine.
- **Fast builds and real coverage.** Integration tests need Docker, but a normal build should not. They run in a separate Maven profile, which also enforces the coverage threshold because it is the only run that measures all the tests.
