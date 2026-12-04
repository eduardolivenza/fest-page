---
name: arch-api
description: FestPage API (apps/api) — Java/Spring Boot hexagonal architecture (one Gradle module, one package per layer), route map, request validation, error format and status codes, admin JWT auth, Turnstile, JPA persistence on the Prisma-era schema, Flyway migrations, and how API tests work. Use when adding or changing an endpoint, touching the database schema, or debugging API behaviour.
---

# FestPage — API (`apps/api`)

Java 25, Spring Boot 4 (Spring MVC, Spring Security, Spring Data JPA/Hibernate), Flyway, Gradle (Kotlin DSL, wrapper in `apps/api`). Versions: `apps/api/gradle/libs.versions.toml` (see `toolchain-versions`). Records everywhere except JPA entities; **no Lombok**.

## Hexagonal layout: one Gradle module, one package per layer

```
com.festdescans.api
  domain/                  records + business rules, pure Java (no Spring, no JPA)
  application/             use cases: port/in (interfaces), port/out (interfaces), service/ (plain Java)
  adapter/in/web/          REST controllers, request/response records, Bean Validation, errors, JWT security, CORS, OpenAPI
  adapter/out/persistence/ JPA entities + Spring Data repos implementing port/out, cuid ids, transactions
  adapter/out/turnstile/   CaptchaVerifier over the JDK HttpClient (plain Java)
  adapter/out/password/    PasswordVerifier: Argon2id PHC hashes with BouncyCastle (plain Java)
  adapter/out/mailworker/  ContactNotifier: emails contact messages through apps/mail-worker (JDK HttpClient, async)
  adapter/out/filesystem/  ImageStorage: product pictures as files under MEDIA_DIR (the media PVC)
  FestPageApplication, UseCaseConfiguration (wires services to adapters), TurnstileProperties, MailWorkerProperties,
  MediaProperties + MediaConfiguration (serves MEDIA_DIR read-only at /media/**)
src/main/resources         application.yml, db/migration (Flyway)
```

`HexagonalArchitectureTest` (ArchUnit) enforces the dependency rule: `domain` ← `application` ← adapters, adapters never depend on each other, and `domain`/`application` import no Spring, Jakarta, Hibernate or Jackson. Only the root package (composition root) sees everything. Application services have no Spring annotations; `UseCaseConfiguration` creates them as beans.

## Routes

| Prefix | Controller | Endpoints |
|---|---|---|
| `/api/products` | `product/ProductController` | `GET /` (`?category=&featured=true&page=&pageSize=` max 50, first image only), `GET /{idOrSlug}` |
| `/api/contacts` | `contact/ContactController` | `POST /` (Turnstile-protected) |
| `/api/admin/auth` | `auth/AdminAuthController` | `POST /login` → `{ token, user }` (user has `role`), `GET /me`, `POST /password` `{ currentPassword, newPassword }` and `PUT /me` `{ currentPassword, email?, name? }` → `{ token, user }` (own account, any role; wrong current → **400**, not 401: the admin app logs out on 401) |
| `/api/admin/users` | `user/AdminUsersController` | role ADMIN only (403 otherwise): `GET /`, `POST /` `{ email, name, role }` → 201 `{ user, temporaryPassword }`, `PUT /{id}` (partial), `POST /{id}/reset-password` → `{ temporaryPassword }`, `DELETE /{id}` → 204; never on yourself (delete, role change, reset → 400) |
| `/api/admin/products` | `product/AdminProductController` | `GET /`, `GET /{id}`, `POST /`, `PUT /{id}` (partial; `sizes` replaces all), `DELETE /{id}` |
| `/api/admin/products/{id}/images` | `product/AdminProductImageController` | `POST /` multipart `file` (+ `alt`) → 201 product, `DELETE /{imageId}` → 204, `PUT /order` `{ imageIds }` → product |
| `/media/**` | `MediaConfiguration` (static resources) | uploaded pictures, `Cache-Control: public, max-age=31536000, immutable`; only when `MEDIA_DIR` is set |
| `/api/admin/contacts` | `contact/AdminContactController` | `GET /` (`?read=`), `PATCH /{id}/read`, `DELETE /{id}` |
| `/api/faqs` | `faq/FaqController` | `GET /` (plain array by `position`: `{ id, position, ca: { question, answer }, es: {…}, createdAt, updatedAt }`) |
| `/api/admin/faqs` | `faq/AdminFaqController` | `GET /`, `POST /` `{ ca: { question, answer }, es: {…} }` (both languages required; question ≤ 300, answer ≤ 2000) → 201, added last; `PUT /{id}` (same body, whole), `PUT /order` `{ ids }` (every id once, else 400) → list, `DELETE /{id}` → 204 (positions renumbered, no gaps) |
| `/api/admin/notification-recipients` | `notification/AdminNotificationRecipientController` | `GET /` (plain array, oldest first), `POST /` `{ email }` (lower-cased; 409 if listed), `DELETE /{id}` |
| `/health`, `/health/liveness`, `/health/readiness` | Spring Boot Actuator (`management.*` in `application.yml`, base path `/`) | overall status incl. DB / liveness (startup + liveness probes, never the DB) / readiness (DOWN during shutdown). Only `health` is exposed. |
| `/docs`, `/docs/json` | springdoc | Swagger UI / OpenAPI JSON (public) |

