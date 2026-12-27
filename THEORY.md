# Theoretical questions

1. [How would you implement the Repository pattern in this project?](#1-how-would-you-implement-the-repository-pattern-in-this-project)
2. [What are the differences between JPA and Hibernate, and when would you use each?](#2-what-are-the-differences-between-jpa-and-hibernate-and-when-would-you-use-each)
3. [What advantages does React offer compared to other frontend frameworks?](#3-what-advantages-does-react-offer-compared-to-other-frontend-frameworks)
4. [How would you organize your time over 2 days to deliver this assignment?](#4-how-would-you-organize-your-time-over-2-days-to-deliver-this-assignment)

## 1. How would you implement the Repository pattern in this project?

The Repository pattern puts data access behind an interface that speaks the language of the business. The code that decides what a purchase is asks for products and stores orders, without knowing about SQL, tables or JPA.

This project already implements it, in two levels:

```text
CreateOrderService             the use case: business rules and transaction
        |
        v
ProductDatabaseService         interface that speaks in domain objects (Product)
        ^
        | implements
ProductDatabaseServiceImpl     translates between Product and ProductEntity
        |
        v
ProductRepository              Spring Data interface, speaks in entities
        |
        v
PostgreSQL
```

**`ProductRepository`** extends `JpaRepository`. Spring Data generates the implementation, so there is no code to write for the usual operations. Only the special queries are declared, such as the one that locks the products of a purchase:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select p from ProductEntity p where p.id in :ids and p.active = true order by p.id")
List<ProductEntity> findActiveByIdForUpdate(@Param("ids") Collection<Long> ids);
```

**`ProductDatabaseService`** is the repository in the sense of the pattern. Its methods say what the business needs, and return domain objects:

```java
Optional<Product> findActiveById(Long id);
List<Product> lockActiveByIds(Collection<Long> ids);
PageResult<Product> search(ProductFilter filter, PageQuery page);
Product save(Product product);
```

### Why two levels

With `JpaRepository` alone, the entities would reach the use cases, and a change in a table could spread through the whole application. With the second level:

- **The rules are plain Java.** `PhysicalProduct.decreaseStock` can be tested without Spring or a database.
- **Details stay in one place.** Products are never physically deleted, only marked as inactive, and that filter lives in the data access layer. The same goes for turning a violated constraint into a business error.
- **Use cases are easy to test**, because the interface can be replaced with a mock.

The price is a mapper and an extra class for each aggregate. In a small CRUD without rules, I would use the Spring Data repositories directly.

### Two rules I follow

- **The transaction belongs to the use case, not to the repository.** Taking stock and storing the order must succeed or fail together, and only the use case knows that they are one operation.
- **One repository for each aggregate, not for each table.** `order_items` has no repository, because its rows only make sense inside an order and are stored with it.

## 2. What are the differences between JPA and Hibernate, and when would you use each?

**JPA (Jakarta Persistence) is a specification; Hibernate is an implementation of it.** JPA defines the annotations, the interfaces and how they must behave, but it does nothing by itself. Hibernate is the library that generates the SQL and runs it. The relation is similar to that of the `List` interface and `ArrayList`.

| | JPA | Hibernate |
|---|---|---|
| What it is | A standard | A library that implements it, and adds features |
| Package | `jakarta.persistence` | `org.hibernate` |
| Entry point | `EntityManager` | `Session`, which extends `EntityManager` |
| Queries | JPQL and Criteria | The same, plus HQL extensions |
| Alternatives | | EclipseLink, OpenJPA |

So they are not two options to choose between: using JPA always means using an implementation. The real question is **when to go beyond the standard**.

There is also a third piece. **Spring Data JPA** is not an implementation either: it generates repositories on top of JPA, and here Hibernate works below it.

### When I use JPA

By default. It covers most needs, it is what most Java developers know, and it keeps the code independent of the implementation. In this project, the following is standard:

- The entities and their relationships.
- The inheritance of products: `@Inheritance(SINGLE_TABLE)`, with `PhysicalProductEntity` and `DigitalProductEntity`.
- Both kinds of lock: `@Version` to detect simultaneous edits, and `PESSIMISTIC_WRITE` for purchases.

### When I use Hibernate directly

When it solves a real problem that the standard does not, and in a place that is easy to find. This project does it in three:

- **`ilike` in the product search**, to compare ignoring case in PostgreSQL.
- **`default_batch_fetch_size`**, a setting that loads the items of a whole page of orders together, instead of one query for each order (the N+1 problem).
- **The name of the violated constraint**, to tell a repeated email or a reused purchase key from any other error.

All three are in the data access layer or in the configuration, so replacing Hibernate would not affect the business rules.

### When I use neither

For large reports or bulk updates, loading objects in memory adds cost and no value. There I would write SQL, with `JdbcClient` or jOOQ.

## 3. What advantages does React offer compared to other frontend frameworks?

React is a library for building interfaces, while Angular is a complete framework and Vue is in between. Most of its advantages, and its main drawback, come from that.

### Advantages

- **Everything is a component, and a component is a function.** In this project, `LoadError` or `PageLinks` are written once and used by several screens.
- **The screen is a result of the state.** The code describes what to show for each state, and React works out what to change on the page. The catalog shows a spinner, an error, or the products, depending on three values.
- **Logic is reused with hooks.** `useApiQuery` contains the loading, the errors, the retries and the cancellation of requests, and every screen that reads from the API uses it.
- **Little of its own syntax.** Conditions and lists are plain JavaScript, while Angular and Vue have a template language. With TypeScript, the compiler also checks what is passed to each component.
- **The largest ecosystem.** There are mature libraries for almost everything. Here, Material UI, React Router and React Hook Form saved time that went into the features.
- **Freedom to choose.** The project only includes what it needs: Context API was enough, so there is no Redux.
- **Community and reach.** It is easy to find documentation and people who know it, and React Native uses the same ideas for mobile applications.

### Compared with the alternatives

| | React | Angular | Vue |
|---|---|---|---|
| Type | Library | Complete framework | Progressive framework |
| Templates | JSX | HTML with its own syntax | HTML with its own syntax, or JSX |
| Router, forms, HTTP | Chosen by the team | Included | Official router; the rest is chosen |
| Learning curve | Medium | Higher | Lower |

### What it costs

The freedom means more decisions, and two React projects can look very different. It is also easy to make mistakes with effects and their dependencies. In a large company with many teams, the fixed structure of Angular can be an advantage, and in a small project Vue can be faster to learn.

For this assignment React was a requirement, and it fits: a few screens with quite different states, little shared data, and good libraries for each need.

## 4. How would you organize your time over 2 days to deliver this assignment?

I would start with what others depend on, finish one feature before starting the next, and leave the extras for the end, so that there is always something that works and can be delivered.

### Before writing code

About an hour to read the assignment, list what is mandatory and what is optional, and decide the data model and the structure. The evaluation sets the priorities: 40% backend, 40% frontend and 20% documentation and theory.

The phases in these tables are explained [below](#the-plan-in-phases).

### Day 1: backend

| Block | Work | Phases |
|---|---|---|
| Morning | Project, database, migrations, entities and error handling. CI pipeline from the start | 0 and 1 |
| Midday | Registration, login and JWT, because the rest needs to know who the user is | 2 |
| Afternoon | Product CRUD and search | 3 |
| End of the day | Orders and history, the part with the most rules: stock, transactions and simultaneous purchases | 4 |

**At the end of the day:** a complete API, tested and documented with Swagger.

### Day 2: frontend and delivery

| Block | Work | Phases |
|---|---|---|
| Morning | Frontend base, registration and login, then the catalog with filters and the detail | 5 and 6 |
| Midday | Cart, purchase and order history | 7 |
| Afternoon | Docker, README and these answers | 8 and 9 |
| End of the day | Demo, a complete test from a clean clone, and delivery with some time to spare | 9 |

### The plan in phases

Before the first line of code, I would turn those two days into a written plan of small phases. This is the one used for this project:

| Phase | Content | Done when |
|---|---|---|
| 0 | Project foundation | The application starts and its tests run |
| 1 | Data model and error handling | The migrations create the schema that the entities expect |
| 2 | Users and security | A user can register and log in, and protected routes ask for a token |
| 3 | Products and search | The CRUD and every filter work |
| 4 | Orders | A purchase takes the stock exactly once, also with simultaneous requests |
| 5 | Frontend base and authentication | A user can log in, reload without losing the session and log out |
| 6 | Catalog and detail | The filters work against the real backend, on mobile and desktop |
| 7 | Cart and order history | The complete flow works from the browser |
| 8 | Docker | A clean clone starts with a single command |
| 9 | Documentation, theory and demo | Every deliverable of the assignment exists |
| 10 | Improvements not requested | Only if there is time left |

- **Each phase ends in something that can be checked.** "Done when" is agreed before starting, so there is no doubt about when to move on.
- **The order follows the dependencies.** The cart needs the catalog, and both need to know who the user is.
- **Each phase is reviewed before the next one starts.** Errors are found while the change is still small.
- **The plan can change.** Safe retries of a purchase and the screen to create products were not in the first version. They were added when the mandatory work was going well, each in its own pull request.

### How I would work

- **Tests with each feature, not at the end.** At the end there is never time, and the errors are more expensive to find.
- **Small deliveries.** One branch and one pull request for each feature, with the pipeline checking it.
- **Documentation as I go.** Decisions are written down when they are made, while the reasons are fresh.
- **A clear order for giving things up.** If time ran short, I would first drop the extras that were not requested, then the optional ones, and never the tests of the mandatory parts.

The main risk is spending too long on one detail. To avoid it, I would set a limit for each block: when it runs out, I choose the simplest solution that works and note the improvement for later.