## Conventions

- **Validate every body** with a request record + Bean Validation (`@Valid`; create-only `@NotNull`s use group `Validation.OnCreate`). Errors → `400 { message: 'Invalid data', errors: { formErrors, fieldErrors } }` (same shape as the old Zod `flatten()`). Jackson is strict: `"2"` or `2.5` is not an integer (`JsonConfiguration`).
- **Errors are `{ message }`**, mapped centrally in `error/ApiExceptionHandler` from domain/application exceptions: 400 invalid input / unknown products, 401 no/invalid token or bad credentials (same message for unknown user and wrong password), 403 captcha failed, 404 `NotFoundException` / unknown route, 409 `ProductInUseException`, `SlugAlreadyUsedException`; 201 created, 204 deleted. Controllers don't catch exceptions.
- Business rules live in the domain records' factory/update methods (`Product.create/update`, `AdminUser.create`); the canonical constructors accept any row already in the database.
- **Money** is `BigDecimal` (DECIMAL(10,2)) and serialised as a JSON number.
- **Timestamps**: `Instant` in the domain; columns are `TIMESTAMP(3)` *without* time zone holding UTC (as Prisma wrote them). Entities use `LocalDateTime` converted at UTC in `EntityMapper`; never set `hibernate.jdbc.time_zone` (it shifts values by the JVM zone). Tests run in UTC+14 to catch that.
- **Ids**: `IdGenerator` port → `CuidIdGenerator` (cuid v1 format like the existing rows).
- Use cases that write several rows run in `TransactionRunner.inTransaction` (Spring `TransactionTemplate`); adapters are `@Transactional` and join it.
- Never return `passwordHash` (`AdminUser.toString()` redacts it) or tokens other than the login response.
- Response shapes match `packages/types` (paginated lists `{ data, total, page, pageSize, totalPages }`).

## Auth

`adapter/out/password/Argon2PasswordHasher` verifies the PHC hashes created by node-argon2 (parameter order `m,p,t`, which Spring Security's `Argon2PasswordEncoder` rejects). JWT HS256 with the raw UTF-8 bytes of `JWT_SECRET` (≥ 32 bytes, else the app refuses to start), claims `{ sub, email, iat, exp }`, 8h: identical to the Node api's tokens, so they stay valid. Spring Security resource server in `security/SecurityConfiguration`: only `/api/admin/**` (except login) reads the `Authorization` header; 401 body `{"message":"Unauthorized"}`. The admin app stores the token in `localStorage` (`admin_token`).

## Turnstile (contact form)

`TurnstileCaptchaVerifier`: enforced only when `TURNSTILE_SECRET_KEY` is set (SealedSecret `fest-descans-api-turnstile`, optional in the chart; startup logs a WARN when it is not). Fails closed on errors/timeouts (5s). Visitor IP from `CF-Connecting-IP` (behind the tunnel the remote address is cloudflared). The token is never stored. New public write endpoints should reuse the `CaptchaVerifier` port.

## Contact forwarding by email

`ContactService.submitContact` stores the message, then hands it with the addresses of the `NotificationRecipient` table (managed in the admin) to the `ContactNotifier` port. Forwarding never fails the request (the message is already in the back office): errors are logged with the message id and the Worker's error codes only.

The cluster sends no mail itself (home IPs can't deliver email). `MailWorkerContactNotifier` POSTs `{ to, replyTo, subject, text }` with `Authorization: Bearer <MAIL_WORKER_TOKEN>` to `<MAIL_WORKER_URL>/send`, on a virtual thread (the visitor doesn't wait), 10s timeout. The Worker (`apps/mail-worker`, Cloudflare Email Service) sends one email per recipient, From `web@festdescans.com`, Reply-To the visitor; 200 = all sent, 502 = some failed (`failed: [{ to, code }]`, e.g. `E_RECIPIENT_NOT_ALLOWED`: not a verified destination address, the Workers Free plan only delivers to those). Without url + token (32+ chars) startup logs a WARN and nothing is emailed. Subject/body are built in the api (`MailWorkerContactNotifierTest`, local `HttpServer`).

## Product translations

`Product.name`/`description` are the base text in Spanish (`Product.BASE_LOCALE`); `Product.translations` (`Map<locale, ProductTranslation(name, description)>`, table `ProductTranslation` with PK `(productId, locale)`, V3) holds other languages, only `Product.TRANSLATION_LOCALES` (`ca`). Normalised in the domain: blank fields → null, a translation with neither is dropped, an unsupported locale or an invalid name → 400. Admin POST/PUT take `translations: { ca: { name, description } }` (on PUT, present = replaces all); every product response includes `translations` (`{}` when none). JPA: `@ElementCollection` map on `ProductEntity`, synced key by key on save.

## Product pictures

Uploaded from the admin (`ProductImagesEditor`, downscaled in the browser to 2000 px WebP/JPEG), `POST /api/admin/products/{id}/images`. `ProductService.addImage` checks the product exists and has room (`Product.MAX_IMAGES` = 10), detects the format from the **first bytes** (`ImageFormat`: JPEG, PNG, WebP; never the file name or Content-Type), writes the file through the `ImageStorage` port **outside** the transaction, then appends a `ProductImage` with the public URL in a transaction (and deletes the file again if that fails). Deleting an image or a product deletes its files afterwards, best effort (`ImageStorage.delete` never throws and ignores URLs it did not create, e.g. pictures inserted by hand with an external URL).

`LocalImageStorage` writes `MEDIA_DIR/products/<productId>/<imageId>.<ext>` (temp file + atomic move; keys can't escape the dir) and returns `MEDIA_PUBLIC_URL/products/...`; the DB stores that absolute URL. A new id per upload, so files are immutable and cached for a year (Cloudflare serves most requests). Without `MEDIA_DIR` (+ `MEDIA_PUBLIC_URL`) uploads answer 503 and startup logs a WARN; an unwritable dir fails startup. Limits: `spring.servlet.multipart.max-file-size` 10MB (→ 413). Errors: 415 not an image, 409 too many images, 502 write failed, 503 not configured.

## CORS

Origins from `WEB_URL` and `ADMIN_URL` (`festpage.web.cors-origins`, chart `cors.*`). A new frontend origin must be added there.

## Database and migrations

- **Flyway owns the schema**: `src/main/resources/db/migration/V<n>__<what>.sql`, applied by Boot's Flyway auto-configuration when the app starts (before Hibernate and before it reports ready; if PostgreSQL is down the app exits and Kubernetes restarts it). `V1__init.sql` is the schema the three Prisma migrations produced (merged into one script; verified identical).
- Production was created by Prisma, so `application.yml` has `spring.flyway.baseline-on-migrate: true` and `baseline-version: 1`: on that database Flyway only records a baseline at V1 (`PrismaBaselineTest`); an empty database runs V1. New changes start at `V2__...`. `_prisma_migrations` stays in the DB, unused.
- **Migrations must be backwards compatible** with the previous api version (rolling update): add columns nullable/with default; drop or rename in a later release. Never edit an applied migration.
- Identifiers are Prisma's quoted camelCase (`"Product"."createdAt"`): `PersistenceConfiguration` sets the standard physical naming strategy and globally quoted identifiers. The Postgres enum `ProductCategory` maps with `@JdbcTypeCode(SqlTypes.NAMED_ENUM)`; keep the Java enum, the SQL enum and `packages/types` in sync. There are no orders: the unused order feature (tables `Order`, `OrderItem`, `Customer`) was dropped in V5.
- FAQ (`Faq`, V6): one row per question with both languages in columns (`questionCa`, `answerCa`, `questionEs`, `answerEs`) and `position` (0.., no gaps). V6 seeded the 7 questions the site had in `messages.ts`; V7 changed the contact email in those answers to `contact@fest.cat` and the hours to closed on Saturday and Sunday.
- Back-office users (`AdminUser`, V4): `role` ADMIN (manages users in **Usuarios**) or USER (everything else in the back office + own account in **Mi cuenta**); existing rows became ADMIN. The role is read from the database on each user-management call (`AdminUserService`), never from the token. New users and resets get a generated temporary password (`RandomPasswordGenerator`, shown once). Emails are lower-cased and unique (409). New passwords: 12–128 characters, different from the current one (`domain/admin/AdminPassword`). A first admin on an empty database is still an SQL insert with an Argon2id hash (any standard PHC string, e.g. Python `argon2-cffi`; `role` defaults to ADMIN).
- **Session revocation:** `ActiveUserTokenValidator` (in the JWT decoder) rejects a token whose user no longer exists or whose `pwc` claim (the user's `passwordChangedAt`, epoch ms; absent while null) differs from the database: deleting a user, a reset or a password change ends sessions at once. The own password/profile endpoints return a new token. One primary-key lookup per admin request.

## Tests (JUnit 5 / Jupiter, AssertJ)

`pnpm api:build` (= `cd apps/api && ./gradlew build`). All in `src/test`, by package:

| Package | What |
|---|---|
| `domain`, `application` | plain unit tests; services against the fakes in `application/fakes` (`InMemoryDatabase` implements every repository port, `RecordingCaptchaVerifier`, `RecordingContactNotifier`, `SequentialIdGenerator`, `MutableClock`, `Fixtures`) |
| `adapter/in/web` | `@SpringBootTest` + `MockMvcTester` through the real services and the in-memory database, no DB (the old Fastify `inject` + fake Prisma tests): `PublicApiTest`, `AdminApiTest`, `SecurityTest` (incl. a token signed by the Node api) |
| `adapter/out/persistence` | real **PostgreSQL 18** (zonky embedded binaries, no Docker; `EmbeddedPostgresDatabase`, one fresh DB per class): JPA adapters |
| `adapter/out/password`, `adapter/out/turnstile`, `adapter/out/mailworker` | Argon2 against a node-argon2 hash; Turnstile and the mail Worker against a local `HttpServer` |
| root | `ApplicationStartupTest` (starts through `main()` on a real port, every use case wired, refuses to start without `JWT_SECRET`), `FestPageApplicationTest` (end to end, health groups, endpoint exposure), `PrismaBaselineTest`, `HexagonalArchitectureTest` |

Test-only Spring setups (`WebTestBase.App`, `PersistenceAdaptersTest.App`) are deliberately plain classes (no `@Configuration`), so the app's component scan never picks them up.

Every new endpoint gets: happy path, validation 400, auth 401 (admin), and its error mapping (404/409). The `Image (api)` PR check also runs the image against the production Postgres image (migrations on startup, health, public and admin endpoints).
